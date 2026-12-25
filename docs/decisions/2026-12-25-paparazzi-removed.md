# قرار: شيل Paparazzi من تطبيق الإدارة (٢٥ ديسمبر ٢٠٢٦)

**القرار (محمد، عبر الوكيل):** Paparazzi يتشال من المشروع.

**السبب:** `app.cash.paparazzi:paparazzi:2.0.0-alpha05.1` بيفشل في تهيئة المشروع على JDK 17:
"Dependency requires at least JVM runtime version 21. This build uses a Java 17 JVM."
المشروع موثّق إنه JDK 17 + compileSdk 36، وماكينة البناء ٢ جيجا رام ومش قادرة تشيل JDK 21 كمان.
اختبارات الرندر مش مستاهلة رفع سقف الـJDK لأداة إنتاج.

**اللي اتشال:** الplugin من `admin/build.gradle.kts`، الاعتماد من `gradle/libs.versions.toml`، و`admin/src/test/.../AdminRenderTest.kt`.

**التغطية اللي راحت:** ٣ رندرات (شاشة الدخول، الرئيسية، الموافقات) على إعداد Pixel 6. مسجّلة في `docs/gaps.md` كبند تغطية.
