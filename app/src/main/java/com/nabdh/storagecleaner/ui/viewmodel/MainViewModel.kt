package com.nabdh.storagecleaner.ui.viewmodel
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nabdh.storagecleaner.di.AppContainer
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.domain.repository.*
import com.nabdh.storagecleaner.domain.usecase.*
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import com.nabdh.storagecleaner.ui.i18n.BilingualText
import com.nabdh.storagecleaner.util.FileFormatUtils
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
data class MainUiState(
  val language: AppLanguage = AppLanguage.EN,
  val permissions: AppPermissionsStatus = AppPermissionsStatus(),
  val safTreeUri: Uri? = null,
  val storageOverview: StorageOverview = StorageOverview(),
  val ramStatus: RamStatus = RamStatus(),
  val isBoostingDevice: Boolean = false,
  val lastBoostBadge: BilingualText? = null,
  val cleaningHistory: CleaningHistoryStats = CleaningHistoryStats(),
  val protectedPaths: Set<String> = emptySet(),
  val scanReport: StorageScanReport? = null,
  val cacheReport: CacheAnalysisReport? = null,
  val isScanningStorage: Boolean = false,
  val isScanningCache: Boolean = false,
  val isDeleting: Boolean = false,
  val scanProgress: ScanProgress? = null,
  val selectedFileIds: Set<String> = emptySet(),
  val searchQuery: String = "",
  val sortOption: FileSortOption = FileSortOption.LARGEST,
  val largeFileThresholdMb: Int = 10,
  val selectedCategoryFilter: FileCategory? = null,
  val hideSystemAppsInCache: Boolean = false,
  val previewTargetItem: AnalyzedFileItem? = null,
  val activeFilePreview: FilePreviewData? = null,
  val isLoadingPreview: Boolean = false,
  val isComputingPreviewHash: Boolean = false,
  val pendingDeleteSummary: PendingDeleteSummary? = null,
  val userBannerMessage: BilingualText? = null,
  val errorMessage: BilingualText? = null,
  val permissionDeniedNotice: BilingualText? = null
)
class MainViewModel(
  private val storageRepository: StorageRepository,
  private val appInspectorRepository: AppInspectorRepository,
  private val filePreviewRepository: FilePreviewRepository,
  private val preferencesRepository: PreferencesRepository,
  private val deviceBoosterRepository: DeviceBoosterRepository,
  private val boostDeviceUseCase: BoostDeviceUseCase,
  private val findDuplicatesUseCase: FindDuplicatesUseCase,
  private val buildSmartCleanInsightsUseCase: BuildSmartCleanInsightsUseCase,
  private val prepareSafeDeleteUseCase: PrepareSafeDeleteUseCase,
  val sortAndFilterFilesUseCase: SortAndFilterFilesUseCase,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
  private val _uiState = MutableStateFlow(
    MainUiState(
      language = preferencesRepository.getSavedLanguage(),
      protectedPaths = preferencesRepository.getProtectedPaths(),
      cleaningHistory = preferencesRepository.getCleaningHistory(),
      ramStatus = deviceBoosterRepository.readRamStatus(),
      lastBoostBadge = preferencesRepository.getLastBoostBadge()
    )
  )
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()
  private var scanJob: Job? = null
  private var previewJob: Job? = null
  init {
    refreshPermissionsAndData()
  }
  fun toggleLanguage() {
    val next = _uiState.value.language.toggled()
    preferencesRepository.saveLanguage(next)
    _uiState.update { it.copy(language = next) }
  }
  fun setSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }
  fun setSortOption(option: FileSortOption) {
    _uiState.update { it.copy(sortOption = option) }
  }
  fun runQuickDeviceBoost() {
    if (_uiState.value.isBoostingDevice) return
    viewModelScope.launch {
      _uiState.update { it.copy(isBoostingDevice = true, errorMessage = null) }
      runCatching {
        withContext(ioDispatcher) { boostDeviceUseCase.execute() }
      }.onSuccess { report ->
        val badge = boostDeviceUseCase.formatBoostBadge(report)
        val freshOverview = storageRepository.readStorageOverview()
        val freshHistory = preferencesRepository.getCleaningHistory()
        _uiState.update {
          it.copy(
            isBoostingDevice = false,
            ramStatus = report.ramAfter,
            lastBoostBadge = badge,
            storageOverview = freshOverview,
            cleaningHistory = freshHistory,
            userBannerMessage = badge
          )
        }
      }.onFailure { throwable ->
        val detail = throwable.localizedMessage ?: "Boost error"
        _uiState.update {
          it.copy(
            isBoostingDevice = false,
            errorMessage = BilingualText(
              en = "Quick boost could not complete: $detail",
              ar = "تعذر إكمال التسريع السريع: $detail"
            )
          )
        }
      }
    }
  }
  fun refreshPermissionsAndData() {
    val permStatus = storageRepository.readPermissionsStatus(_uiState.value.safTreeUri)
    val overview = storageRepository.readStorageOverview()
    val ram = deviceBoosterRepository.readRamStatus()
    val history = preferencesRepository.getCleaningHistory()
    val lastBadge = preferencesRepository.getLastBoostBadge()
    _uiState.update {
      it.copy(
        permissions = permStatus,
        storageOverview = overview,
        ramStatus = ram,
        cleaningHistory = history,
        lastBoostBadge = lastBadge,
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
    val label = storageRepository.persistSafUriPermission(uri)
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
            ar = "تم رفض صلاحية الوصول للوسائط. يظل بإمكانك اختيار مجلد محدد عبر SAF أو تنظيف الكاش المؤقت بأمان."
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
              en = "Starting smart storage & remnant scan...",
              ar = "بدء الفحص الذكي للتخزين والمخلفات..."
            )
          )
        )
      }
      runCatching {
        val installedVersions = withContext(ioDispatcher) {
          appInspectorRepository.getInstalledPackageVersions()
        }
        val rawScan = storageRepository.scanRawStorage(
          safTreeUri = _uiState.value.safTreeUri,
          installedPackages = installedVersions.keys,
          onProgress = { progress ->
            _uiState.update { state -> state.copy(scanProgress = progress) }
          }
        )
        val enrichedFiles = withContext(ioDispatcher) {
          rawScan.files.map { item ->
            if (item.category == FileCategory.APKS && item.absolutePath != null) {
              val meta = appInspectorRepository.inspectApkFile(item.absolutePath, installedVersions)
              item.copy(apkMetadata = meta)
            } else {
              item
            }
          }
        }
        _uiState.update {
          it.copy(
            scanProgress = ScanProgress(
              stage = BilingualText(
                en = "Matching 3-stage SHA-256 hashes for duplicates...",
                ar = "مطابقة بصمات SHA-256 ثلاثية المراحل للمكررات..."
              ),
              scannedCount = enrichedFiles.size
            )
          )
        }
        val duplicates = findDuplicatesUseCase.execute(
          items = enrichedFiles,
          minFileSizeBytes = 1024L,
          streamOpener = { storageRepository.openItemStream(it) },
          onProgress = { count, fileName ->
            if (count % 15 == 0) {
              _uiState.update { state ->
                state.copy(
                  scanProgress = ScanProgress(
                    stage = BilingualText(en = "Verifying SHA-256 digest...", ar = "التحقق من بصمة SHA-256..."),
                    scannedCount = count,
                    currentItem = fileName
                  )
                )
              }
            }
          }
        )
        val smartClusters = buildSmartCleanInsightsUseCase.execute(
          allFiles = enrichedFiles,
          emptyDirectories = rawScan.emptyDirectories,
          orphanRemnantDirectories = rawScan.orphanRemnantDirectories
        )
        val totalScannedBytes = enrichedFiles.sumOf { it.sizeBytes }
        val groupedByCategory = enrichedFiles.groupBy { it.category }
          .mapValues { (_, list) -> list.sortedByDescending { it.sizeBytes } }
        val categories = FileCategory.entries.map { category ->
          val list = groupedByCategory[category].orEmpty()
          val catBytes = list.sumOf { it.sizeBytes }
          val share = if (totalScannedBytes > 0L) {
            (catBytes.toDouble() / totalScannedBytes.toDouble()).toFloat().coerceIn(0f, 1f)
          } else {
            0f
          }
          CategorySummary(
            category = category,
            fileCount = list.size,
            totalBytes = catBytes,
            shareOfScanned = share
          )
        }.sortedByDescending { it.totalBytes }
        val largeFiles = enrichedFiles
          .filter { it.sizeBytes >= 10L * 1024L * 1024L }
          .sortedByDescending { it.sizeBytes }
          .take(300)
        StorageScanReport(
          overview = rawScan.overview,
          scanMode = rawScan.scanMode,
          scannedFolderLabel = rawScan.scannedFolderLabel,
          totalScannedFiles = enrichedFiles.size,
          totalScannedBytes = totalScannedBytes,
          categories = categories,
          allFilesByCategory = groupedByCategory,
          largeFiles = largeFiles,
          duplicateGroups = duplicates,
          emptyDirectories = rawScan.emptyDirectories,
          smartClusters = smartClusters
        )
      }.onSuccess { report ->
        _uiState.update {
          it.copy(
            isScanningStorage = false,
            scanProgress = null,
            storageOverview = report.overview,
            ramStatus = deviceBoosterRepository.readRamStatus(),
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
        appInspectorRepository.analyzeCacheAndUnusedApps(sharedTempBytes = tempBytes)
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
  fun getCachedThumbnail(itemId: String): Bitmap? {
    return filePreviewRepository.getCachedThumbnail(itemId)
  }
  suspend fun loadThumbnail(item: AnalyzedFileItem): Bitmap? {
    return filePreviewRepository.loadThumbnail(item)
  }
  fun openFilePreview(item: AnalyzedFileItem) {
    previewJob?.cancel()
    _uiState.update {
      it.copy(
        previewTargetItem = item,
        activeFilePreview = null,
        isLoadingPreview = true,
        isComputingPreviewHash = false
      )
    }
    previewJob = viewModelScope.launch {
      val previewData = runCatching {
        filePreviewRepository.buildRichPreview(item)
      }.getOrNull()
      _uiState.update {
        it.copy(activeFilePreview = previewData, isLoadingPreview = false)
      }
    }
  }
  fun closeFilePreview() {
    previewJob?.cancel()
    _uiState.update {
      it.copy(
        previewTargetItem = null,
        activeFilePreview = null,
        isLoadingPreview = false,
        isComputingPreviewHash = false
      )
    }
  }
  fun computePreviewSha256() {
    val currentPreview = _uiState.value.activeFilePreview ?: return
    if (_uiState.value.isComputingPreviewHash || currentPreview.sha256Hash != null) return
    viewModelScope.launch {
      _uiState.update { it.copy(isComputingPreviewHash = true) }
      val digest = filePreviewRepository.computeItemSha256(currentPreview.item)
      _uiState.update { state ->
        state.copy(
          isComputingPreviewHash = false,
          activeFilePreview = state.activeFilePreview?.copy(sha256Hash = digest ?: "-")
        )
      }
    }
  }
  fun buildExternalViewIntent(item: AnalyzedFileItem): Intent? {
    return filePreviewRepository.buildExternalViewIntent(item)
  }
  fun isItemProtected(item: AnalyzedFileItem): Boolean {
    return prepareSafeDeleteUseCase.isItemProtected(item, _uiState.value.protectedPaths)
  }
  fun toggleItemProtection(item: AnalyzedFileItem) {
    val updatedProtected = preferencesRepository.toggleProtectedPath(item.displayPath)
    val nowProtected = prepareSafeDeleteUseCase.isItemProtected(item, updatedProtected)
    _uiState.update { state ->
      val updatedSelected = if (nowProtected) state.selectedFileIds - item.id else state.selectedFileIds
      val updatedPending = state.pendingDeleteSummary?.let { pending ->
        if (nowProtected) {
          val remaining = pending.itemsToDelete.filterNot { it.id == item.id }
          if (remaining.isEmpty() && pending.extraCacheBytes <= 0L) null
          else pending.copy(itemsToDelete = remaining)
        } else pending
      }
      state.copy(
        protectedPaths = updatedProtected,
        selectedFileIds = updatedSelected,
        pendingDeleteSummary = updatedPending,
        userBannerMessage = if (nowProtected) {
          BilingualText(
            en = "Protected '${item.name}' from cleanup.",
            ar = "تمت حماية «${item.name}» بدرع الاستثناء من الحذف."
          )
        } else {
          BilingualText(
            en = "Removed protection from '${item.name}'.",
            ar = "تم إلغاء الحماية عن «${item.name}»."
          )
        }
      )
    }
  }
  fun removeProtectedPath(pathKey: String) {
    val updated = preferencesRepository.removeProtectedPath(pathKey)
    _uiState.update { it.copy(protectedPaths = updated) }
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
    val report = _uiState.value.scanReport
    val item = report?.findItemById(fileId)
    if (item != null && isItemProtected(item)) {
      _uiState.update {
        it.copy(
          userBannerMessage = BilingualText(
            en = "'${item.name}' is Protected by Whitelist Shield. Unprotect it first if you wish to delete it.",
            ar = "العنصر «${item.name}» محمي بدرع الاستثناء؛ ألغِ حمايته أولاً إذا أردت حذفه."
          )
        )
      }
      return
    }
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
  fun selectSmartCluster(cluster: SmartCleanCluster) {
    val selectableIds = cluster.items
      .filterNot { isItemProtected(it) }
      .map { it.id }
      .toSet()
    _uiState.update {
      it.copy(
        selectedFileIds = it.selectedFileIds + selectableIds,
        userBannerMessage = BilingualText(
          en = "Selected ${selectableIds.size} item(s) from '${cluster.type.titleEn}'.",
          ar = "تم تحديد ${selectableIds.size} عنصر من «${cluster.type.titleAr}»."
        )
      )
    }
  }
  fun autoSelectAllSafeSmartRecommendations() {
    val clusters = _uiState.value.scanReport?.smartClusters.orEmpty()
    val safeIds = clusters
      .filter { it.type.safeAutoSelectRecommended }
      .flatMap { it.items }
      .filterNot { isItemProtected(it) }
      .map { it.id }
      .toSet()
    _uiState.update {
      it.copy(
        selectedFileIds = it.selectedFileIds + safeIds,
        userBannerMessage = if (safeIds.isNotEmpty()) {
          BilingualText(
            en = "Selected ${safeIds.size} safe junk item(s) (installed APKs, remnants & empty folders).",
            ar = "تم تحديد ${safeIds.size} عنصر آمن للتنظيف (حزم APK المثبتة والبقايا والمجلدات الفارغة)."
          )
        } else {
          BilingualText(
            en = "No safe junk items available to auto-select.",
            ar = "لا توجد مخلفات تلقائية لتحديدها حالياً."
          )
        }
      )
    }
  }
  fun autoSelectDuplicateExtras() {
    val groups = _uiState.value.scanReport?.duplicateGroups.orEmpty()
    val extraIds = findDuplicatesUseCase.selectExtraCopiesSafely(
      groups = groups,
      protectedKeys = _uiState.value.protectedPaths
    )
    _uiState.update {
      it.copy(
        selectedFileIds = it.selectedFileIds + extraIds,
        userBannerMessage = if (extraIds.isNotEmpty()) {
          BilingualText(
            en = "Selected ${extraIds.size} duplicate copies while keeping 1 safe original per group.",
            ar = "تم تحديد ${extraIds.size} نسخة مكررة مع الاحتفاظ بنسخة أصلية آمنة في كل مجموعة."
          )
        } else {
          BilingualText(
            en = "No unprotected duplicate copies found to select.",
            ar = "لا توجد نسخ مكررة غير محمية لتحديدها."
          )
        }
      )
    }
  }
  fun requestDeleteSelectedFiles() {
    val report = _uiState.value.scanReport ?: return
    val selectedIds = _uiState.value.selectedFileIds
    if (selectedIds.isEmpty()) return
    val candidateItems = selectedIds.mapNotNull { report.findItemById(it) }
    val summary = prepareSafeDeleteUseCase.prepareSelectedFilesDeletion(
      candidateItems = candidateItems,
      duplicateGroups = report.duplicateGroups,
      protectedKeys = _uiState.value.protectedPaths
    ) ?: return
    if (summary.itemsToDelete.isEmpty()) {
      _uiState.update {
        it.copy(
          userBannerMessage = BilingualText(
            en = "All selected items are protected by Whitelist Shield.",
            ar = "جميع العناصر المحددة محمية بدرع الاستثناء من الحذف."
          )
        )
      }
      return
    }
    _uiState.update { it.copy(pendingDeleteSummary = summary) }
  }
  fun removeSingleItemFromPendingDelete(itemId: String) {
    _uiState.update { state ->
      val currentPending = state.pendingDeleteSummary ?: return@update state
      val remaining = currentPending.itemsToDelete.filterNot { it.id == itemId }
      val nextSelected = state.selectedFileIds - itemId
      if (remaining.isEmpty() && currentPending.extraCacheBytes <= 0L) {
        state.copy(pendingDeleteSummary = null, selectedFileIds = nextSelected)
      } else {
        state.copy(
          pendingDeleteSummary = currentPending.copy(itemsToDelete = remaining),
          selectedFileIds = nextSelected
        )
      }
    }
  }
  fun requestCleanDirectCacheAndTemp() {
    val tempFiles = _uiState.value.scanReport
      ?.allFilesByCategory
      ?.get(FileCategory.TEMP)
      .orEmpty()
    val ownCache = _uiState.value.cacheReport?.ownAppCacheBytes
      ?: appInspectorRepository.calculateOwnCacheBytes()
    val summary = prepareSafeDeleteUseCase.prepareDirectCacheDeletion(
      tempItems = tempFiles,
      ownCacheBytes = ownCache,
      protectedKeys = _uiState.value.protectedPaths
    )
    if (summary == null) {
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
    _uiState.update { it.copy(pendingDeleteSummary = summary) }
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
          storageRepository.deleteItemsSafely(pending.itemsToDelete)
        DeleteActionType.DIRECT_CACHE_AND_TEMP ->
          appInspectorRepository.cleanDirectCacheAndTempFiles(pending.itemsToDelete)
      }
      val updatedHistory = preferencesRepository.recordCleanedSession(freedBytes = result.freedBytes, cleanedCount = result.deletedCount)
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
          cleaningHistory = updatedHistory,
          userBannerMessage = BilingualText(en = enMsg, ar = arMsg)
        )
      }
      startStorageAnalysis()
    }
  }
  fun buildSystemClearAllCacheIntent(): Intent {
    return appInspectorRepository.buildSystemClearAllCacheIntent()
  }
  fun dismissBannerMessages() {
    _uiState.update {
      it.copy(userBannerMessage = null, errorMessage = null, permissionDeniedNotice = null)
    }
  }
  companion object {
    fun provideFactory(container: AppContainer): ViewModelProvider.Factory {
      return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return MainViewModel(
            storageRepository = container.storageRepository,
            appInspectorRepository = container.appInspectorRepository,
            filePreviewRepository = container.filePreviewRepository,
            preferencesRepository = container.preferencesRepository,
            deviceBoosterRepository = container.deviceBoosterRepository,
            boostDeviceUseCase = container.boostDeviceUseCase,
            findDuplicatesUseCase = container.findDuplicatesUseCase,
            buildSmartCleanInsightsUseCase = container.buildSmartCleanInsightsUseCase,
            prepareSafeDeleteUseCase = container.prepareSafeDeleteUseCase,
            sortAndFilterFilesUseCase = container.sortAndFilterFilesUseCase
          ) as T
        }
      }
    }
  }
}
