<div align="center">

# Nabdh Storage Cleaner (`v2.1.0`)

**100% Offline Android Storage Analyzer, 1-Tap Home Screen Booster Widgets, Pre-Delete Live File Inspector & Safe Cache Cleaner**

Engineered with **Kotlin 2.0**, **Jetpack Compose (Material 3)**, **3-Layer Clean Architecture (`Domain` + `Data` + `UI`)**, **Dual Home Screen Booster Widgets (`4×2` & `2×1`)**, and **Instant Bilingual Switching (`English LTR` / `Arabic RTL`)** — packaged into a **~1.25 MB** R8-minified APK with zero ads and zero internet permissions.

**Signed Release APK (`~1.25 MB`)** · **GitHub Actions CI/CD** · **MIT License**

</div>

---

## What's New in `v2.1.0`?

- **Dual 1-Tap Home Screen Booster Widgets (`4×2` Dashboard & `2×1` Turbo Pill)** —
  - **1-Tap Turbo Boost Pill (`2×1`)** — Compact floating Home Screen pill displaying live `RAM %` and freeing idle background processes + disposable temp caches in a single tap with instant spinner feedback and Home Screen summary toast.
  - **RAM & Storage Booster Dashboard (`4×2`)** — Full dark-emerald Home Screen dashboard showing live **RAM Memory % (`Free / Total GB`)**, **Storage % (`Free GB`)**, last boost status badge, and a 1-tap **Boost Now / تسريع الآن** button.
  - **1-Tap In-App Widget Pinning (`AppWidgetManager.requestPinAppWidget`)** — Pin either widget straight onto your Home Screen directly from the app's main screen without searching through the launcher drawer, with automatic `EN` (`LTR`) / `عربي` (`RTL`) layout synchronization.
- **Pre-Delete Live File Inspector & Inline Thumbnails (`v2.0.0+`)** — Visual `LruCache` thumbnails and modal inspector for Images, Video poster frames + duration (`MediaMetadataRetriever`), **PDF Page 1** (`PdfRenderer`), UTF-8 Text/Logs/JSON/CSV, ZIP archive trees, APK version comparisons, and `SHA-256` checksums.
- **Smart Cleanup Radar & Unused Apps (`30+ Days`)** — Redundant/Obsolete APKs, *CorpseFinder* uninstalled app remnants, Empty Folders, Old Downloads (`30+ Days`), Screenshots, Messenger `Sent` media, Protected Whitelist Shield, and Dormant Apps uninstaller.

---

## Feature Matrix

| Module | Capabilities | Android APIs & Engineering |
| :--- | :--- | :--- |
| **Home Screen Boost Widgets** | `2×1` 1-Tap Turbo Pill + `4×2` RAM & Storage Dashboard, instant `goAsync()` background boost, live RAM/Storage bars, 1-tap in-app widget pinning. | `AppWidgetProvider`, `RemoteViews`, `ActivityManager.killBackgroundProcesses`, `MemoryInfo`. |
| **Storage Analyzer** | Used / Free / Total gauge, Lifetime Freed Space tracker, **7 categories**, instant search & multi-criteria sorting (`Largest`, `Newest`, `Oldest`, `A–Z`). | `StorageStatsManager`, `StatFs`, symlink loop protection. |
| **Pre-Delete File Preview** | Inline `LruCache` thumbnails + modal inspector for Images, Videos, Audio, **PDF Page 1**, Text/Logs, ZIP entries, and APK metadata, plus external viewer launch. | `BitmapFactory`, `MediaMetadataRetriever`, `PdfRenderer`, `ZipInputStream`, `FileProvider`. |
| **Smart Cleanup Radar** | Installed/Obsolete APKs, Uninstalled App Remnants (*CorpseFinder*), Empty Folders, Old Downloads (`>30d`), Screenshots, Messenger `Sent` media, Whitelist Shield. | `PackageManager.getPackageArchiveInfo`, `BuildSmartCleanInsightsUseCase`. |
| **3-Stage SHA-256 Duplicates** | Byte-identical duplicate detection regardless of filename, keeping 1 safe original and honoring Whitelist Shield rules. | **Stage 1** — Size bucketing → **Stage 2** — 4 KB Head/Tail hash → **Stage 3** — Full 64 KB streaming `SHA-256`. |
| **Cache & Unused Apps** | Per-app cache breakdown, Direct Temp cleanup, System-wide cache dialog, and **Unused Apps (`30+ Days`)** uninstaller. | `StorageStatsManager`, `UsageStatsManager`, `ACTION_CLEAR_APP_CACHE`, `ACTION_DELETE`. |

---

## Clean Architecture Overview

```mermaid
flowchart TB
    UI["UI & Home Widget Layer
Compose Material 3 Screens • 4x2 Boost Dashboard Widget • 2x1 Turbo Pill Widget"]
    VM["MainViewModel & NabdhWidgetController (UDF StateFlow + RemoteViews)"]
    UC["Domain UseCases (Pure Kotlin)
BoostDevice • ClassifyFile • FindDuplicates • BuildSmartCleanInsights • PrepareSafeDelete • SortAndFilter"]
    REPO["Domain Repository Contracts
DeviceBoosterRepository • StorageRepository • AppInspectorRepository • FilePreviewRepository • PreferencesRepository"]
    DATA["Data Layer Implementations (Dispatchers.IO)
ActivityManager RAM/Processes • File/SAF/MediaStore • StorageStats/UsageStats • PdfRenderer/LruCache"]

    UI --> VM
    VM --> UC
    VM --> REPO
    UC --> REPO
    DATA -. implements .-> REPO
```

---

## Installation & Manual Signing

### Download Signed Release APK
Download the latest signed APK from **GitHub Releases (`v2.1.0`)**.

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
<summary><b>العربية — ملخص الإصدار v2.1.0 وويدجيت تسريع الهاتف</b></summary>

### نبض التخزين (`v2.1.0`)
يضيف الإصدار `v2.1.0` **ويدجيت الشاشة الرئيسية لتسريع الجهاز بضغطة واحدة** بحجمين مختلفين:
- **زر التسريع الفوري (`2×1`)** — كبسولة أنيقة مدمجة على الشاشة الرئيسية تعرض نسبة استهلاك الرام وتقوم عند لمسها بإيقاف عمليات الخلفية الخاملة وتفريغ الذاكرة المؤقتة والكاش فوراً مع إشعار بالمساحة المحررة.
- **لوحة مسرّع الرام والتخزين (`4×2`)** — لوحة متكاملة على الشاشة الرئيسية تعرض شريط الرام الحي وشريط مساحة التخزين وآخر نتيجة تسريع مع زر **«تسريع الآن»**، ويمكن تثبيت أيٍّ منهما بضغطة زر واحدة من داخل التطبيق.

</details>

---

## License

Released under the **MIT License**.
