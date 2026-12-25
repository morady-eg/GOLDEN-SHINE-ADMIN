# سجل تغييرات تطبيق الإدارة

سجل يُضاف عليه فقط — مفيش إعادة كتابة.

---

## 2026-12-25 · 08:20 (Africa/Cairo) · الإصدار 31 / 2.0.0 — فصل تطبيق الإدارة في ريبو مستقل

- **الطلب:** محمد: «اعمل ريبو لتطبيق الادمن» — ريبو منفصل لتطبيق الإدارة بدل ما يكون موديول جوه ريبو
  الموظفين.
- **الشجرة المصدر:** تطبيق الإدارة الكوتلن اللي في `/tmp/gha` (`admin/` + `core/`)، نفس الشجرة اللي
  أنتجت APK التجربة المنشور على `gs-admin-test` (`com.goldenshine.admin`, versionCode 31, 2.0.0).
  ملاحظة: الشجرة اللي في ريبو الموظفين (`GOLDEN-SHINE-EMPLOYEE` @ `3a56764`) **مفيهاش موديول
  `admin/`** — فيها `app/` و`core/` بس، فالفصل اتعمل من شجرة الأدمن نفسها.
- **اللي دخل الشجرة المستقلة:** `admin/` · `core/` (لأن `admin` بيعتمد على `project(":core")`) ·
  `gradle/` (libs.versions.toml + wrapper) · `gradlew` · `build.gradle.kts` · `gradle.properties` ·
  `settings.gradle.kts` (مكتوب جديد: `rootProject.name = "goldenshine-admin"`, `include(":admin", ":core")`).
- **اللي اتشال:** `app/` (تطبيق الموظفين) · `web/` · `supabase/` · `keystore.properties` (سر — مش في الريبو).
- **مفيش تغيير كود:** الشجرة بتتبني زي ما هي. `versionCode 31` و`versionName "2.0.0"` زي ما هما.
- **الدليل:** `:admin:assembleDebug` → BUILD SUCCESSFUL، وطلع
  `admin-universal-debug.apk` (21,866,612 بايت، `com.goldenshine.admin` v31 / 2.0.0).
  `:admin:testDebugUnitTest` → BUILD SUCCESSFUL، **3 اختبارات، صفر فشل**.
- **مفتوح:** نسخة الإصدار (release) محتاجة `keystore.properties` بتوقيع الشركة (مش في الريبو)؛
  الـAPK التجريبي المنشور على `gs-admin-test` لسه **موقّع debug** لحد ما اتبني release.
