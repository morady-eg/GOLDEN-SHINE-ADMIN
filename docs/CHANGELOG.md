# سجل التغييرات — تطبيق الإدارة

## فرع: worker-client (٢٥ ديسمبر ٢٠٢٦)

### اتشال
- **Paparazzi** بالكامل: الplugin من `admin/build.gradle.kts`، والاعتماد من `gradle/libs.versions.toml`، و`AdminRenderTest.kt`. السبب: الplugin بيفرض JVM 21، والمشروع موثّق إنه JDK 17. التفاصيل في `docs/decisions/2026-12-25-paparazzi-removed.md`.
- **Supabase** من التطبيق كله: `AuthApi.kt` (GoTrue)، `Postgrest.kt`، `GsHttp.kt`، وقراءات `profiles` و`chain_requests` و`inbox`، وشاشة الإشعارات. التفاصيل في `docs/decisions/2026-12-25-worker-only.md`.

### اتضاف
- `admin/.../api/ApiTransport.kt` — طبقة نقل قابلة للاختبار (`ApiRequest`/`ApiResponse`/`Transport`) وتنفيذها على `HttpURLConnection`.
- `admin/.../api/Models.kt` — موديلات الـWorker (جلسة، موظفين، مواقع، وظائف، ورديات، حضور، خصومات، شهور مرتب، أجهزة، مستخدمين، كتالوج صلاحيات، تعيينات مشرفين، أحداث).
- `admin/.../api/WorkerApi.kt` — العميل الوحيد للبيانات: تسجيل دخول باسم مستخدم أو موبايل، توكن Bearer، بصمة جهاز في كل طلب، وأخطاء مصنّفة (400/401/403/404/409/429/5xx).
- `admin/src/test/.../WorkerApiTest.kt` — ٧ اختبارات وحدة على شكل الطلب والهيدرز والفلاتر وتحويل الأخطاء وقراءة الردود.
- `docs/screens.md`، `docs/gaps.md`، `docs/decisions/`.

### قاعدة جديدة
- مفيش أي حساب جوه التطبيق؛ التنسيق بس. `docs/decisions/2026-12-25-no-arithmetic-in-app.md`.

### اتغيّر
- `AdminRepository` بقى بيقرا من الـWorker بس: تسجيل الدخول، طلبات الخصومات المستنية قرار، والقرار نفسه عبر `POST /finance/deductions/decision`.
- `MainActivity` بيبني العميل ببصمة جهاز ثابتة (`gsadmin-` + `ANDROID_ID`).
- شاشة الدخول بتقبل اسم المستخدم أو الموبايل.
- `README.md` بيشاور على المستندات دي، وأمر الاختبارات بقى على الاختبارات الموجودة فعلاً.
