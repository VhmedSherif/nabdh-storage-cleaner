package com.nabdh.storagecleaner.model

import android.graphics.drawable.Drawable
import android.net.Uri

/**
 * الفئات السبع المعتمدة لتحليل الملفات على الهاتف.
 */
enum class FileCategory(
    val titleAr: String,
    val descriptionAr: String
) {
    IMAGES("الصور", "صور الكاميرا ولقطات الشاشة والرسوميات"),
    VIDEOS("الفيديوهات", "مقاطع الفيديو المسجلة والمحملة"),
    AUDIO("الصوتيات", "الملفات الصوتية والتسجيلات والموسيقى"),
    DOCUMENTS("المستندات", "ملفات PDF وOffice والنصوص والجداول"),
    APKS("التطبيقات (APK)", "حزم تثبيت التطبيقات المحملة القابلة للإزالة بعد التثبيت"),
    TEMP("ملفات مؤقتة", "ملفات السجلات والنسخ الاحتياطية المؤقتة والمخلفات"),
    OTHER("أخرى", "الملفات المضغوطة والملفات غير المصنفة")
}

/**
 * مصدر الفحص الحالي للتعامل بمرونة مع الصلاحيات الممنوحة أو المرفوضة.
 */
enum class ScanSourceMode(val labelAr: String) {
    FULL_STORAGE("فحص شامل لوحدة التخزين المشتركة"),
    SAF_FOLDER("فحص مجلد محدد عبر إطار الوصول للملفات (SAF)"),
    MEDIA_ONLY("فحص الوسائط فقط (وضع الصلاحيات المحدودة)"),
    NONE("لم يتم منح صلاحية وصول بعد")
}

/**
 * ملخص السعة الإجمالية والمستخدمة والمتاحة للجهاز.
 */
data class StorageOverview(
    val totalBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val availableBytes: Long = 0L
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
}

/**
 * عنصر ملف واحد تم تحليله في نظام الملفات أو عبر SAF / MediaStore.
 */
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

/**
 * إحصائية فئة ملفات معينة (عدد الملفات + إجمالي الحجم + النسبة).
 */
data class CategorySummary(
    val category: FileCategory,
    val fileCount: Int,
    val totalBytes: Long,
    val shareOfScanned: Float
)

/**
 * مجموعة ملفات متطابقة تماماً بالمحتوى عبر بصمة SHA-256.
 */
data class DuplicateGroup(
    val sha256Hash: String,
    val sizePerFileBytes: Long,
    val files: List<AnalyzedFileItem>
) {
    /** المساحة القابلة للاستعادة عند إبقاء نسخة أصلية واحدة وحذف النسخ المكررة */
    val reclaimableBytes: Long
        get() = if (files.size > 1) sizePerFileBytes * (files.size - 1) else 0L
}

/**
 * نتيجة الفحص الكاملة لوحدة التخزين.
 */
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

/**
 * تقدم عملية الفحص الحي لعرضه للمستخدم أثناء التحليل.
 */
data class ScanProgress(
    val stageAr: String,
    val scannedCount: Int = 0,
    val currentItem: String = ""
)

/**
 * بيانات حجم الكاش والتخزين لتطبيق مثبت واحد.
 */
data class AppCacheInfo(
    val packageName: String,
    val appName: String,
    val cacheBytes: Long,
    val dataBytes: Long,
    val appBytes: Long,
    val isSystemApp: Boolean,
    val icon: Drawable? = null
)

/**
 * ملخص شامل لحالة الكاش في الجهاز.
 */
data class CacheAnalysisReport(
    val ownAppCacheBytes: Long,
    val sharedTempFilesBytes: Long,
    val totalAppsCacheBytes: Long,
    val appsWithCache: List<AppCacheInfo>,
    val allScannedAppsCount: Int,
    val usageAccessGranted: Boolean
)

/**
 * نوع عملية الحذف المطلوب تأكيدها في نافذة الحذف الآمن.
 */
enum class DeleteActionType {
    SELECTED_FILES,
    DIRECT_CACHE_AND_TEMP
}

/**
 * ملخص تفصيلي يعرض للمستخدم قبل تنفيذ أي حذف نهائي.
 */
data class PendingDeleteSummary(
    val actionType: DeleteActionType,
    val titleAr: String,
    val itemsToDelete: List<AnalyzedFileItem>,
    val extraCacheBytes: Long = 0L,
    val warningMessageAr: String? = null
) {
    val totalCount: Int
        get() = itemsToDelete.size + if (extraCacheBytes > 0L) 1 else 0

    val expectedReclaimedBytes: Long
        get() = itemsToDelete.sumOf { it.sizeBytes } + extraCacheBytes
}

/**
 * نتيجة عملية الحذف الفعلي بعد التأكيد.
 */
data class DeleteResult(
    val deletedCount: Int,
    val freedBytes: Long,
    val failedCount: Int
)

/**
 * حالة الصلاحيات الحالية عبر إصدارات أندرويد المختلفة.
 */
data class AppPermissionsStatus(
    val hasFullFileAccess: Boolean = false,
    val hasMediaAccess: Boolean = false,
    val hasSafTreeAccess: Boolean = false,
    val safTreeLabel: String? = null,
    val hasUsageStatsAccess: Boolean = false,
    val sdkInt: Int = android.os.Build.VERSION.SDK_INT
)
