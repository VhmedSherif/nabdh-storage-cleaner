package com.nabdh.storagecleaner.ui.i18n
import androidx.compose.runtime.*
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale
enum class AppLanguage(
  val code: String,
  val badgeLabel: String,
  val switchTargetLabel: String,
  val layoutDirection: LayoutDirection
) {
  EN("en", "EN", "عربي", LayoutDirection.Ltr),
  AR("ar", "AR", "EN", LayoutDirection.Rtl);
  fun toggled(): AppLanguage = if (this == EN) AR else EN
  companion object {
    fun fromCodeOrSystem(savedCode: String?): AppLanguage {
      return when (savedCode?.lowercase(Locale.ROOT)) {
        "en" -> EN
        "ar" -> AR
        else -> if (Locale.getDefault().language.lowercase(Locale.ROOT) == "ar") AR else EN
      }
    }
  }
}
data class BilingualText(
  val en: String,
  val ar: String
) {
  fun get(lang: AppLanguage): String = if (lang == AppLanguage.AR) ar else en
}
data class AppStrings(
  val language: AppLanguage,
  val appTitle: String,
  val appSubtitle: String,
  val switchLangTooltip: String,
  // 5 Navigation Tabs (short single-word labels for clean mobile layout)
  val navOverview: String,
  val navSmartClean: String,
  val navLargeAndDuplicates: String,
  val navCacheCleaner: String,
  val navPermissions: String,
  // Overview, Gauge, Search & History
  val storageSummaryTitle: String,
  val usedShort: String,
  val usedSpaceLabel: String,
  val freeSpaceLabel: String,
  val totalSpaceLabel: String,
  val lifetimeSavedTitle: String,
  // Turbo Booster & Home Screen Widget Card
  val boosterCardTitle: String,
  val boosterCardDesc: String,
  val boostNowBtn: String,
  val boostingNowBtn: String,
  val pinCompactWidgetBtn: String,
  val pinDashboardWidgetBtn: String,
  val widgetPinRequestedToast: String,
  val widgetPinManualFallbackToast: String,
  // Search & Scan
  val searchFilesPlaceholder: String,
  val clearSearchTooltip: String,
  val readyToScan: String,
  val permissionRequiredForCategories: String,
  val chooseAccessMethodTitle: String,
  val chooseAccessMethodDesc: String,
  val grantFullAccessBtn: String,
  val pickSafFolderBtn: String,
  val safFolderShortBtn: String,
  val startAnalysisBtn: String,
  val rescanStorageBtn: String,
  val closeCategoryTooltip: String,
  val emptyCategoryMsg: String,
  // Smart Clean Hub
  val smartCleanHeaderTitle: String,
  val smartCleanHeaderSubtitle: String,
  val smartCleanAllGoodMsg: String,
  val selectSafeRecommendationBtn: String,
  val inspectItemsBtn: String,
  val collapseItemsBtn: String,
  val selectAllInClusterBtn: String,
  val sentCopyBadge: String,
  val protectedBadge: String,
  val whitelistSectionTitle: String,
  val whitelistEmptyDesc: String,
  val unprotectBtn: String,
  // Large & Duplicates
  val tabLargeFiles: String,
  val tabDuplicatesPrefix: String,
  val runScanFirstMsg: String,
  val sha256VerifiedDesc: String,
  val autoSelectDuplicatesBtn: String,
  val noDuplicatesFoundMsg: String,
  val originalKeepBadge: String,
  val duplicateCopyBadge: String,
  // Cache & Unused Apps
  val tabAppCache: String,
  val tabUnusedAppsPrefix: String,
  val totalDetectedCacheLabel: String,
  val refreshCacheTooltip: String,
  val clearAllAppsCacheBtn: String,
  val cleanDirectBtn: String,
  val androidCacheLimitsTitle: String,
  val androidCacheBulletDirect: String,
  val androidCacheBulletSystem: String,
  val androidCacheBulletPerApp: String,
  val usageAccessRequiredTitle: String,
  val usageAccessRequiredDesc: String,
  val enableUsageAccessBtn: String,
  val hideSystemAppsChip: String,
  val cleanSingleAppBtn: String,
  val unusedAppsBannerDesc: String,
  val noUnusedAppsMsg: String,
  val uninstallAppBtn: String,
  // File Preview Dialog (Inspect Before Deletion)
  val previewFileTooltip: String,
  val previewModalTitle: String,
  val loadingPreviewMsg: String,
  val previewPathLabel: String,
  val previewSizeLabel: String,
  val previewModifiedLabel: String,
  val previewMimeLabel: String,
  val previewResolutionLabel: String,
  val previewDurationLabel: String,
  val previewPdfPagesLabel: String,
  val previewTextHeader: String,
  val previewArchiveHeader: String,
  val previewDirectoryHeader: String,
  val previewEmptyDirNote: String,
  val computeSha256Btn: String,
  val computingSha256Msg: String,
  val openExternallyBtn: String,
  val openExternalFailedToast: String,
  val protectFromDeleteBtn: String,
  val removeProtectionBtn: String,
  val markForDeleteBtn: String,
  val unmarkDeleteBtn: String,
  val closeBtn: String,
  // Permissions Screen
  val sdkPrivacyBannerPrefix: String,
  val sdkPrivacyBannerSuffix: String,
  val whyNeededPrefix: String,
  val ifDeclinedPrefix: String,
  val statusGranted: String,
  val statusNotGranted: String,
  val alreadyGrantedBtn: String,
  val grantFilesAccessBtn: String,
  val pickFolderViaSafBtn: String,
  val requestMediaPermBtn: String,
  val openUsageSettingsBtn: String,
  val perm1TitleRPlus: String,
  val perm1TitleLegacy: String,
  val perm1Why: String,
  val perm1Declined: String,
  val perm2Title: String,
  val perm2WhyDefault: String,
  val perm2Declined: String,
  val perm3Title: String,
  val perm3Why: String,
  val perm3Declined: String,
  val perm4Title: String,
  val perm4Why: String,
  val perm4Declined: String,
  // Selection Bar & Safe Delete Dialog
  val cancelBtn: String,
  val reviewAndDeleteBtn: String,
  val confirmFinalDeleteBtn: String,
  val totalSelectedItemsLabel: String,
  val expectedReclaimedLabel: String,
  val breakdownByCategoryLabel: String,
  val filesPreviewLabel: String,
  val tapEyeToInspectHint: String,
  val removeFromBatchTooltip: String,
  val permanentDeleteWarning: String,
  val deletingProgressMsg: String,
  val dismissNoticeTooltip: String,
  val clearAllSystemFailedToast: String,
  val openAppCacheGuideToast: String
) {
  fun ramTelemetryLine(usedPercent: Int, freeRamFormatted: String, totalRamFormatted: String): String =
    if (language == AppLanguage.AR) {
      "الرام (RAM): مستخدم $usedPercent% • المتاح $freeRamFormatted من $totalRamFormatted"
    } else {
      "RAM Memory: $usedPercent% used • $freeRamFormatted free of $totalRamFormatted"
    }
  fun lifetimeSavedSubtitle(itemsCount: Int, sessionsCount: Int): String =
    if (language == AppLanguage.AR) {
      "تم تنظيف $itemsCount عنصر عبر $sessionsCount عملية تنظيف آمنة"
    } else {
      "$itemsCount items cleaned across $sessionsCount safe sessions"
    }
  fun categoryHeader(count: Int, sizeFormatted: String): String =
    if (language == AppLanguage.AR) {
      "تحليل الفئات ($count ملف • $sizeFormatted)"
    } else {
      "Category Breakdown ($count files • $sizeFormatted)"
    }
  fun categoryFilesHeader(catTitle: String, count: Int): String =
    if (language == AppLanguage.AR) {
      "ملفات فئة $catTitle ($count)"
    } else {
      "$catTitle Files ($count)"
    }
  fun fileCountWithDesc(count: Int, desc: String): String =
    if (language == AppLanguage.AR) "$count عنصر • $desc" else "$count items • $desc"
  fun filterChipMb(mb: Int): String =
    if (language == AppLanguage.AR) "> $mb م.ب" else "> $mb MB"
  fun noLargeFilesAbove(mb: Int): String =
    if (language == AppLanguage.AR) {
      "لا توجد ملفات يتجاوز حجمها $mb م.ب في نطاق الفحص الحالي."
    } else {
      "No files larger than $mb MB found in the current scan scope."
    }
  fun duplicateSummaryHeader(groupsCount: Int, reclaimableFormatted: String): String =
    if (language == AppLanguage.AR) {
      "تم العثور على $groupsCount مجموعة مكررة • قابلة للاستعادة: $reclaimableFormatted"
    } else {
      "Found $groupsCount duplicate groups • Reclaimable: $reclaimableFormatted"
    }
  fun duplicateGroupHeader(copiesCount: Int, shortHash: String): String =
    if (language == AppLanguage.AR) {
      "$copiesCount نسخ متطابقة • SHA-256: $shortHash…"
    } else {
      "$copiesCount identical copies • SHA-256: $shortHash…"
    }
  fun saveAmountBadge(sizeFormatted: String): String =
    if (language == AppLanguage.AR) "توفير $sizeFormatted" else "Save $sizeFormatted"
  fun directCleanableSubtitle(sizeFormatted: String): String =
    if (language == AppLanguage.AR) {
      "قابلة للتنظيف المباشر الفوري (كاش التطبيق + الملفات المؤقتة المشتركة): $sizeFormatted"
    } else {
      "Instantly cleanable (own cache + shared temp files): $sizeFormatted"
    }
  fun topCacheAppsHeader(count: Int): String =
    if (language == AppLanguage.AR) {
      "التطبيقات الأعلى استهلاكاً للكاش ($count)"
    } else {
      "Top Cache-Consuming Apps ($count)"
    }
  fun noAppsWithCacheMsg(scannedCount: Int): String =
    if (language == AppLanguage.AR) {
      "لا توجد تطبيقات تحتوي على كاش مؤقت ملحوظ حالياً (تم فحص $scannedCount تطبيق)."
    } else {
      "No apps with significant cached data right now ($scannedCount apps inspected)."
    }
  fun appCacheLine(cacheSize: String, appSize: String): String =
    if (language == AppLanguage.AR) {
      "كاش مؤقت: $cacheSize • التطبيق: $appSize"
    } else {
      "Cache: $cacheSize • App: $appSize"
    }
  fun unusedAppStatsLine(days: Int, totalSize: String, dataSize: String): String =
    if (language == AppLanguage.AR) {
      "غير مستخدم منذ $days يوماً • الإجمالي: $totalSize (بيانات: $dataSize)"
    } else {
      "Unused for $days days • Total: $totalSize (Data: $dataSize)"
    }
  fun orphanPackageBadge(pkg: String): String =
    if (language == AppLanguage.AR) "بقايا حزمة محذوفة: $pkg" else "Uninstalled remnant: $pkg"
  fun apkVersionLine(pkg: String, verName: String, installedVer: String?): String =
    if (language == AppLanguage.AR) {
      val instPart = if (installedVer != null) " • المثبّت حالياً: v$installedVer" else ""
      "الحزمة: $pkg • الإصدار: v$verName$instPart"
    } else {
      val instPart = if (installedVer != null) " • Installed: v$installedVer" else ""
      "Package: $pkg • Version: v$verName$instPart"
    }
  fun pdfPagesCountValue(pages: Int): String =
    if (language == AppLanguage.AR) "$pages صفحة (معاينة الصفحة 1)" else "$pages pages (Page 1 rendered)"
  fun archiveEntriesCountHeader(total: Int): String =
    if (language == AppLanguage.AR) "محتويات الأرشيف ($total عنصر بالداخل):" else "Archive Contents ($total entries inside):"
  fun safLinkedFolderDesc(folderLabel: String): String =
    if (language == AppLanguage.AR) {
      "المجلد المرتبط حالياً: «$folderLabel». يتيح فحص وحذف المكررات داخل المجلد المختار فقط دون منح وصول لبقية الهاتف."
    } else {
      "Currently linked folder: '$folderLabel'. Scans and cleans duplicates strictly inside this chosen directory."
    }
  fun selectedFilesCountTitle(count: Int): String =
    if (language == AppLanguage.AR) "تم تحديد $count عنصر" else "$count items selected"
  fun expectedSpaceSubtitle(sizeFormatted: String): String =
    if (language == AppLanguage.AR) "المساحة المتوقعة: $sizeFormatted" else "Expected space: $sizeFormatted"
  fun itemCountValue(count: Int): String =
    if (language == AppLanguage.AR) "$count عنصر" else "$count items"
  fun ownCacheBullet(sizeFormatted: String): String =
    if (language == AppLanguage.AR) {
      "• كاش التطبيق الداخلي والخارجي: $sizeFormatted"
    } else {
      "• Own internal & external app cache: $sizeFormatted"
    }
  fun categoryBreakdownBullet(catTitle: String, count: Int, sizeFormatted: String): String =
    if (language == AppLanguage.AR) {
      "• $catTitle: $count عنصر ($sizeFormatted)"
    } else {
      "• $catTitle: $count items ($sizeFormatted)"
    }
  fun moreFilesNote(extra: Int): String =
    if (language == AppLanguage.AR) "+ $extra عناصر إضافية..." else "+ $extra more items..."
}
val EnglishStrings = AppStrings(
  language = AppLanguage.EN,
  appTitle = "Nabdh Cleaner",
  appSubtitle = "1-Tap Booster Widget, Live Preview & Smart Cleaner",
  switchLangTooltip = "Switch language to Arabic",
  navOverview = "Analyzer",
  navSmartClean = "Smart",
  navLargeAndDuplicates = "Duplicates",
  navCacheCleaner = "Cache",
  navPermissions = "Access",
  storageSummaryTitle = "Device Storage Overview",
  usedShort = "Used",
  usedSpaceLabel = "Used Space:",
  freeSpaceLabel = "Available:",
  totalSpaceLabel = "Total Capacity:",
  lifetimeSavedTitle = "Lifetime Space Reclaimed",
  boosterCardTitle = "1-Tap Turbo Booster & Home Widget",
  boosterCardDesc = "Frees cached background RAM processes and disposable temp files safely, or pin a 1-tap widget straight onto your Home Screen.",
  boostNowBtn = "Boost Device Now",
  boostingNowBtn = "Boosting RAM & Cache...",
  pinCompactWidgetBtn = "Pin 2×1 Pill Widget",
  pinDashboardWidgetBtn = "Pin 4×2 Card Widget",
  widgetPinRequestedToast = "Confirm 'Add' in the system dialog to place the Boost Widget on your Home Screen!",
  widgetPinManualFallbackToast = "Long-press your Home Screen → Widgets → Nabdh Cleaner to place the Boost Widget.",
  searchFilesPlaceholder = "Search filename or folder path...",
  clearSearchTooltip = "Clear search",
  readyToScan = "Ready to run full storage scan",
  permissionRequiredForCategories = "Grant storage access to analyze categories",
  chooseAccessMethodTitle = "Choose Your Preferred Storage Access",
  chooseAccessMethodDesc = "Grant All-Files Access to analyze categories, orphaned app remnants, empty folders, and SHA-256 duplicates device-wide, or pick a single folder privately via SAF.",
  grantFullAccessBtn = "Full Storage Access",
  pickSafFolderBtn = "Pick Folder (SAF)",
  safFolderShortBtn = "SAF Folder",
  startAnalysisBtn = "Analyze Storage",
  rescanStorageBtn = "Rescan Storage",
  closeCategoryTooltip = "Close category list",
  emptyCategoryMsg = "No matching files found in this category.",
  smartCleanHeaderTitle = "Smart Cleanup Radar",
  smartCleanHeaderSubtitle = "Detects redundant installed APKs, uninstalled app remnants (CorpseFinder), empty folders, old downloads, screenshots, and duplicate chat media — inspect any item before deleting.",
  smartCleanAllGoodMsg = "Spotless! No redundant APKs, leftover remnants, or clutter clusters detected in the scanned scope.",
  selectSafeRecommendationBtn = "Auto-Select Safe Junk (APKs + Remnants + Empty Dirs)",
  inspectItemsBtn = "Inspect",
  collapseItemsBtn = "Collapse",
  selectAllInClusterBtn = "Select Cluster",
  sentCopyBadge = "Sent Copy",
  protectedBadge = "Protected",
  whitelistSectionTitle = "Protected Whitelist Shield",
  whitelistEmptyDesc = "No files protected yet. Tap the eye icon on any file and enable 'Protect from Cleanup' so it can never be selected or deleted by mistake.",
  unprotectBtn = "Unprotect",
  tabLargeFiles = "Large Files",
  tabDuplicatesPrefix = "Duplicates",
  runScanFirstMsg = "Run a storage scan first from the Analyzer tab to inspect files, smart cleanup clusters, and SHA-256 duplicates.",
  sha256VerifiedDesc = "Verified with 3-stage SHA-256 hashing. Tap the eye icon on any copy to visually preview it before deletion.",
  autoSelectDuplicatesBtn = "Auto-Select Extra Copies (Respects Protected Shield)",
  noDuplicatesFoundMsg = "Great news! Zero SHA-256 duplicate files were found in the scanned scope.",
  originalKeepBadge = "Keep Original",
  duplicateCopyBadge = "Duplicate",
  tabAppCache = "App Cache",
  tabUnusedAppsPrefix = "Unused Apps",
  totalDetectedCacheLabel = "Total Detected App Cache",
  refreshCacheTooltip = "Refresh app & cache stats",
  clearAllAppsCacheBtn = "Clear All Apps Cache",
  cleanDirectBtn = "Clean Direct Temp",
  androidCacheLimitsTitle = "What Modern Android Allows vs. Restricts",
  androidCacheBulletDirect = "• Direct Instant Clean: Cleans this app's cache and shared temporary/residual files (.tmp, .log, .bak) after your confirmation.",
  androidCacheBulletSystem = "• All Apps Cache at Once: Invokes Android's official system dialog (ACTION_CLEAR_APP_CACHE on Android 11+) to clear cached data safely.",
  androidCacheBulletPerApp = "• Per-App Cache: Android 6.0+ sandboxes /data/data/<pkg>/cache; tapping Clean opens that app's system storage page directly.",
  usageAccessRequiredTitle = "Usage Access Needed for Cache & Unused Apps",
  usageAccessRequiredDesc = "Android 8.0+ requires PACKAGE_USAGE_STATS so StorageStatsManager and UsageStatsManager can inspect app cache sizes and detect apps unused for 30+ days.",
  enableUsageAccessBtn = "Grant Usage Access",
  hideSystemAppsChip = "Hide System Apps",
  cleanSingleAppBtn = "Clean",
  unusedAppsBannerDesc = "User-installed apps not opened in the last 30+ days, sorted by total storage occupied (App + Data + Cache).",
  noUnusedAppsMsg = "All your installed user apps have been actively used within the last 30 days!",
  uninstallAppBtn = "Uninstall",
  previewFileTooltip = "Preview item before deleting",
  previewModalTitle = "Pre-Delete Item Inspector",
  loadingPreviewMsg = "Decoding live preview...",
  previewPathLabel = "Location:",
  previewSizeLabel = "Exact Size:",
  previewModifiedLabel = "Modified:",
  previewMimeLabel = "MIME Type:",
  previewResolutionLabel = "Dimensions:",
  previewDurationLabel = "Duration:",
  previewPdfPagesLabel = "PDF Document:",
  previewTextHeader = "Live Text / Log Preview:",
  previewArchiveHeader = "ZIP Archive Preview:",
  previewDirectoryHeader = "Directory Contents Preview:",
  previewEmptyDirNote = "This directory is completely empty (0 files inside).",
  computeSha256Btn = "Verify Full SHA-256 Checksum",
  computingSha256Msg = "Computing SHA-256...",
  openExternallyBtn = "Open Externally",
  openExternalFailedToast = "No compatible external viewer app found for this file type.",
  protectFromDeleteBtn = "Protect (Whitelist)",
  removeProtectionBtn = "Protected (Tap to Unprotect)",
  markForDeleteBtn = "Select for Deletion",
  unmarkDeleteBtn = "Selected (Tap to Keep)",
  closeBtn = "Close",
  sdkPrivacyBannerPrefix = "Running on Android API ",
  sdkPrivacyBannerSuffix = ". 100% offline Clean Architecture — zero internet permissions, zero trackers, zero ads.",
  whyNeededPrefix = "Why needed: ",
  ifDeclinedPrefix = "If declined: ",
  statusGranted = "Status: Granted",
  statusNotGranted = "Status: Not Granted",
  alreadyGrantedBtn = "Granted",
  grantFilesAccessBtn = "Grant Access",
  pickFolderViaSafBtn = "Select Folder (SAF)",
  requestMediaPermBtn = "Grant Media Access",
  openUsageSettingsBtn = "Open Usage Access",
  perm1TitleRPlus = "1. All-Files Access (MANAGE_EXTERNAL_STORAGE)",
  perm1TitleLegacy = "1. Shared Storage Access (READ/WRITE_EXTERNAL_STORAGE)",
  perm1Why = "Scans shared folders to classify documents, redundant APKs, uninstalled app remnants, empty folders, and SHA-256 duplicates.",
  perm1Declined = "The app still works smoothly! You can scan any chosen folder via SAF below or use selective media permissions.",
  perm2Title = "2. Privacy-Scoped Alternative: Storage Access Framework (SAF)",
  perm2WhyDefault = "Ideal if you want to analyze, preview, and deduplicate a single folder without granting global access.",
  perm2Declined = "Completely optional; only used when you pick a specific directory.",
  perm3Title = "3. Granular Media Permissions (Android 13+)",
  perm3Why = "Analyzes Photos, Videos, and Audio via MediaStore if you prefer not to enable All-Files Access.",
  perm3Declined = "Not needed if All-Files Access is enabled or when scanning via SAF.",
  perm4Title = "4. Usage Stats Access (PACKAGE_USAGE_STATS)",
  perm4Why = "Required on Android 8.0+ to read per-app cache sizes and detect unused apps inactive for 30+ days.",
  perm4Declined = "You can still clean direct temp files and launch Android's system-wide Clear App Cache dialog.",
  cancelBtn = "Cancel",
  reviewAndDeleteBtn = "Review & Delete",
  confirmFinalDeleteBtn = "Confirm Permanent Delete",
  totalSelectedItemsLabel = "Total Selected Items:",
  expectedReclaimedLabel = "Expected Space Reclaimed:",
  breakdownByCategoryLabel = "Breakdown by Category:",
  filesPreviewLabel = "Inspect Items Before Permanent Deletion:",
  tapEyeToInspectHint = "Tip: Tap the eye icon on any item below to preview its image, PDF page, text, or APK info before confirming.",
  removeFromBatchTooltip = "Keep this item (remove from deletion list)",
  permanentDeleteWarning = "Safety Note: Deletion is permanent and cannot be undone once confirmed.",
  deletingProgressMsg = "Performing safe deletion and updating storage metrics...",
  dismissNoticeTooltip = "Dismiss notice",
  clearAllSystemFailedToast = "Could not open the system cache dialog on this device.",
  openAppCacheGuideToast = "Tap 'Storage & cache' then 'Clear cache'"
)
val ArabicStrings = AppStrings(
  language = AppLanguage.AR,
  appTitle = "نبض التخزين",
  appSubtitle = "ويدجيت تسريع فوري ومعاينة ذكية ومنظف كاش",
  switchLangTooltip = "التبديل إلى اللغة الإنجليزية",
  navOverview = "التحليل",
  navSmartClean = "ذكي",
  navLargeAndDuplicates = "المكررة",
  navCacheCleaner = "الكاش",
  navPermissions = "الصلاحيات",
  storageSummaryTitle = "ملخص مساحة الهاتف",
  usedShort = "مستخدم",
  usedSpaceLabel = "المساحة المستخدمة:",
  freeSpaceLabel = "المساحة المتاحة:",
  totalSpaceLabel = "السعة الإجمالية:",
  lifetimeSavedTitle = "إجمالي المساحة المستعادة",
  boosterCardTitle = "مسرّع الهاتف وويدجيت الشاشة الرئيسية",
  boosterCardDesc = "إيقاف عمليات الخلفية الخاملة وتفريغ الرام والكاش المؤقت بأمان، مع إمكانية إضافة ويدجيت تسريع بضغطة واحدة مباشرة على شاشتك الرئيسية.",
  boostNowBtn = "تسريع الجهاز الآن",
  boostingNowBtn = "جارٍ تسريع الرام والكاش...",
  pinCompactWidgetBtn = "تثبيت زر التسريع (2×1)",
  pinDashboardWidgetBtn = "تثبيت لوحة المسرّع (4×2)",
  widgetPinRequestedToast = "اضغط «إضافة» في نافذة النظام لوضع ويدجيت التسريع على الشاشة الرئيسية!",
  widgetPinManualFallbackToast = "اضغط مطولاً على الشاشة الرئيسية ← الويدجيت (Widgets) ← نبض التخزين لإضافتها.",
  searchFilesPlaceholder = "ابحث باسم الملف أو المسار...",
  clearSearchTooltip = "مسح البحث",
  readyToScan = "جاهز لبدء الفحص الشامل",
  permissionRequiredForCategories = "يتطلب صلاحية وصول لتحليل الفئات",
  chooseAccessMethodTitle = "اختر طريقة الوصول للملفات المناسبة لك",
  chooseAccessMethodDesc = "لتحليل كافة الفئات واكتشاف بقايا التطبيقات المحذوفة وحزم APK المكررة والمجلدات الفارغة، يوصى بمنح صلاحية إدارة الملفات، أو اختر مجلداً محدداً عبر SAF.",
  grantFullAccessBtn = "منح وصول كامل",
  pickSafFolderBtn = "اختيار مجلد (SAF)",
  safFolderShortBtn = "مجلد SAF",
  startAnalysisBtn = "بدء تحليل الملفات",
  rescanStorageBtn = "إعادة فحص التخزين",
  closeCategoryTooltip = "إغلاق الفئة",
  emptyCategoryMsg = "لا توجد ملفات مطابقة ضمن هذه الفئة.",
  smartCleanHeaderTitle = "رادار التنظيف الذكي",
  smartCleanHeaderSubtitle = "يكتشف تلقائياً حزم APK المثبتة مسبقاً، وبقايا التطبيقات المحذوفة (CorpseFinder)، والمجلدات الفارغة، والتنزيلات القديمة، ولقطات الشاشة، ووسائط المحادثات مع إمكانية معاينة أي ملف قبل حذفه.",
  smartCleanAllGoodMsg = "ممتاز! لا توجد حزم APK زائدة أو مجلدات فارغة أو مخلفات متراكمة في نطاق الفحص الحالي.",
  selectSafeRecommendationBtn = "تحديد المخلفات الآمنة تلقائياً (APK المثبتة + البقايا + الفارغة)",
  inspectItemsBtn = "استعراض",
  collapseItemsBtn = "طي القائمة",
  selectAllInClusterBtn = "تحديد الكل",
  sentCopyBadge = "نسخة مرسلة",
  protectedBadge = "محمي",
  whitelistSectionTitle = "درع الملفات المحمية (قائمة الاستثناء)",
  whitelistEmptyDesc = "لا توجد ملفات محمية بعد. اضغط على أيقونة العين (معاينة) بجانب أي ملف مهم وفعّل «حماية من الحذف» لمنع تحديده أو مسحه بالخطأ.",
  unprotectBtn = "إلغاء الحماية",
  tabLargeFiles = "الملفات الكبيرة",
  tabDuplicatesPrefix = "المكررة",
  runScanFirstMsg = "يرجى تشغيل تحليل التخزين أولاً من تبويب «التحليل» لاستخراج الملفات الكبيرة والتوصيات الذكية وبصمات المكررات (SHA-256).",
  sha256VerifiedDesc = "تطابق قطعي ببصمة SHA-256 ثلاثية المراحل. اضغط على أيقونة العين لمعاينة أي نسخة والتأكد من محتواها قبل الحذف.",
  autoSelectDuplicatesBtn = "تحديد النسخ الزائدة تلقائياً (يحترم درع الحماية)",
  noDuplicatesFoundMsg = "ممتاز! لم يتم العثور على أي ملفات مكررة متطابقة البصمة (SHA-256).",
  originalKeepBadge = "أصل مقترح إبقاؤه",
  duplicateCopyBadge = "نسخة مكررة",
  tabAppCache = "كاش التطبيقات",
  tabUnusedAppsPrefix = "تطبيقات مهجورة",
  totalDetectedCacheLabel = "إجمالي كاش التطبيقات المكتشف",
  refreshCacheTooltip = "تحديث بيانات الكاش والتطبيقات",
  clearAllAppsCacheBtn = "مسح كاش كل التطبيقات",
  cleanDirectBtn = "تنظيف المباشر",
  androidCacheLimitsTitle = "ما يمكن وما لا يمكن تنظيفه في أندرويد الحديث",
  androidCacheBulletDirect = "• ما ينظف مباشرةً بتأكيدك: كاش التطبيق الحالي وجميع الملفات المؤقتة (.tmp/.log/.bak) في المساحة المشتركة.",
  androidCacheBulletSystem = "• كاش كل التطبيقات دفعة واحدة: يستدعي نافذة أندرويد الرسمية (ACTION_CLEAR_APP_CACHE في أندرويد 11+) لمسح الكاش المؤقت بأمان.",
  androidCacheBulletPerApp = "• كاش تطبيق بعينه: يمنع أندرويد 6.0+ حذف كاش تطبيق آخر مباشرةً لحماية الخصوصية، لذا يفتح الزر صفحة تخزين التطبيق فوراً.",
  usageAccessRequiredTitle = "مطلوب إذن «بيانات الاستخدام» للكاش والتطبيقات المهجورة",
  usageAccessRequiredDesc = "يفرض أندرويد 8.0+ صلاحية PACKAGE_USAGE_STATS لحساب حجم كاش كل تطبيق واكتشاف التطبيقات غير المستخدمة منذ +30 يوماً.",
  enableUsageAccessBtn = "تفعيل إذن إحصاءات الاستخدام",
  hideSystemAppsChip = "إخفاء تطبيقات النظام",
  cleanSingleAppBtn = "تنظيف",
  unusedAppsBannerDesc = "تطبيقات مثبّتة لم تفتحها منذ 30 يوماً أو أكثر، مرتّبة حسب إجمالي المساحة المستهلكة (التطبيق + البيانات + الكاش).",
  noUnusedAppsMsg = "رائع! جميع تطبيقاتك المثبّتة تم استخدامها خلال آخر 30 يوماً.",
  uninstallAppBtn = "إلغاء التثبيت",
  previewFileTooltip = "معاينة المحتوى قبل الحذف",
  previewModalTitle = "معاينة وفحص العنصر قبل الحذف",
  loadingPreviewMsg = "جارٍ تجهيز المعاينة الحية للملف...",
  previewPathLabel = "المسار الكامل:",
  previewSizeLabel = "الحجم الدقيق:",
  previewModifiedLabel = "آخر تعديل:",
  previewMimeLabel = "نوع الملف:",
  previewResolutionLabel = "الأبعاد والدقة:",
  previewDurationLabel = "المدة الزمنية:",
  previewPdfPagesLabel = "مستند PDF:",
  previewTextHeader = "معاينة النص / السجل بداخل الملف:",
  previewArchiveHeader = "معاينة الملفات بداخل الأرشيف المضغوط:",
  previewDirectoryHeader = "معاينة محتويات المجلد:",
  previewEmptyDirNote = "هذا المجلد فارغ تماماً ولا يحتوي على أي ملفات بالداخل.",
  computeSha256Btn = "حساب البصمة الرقمية SHA-256",
  computingSha256Msg = "جارٍ حساب SHA-256...",
  openExternallyBtn = "فتح بتطبيق خارجي",
  openExternalFailedToast = "لا يوجد تطبيق عارض متوافق لفتح هذا النوع من الملفات.",
  protectFromDeleteBtn = "حماية من الحذف (استثناء)",
  removeProtectionBtn = "محمي بدرع الاستثناء (اضغط للإلغاء)",
  markForDeleteBtn = "تحديد للحذف",
  unmarkDeleteBtn = "محدد للحذف (اضغط للإبقاء)",
  closeBtn = "إغلاق",
  sdkPrivacyBannerPrefix = "إصدار النظام على هاتفك: Android API ",
  sdkPrivacyBannerSuffix = ". معمارية نظيفة تعمل محلياً 100% دون صلاحية إنترنت أو إعلانات أو تتبع.",
  whyNeededPrefix = "لماذا نطلبها؟ ",
  ifDeclinedPrefix = "عند الرفض: ",
  statusGranted = "الحالة: ممنوحة",
  statusNotGranted = "الحالة: غير مفعلة",
  alreadyGrantedBtn = "ممنوحة بالفعل",
  grantFilesAccessBtn = "منح صلاحية الملفات",
  pickFolderViaSafBtn = "اختيار مجلد عبر النظام (SAF)",
  requestMediaPermBtn = "طلب صلاحية الوسائط",
  openUsageSettingsBtn = "فتح إعدادات الاستخدام",
  perm1TitleRPlus = "1. صلاحية الوصول الشامل للملفات (MANAGE_EXTERNAL_STORAGE)",
  perm1TitleLegacy = "1. صلاحية قراءة وكتابة التخزين (READ/WRITE_EXTERNAL_STORAGE)",
  perm1Why = "لفحص كافة الفئات وحزم APK الزائدة وبقايا التطبيقات المحذوفة والمجلدات الفارغة واكتشاف المكررات عبر كامل الهاتف.",
  perm1Declined = "عند رفضها لا يتوقف التطبيق؛ يمكنك اختيار مجلد محدد عبر SAF أدناه أو استخدام صلاحيات الوسائط.",
  perm2Title = "2. البديل الخصوصي: إطار الوصول للملفات (Storage Access Framework)",
  perm2WhyDefault = "مثالي لفحص ومعاينة وتنظيف مجلد واحد بعينه دون منح صلاحية كل الملفات.",
  perm2Declined = "اختياري بالكامل ولا يُطلب إلا عند رغبتك في تحديد مجلد بعينه.",
  perm3Title = "3. صلاحيات الوسائط الانتقائية (أندرويد 13+)",
  perm3Why = "لتحليل الصور والفيديوهات والصوتيات عبر MediaStore عند عدم تفعيل صلاحية كل الملفات.",
  perm3Declined = "يمكنك الاستغناء عنها إذا منحت صلاحية إدارة كل الملفات أو اخترت مجلداً عبر SAF.",
  perm4Title = "4. صلاحية إحصاءات الاستخدام (PACKAGE_USAGE_STATS)",
  perm4Why = "ضرورية في أندرويد 8.0+ لقراءة حجم كاش كل تطبيق واكتشاف التطبيقات المهجورة (+30 يوماً).",
  perm4Declined = "تظل قادراً على تنظيف الكاش المباشر والملفات المؤقتة وتشغيل نافذة مسح كاش النظام الكلي.",
  cancelBtn = "إلغاء",
  reviewAndDeleteBtn = "مراجعة وحذف",
  confirmFinalDeleteBtn = "تأكيد الحذف النهائي",
  totalSelectedItemsLabel = "إجمالي العناصر المحددة:",
  expectedReclaimedLabel = "المساحة المتوقعة المستعادة:",
  breakdownByCategoryLabel = "التفصيل حسب الفئة:",
  filesPreviewLabel = "افحص وعاين العناصر قبل الحذف النهائي:",
  tapEyeToInspectHint = "تلميح: اضغط على أيقونة العين بجانب أي ملف لمعاينة صورته أو صفحته الأولى (PDF) أو نصه قبل التأكيد، أو اضغط (✕) لاستبعاده.",
  removeFromBatchTooltip = "إبقاء هذا الملف (إزالته من قائمة الحذف)",
  permanentDeleteWarning = "ملاحظة أمان: الحذف نهائي ولا يمكن استرجاع الملفات بعد التأكيد.",
  deletingProgressMsg = "جارٍ تنفيذ الحذف الآمن وتحديث المساحة...",
  dismissNoticeTooltip = "إغلاق التنبيه",
  clearAllSystemFailedToast = "تعذر فتح نافذة تنظيف كاش النظام على هذا الجهاز.",
  openAppCacheGuideToast = "اختر «التخزين وذاكرة التخزين المؤقت» ثم «مسح التخزين المؤقت»"
)
fun stringsFor(language: AppLanguage): AppStrings =
  if (language == AppLanguage.AR) ArabicStrings else EnglishStrings
val LocalAppStrings = staticCompositionLocalOf { EnglishStrings }
