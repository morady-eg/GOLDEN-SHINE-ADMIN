# شاشات تطبيق الإدارة — الحالة والمسارات

الحالة: **مربوطة** = الشاشة موجودة وبتقرا/تكتب من الـWorker فعلاً · **مبنية-مش مربوطة** = الواجهة موجودة والربط لسه · **مستنية مسار** = المسار مش موجود على السيرفر فالشاشة مش هتتعمل.

| # | الشاشة | اللي بتعرضه | المسار | الحالة |
|---|--------|-------------|--------|--------|
| 1 | تسجيل الدخول | اسم مستخدم أو موبايل + كلمة سر، وبصمة جهاز | `POST /auth/login` | مربوطة |
| 2 | حسابي | بيانات الحساب والدور | `GET /auth/me` | مبنية-مش مربوطة |
| 3 | الرئيسية | عدّاد الموافقات المستنية + مداخل الأقسام | `GET /finance/deductions` | مربوطة (عدّاد واحد) |
| 4 | الموافقات | طلبات الخصومات المستنية قرار | `GET /finance/deductions` | مربوطة |
| 5 | قرار موافقة | اعتماد أو رفض بسبب | `POST /finance/deductions/decision` | مربوطة |
| 6 | الموظفون | قايمة الموظفين بموقعهم ووظيفتهم | `GET /employees` | مبنية-مش مربوطة |
| 7 | ملف الموظف | بيانات موظف واحد | `GET /employees/{id}` | مستنية مسار |
| 8 | إضافة/تعديل موظف | حقول الملف | `POST /admin/employees`, `POST /admin/employees/update` | مبنية-مش مربوطة |
| 9 | سجل المرتب | تغييرات المرتب | `POST /admin/employee-salaries` (كتابة فقط) | مستنية مسار قراءة |
| 10 | الحضور (فريق) | بصمات فترة | `GET /attendance/team?from&to` | مبنية-مش مربوطة |
| 11 | مراجعة بصمة | قبول/رفض بصمة | `POST /attendance/review` | مبنية-مش مربوطة |
| 12 | تعديل بصمة | وقت/موقع/حالة | `POST /attendance/{id}/edit` | مستنية مسار |
| 13 | تسجيل حضور يدوي | إنشاء بصمة لموظف | `POST /attendance/manual` | مستنية مسار |
| 14 | أيام الراحة | طلبات اليوم الأسبوعي وقرارها | `GET /leave/team?from&to`, `POST /leave/weekly-rest/review` | مبنية-مش مربوطة |
| 15 | جدول راحة الموظف | أيام الراحة المثبتة | `GET/POST /admin/employee-weekly-rest` | مبنية-مش مربوطة |
| 16 | المصاريف والخصومات | دفتر الخصومات | `GET /finance/deductions` | مربوطة (نفس شاشة ٤) |
| 17 | إضافة مصروف | مصروف على موظف | `POST /admin/expenses` | مبنية-مش مربوطة |
| 18 | الجزاءات | جزاءات الشهر | `GET /finance/penalties`, `POST /finance/penalties` | مبنية-مش مربوطة |
| 19 | كتالوج الجزاءات | بنود الجزاء | `GET /finance/penalty-rules`, `POST /admin/penalty-rules` | مبنية-مش مربوطة |
| 20 | المكافآت | مكافآت | `GET /finance/bonuses`, `POST /admin/bonuses` | مبنية-مش مربوطة |
| 21 | التطبيقات (وردية إضافية) | طلبات وقرار | `GET/POST /finance/extra-shifts`, `POST /finance/extra-shifts/decision` | مبنية-مش مربوطة |
| 22 | كتالوج التطبيقات وأسعارها | بنود وأسعار | `GET /finance/extra-shifts/catalog`, `POST /admin/extra-shifts/catalog`, `POST /admin/extra-shifts/prices` | مبنية-مش مربوطة |
| 23 | شهور المرتب | الشهور وحالتها | `GET /admin/payroll-periods`, `POST /admin/payroll-periods` | مبنية-مش مربوطة |
| 24 | تجميد الكشف | قايمة الموظفين في الشهر | `GET/POST /admin/payroll-periods/roster` | مبنية-مش مربوطة |
| 25 | حساب الشهر | اللقطات والحساب | `POST /admin/payroll-periods/snapshots`, `.../calculate` | مبنية-مش مربوطة |
| 26 | الصافي النهائي | صافي كل موظف | `GET/POST /admin/payroll-periods/final-pay` (بـ`period_id`) | مبنية-مش مربوطة |
| 27 | مطابقة الشهر | الفروق والموانع | `GET /admin/payroll-periods/reconciliation` (بـ`period_id`) | مبنية-مش مربوطة |
| 28 | اعتماد الشهر | اعتماد نائب المدير العام | `POST /admin/payroll-periods/approve` | مبنية-مش مربوطة |
| 29 | قفل الشهر | القفل النهائي | `POST /admin/payroll-periods/close` | مبنية-مش مربوطة |
| 30 | المواقع والوظائف والورديات | قوايم وإضافة/تعديل | `GET /sites`, `/jobs`, `/shifts`, `POST /admin/sites`, `/admin/jobs`, `/admin/shifts` | مبنية-مش مربوطة |
| 31 | تعيين وردية ونطاق موقع | ربط موظف بوردية وموقع | `POST /admin/shift-assignments`, `/admin/sites/geofence` | مبنية-مش مربوطة |
| 32 | الأجهزة | اعتماد/حجب جهاز | `GET /admin/devices`, `POST /admin/devices/decision` | مبنية-مش مربوطة |
| 33 | المستخدمون والصلاحيات | حسابات وكتالوج وملكيات | `GET /admin/users`, `POST /admin/users`, `/admin/permissions/catalog`, `/admin/permissions/override` | مبنية-مش مربوطة |
| 34 | تعيينات المشرف العام | مين مشرف على مين | `GET/POST /admin/general-supervisor-assignments` | مبنية-مش مربوطة |
| 35 | الأحداث | سجل الحركات | `GET /finance/audit` | مبنية-مش مربوطة |
| 36 | الإشعارات | إشعارات الإدارة | `GET /notifications` | مستنية مسار |
| 37 | التقارير | تقارير حضور وفلوس ومرتب | `GET /reports/*` | مستنية مسار |
| 38 | الإعدادات | إعدادات عامة | `GET/PATCH /settings` | مستنية مسار |
| 39 | الأقفال | فك قفل حساب | `GET /admin/locks`, `POST /admin/locks/unlock` | مستنية مسار |
| 40 | الاعتراضات | اعتراض على بصمة وقراره | `GET /objections`, `POST /objections/{id}/decide` | مستنية مسار |
| 41 | إعفاء غياب | إعفاء أو إلغاء | `POST/DELETE /employees/{id}/absence-excuse` | مستنية مسار |
| 42 | قواعد الحضور والخصم | سماحية وشرائح | `GET/POST/PATCH/DELETE /attendance-rules` | مستنية مسار |
| 43 | نشر تحديث | إصدار جديد للتطبيق | `GET/POST /app/releases` | مستنية مسار |
| 44 | صورة الموظف والرقم القومي | رفع وعرض | `POST/GET/DELETE /employees/{id}/photo`, `/national-id/{front|back}` | مستنية مسار |
| 45 | إحصائيات موظف | أرقام مجمعة | `GET /employees/{id}/stats` | مستنية مسار |
