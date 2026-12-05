# نبض التخزين (Nabdh Storage Cleaner)

تطبيق أندرويد أصلي احترافي مبني بلغة **Kotlin** وإطار **Jetpack Compose (Material 3)** ومعمارية **MVVM + Repository + Coroutines/Flow**، مصمم بواجهة عربية كاملة تدعم اتجاه **RTL** لتحقيق هدفين أساسيين بأمان وشفافية: **تحليل ملفات الهاتف** و**تنظيف ذاكرة التخزين المؤقت (الكاش)**.

## المزايا الوظيفية

1. **تحليل التخزين الشامل:**
   - قراءة المساحة الإجمالية والمستخدمة والمتاحة للجهاز بدقة عبر [`StorageStatsManager`](https://developer.android.com/reference/android/app/usage/StorageStatsManager) مع بديل `StatFs`.
   - تصنيف الملفات تلقائياً إلى 7 فئات: **الصور، الفيديوهات، الصوتيات، المستندات، التطبيقات (APK)، الملفات المؤقتة، وأخرى** مع عرض عدد الملفات وحجم ونسبة كل فئة واستعراض ملفاتها.
2. **اكتشاف الملفات الكبيرة والمكررة (SHA-256):**
   - استعراض الملفات الأكبر حجماً مع فلاتر فورية (`> 10 م.ب`، `> 50 م.ب`، `> 100 م.ب`، `> 500 م.ب`).
   - خوارزمية مطابقة ثلاثية المراحل تعتمد الحجم ثم البصمة الجزئية السريعة ثم التجزئة الكاملة **SHA-256** لضمان تطابق محتوى الملفات المكررة بنسبة 100%، مع زر ذكي لتحديد النسخ الزائدة وإبقاء نسخة أصلية آمنة.
3. **منظف الكاش الذكي والمتوافق مع أندرويد الحديث:**
   - حساب حجم الكاش المؤقت لكل تطبيق مثبت عبر `StorageStatsManager.queryStatsForPackage`.
   - تنظيف مباشر لكاش التطبيق نفسه والملفات المؤقتة المشتركة (`.tmp`, `.log`, `.bak`, `.thumbdata`).
   - استدعاء نية النظام الرسمية [`ACTION_CLEAR_APP_CACHE`](https://developer.android.com/training/data-storage/app-specific) في أندرويد 11+ لمسح كاش كل التطبيقات بموافقة المستخدم، أو فتح شاشة تخزين تطبيق بعينه عبر [`ACTION_APPLICATION_DETAILS_SETTINGS`](https://developer.android.com/reference/android/provider/Settings.html).
4. **الحذف الآمن بتأكيد صريح:**
   - لا يُحذف أي ملف تلقائياً؛ تعرض نافذة المراجعة عدد الملفات، المساحة المتوقعة المستعادة، تفصيل الفئات، وتنبيهاً خاصاً إذا حُددت جميع نسخ ملف مكرر.
5. **إدارة صلاحيات مرنة تحترم الخصوصية:**
   - يدعم صلاحية [`MANAGE_EXTERNAL_STORAGE`](https://developer.android.com/training/data-storage/manage-all-files) في أندرويد 11+، وفي حال رفضها يعمل بسلاسة عبر **Storage Access Framework (SAF)** لفحص مجلد محدد أو صلاحيات الوسائط الانتقائية في أندرويد 13+.

## هيكل المشروع

```text
NabdhStorageCleaner/
├── .github/workflows/build-apk.yml   # بناء تلقائي لملف APK ورفعه كـ Artifact أو Release
├── .gitignore                        # استثناء ملفات البناء ومفاتيح التوقيع السرية
├── settings.gradle.kts               # إعداد مستودعات Google و Maven Central
├── build.gradle.kts                  # إعداد إضافات المشروع الجذري
├── gradle/libs.versions.toml         # إدارة مركزية لإصدارات المكتبات (Version Catalog)
└── app/
    ├── build.gradle.kts              # إعداد التطبيق والتوقيع الاختياري لإصدار Release
    ├── proguard-rules.pro            # قواعد تقليص الكود R8
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   └── java/com/nabdh/storagecleaner/
        │       ├── MainActivity.kt
        │       ├── model/StorageModels.kt
        │       ├── util/{FileFormatUtils.kt, HashUtils.kt, PermissionHelper.kt}
        │       ├── data/{StorageAnalyzerRepository.kt, CacheCleanerRepository.kt}
        │       └── ui/
        │           ├── theme/{Color.kt, Type.kt, Theme.kt}
        │           ├── viewmodel/MainViewModel.kt
        │           ├── components/{CommonComponents.kt, SafeDeleteDialog.kt}
        │           └── screens/{MainAppScaffold.kt, OverviewScreen.kt, LargeAndDuplicatesScreen.kt, CacheCleanerScreen.kt, PermissionsScreen.kt}
        └── test/java/com/nabdh/storagecleaner/StorageAndHashUnitTest.kt
```

## القيود التقنية على تنظيف كاش التطبيقات الأخرى في أندرويد الحديث والبدائل المتاحة

فرض نظام أندرويد عبر إصداراته المتعاقبة عزلاً أمنياً صارماً (Application Sandboxing & Scoped Storage):

- **أندرويد 6.0+ (API 23):** ألغت Google إمكانية استخدام صلاحية `DELETE_CACHE_FILES` والدالة المخفية `PackageManager.freeStorageAndNotify` للتطبيقات العادية غير الموقعة بمفتاح النظام.
- **أندرويد 8.0+ (API 26):** لم يعد ممكناً قراءة حجم كاش التطبيقات الأخرى إلا عبر خدمة [`StorageStatsManager`](https://developer.android.com/reference/android/app/usage/StorageStatsManager) بعد منح المستخدم إذن **الوصول إلى بيانات الاستخدام (`PACKAGE_USAGE_STATS`)**.
- **أندرويد 11+ (API 30 حتى Android 15):** بموجب [تحديثات التخزين في أندرويد 11](https://developer.android.com/about/versions/11/privacy/storage)، لا تمنح حتى صلاحية `MANAGE_EXTERNAL_STORAGE` حق الوصول إلى مجلدات `/Android/data/<package>/cache` الخاصة بالتطبيقات الأخرى.

**البدائل الرسمية المعتمدة التي يوظفها التطبيق:**
1. **مسح كاش جميع التطبيقات دفعة واحدة:** استدعاء نية النظام الرسمية `StorageManager.ACTION_CLEAR_APP_CACHE` (مع بديل `ACTION_MANAGE_STORAGE`) ليقوم نظام التشغيل نفسه بتفريغ الكاش المؤقت لكل التطبيقات بموافقة المستخدم دون كسر نموذج الأمان.
2. **مسح كاش تطبيق بعينه:** عرض التطبيقات مرتبةً تنازلياً حسب حجم الكاش الفعلي، مع زر يفتح شاشة تفاصيل ذلك التطبيق مباشرةً (`ACTION_APPLICATION_DETAILS_SETTINGS`) لمسح الكاش بنقرة واحدة.
3. **التنظيف المباشر:** حذف الملفات المؤقتة والمخلفات في المساحة المشتركة وكاش التطبيق نفسه فوراً بعد تأكيد المستخدم.

## طريقة البناء اليدوي وتوقيع ملف APK بمفتاحك الخاص

يتطلب أندرويد [توقيع جميع ملفات APK رقمياً](https://developer.android.com/studio/publish/app-signing) بمفتاح خاص بالمطور قبل تثبيتها على الهواتف.

### 1. توليد مفتاح توقيع خاص بك (مرة واحدة فقط)

```bash
keytool -genkeypair -v \
  -keystore my-release-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias nabdh-key
```

> احتفظ بملف `my-release-key.jks` وكلمة المرور في مكان آمن خارج مستودع Git (الملف مستثنى تلقائياً في `.gitignore`).

### 2. الطريقة الأولى: البناء والتوقيع التلقائي عبر Gradle

أنشئ ملف `keystore.properties` في جذر المشروع (لن يُرفع إلى GitHub):

```properties
storeFile=my-release-key.jks
storePassword=كلمة_مرور_المخزن
keyAlias=nabdh-key
keyPassword=كلمة_مرور_المفتاح
```

ثم نفّذ أمر البناء:

```bash
./gradlew assembleRelease
```

سيُنتج الملف الموقع الجاهز للتثبيت في المسار:
`app/build/outputs/apk/release/app-release.apk`

### 3. الطريقة الثانية: البناء بدون مفاتيح ثم التوقيع اليدوي عبر `zipalign` و `apksigner`

إذا شغّلت `./gradlew assembleRelease` بدون إعداد `keystore.properties`، سيُنشئ Gradle ملفاً غير موقّع `app-release-unsigned.apk` لتوقعه بمفتاحك يدوياً عبر أدوات [Android SDK Build-Tools (`apksigner`)](https://developer.android.com/tools/apksigner):

```bash
# 1) بناء الحزمة غير الموقعة
./gradlew assembleRelease

# 2) محاذاة الحزمة على حدود 4 بايت لتحسين استهلاك الذاكرة
zipalign -v -p 4 \
  app/build/outputs/apk/release/app-release-unsigned.apk \
  app-release-aligned.apk

# 3) توقيع الحزمة بمفتاحك الخاص (توقيع v1 + v2 + v3)
apksigner sign \
  --ks my-release-key.jks \
  --ks-key-alias nabdh-key \
  --out NabdhStorageCleaner-release-signed.apk \
  app-release-aligned.apk

# 4) التحقق من صحة التوقيع الرقمي
apksigner verify --verbose NabdhStorageCleaner-release-signed.apk
```

## البناء التلقائي عبر GitHub Actions (CI/CD)

- عند كل `push`، يقوم ملف `.github/workflows/build-apk.yml` بتشغيل اختبارات الوحدة وبناء ملف APK ورفعه تلقائياً ضمن **Actions Artifacts**.
- لتوقيع نسخة `Release` تلقائياً في GitHub Actions وإرفاقها في قسم **Releases** عند دفع وسم مثل `git tag v1.0.0 && git push origin v1.0.0`، تُضبط الأسرار الأربعة التالية في **Settings → Secrets and variables → Actions**:
  - `KEYSTORE_BASE64`: ناتج الأمر `base64 -w 0 my-release-key.jks`
  - `KEYSTORE_PASSWORD`: كلمة مرور مخزن المفاتيح
  - `KEY_ALIAS`: اسم المفتاح
  - `KEY_PASSWORD`: كلمة مرور المفتاح
