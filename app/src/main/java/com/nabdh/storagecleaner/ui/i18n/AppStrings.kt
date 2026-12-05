package com.nabdh.storagecleaner.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

/**
 * Supported in-app languages with instant LTR/RTL layout switching.
 */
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

/**
 * Bilingual text holder so dynamic runtime messages flip language instantaneously.
 */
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
    val navOverview: String,
    val navLargeAndDuplicates: String,
    val navCacheCleaner: String,
    val navPermissions: String,
    // Overview & Gauge
    val storageSummaryTitle: String,
    val usedShort: String,
    val usedSpaceLabel: String,
    val freeSpaceLabel: String,
    val totalSpaceLabel: String,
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
    // Large & Duplicates
    val tabLargeFiles: String,
    val tabDuplicatesPrefix: String,
    val runScanFirstMsg: String,
    val sha256VerifiedDesc: String,
    val autoSelectDuplicatesBtn: String,
    val noDuplicatesFoundMsg: String,
    val originalKeepBadge: String,
    val duplicateCopyBadge: String,
    // Cache Cleaner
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
    val permanentDeleteWarning: String,
    val deletingProgressMsg: String,
    val dismissNoticeTooltip: String,
    val clearAllSystemFailedToast: String,
    val openAppCacheGuideToast: String
) {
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
        if (language == AppLanguage.AR) "$count ملف • $desc" else "$count files • $desc"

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

    fun safLinkedFolderDesc(folderLabel: String): String =
        if (language == AppLanguage.AR) {
            "المجلد المرتبط حالياً: «$folderLabel». يتيح فحص وحذف المكررات داخل المجلد المختار فقط دون منح وصول لبقية الهاتف."
        } else {
            "Currently linked folder: '$folderLabel'. Scans and cleans duplicates strictly inside this chosen directory."
        }

    fun selectedFilesCountTitle(count: Int): String =
        if (language == AppLanguage.AR) "تم تحديد $count ملف" else "$count files selected"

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
            "• $catTitle: $count ملف ($sizeFormatted)"
        } else {
            "• $catTitle: $count files ($sizeFormatted)"
        }

    fun moreFilesNote(extra: Int): String =
        if (language == AppLanguage.AR) "+ $extra ملفات إضافية..." else "+ $extra more files..."
}
val EnglishStrings = AppStrings(
    language = AppLanguage.EN,
    appTitle = "Nabdh Storage",
    appSubtitle = "Storage Analyzer & Safe Cache Cleaner",
    switchLangTooltip = "Switch language to Arabic",
    navOverview = "Analyzer",
    navLargeAndDuplicates = "Duplicates",
    navCacheCleaner = "Cache",
    navPermissions = "Permissions",
    storageSummaryTitle = "Device Storage Overview",
    usedShort = "Used",
    usedSpaceLabel = "Used Space:",
    freeSpaceLabel = "Available:",
    totalSpaceLabel = "Total Capacity:",
    readyToScan = "Ready to run full storage scan",
    permissionRequiredForCategories = "Grant storage access to analyze categories",
    chooseAccessMethodTitle = "Choose Your Preferred Storage Access",
    chooseAccessMethodDesc = "Grant All-Files Access to analyze every category and find SHA-256 duplicates device-wide, or pick a single folder privately via Android's Storage Access Framework (SAF).",
    grantFullAccessBtn = "Full Storage Access",
    pickSafFolderBtn = "Pick Folder (SAF)",
    safFolderShortBtn = "SAF Folder",
    startAnalysisBtn = "Analyze Storage",
    rescanStorageBtn = "Rescan Storage",
    closeCategoryTooltip = "Close category list",
    emptyCategoryMsg = "No files found in this category within the current scan scope.",
    tabLargeFiles = "Large Files",
    tabDuplicatesPrefix = "Duplicates",
    runScanFirstMsg = "Run a storage scan first from the Analyzer tab to list large files and compute SHA-256 duplicate hashes.",
    sha256VerifiedDesc = "Verified with full cryptographic SHA-256 hashing so only 100% byte-identical files are matched.",
    autoSelectDuplicatesBtn = "Auto-Select Extra Copies (Keep 1 Safe Original)",
    noDuplicatesFoundMsg = "Great news! Zero SHA-256 duplicate files were found in the scanned scope.",
    originalKeepBadge = "Keep Original",
    duplicateCopyBadge = "Duplicate",
    totalDetectedCacheLabel = "Total Detected App Cache",
    refreshCacheTooltip = "Refresh cache stats",
    clearAllAppsCacheBtn = "Clear All Apps Cache",
    cleanDirectBtn = "Clean Direct Temp",
    androidCacheLimitsTitle = "What Modern Android Allows vs. Restricts",
    androidCacheBulletDirect = "• Direct Instant Clean: Cleans this app's cache and shared temporary/residual files (.tmp, .log, .bak) after your confirmation.",
    androidCacheBulletSystem = "• All Apps Cache at Once: Invokes Android's official system dialog (ACTION_CLEAR_APP_CACHE on Android 11+) to safely clear cached data.",
    androidCacheBulletPerApp = "• Per-App Cache: Android 6.0+ sandboxes /data/data/<pkg>/cache and /Android/data/<pkg>/cache from third-party apps; tapping Clean opens that app's system storage page directly.",
    usageAccessRequiredTitle = "Usage Access Needed for Per-App Cache Sizes",
    usageAccessRequiredDesc = "Android 8.0+ requires PACKAGE_USAGE_STATS so StorageStatsManager can read each installed app's cache size without accessing personal content.",
    enableUsageAccessBtn = "Grant Usage Access",
    hideSystemAppsChip = "Hide System Apps",
    cleanSingleAppBtn = "Clean",
    sdkPrivacyBannerPrefix = "Running on Android API ",
    sdkPrivacyBannerSuffix = ". All file indexing and SHA-256 hashing run 100% offline on your device with zero network permissions.",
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
    perm1Why = "Scans shared folders to classify documents, APKs, residual temp files, and SHA-256 duplicates across the device.",
    perm1Declined = "The app still works smoothly! You can scan any chosen folder via SAF below or use selective media permissions.",
    perm2Title = "2. Privacy-Scoped Alternative: Storage Access Framework (SAF)",
    perm2WhyDefault = "Ideal if you want to analyze and deduplicate a single folder (such as Downloads or Documents) without granting global access.",
    perm2Declined = "Completely optional; only used when you pick a specific directory.",
    perm3Title = "3. Granular Media Permissions (Android 13+)",
    perm3Why = "Analyzes Photos, Videos, and Audio via MediaStore if you prefer not to enable All-Files Access.",
    perm3Declined = "Not needed if All-Files Access is enabled or when scanning via SAF.",
    perm4Title = "4. Usage Stats Access (PACKAGE_USAGE_STATS)",
    perm4Why = "Required on Android 8.0+ for StorageStatsManager to report per-app cache sizes.",
    perm4Declined = "You can still clean direct temp files and launch Android's system-wide Clear App Cache dialog, without per-app cache breakdown.",
    cancelBtn = "Cancel",
    reviewAndDeleteBtn = "Review & Delete",
    confirmFinalDeleteBtn = "Confirm Permanent Delete",
    totalSelectedItemsLabel = "Total Selected Items:",
    expectedReclaimedLabel = "Expected Space Reclaimed:",
    breakdownByCategoryLabel = "Breakdown by Category:",
    filesPreviewLabel = "Preview of Files to Permanently Delete:",
    permanentDeleteWarning = "Safety Note: Deletion is permanent and cannot be undone once confirmed.",
    deletingProgressMsg = "Performing safe deletion and updating storage metrics...",
    dismissNoticeTooltip = "Dismiss notice",
    clearAllSystemFailedToast = "Could not open the system cache dialog on this device.",
    openAppCacheGuideToast = "Tap 'Storage & cache' then 'Clear cache'"
)

val ArabicStrings = AppStrings(
    language = AppLanguage.AR,
    appTitle = "نبض التخزين",
    appSubtitle = "محلل الملفات ومنظف الكاش الآمن",
    switchLangTooltip = "التبديل إلى اللغة الإنجليزية",
    navOverview = "التحليل",
    navLargeAndDuplicates = "الكبيرة والمكررة",
    navCacheCleaner = "منظف الكاش",
    navPermissions = "الصلاحيات",
    storageSummaryTitle = "ملخص مساحة الهاتف",
    usedShort = "مستخدم",
    usedSpaceLabel = "المساحة المستخدمة:",
    freeSpaceLabel = "المساحة المتاحة:",
    totalSpaceLabel = "السعة الإجمالية:",
    readyToScan = "جاهز لبدء الفحص الشامل",
    permissionRequiredForCategories = "يتطلب صلاحية وصول لتحليل الفئات",
    chooseAccessMethodTitle = "اختر طريقة الوصول للملفات المناسبة لك",
    chooseAccessMethodDesc = "لتحليل جميع فئات الملفات واكتشاف المكررات بدقة، يوصى بمنح صلاحية إدارة الملفات. وإذا فضلت عدم منح وصول كامل، يمكنك اختيار مجلد واحد فقط عبر إطار الوصول الآمن (SAF).",
    grantFullAccessBtn = "منح وصول كامل",
    pickSafFolderBtn = "اختيار مجلد (SAF)",
    safFolderShortBtn = "مجلد SAF",
    startAnalysisBtn = "بدء تحليل الملفات",
    rescanStorageBtn = "إعادة فحص التخزين",
    closeCategoryTooltip = "إغلاق الفئة",
    emptyCategoryMsg = "لا توجد ملفات ضمن هذه الفئة في نطاق الفحص الحالي.",
    tabLargeFiles = "الملفات الكبيرة",
    tabDuplicatesPrefix = "المكررة",
    runScanFirstMsg = "يرجى تشغيل تحليل التخزين أولاً من تبويب «التحليل» لاستخراج الملفات الكبيرة وحساب بصمات التجزئة (SHA-256) للملفات المكررة.",
    sha256VerifiedDesc = "المقارنة تمت عبر التجزئة الكاملة (SHA-256) لضمان تطابق المحتوى 100% وليس الاسم فقط.",
    autoSelectDuplicatesBtn = "تحديد النسخ المكررة تلقائياً (مع إبقاء نسخة أصلية)",
    noDuplicatesFoundMsg = "ممتاز! لم يتم العثور على أي ملفات مكررة متطابقة البصمة (SHA-256) في نطاق الفحص الحالي.",
    originalKeepBadge = "أصل مقترح إبقاؤه",
    duplicateCopyBadge = "نسخة مكررة",
    totalDetectedCacheLabel = "إجمالي كاش التطبيقات المكتشف",
    refreshCacheTooltip = "تحديث الكاش",
    clearAllAppsCacheBtn = "مسح كاش كل التطبيقات",
    cleanDirectBtn = "تنظيف المباشر",
    androidCacheLimitsTitle = "ما يمكن وما لا يمكن تنظيفه في أندرويد الحديث",
    androidCacheBulletDirect = "• ما ينظف مباشرةً بتأكيدك: كاش التطبيق الحالي وجميع الملفات المؤقتة (.tmp/.log/.bak) في المساحة المشتركة.",
    androidCacheBulletSystem = "• كاش كل التطبيقات دفعة واحدة: يستدعي نافذة أندرويد الرسمية (ACTION_CLEAR_APP_CACHE في أندرويد 11+) لمسح الكاش المؤقت بأمان عبر النظام.",
    androidCacheBulletPerApp = "• كاش تطبيق بعينه: يمنع أندرويد 6.0+ أي تطبيق خارجي من حذف مجلد الكاش الخاص بالتطبيقات الأخرى مباشرةً لحماية الخصوصية، لذا يفتح لك زر التطبيق شاشة التخزين الخاصة به لمسحه بنقرة واحدة.",
    usageAccessRequiredTitle = "مطلوب إذن «بيانات الاستخدام» لعرض كاش كل تطبيق",
    usageAccessRequiredDesc = "يفرض نظام أندرويد 8.0+ صلاحية PACKAGE_USAGE_STATS للسماح بقراءة حجم الكاش لكل تطبيق عبر خدمة StorageStatsManager دون الوصول لبياناتك الشخصية.",
    enableUsageAccessBtn = "تفعيل إذن إحصاءات الاستخدام",
    hideSystemAppsChip = "إخفاء تطبيقات النظام",
    cleanSingleAppBtn = "تنظيف",
    sdkPrivacyBannerPrefix = "إصدار النظام على هاتفك: Android API ",
    sdkPrivacyBannerSuffix = ". جميع عمليات الفحص والتجزئة (SHA-256) تتم محلياً على جهازك بالكامل دون أي اتصال بالإنترنت.",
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
    perm1Why = "تُستخدم لمسح جميع مجلدات التخزين المشترك وتصنيف المستندات وملفات APK والملفات المؤقتة واكتشاف المكررات عبر كامل الهاتف.",
    perm1Declined = "عند رفضها لا يتوقف التطبيق؛ يمكنك استخدام البديل أدناه (اختيار مجلد محدد عبر SAF أو فحص الوسائط فقط).",
    perm2Title = "2. البديل الخصوصي: إطار الوصول للملفات (Storage Access Framework)",
    perm2WhyDefault = "خيار مثالي إذا رغبت في فحص مجلد بعينه فقط (مثل المستندات أو التنزيلات) دون تفعيل صلاحية كل الملفات.",
    perm2Declined = "اختياري بالكامل ولا يُطلب إلا عند رغبتك في تحديد مجلد بعينه.",
    perm3Title = "3. صلاحيات الوسائط الانتقائية (أندرويد 13+)",
    perm3Why = "تسمح بتحليل الصور والفيديوهات والصوتيات فقط عبر MediaStore إذا لم ترغب بمنح صلاحية إدارة كل الملفات.",
    perm3Declined = "يمكنك الاستغناء عنها تماماً إذا منحت صلاحية إدارة كل الملفات أو اخترت مجلداً عبر SAF.",
    perm4Title = "4. صلاحية إحصاءات الاستخدام (PACKAGE_USAGE_STATS)",
    perm4Why = "ضرورية في أندرويد 8.0+ لتمكين خدمة النظام StorageStatsManager من حساب حجم الكاش المؤقت لكل تطبيق مثبت.",
    perm4Declined = "عند رفضها تظل قادراً على تنظيف كاش التطبيق المباشر والملفات المؤقتة وتشغيل نافذة مسح كاش النظام الكلي، لكن لن يظهر تفصيل حجم الكاش لكل تطبيق على حدة.",
    cancelBtn = "إلغاء",
    reviewAndDeleteBtn = "مراجعة وحذف",
    confirmFinalDeleteBtn = "تأكيد الحذف النهائي",
    totalSelectedItemsLabel = "إجمالي العناصر المحددة:",
    expectedReclaimedLabel = "المساحة المتوقعة المستعادة:",
    breakdownByCategoryLabel = "التفصيل حسب الفئة:",
    filesPreviewLabel = "معاينة الملفات التي ستُحذف نهائياً:",
    permanentDeleteWarning = "ملاحظة أمان: الحذف نهائي ولا يمكن استرجاع الملفات بعد التأكيد.",
    deletingProgressMsg = "جارٍ تنفيذ الحذف الآمن وتحديث المساحة...",
    dismissNoticeTooltip = "إغلاق التنبيه",
    clearAllSystemFailedToast = "تعذر فتح نافذة تنظيف كاش النظام على هذا الجهاز.",
    openAppCacheGuideToast = "اختر «التخزين وذاكرة التخزين المؤقت» ثم «مسح التخزين المؤقت»"
)

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.AR) ArabicStrings else EnglishStrings

val LocalAppStrings = staticCompositionLocalOf { EnglishStrings }
