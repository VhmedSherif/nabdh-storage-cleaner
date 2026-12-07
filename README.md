<div align="center">

# Nabdh Storage Cleaner (`v2.0.0`)

**100% Offline Android Storage Analyzer, Pre-Delete Live File Inspector, Smart Remnant Radar & Safe Cache Cleaner**

Engineered with **Kotlin 2.0**, **Jetpack Compose (Material 3)**, **3-Layer Clean Architecture (`Domain` + `Data` + `UI`)**, and **Instant Bilingual Switching (`English LTR` / `Arabic RTL`)** — packaged into a **~1 MB** R8-minified APK with zero ads and zero internet permissions.

[![Download Latest APK](../../releases/latest)](../../releases/latest) · [![CI Build Workflows](../../actions)](../../actions) · [![License: MIT](LICENSE)](LICENSE)

</div>

---

## What's New in `v2.0.0`?

- **Pre-Delete Live File Inspector & Inline Thumbnails:** Never delete blindly again. Every file row and the final Safe Delete confirmation sheet render real visual thumbnails and include a one-tap **Eye (`Preview`)** inspector that decodes:
  - **Images & Videos:** High-resolution image preview or extracted video poster frame + exact dimensions & duration (`MediaMetadataRetriever`).
  - **PDF Documents:** Live **Page 1 visual rendering** on-device via Android's native `PdfRenderer` + total page count.
  - **Text, Logs, JSON, CSV & Code:** Scrollable UTF-8 content snippet right inside the modal.
  - **ZIP / JAR Archives:** Non-destructive archive tree listing entries inside before deleting.
  - **APK Packages:** Real app icon, package name, version comparison against installed apps, and on-demand `SHA-256` checksum verification.
- **Smart Cleanup Radar (Inspired by *SD Maid SE* & *Files by Google*):**
  - **Redundant & Obsolete APKs:** Cross-checks `.apk` files against `PackageManager` to highlight already-installed or older superseded installers.
  - **CorpseFinder App Remnants:** Detects orphaned directories left behind by uninstalled apps alongside `.tmp`, `.log`, `.bak`, and `.crdownload` leftovers.
  - **Empty Clutter Folders:** Finds and safely prunes zero-file directories across shared storage.
  - **Old Downloads (`30+ Days`), Screenshots & Chat Media:** Surfaces forgotten downloads, screenshot clutter, and heavy WhatsApp/Telegram media (spotlighting duplicate `Sent` copies).
- **Unused / Dormant Apps Inspector (`30+ Days`):** Uses `UsageStatsManager` + `StorageStatsManager` to surface user apps unopened for over a month, ranked by total occupied storage (`App + Data + Cache`) with one-tap system Uninstall.
- **Protected Whitelist Shield & Lifetime Saved Counter:** Lock critical files/folders so automated selectors can never touch them, and track cumulative space reclaimed across sessions.
- **100% Clean Architecture Refactor:** Strict separation into `domain` (`model`, `repository` interfaces, pure `usecase` classes), `data` (`StorageRepositoryImpl`, `AppInspectorRepositoryImpl`, `FilePreviewRepositoryImpl`, `PreferencesRepositoryImpl`), `di` (`AppContainer`), and `ui` (pure context-free `MainViewModel` + Compose Material 3 screens).

---

## Feature Matrix

| Module | Capabilities | Android APIs & Engineering |
| :--- | :--- | :--- |
| **Storage Analyzer** | Used / Free / Total gauge, Lifetime Freed Space tracker, **7 categories**, instant search & multi-criteria sorting (`Largest`, `Newest`, `Oldest`, `A–Z`). | `StorageStatsManager`, `StatFs`, symlink loop protection. |
| **Pre-Delete File Preview** | Inline `LruCache` thumbnails + modal inspector for Images, Videos, Audio, **PDF Page 1**, Text/Logs, ZIP entries, and APK metadata, plus external viewer launch. | `BitmapFactory`, `MediaMetadataRetriever`, `PdfRenderer`, `ZipInputStream`, `FileProvider`. |
| **Smart Cleanup Radar** | Installed/Obsolete APKs, Uninstalled App Remnants (*CorpseFinder*), Empty Folders, Old Downloads (`>30d`), Screenshots, Messenger `Sent` media, Whitelist Shield. | `PackageManager.getPackageArchiveInfo`, `BuildSmartCleanInsightsUseCase`. |
| **3-Stage SHA-256 Duplicates** | Byte-identical duplicate detection regardless of filename, keeping 1 safe original and honoring Whitelist Shield rules. | **Stage 1:** Size bucketing → **Stage 2:** 4 KB Head/Tail hash → **Stage 3:** Full 64 KB streaming `SHA-256`. |
| **Cache & Unused Apps** | Per-app cache breakdown, Direct Temp cleanup, System-wide cache dialog, and **Unused Apps (`30+ Days`)** uninstaller. | `StorageStatsManager`, `UsageStatsManager`, `ACTION_CLEAR_APP_CACHE`, `ACTION_DELETE`. |

---

## Clean Architecture Overview

```mermaid
flowchart TB
    UI["UI Layer (Jetpack Compose Material 3)
Overview • SmartClean • Duplicates • Cache & Unused Apps • FilePreviewDialog"]
    VM["MainViewModel (Context-Free UDF StateFlow)"]
    UC["Domain UseCases (Pure Kotlin)
ClassifyFile • FindDuplicates • BuildSmartCleanInsights • PrepareSafeDelete • SortAndFilter"]
    REPO["Domain Repository Contracts
StorageRepository • AppInspectorRepository • FilePreviewRepository • PreferencesRepository"]
    DATA["Data Layer Implementations (Dispatchers.IO)
File / SAF / MediaStore • StorageStats & UsageStats • PdfRenderer / LruCache • SharedPreferences"]

    UI --> VM
    VM --> UC
    VM --> REPO
    UC --> REPO
    DATA -. implements .-> REPO
```

### Project Layout

```text
NabdhStorageCleaner/
├── .github/workflows/build-apk.yml   # CI/CD: Unit Tests + R8 Signed Release APK + GitHub Releases
├── LICENSE                           # MIT License
├── gradle/libs.versions.toml         # Kotlin 2.0.21, AGP 8.7.3, Compose BOM 2024.10.01
└── app/src/
    ├── main/java/com/nabdh/storagecleaner/
    │   ├── NabdhApplication.kt & MainActivity.kt
    │   ├── di/AppContainer.kt
    │   ├── domain/
    │   │   ├── model/StorageModels.kt
    │   │   ├── repository/{StorageRepository, AppInspectorRepository, FilePreviewRepository, PreferencesRepository}.kt
    │   │   └── usecase/{ClassifyFileUseCase, FindDuplicatesUseCase, BuildSmartCleanInsightsUseCase, PrepareSafeDeleteUseCase, SortAndFilterFilesUseCase}.kt
    │   ├── data/repository/{StorageRepositoryImpl, AppInspectorRepositoryImpl, FilePreviewRepositoryImpl, PreferencesRepositoryImpl}.kt
    │   ├── util/{FileFormatUtils, HashUtils, PermissionHelper}.kt
    │   └── ui/
    │       ├── i18n/AppStrings.kt
    │       ├── theme/{Color, Type, Theme}.kt
    │       ├── viewmodel/MainViewModel.kt
    │       ├── components/{CommonComponents, FilePreviewDialog, SafeDeleteDialog}.kt
    │       └── screens/{MainAppScaffold, OverviewScreen, SmartCleanScreen, LargeAndDuplicatesScreen, CacheCleanerScreen, PermissionsScreen}.kt
    └── test/java/com/nabdh/storagecleaner/CleanArchitectureV2UnitTest.kt
```

---

## Android Cache Cleaning Restrictions (Android 6.0 – 15+)

Modern Android enforces strict application sandboxing and Scoped Storage:

1. **No Silent Cross-App Cache Deletion (`Android 6.0+`):** Non-system apps cannot silently delete another app's internal `/data/data/<pkg>/cache` or `/Android/data/<pkg>/cache`.
2. **Official Supported Alternatives Implemented Here:**
   - **System-Wide Cache Clear:** Launches Android's native `StorageManager.ACTION_CLEAR_APP_CACHE` dialog (falling back to `ACTION_MANAGE_STORAGE`).
   - **Per-App Cache Inspection & Direct Shortcut:** Reads exact `cacheBytes` via `StorageStatsManager` and opens any target app's system storage screen via `ACTION_APPLICATION_DETAILS_SETTINGS`.
   - **Direct Temp & Orphan Cleanup:** Cleans own cache directories, empty folders, uninstalled app remnants, and shared residual files directly after preview & confirmation.

---

## Installation & Manual Signing

### Download Signed Release APK
Download **`NabdhStorageCleaner-v2.0.0-release-signed.apk`** from [**Releases**](../../releases/latest).

### Build & Sign From Source
Create an untracked `keystore.properties` in the project root with your own signing key:
```properties
storeFile=my-release-key.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=nabdh-key
keyPassword=YOUR_KEY_PASSWORD
```
Then run:
```bash
./gradlew testDebugUnitTest assembleRelease
```

---

<details>
<summary><b>العربية — ملخص الإصدار v2.0.0 والمزايا الجديدة</b></summary>

### نبض التخزين (`v2.0.0`)
تحديث شامل بمعمارية **Clean Architecture** يضيف:
- **معاينة حية للملفات قبل الحذف:** عرض مصغرات الصور والفيديوهات، ورسم الصفحة الأولى من ملفات **PDF**، وقراءة محتوى الملفات النصية والسجلات، واستعراض محتويات ملفات **ZIP**، وفحص إصدارات **APK** قبل اتخاذ قرار الحذف.
- **رادار التنظيف الذكي:** كشف حزم APK المثبتة مسبقاً، وبقايا التطبيقات المحذوفة (**CorpseFinder**)، والمجلدات الفارغة، والتنزيلات القديمة (+30 يوماً)، ولقطات الشاشة، ووسائط المحادثات، مع **درع حماية (Whitelist)** للملفات المهمة.
- **كاشف التطبيقات المهجورة (+30 يوماً):** ترتيب التطبيقات غير المستخدمة حسب إجمالي المساحة المستهلكة مع زر إلغاء تثبيت مباشر.

</details>

---

## License

Released under the [MIT License](LICENSE).
