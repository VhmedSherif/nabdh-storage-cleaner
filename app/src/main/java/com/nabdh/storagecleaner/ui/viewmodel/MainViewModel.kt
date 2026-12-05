package com.nabdh.storagecleaner.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nabdh.storagecleaner.data.CacheCleanerRepository
import com.nabdh.storagecleaner.data.StorageAnalyzerRepository
import com.nabdh.storagecleaner.model.AppPermissionsStatus
import com.nabdh.storagecleaner.model.CacheAnalysisReport
import com.nabdh.storagecleaner.model.DeleteActionType
import com.nabdh.storagecleaner.model.FileCategory
import com.nabdh.storagecleaner.model.PendingDeleteSummary
import com.nabdh.storagecleaner.model.ScanProgress
import com.nabdh.storagecleaner.model.StorageOverview
import com.nabdh.storagecleaner.model.StorageScanReport
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import com.nabdh.storagecleaner.ui.i18n.BilingualText
import com.nabdh.storagecleaner.util.FileFormatUtils
import com.nabdh.storagecleaner.util.PermissionHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val language: AppLanguage = AppLanguage.EN,
    val permissions: AppPermissionsStatus = AppPermissionsStatus(),
    val safTreeUri: Uri? = null,
    val storageOverview: StorageOverview = StorageOverview(),
    val scanReport: StorageScanReport? = null,
    val cacheReport: CacheAnalysisReport? = null,
    val isScanningStorage: Boolean = false,
    val isScanningCache: Boolean = false,
    val isDeleting: Boolean = false,
    val scanProgress: ScanProgress? = null,
    val selectedFileIds: Set<String> = emptySet(),
    val largeFileThresholdMb: Int = 10,
    val selectedCategoryFilter: FileCategory? = null,
    val hideSystemAppsInCache: Boolean = false,
    val pendingDeleteSummary: PendingDeleteSummary? = null,
    val userBannerMessage: BilingualText? = null,
    val errorMessage: BilingualText? = null,
    val permissionDeniedNotice: BilingualText? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val storageRepo = StorageAnalyzerRepository(application.applicationContext)
    private val cacheRepo = CacheCleanerRepository(application.applicationContext)

    private val initialLang = AppLanguage.fromCodeOrSystem(prefs.getString(KEY_LANGUAGE, null))

    private val _uiState = MutableStateFlow(MainUiState(language = initialLang))
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var scanJob: Job? = null

    init {
        refreshPermissionsAndData()
    }

    /**
     * Toggle instantly between English (LTR) and Arabic (RTL) and persist choice.
     */
    fun toggleLanguage() {
        val next = _uiState.value.language.toggled()
        prefs.edit().putString(KEY_LANGUAGE, next.code).apply()
        _uiState.update { it.copy(language = next) }
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        _uiState.update { it.copy(language = language) }
    }

    fun refreshPermissionsAndData() {
        val ctx = getApplication<Application>().applicationContext
        val currentSafUri = _uiState.value.safTreeUri
        val safLabel = currentSafUri?.let { DocumentFile.fromTreeUri(ctx, it)?.name ?: it.lastPathSegment }

        val permStatus = AppPermissionsStatus(
            hasFullFileAccess = PermissionHelper.hasFullStorageAccess(ctx),
            hasMediaAccess = PermissionHelper.hasPartialMediaAccess(ctx),
            hasSafTreeAccess = currentSafUri != null,
            safTreeLabel = safLabel,
            hasUsageStatsAccess = PermissionHelper.hasUsageStatsPermission(ctx)
        )

        val overview = storageRepo.readStorageOverview()
        _uiState.update {
            it.copy(
                permissions = permStatus,
                storageOverview = overview,
                permissionDeniedNotice = if (permStatus.hasFullFileAccess || permStatus.hasSafTreeAccess || permStatus.hasMediaAccess) {
                    null
                } else {
                    it.permissionDeniedNotice
                }
            )
        }

        val canScanFiles = permStatus.hasFullFileAccess || permStatus.hasSafTreeAccess || permStatus.hasMediaAccess
        if (canScanFiles && _uiState.value.scanReport == null && !_uiState.value.isScanningStorage) {
            startStorageAnalysis()
        } else {
            refreshCacheAnalysis()
        }
    }

    fun onSafFolderSelected(uri: Uri?) {
        if (uri == null) {
            _uiState.update {
                it.copy(
                    permissionDeniedNotice = BilingualText(
                        en = "No folder selected. You can pick a folder anytime or enable All-Files Access.",
                        ar = "لم يتم اختيار مجلد؛ يمكنك المحاولة مجدداً أو منح صلاحية إدارة الملفات في أي وقت."
                    )
                )
            }
            return
        }
        val ctx = getApplication<Application>().applicationContext
        runCatching {
            val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            ctx.contentResolver.takePersistableUriPermission(uri, takeFlags)
        }
        val label = DocumentFile.fromTreeUri(ctx, uri)?.name ?: uri.lastPathSegment ?: "SAF"
        _uiState.update {
            it.copy(
                safTreeUri = uri,
                permissions = it.permissions.copy(hasSafTreeAccess = true, safTreeLabel = label),
                permissionDeniedNotice = null,
                userBannerMessage = BilingualText(
                    en = "Linked folder '$label' successfully via SAF.",
                    ar = "تم ربط المجلد «$label» بنجاح عبر إطار الوصول الآمن (SAF)."
                )
            )
        }
        startStorageAnalysis()
    }

    fun onRuntimePermissionResult(grantedMap: Map<String, Boolean>) {
        val anyGranted = grantedMap.values.any { it }
        if (anyGranted) {
            _uiState.update { it.copy(permissionDeniedNotice = null) }
            refreshPermissionsAndData()
        } else {
            _uiState.update {
                it.copy(
                    permissionDeniedNotice = BilingualText(
                        en = "Media permission was declined. You can still pick a specific folder via SAF or clean cache safely.",
                        ar = "تم رفض صلاحية الوصول للوسائط. يظل بإمكانك اختيار مجلد محدد عبر زر «اختيار مجلد (SAF)» أو تنظيف الكاش المؤقت دون منح وصول شامل."
                    )
                )
            }
        }
    }

    fun startStorageAnalysis() {
        if (_uiState.value.isScanningStorage) return
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanningStorage = true,
                    errorMessage = null,
                    selectedFileIds = emptySet(),
                    scanProgress = ScanProgress(
                        BilingualText(
                            en = "Starting storage scan...",
                            ar = "بدء فحص وحدة التخزين..."
                        )
                    )
                )
            }
            runCatching {
                storageRepo.analyzeStorage(
                    safTreeUri = _uiState.value.safTreeUri,
                    largeFileMinBytes = 10L * 1024L * 1024L,
                    onProgress = { progress ->
                        _uiState.update { state -> state.copy(scanProgress = progress) }
                    }
                )
            }.onSuccess { report ->
                _uiState.update {
                    it.copy(
                        isScanningStorage = false,
                        scanProgress = null,
                        storageOverview = report.overview,
                        scanReport = report
                    )
                }
                refreshCacheAnalysis()
            }.onFailure { throwable ->
                val detail = throwable.localizedMessage ?: "Unexpected error"
                _uiState.update {
                    it.copy(
                        isScanningStorage = false,
                        scanProgress = null,
                        errorMessage = BilingualText(
                            en = "Storage scan failed: $detail",
                            ar = "تعذر إكمال تحليل الملفات: $detail"
                        )
                    )
                }
            }
        }
    }

    fun refreshCacheAnalysis() {
        if (_uiState.value.isScanningCache) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningCache = true) }
            val tempBytes = _uiState.value.scanReport
                ?.allFilesByCategory
                ?.get(FileCategory.TEMP)
                ?.sumOf { it.sizeBytes } ?: 0L

            runCatching {
                cacheRepo.analyzeAppsCache(sharedTempBytes = tempBytes)
            }.onSuccess { report ->
                _uiState.update {
                    it.copy(
                        isScanningCache = false,
                        cacheReport = report,
                        permissions = it.permissions.copy(hasUsageStatsAccess = report.usageAccessGranted)
                    )
                }
            }.onFailure { throwable ->
                val detail = throwable.localizedMessage ?: "Read error"
                _uiState.update {
                    it.copy(
                        isScanningCache = false,
                        errorMessage = BilingualText(
                            en = "Could not inspect app caches: $detail",
                            ar = "تعذر حساب كاش التطبيقات: $detail"
                        )
                    )
                }
            }
        }
    }

    fun setLargeFileThresholdMb(thresholdMb: Int) {
        _uiState.update { it.copy(largeFileThresholdMb = thresholdMb) }
    }

    fun selectCategoryForInspection(category: FileCategory?) {
        _uiState.update { it.copy(selectedCategoryFilter = category) }
    }

    fun setHideSystemAppsInCache(hide: Boolean) {
        _uiState.update { it.copy(hideSystemAppsInCache = hide) }
    }

    fun toggleFileSelection(fileId: String) {
        _uiState.update { state ->
            val updated = state.selectedFileIds.toMutableSet()
            if (!updated.add(fileId)) {
                updated.remove(fileId)
            }
            state.copy(selectedFileIds = updated)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedFileIds = emptySet()) }
    }

    fun autoSelectDuplicateExtras() {
        val groups = _uiState.value.scanReport?.duplicateGroups.orEmpty()
        val extraIds = groups.flatMap { group -> group.files.drop(1).map { it.id } }.toSet()
        _uiState.update {
            it.copy(
                selectedFileIds = it.selectedFileIds + extraIds,
                userBannerMessage = if (extraIds.isNotEmpty()) {
                    BilingualText(
                        en = "Selected ${extraIds.size} duplicate copies while keeping 1 safe original per group.",
                        ar = "تم تحديد ${extraIds.size} نسخة مكررة مع الاحتفاظ بنسخة أصلية واحدة من كل ملف."
                    )
                } else {
                    BilingualText(
                        en = "No duplicate copies found to select.",
                        ar = "لا توجد نسخ مكررة لتحديدها."
                    )
                }
            )
        }
    }

    fun requestDeleteSelectedFiles() {
        val report = _uiState.value.scanReport ?: return
        val selectedIds = _uiState.value.selectedFileIds
        if (selectedIds.isEmpty()) return

        val allIndexedFiles = report.allFilesByCategory.values.flatten().associateBy { it.id }
        val itemsToDelete = selectedIds.mapNotNull { allIndexedFiles[it] }
        if (itemsToDelete.isEmpty()) return

        val groupsFullyDeleted = report.duplicateGroups.count { group ->
            group.files.all { it.id in selectedIds }
        }
        val warning = if (groupsFullyDeleted > 0) {
            BilingualText(
                en = "Warning: You selected ALL copies in $groupsFullyDeleted duplicate group(s); no backup copy will remain.",
                ar = "تنبيه مهم: لقد حددت جميع النسخ في $groupsFullyDeleted مجموعة من الملفات المكررة؛ سيؤدي ذلك لحذف الملف بالكامل دون إبقاء نسخة احتياطية."
            )
        } else {
            null
        }

        _uiState.update {
            it.copy(
                pendingDeleteSummary = PendingDeleteSummary(
                    actionType = DeleteActionType.SELECTED_FILES,
                    title = BilingualText(
                        en = "Confirm Safe File Deletion",
                        ar = "تأكيد الحذف الآمن للملفات المحددة"
                    ),
                    itemsToDelete = itemsToDelete,
                    warningMessage = warning
                )
            )
        }
    }

    fun requestCleanDirectCacheAndTemp() {
        val tempFiles = _uiState.value.scanReport
            ?.allFilesByCategory
            ?.get(FileCategory.TEMP)
            .orEmpty()
        val ownCache = _uiState.value.cacheReport?.ownAppCacheBytes ?: cacheRepo.calculateOwnCacheBytes()

        if (tempFiles.isEmpty() && ownCache <= 0L) {
            _uiState.update {
                it.copy(
                    userBannerMessage = BilingualText(
                        en = "Direct cache and shared temporary files are already clean.",
                        ar = "الكاش المباشر والملفات المؤقتة نظيفة بالفعل."
                    )
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                pendingDeleteSummary = PendingDeleteSummary(
                    actionType = DeleteActionType.DIRECT_CACHE_AND_TEMP,
                    title = BilingualText(
                        en = "Confirm Direct Cache & Temp Cleanup",
                        ar = "تأكيد تنظيف الكاش المباشر والملفات المؤقتة"
                    ),
                    itemsToDelete = tempFiles,
                    extraCacheBytes = ownCache
                )
            )
        }
    }

    fun dismissDeleteConfirmation() {
        _uiState.update { it.copy(pendingDeleteSummary = null) }
    }

    fun confirmPendingDeletion() {
        val pending = _uiState.value.pendingDeleteSummary ?: return
        if (_uiState.value.isDeleting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, pendingDeleteSummary = null) }

            val result = when (pending.actionType) {
                DeleteActionType.SELECTED_FILES ->
                    storageRepo.deleteFilesSafely(pending.itemsToDelete)
                DeleteActionType.DIRECT_CACHE_AND_TEMP ->
                    cacheRepo.cleanDirectCacheAndTempFiles(pending.itemsToDelete)
            }

            val freedEn = FileFormatUtils.formatSize(result.freedBytes, AppLanguage.EN)
            val freedAr = FileFormatUtils.formatSize(result.freedBytes, AppLanguage.AR)

            val enMsg = buildString {
                append("Cleaned ${result.deletedCount} item(s) and reclaimed $freedEn.")
                if (result.failedCount > 0) {
                    append(" (${result.failedCount} item(s) skipped due to OS restrictions).")
                }
            }
            val arMsg = buildString {
                append("تم تنظيف ${result.deletedCount} عنصر واستعادة $freedAr.")
                if (result.failedCount > 0) {
                    append(" (تعذر حذف ${result.failedCount} عنصر بسبب قيود النظام).")
                }
            }

            _uiState.update {
                it.copy(
                    isDeleting = false,
                    selectedFileIds = emptySet(),
                    userBannerMessage = BilingualText(en = enMsg, ar = arMsg)
                )
            }
            startStorageAnalysis()
        }
    }

    fun buildSystemClearAllCacheIntent(): Intent {
        return cacheRepo.buildSystemClearAllCacheIntent()
    }

    fun dismissBannerMessages() {
        _uiState.update {
            it.copy(userBannerMessage = null, errorMessage = null, permissionDeniedNotice = null)
        }
    }

    companion object {
        private const val PREFS_NAME = "nabdh_cleaner_prefs"
        private const val KEY_LANGUAGE = "app_language"
    }
}
