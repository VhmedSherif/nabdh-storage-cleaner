package com.nabdh.storagecleaner.domain.model
import android.graphics.Bitmap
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
enum class FileSortOption(val labelEn: String, val labelAr: String) {
  LARGEST("Largest", "الأكبر حجماً"),
  NEWEST("Newest", "الأحدث"),
  OLDEST("Oldest", "الأقدم"),
  NAME_ASC("Name (A–Z)", "الاسم (أ–ي)");
  fun label(lang: AppLanguage): String = if (lang == AppLanguage.AR) labelAr else labelEn
}
enum class ScanSourceMode(val labelEn: String, val labelAr: String) {
  FULL_STORAGE("Full Shared Storage Scan", "فحص شامل لوحدة التخزين المشتركة"),
  SAF_FOLDER("Scoped Folder Scan (SAF)", "فحص مجلد محدد عبر إطار الوصول للملفات (SAF)"),
  MEDIA_ONLY("MediaStore Scan (Limited Access)", "فحص الوسائط فقط (وضع الصلاحيات المحدودة)"),
  NONE("Storage permission not granted yet", "لم يتم منح صلاحية وصول بعد");
  fun label(lang: AppLanguage): String = if (lang == AppLanguage.AR) labelAr else labelEn
}
enum class ApkInstallStatus(
  val badgeEn: String,
  val badgeAr: String,
  val isSafeRedundant: Boolean
) {
  INSTALLED_SAME("Installed (Safe to Delete)", "مثبّت حالياً (آمن للحذف)", true),
  OLDER_THAN_INSTALLED("Obsolete Older APK", "إصدار قديم مستبدل", true),
  NEWER_UPDATE("Newer Update than Installed", "تحديث أحدث من المثبّت", false),
  NOT_INSTALLED("Not Installed on Device", "غير مثبّت على الهاتف", false),
  CORRUPT_ARCHIVE("Corrupted / Incomplete APK", "ملف APK تالف أو غير مكتمل", true);
  fun badge(lang: AppLanguage): String = if (lang == AppLanguage.AR) badgeAr else badgeEn
}
data class ApkMetadata(
  val appLabel: String,
  val packageName: String,
  val versionName: String,
  val versionCode: Long,
  val minSdk: Int,
  val targetSdk: Int,
  val installStatus: ApkInstallStatus,
  val installedVersionName: String? = null
)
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
  val isSafDocument: Boolean = false,
  val isDirectory: Boolean = false,
  val ownerOrphanPackage: String? = null,
  val apkMetadata: ApkMetadata? = null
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
enum class SmartClusterType(
  val titleEn: String,
  val titleAr: String,
  val subtitleEn: String,
  val subtitleAr: String,
  val safeAutoSelectRecommended: Boolean
) {
  REDUNDANT_APKS(
    "Installed & Obsolete APKs",
    "حزم APK المثبتة والقديمة",
    "Installer packages already installed on your phone or superseded by newer versions",
    "ملفات تثبيت لتطبيقات مثبّتة بالفعل على هاتفك أو أقدم من الإصدار الحالي",
    true
  ),
  CORPSE_AND_RESIDUALS(
    "App Remnants & Junk Logs",
    "بقايا التطبيقات المحذوفة والمخلفات",
    "Leftover folders from uninstalled apps (CorpseFinder), crash logs, and aborted downloads",
    "مجلدات يتيمة خلّفتها تطبيقات محذوفة وسجلات أخطاء وتنزيلات غير مكتملة",
    true
  ),
  EMPTY_FOLDERS(
    "Empty Clutter Folders",
    "المجلدات الفارغة المهملة",
    "Zero-byte empty directories left behind across shared storage",
    "مجلدات فارغة تماماً لا تحتوي على أي ملفات وتسبب فوضى في التخزين",
    true
  ),
  OLD_DOWNLOADS(
    "Old Downloads (30+ Days)",
    "التنزيلات القديمة (+30 يوماً)",
    "Forgotten files sitting in your Downloads folder for over a month — preview before deleting",
    "ملفات منسية في مجلد التنزيلات منذ أكثر من شهر — عاينها قبل الحذف",
    false
  ),
  SCREENSHOTS(
    "Screenshots Clutter",
    "لقطات الشاشة المتراكمة",
    "Captured screenshots in DCIM/Pictures — inspect thumbnails to clean unneeded captures",
    "لقطات شاشة محفوظة — يمكنك معاينة مصغراتها وحذف غير المهم منها",
    false
  ),
  MESSENGER_MEDIA(
    "Chat & Social Media Heavy Files",
    "وسائط المحادثات والنسخ المرسلة",
    "WhatsApp, Telegram, Instagram & TikTok media folders (including duplicate Sent copies)",
    "ملفات وسائط تطبيقات المحادثة والتواصل (بما فيها النسخ المرسلة المكررة)",
    false
  );
  fun title(lang: AppLanguage): String = if (lang == AppLanguage.AR) titleAr else titleEn
  fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.AR) subtitleAr else subtitleEn
}
data class SmartCleanCluster(
  val type: SmartClusterType,
  val items: List<AnalyzedFileItem>,
  val totalBytes: Long
)
data class RawStorageScanData(
  val overview: StorageOverview,
  val scanMode: ScanSourceMode,
  val scannedFolderLabel: String,
  val files: List<AnalyzedFileItem>,
  val emptyDirectories: List<AnalyzedFileItem>,
  val orphanRemnantDirectories: List<AnalyzedFileItem>
)
data class StorageScanReport(
  val overview: StorageOverview,
  val scanMode: ScanSourceMode,
  val scannedFolderLabel: String,
  val totalScannedFiles: Int,
  val totalScannedBytes: Long,
  val categories: List<CategorySummary>,
  val allFilesByCategory: Map<FileCategory, List<AnalyzedFileItem>>,
  val largeFiles: List<AnalyzedFileItem>,
  val duplicateGroups: List<DuplicateGroup>,
  val emptyDirectories: List<AnalyzedFileItem>,
  val smartClusters: List<SmartCleanCluster>
) {
  fun findItemById(id: String): AnalyzedFileItem? {
    allFilesByCategory.values.forEach { list ->
      list.firstOrNull { it.id == id }?.let { return it }
    }
    emptyDirectories.firstOrNull { it.id == id }?.let { return it }
    smartClusters.forEach { cluster ->
      cluster.items.firstOrNull { it.id == id }?.let { return it }
    }
    return null
  }
}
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
data class UnusedAppInfo(
  val packageName: String,
  val appName: String,
  val totalBytes: Long,
  val appBytes: Long,
  val dataBytes: Long,
  val cacheBytes: Long,
  val daysSinceLastUse: Int,
  val neverOpenedInWindow: Boolean,
  val icon: Drawable? = null
)
data class CacheAnalysisReport(
  val ownAppCacheBytes: Long,
  val sharedTempFilesBytes: Long,
  val totalAppsCacheBytes: Long,
  val appsWithCache: List<AppCacheInfo>,
  val unusedApps: List<UnusedAppInfo>,
  val allScannedAppsCount: Int,
  val usageAccessGranted: Boolean
)
enum class PreviewKind {
  IMAGE,
  VIDEO,
  AUDIO,
  PDF_DOCUMENT,
  TEXT_SNIPPET,
  ARCHIVE_ZIP,
  APK_ARCHIVE,
  DIRECTORY_INFO,
  GENERIC_BINARY
}
data class FilePreviewData(
  val item: AnalyzedFileItem,
  val kind: PreviewKind,
  val mimeType: String,
  val previewBitmap: Bitmap? = null,
  val resolution: String? = null,
  val durationFormatted: String? = null,
  val audioMetadataLine: String? = null,
  val pdfPageCount: Int? = null,
  val textSnippet: String? = null,
  val archiveEntries: List<String> = emptyList(),
  val archiveTotalEntries: Int? = null,
  val directoryChildrenPreview: List<String> = emptyList(),
  val apkMetadata: ApkMetadata? = null,
  val sha256Hash: String? = null
)
enum class DeleteActionType {
  SELECTED_FILES,
  DIRECT_CACHE_AND_TEMP
}
data class PendingDeleteSummary(
  val actionType: DeleteActionType,
  val title: BilingualText,
  val itemsToDelete: List<AnalyzedFileItem>,
  val skippedProtectedCount: Int = 0,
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
data class CleaningHistoryStats(
  val lifetimeFreedBytes: Long = 0L,
  val lifetimeCleanedItems: Int = 0,
  val totalSessionsCount: Int = 0
)
data class AppPermissionsStatus(
  val hasFullFileAccess: Boolean = false,
  val hasMediaAccess: Boolean = false,
  val hasSafTreeAccess: Boolean = false,
  val safTreeLabel: String? = null,
  val hasUsageStatsAccess: Boolean = false,
  val sdkInt: Int = android.os.Build.VERSION.SDK_INT
)
data class RamStatus(
  val totalRamBytes: Long = 0L,
  val usedRamBytes: Long = 0L,
  val availableRamBytes: Long = 0L,
  val isLowMemory: Boolean = false
) {
  val usedFraction: Float
    get() = if (totalRamBytes > 0L) (usedRamBytes.toDouble() / totalRamBytes.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
  val usedPercent: Int
    get() = (usedFraction * 100f).toInt().coerceIn(0, 100)
}
data class BoostReport(
  val ramBefore: RamStatus,
  val ramAfter: RamStatus,
  val ramFreedBytes: Long,
  val stoppedBackgroundPackagesCount: Int,
  val cacheAndTempFreedBytes: Long,
  val cleanedTempCount: Int,
  val timestampMillis: Long = System.currentTimeMillis()
)
