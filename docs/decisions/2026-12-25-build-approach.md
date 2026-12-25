# قرار: طريقة بناء الـAPK على ماكينة ٢ جيجا (٢٥ ديسمبر ٢٠٢٦)

**السياق:** GitHub Actions مش متاح (الريبو خاص والحساب مفيهوش طريقة دفع)، فالبلد محلي.

**الوضع اللي اتجرب:** Gradle 9.8.1 + AGP 9.3.1 + Kotlin 2.4.20 + compileSdk 36. الـKotlin بيتصرّف، والبناء بيقف عند dexing (`mergeExtDexDebug`) لأن نسختين JVM (Gradle + Kotlin) بيحتاجوا أكتر من الرام المتاحة، وأي نداء بيتقطع بيرجّع نفس الـtask من الأول.

**الطريقة المعتمدة:**
1. `JAVA_HOME` = JDK 17، و`ANDROID_HOME` على SDK مجمّع في scratch (منصّة ٣٦ + build-tools ٣٦ + مجلد `licenses` + `source.properties` للمنصّة).
2. الـdaemon شغّال، `-Dorg.gradle.jvmargs=-Xmx1400m`، و`-Dkotlin.compiler.execution.strategy=in-process`، ومفيش أي JVM تاني على الجهاز.
3. تشغيل بمهل ومراقبة بدل انتظار نداء واحد طويل؛ الـdaemon بيكمّل بعد ما نداء الـclient يتقطع.
4. لو الـdexing فضل حاجز: نقص شجرة الموديولات أو نطلع نسخة بشاشة واحدة الأول، لأن APK بيتثبت أنفع من واحد مش بيخلص.
