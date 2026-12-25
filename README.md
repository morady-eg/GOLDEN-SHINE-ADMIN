# GOLDEN-SHINE-ADMIN — تطبيق الإدارة (Kotlin)

تطبيق أندرويد للإدارة: المراجعات والموافقات، الموظفين، المصاريف، الحضور، الإشعارات.
ده الريبو المستقل بتاعه — مفيش فيه موديول الموظفين ولا الويب.

## إيه اللي جوه
- `admin/` — تطبيق الإدارة نفسه (`com.goldenshine.admin`).
- `core/` — الطبقة المشتركة اللي `admin` بيستخدمها (`project(":core")`).
- `gradle/libs.versions.toml` + الـwrapper — نفس نسخ المكتبات اللي التطبيق اتبنى بيها.

## الإصدار
- `versionCode = 31` · `versionName = "2.0.0"` (`admin/build.gradle.kts`) — زي ما هي في الشجرة الأصلية،
  مفيش رفع نسخة.

## إزاي تبني
```bash
# محتاج JDK 17+ وAndroid SDK (compileSdk 36)
./gradlew :admin:assembleDebug          # نسخة تجربة
./gradlew :admin:testDebugUnitTest      # اختبارات وحدة لطبقة الـAPI (بدون Paparazzi)
./gradlew :admin:assembleRelease        # نسخة إصدار — محتاجة keystore.properties (مش في الريبو)
```
- مفتاح Supabase العمومي (publishable) في `gradle.properties`، وينفع يتغيّر من سطر الأوامر:
  `-Pgs.supabaseAnonKey=...`
- نسخة الإصدار بتتوقّع بنفس مفتاح الشركة من `keystore.properties` في جذر المشروع (مش مرفوع في الريبو
  ولا المفروض يترفع).

## السيرفر اللي بيكلمه

**الـWorker هو مسار البيانات الوحيد.** Supabase اتشال بالكامل (٢٥ ديسمبر ٢٠٢٦): مفيش GoTrue ولا PostgREST في التطبيق.

- **Supabase:** `https://smsqsegfylbrwrbqhpfx.supabase.co` (نفس مشروع تطبيق الموظفين).
- **الوركر:** `https://golden-shine-payroll-system.morady-eg.workers.dev`.
- التطبيق مابيحسبش فلوس ولا حالات؛ بيقراها من السيرفر ويعرضها.

## المستندات
- `docs/CHANGELOG.md` — اللي اتغيّر وليه، لكل فرع.
- `docs/decisions/` — قرارات حقيقية بسياقها (شيل Paparazzi، الـWorker كمسار بيانات وحيد، طريقة البناء على ماكينة ٢ جيجا).
- `docs/screens.md` — كل شاشة: بتعرض إيه، بتنادي أي مسار، ومربوطة ولا مستنية مسار.
- `docs/gaps.md` — الفجوات المعروفة بأماكنها وخطورتها.
