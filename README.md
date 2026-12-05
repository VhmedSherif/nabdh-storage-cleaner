<div align="center">

# Nabdh Storage Cleaner

**Lightweight, 100% Offline Android Storage Analyzer, SHA-256 Duplicate Finder & Safe Cache Cleaner**

Built with **Kotlin 2.0**, **Jetpack Compose (Material 3)**, **MVVM + Coroutines/StateFlow**, and **Instant Bilingual Switching (English LTR / Arabic RTL)** — shrinking down to a **~1 MB** release APK.

[![Download Latest APK](../../releases/latest)](../../releases/latest) · [![CI Build Workflows](../../actions)](../../actions) · [![License: MIT](LICENSE)](LICENSE)

</div>

---

## Why Nabdh Storage Cleaner?

Most Android "cleaner" apps are bloated with ads, trackers, background wake-locks, and misleading animations. **Nabdh Storage Cleaner** is an open-source, zero-network utility engineered around Android's official storage APIs:

- **Zero Internet Permission:** Every scan, category breakdown, and cryptographic SHA-256 hash runs strictly offline on-device.
- **~1 MB R8-Minified APK:** Pure Kotlin + Jetpack Compose with zero heavy third-party SDKs.
- **Instant Bilingual UI (`EN` / `عربي`):** Switch between **English (LTR)** and **Arabic (RTL)** on the fly from the top bar without restarting the app.
- **Safe-by-Design Deletion:** Nothing is ever deleted silently — a detailed review dialog previews file count, category breakdown, expected reclaimed space, and warns if all copies of a duplicate group are selected.

---

## Key Features

| Module | What It Does | Technical Highlights |
| :--- | :--- | :--- |
| **Storage Analyzer** | Displays Used, Available, and Total device capacity + classifies files across **7 categories** (*Images, Videos, Audio, Documents, APKs, Temp/Junk, Other*) with file counts & share bars. | Uses [`StorageStatsManager`](https://developer.android.com/reference/android/app/usage/StorageStatsManager) with `StatFs` fallback; skips `/Android/data` & broken symlinks safely. |
| **3-Stage SHA-256 Duplicate Finder** | Detects 100% byte-identical files regardless of filename, with one-tap **Auto-Select Extra Copies** (keeping 1 safe original). | **Stage 1:** Exact byte-size bucketing → **Stage 2:** Fast 4 KB head + 4 KB tail signature → **Stage 3:** Streaming 64 KB `SHA-256` digest with coroutine cancellation. |
| **Large File Inspector** | Surfaces largest space hogs sorted descending with instant filter chips (`> 10 MB`, `> 50 MB`, `> 100 MB`, `> 500 MB`). | Multi-select batch deletion with real-time recoverable space counter. |
| **Smart Cache Cleaner** | Calculates per-app cached bytes, cleans own/shared temp files, invokes Android's system-wide cache dialog, or jumps straight to per-app storage settings. | [`StorageStatsManager`](https://developer.android.com/reference/android/app/usage/StorageStatsManager) + [`ACTION_CLEAR_APP_CACHE`](https://developer.android.com/training/data-storage/app-specific) + [`ACTION_APPLICATION_DETAILS_SETTINGS`](https://developer.android.com/reference/android/provider/Settings.html). |
| **Privacy-First Permissions** | Adapts to Android 8.0 through Android 15+ (`API 26–35`), gracefully falling back to **Storage Access Framework (SAF)** folder scoping if global access is declined. | [`MANAGE_EXTERNAL_STORAGE`](https://developer.android.com/training/data-storage/manage-all-files), `OpenDocumentTree` (SAF), Android 13+ Media permissions, and `PACKAGE_USAGE_STATS`. |

---

## Architecture Overview

```mermaid
flowchart LR
    UI["Jetpack Compose UI
(Material 3 • EN LTR / AR RTL)"] --> VM["MainViewModel
(Unidirectional StateFlow)"]
    VM --> SR["StorageAnalyzerRepository
(File + SAF + MediaStore)"]
    VM --> CR["CacheCleanerRepository
(StorageStatsManager)"]
    SR --> HU["3-Stage SHA-256 Engine
(Size -> Edge Hash -> Full SHA-256)"]
```

### Project Structure

```text
NabdhStorageCleaner/
├── .github/workflows/build-apk.yml   # Automated CI: Unit Tests + Signed Release APK + GitHub Releases
├── LICENSE                           # MIT Open-Source License
├── gradle/libs.versions.toml         # Centralized Gradle Version Catalog (Kotlin 2.0.21, AGP 8.7.3)
└── app/src/
    ├── main/java/com/nabdh/storagecleaner/
    │   ├── MainActivity.kt
    │   ├── model/StorageModels.kt
    │   ├── util/{FileFormatUtils.kt, HashUtils.kt, PermissionHelper.kt}
    │   ├── data/{StorageAnalyzerRepository.kt, CacheCleanerRepository.kt}
    │   └── ui/
    │       ├── i18n/AppStrings.kt    # Instant EN (LTR) / AR (RTL) localization + SharedPreferences
    │       ├── theme/{Color.kt, Type.kt, Theme.kt}
    │       ├── viewmodel/MainViewModel.kt
    │       ├── components/{CommonComponents.kt, SafeDeleteDialog.kt}
    │       └── screens/{MainAppScaffold.kt, OverviewScreen.kt, LargeAndDuplicatesScreen.kt, CacheCleanerScreen.kt, PermissionsScreen.kt}
    └── test/java/com/nabdh/storagecleaner/StorageAndHashUnitTest.kt
```

---

## Android Cache Cleaning Restrictions (Android 6.0 – 15+)

Modern Android enforces strict application sandboxing and [Scoped Storage](https://developer.android.com/about/versions/11/privacy/storage):

1. **No Silent Cross-App Cache Deletion (`Android 6.0+`):** Non-system apps can no longer invoke `DELETE_CACHE_FILES` or `PackageManager.freeStorageAndNotify` on other apps.
2. **Protected `/Android/data` Directories (`Android 11+`):** Even with [`MANAGE_EXTERNAL_STORAGE`](https://developer.android.com/training/data-storage/manage-all-files), third-party apps cannot directly delete files inside another app's `/Android/data/<package>/cache`.
3. **Official Supported Alternatives Implemented Here:**
   - **System-Wide Cache Clear:** Launches Android's native [`StorageManager.ACTION_CLEAR_APP_CACHE`](https://developer.android.com/training/data-storage/app-specific) dialog (falling back to `ACTION_MANAGE_STORAGE`) to clear cached data across all apps with user consent.
   - **Per-App Cache Inspection & Direct Shortcut:** Queries exact `cacheBytes` via [`StorageStatsManager`](https://developer.android.com/reference/android/app/usage/StorageStatsManager) (with `PACKAGE_USAGE_STATS`) and opens any target app's system storage screen via [`ACTION_APPLICATION_DETAILS_SETTINGS`](https://developer.android.com/reference/android/provider/Settings.html).
   - **Direct Temp Cleanup:** Cleans own cache directories and shared storage residual files (`.tmp`, `.log`, `.bak`, `.thumbdata`) directly upon confirmation.

---

## Installation & Building From Source

### Download Pre-Built Signed APK
Grab the latest **`NabdhStorageCleaner-v1.1.0-release-signed.apk`** directly from the [**Releases**](../../releases/latest) page.

### Build & Sign Manually with Your Own Keystore

Android requires [digitally signing all APKs](https://developer.android.com/studio/publish/app-signing) with your own private key before installation:

```bash
# 1. Generate your private signing keystore (one-time setup, excluded via .gitignore)
keytool -genkeypair -v \
  -keystore my-release-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias nabdh-key
```

**Option A — Automatic Gradle Signing (`keystore.properties`):**
Create an untracked `keystore.properties` file in the project root:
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
Output: `app/build/outputs/apk/release/app-release.apk`

**Option B — Manual CLI Signing (`zipalign` + [`apksigner`](https://developer.android.com/tools/apksigner)):**
```bash
./gradlew assembleRelease
zipalign -v -p 4 app/build/outputs/apk/release/app-release-unsigned.apk app-aligned.apk
apksigner sign --ks my-release-key.jks --ks-key-alias nabdh-key --out Nabdh-release-signed.apk app-aligned.apk
apksigner verify --verbose Nabdh-release-signed.apk
```

---

<details>
<summary><b>العربية — ملخص المشروع وطريقة الاستخدام</b></summary>

### نبض التخزين (Nabdh Storage Cleaner)
تطبيق أندرويد مفتوح المصدر بلغة **Kotlin** وإطار **Jetpack Compose (Material 3)** لتحليل مساحة التخزين واكتشاف الملفات المكررة ببصمة **SHA-256** وتنظيف الكاش بأمان تام دون أي اتصال بالإنترنت، مع دعم التبديل الفوري بين **العربية (RTL)** و**الإنجليزية (LTR)** من الشريط العلوي.

- **التحميل المباشر:** حمّل أحدث نسخة موقعة جاهزة للتثبيت من قسم [**الإصدارات (Releases)**](../../releases/latest).
- **البناء اليدوي:** شغّل `./gradlew assembleRelease` بعد إضافة مفتاح التوقيع الخاص بك في `keystore.properties` كما هو موضح أعلاه.

</details>

---

## License

Released under the [MIT License](LICENSE). If you find this project useful, consider giving the repository a ⭐ on GitHub!
