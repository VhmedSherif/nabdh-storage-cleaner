package com.nabdh.storagecleaner.model

import android.graphics.drawable.Drawable
import android.net.Uri
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import com.nabdh.storagecleaner.ui.i18n.BilingualText

enum class FileCategory(
    val titleEn: String,
    val titleAr: String,
    val descriptionEn: String,
    val descriptionAr: String
) {
    IMAGES("Images", "الصور", "Camera photos, screenshots, and graphics", "صور الكاميرا ولقطات الشاشة والرسوميات"),
    VIDEOS("Videos", "الفيديوهات", "Recorded clips and downloaded movies", "مقاطع الفيديو المسجلة والمحملة"),
    AUDIO("Audio", "الصوتيات", "Music tracks, voice notes, and recordings", "الملفات الصوتية والتسجيلات والموسيقى"),
    DOCUMENTS("Documents", "المستندات", "PDFs, Office files, text, and spreadsheets", "ملفات PDF وOffice والنصوص والجداول"),
    APKS("App Packages (APK)", "التطبيقات (APK)", "Downloaded installer packages safe to remove after install", "حزم تثبيت التطبيقات المحملة القابلة للإزالة بعد التثبيت"),
    TEMP("Temporary & Junk", "ملفات مؤقتة", "Logs, backup leftovers, thumbnails, and temp cache", "ملفات السجلات والنسخ الاحتياطية المؤقتة والمخلفات"),
    OTHER("Other", "أخرى", "Compressed archives and uncategorized files", "الملفات المضغوطة والملفات غير المصنفة");

    fun title(lang: AppLanguage): String = if (lang == AppLanguage.AR) titleAr else titleEn
    fun description(lang: AppLanguage): String = if (lang == AppLanguage.AR) descriptionAr else descriptionEn
}

enum class ScanSourceMode(
    val labelEn: String,
    val labelAr: String
) {
    FULL_STORAGE("Full Shared Storage Scan", "فحص شامل لوحدة التخزين المشتركة"),
    SAF_FOLDER("Scoped Folder Scan (SAF)", "فحص مجلد محدد عبر إطار الوصول للملفات (SAF)"),
    MEDIA_ONLY("MediaStore Scan (Limited Access)", "فحص الوسائط فقط (وضع الصلاحيات المحدودة)"),
    NONE("Storage permission not granted yet", "لم يتم منح صلاحية وصول بعد");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.AR) labelAr else labelEn
}

data class StorageOverview(
    val totalBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val availableBytes: Long = 0L
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
}

data class AnalyzedFileItem(
    val id: String,
    val name: String,
    val displayPath: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val category: FileCategory,
    val absolutePath: String? = null,
    val contentUri: Uri? = null,
    val isSafDocument: Boolean = false
)

data class CategorySummary(
    val category: FileCategory,
    val fileCount: Int,
    val totalBytes: Long,
    val shareOfScanned: Float
)

data class DuplicateGroup(
    val sha256Hash: String,
    val sizePerFileBytes: Long,
    val files: List<AnalyzedFileItem>
) {
    val reclaimableBytes: Long
        get() = if (files.size > 1) sizePerFileBytes * (files.size - 1) else 0L
}

data class StorageScanReport(
    val overview: StorageOverview,
    val scanMode: ScanSourceMode,
    val scannedFolderLabel: String,
    val totalScannedFiles: Int,
    val totalScannedBytes: Long,
    val categories: List<CategorySummary>,
    val allFilesByCategory: Map<FileCategory, List<AnalyzedFileItem>>,
    val largeFiles: List<AnalyzedFileItem>,
    val duplicateGroups: List<DuplicateGroup>
)

data class ScanProgress(
    val stage: BilingualText,
    val scannedCount: Int = 0,
    val currentItem: String = ""
)

data class AppCacheInfo(
    val packageName: String,
    val appName: String,
    val cacheBytes: Long,
    val dataBytes: Long,
    val appBytes: Long,
    val isSystemApp: Boolean,
    val icon: Drawable? = null
)

data class CacheAnalysisReport(
    val ownAppCacheBytes: Long,
    val sharedTempFilesBytes: Long,
    val totalAppsCacheBytes: Long,
    val appsWithCache: List<AppCacheInfo>,
    val allScannedAppsCount: Int,
    val usageAccessGranted: Boolean
)

enum class DeleteActionType {
    SELECTED_FILES,
    DIRECT_CACHE_AND_TEMP
}

data class PendingDeleteSummary(
    val actionType: DeleteActionType,
    val title: BilingualText,
    val itemsToDelete: List<AnalyzedFileItem>,
    val extraCacheBytes: Long = 0L,
    val warningMessage: BilingualText? = null
) {
    val totalCount: Int
        get() = itemsToDelete.size + if (extraCacheBytes > 0L) 1 else 0

    val expectedReclaimedBytes: Long
        get() = itemsToDelete.sumOf { it.sizeBytes } + extraCacheBytes
}

data class DeleteResult(
    val deletedCount: Int,
    val freedBytes: Long,
    val failedCount: Int
)

data class AppPermissionsStatus(
    val hasFullFileAccess: Boolean = false,
    val hasMediaAccess: Boolean = false,
    val hasSafTreeAccess: Boolean = false,
    val safTreeLabel: String? = null,
    val hasUsageStatsAccess: Boolean = false,
    val sdkInt: Int = android.os.Build.VERSION.SDK_INT
)
