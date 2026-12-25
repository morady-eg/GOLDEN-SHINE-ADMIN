import java.io.FileInputStream
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Same company keystore as the technician app, from the same file, so this build updates the admin
// app already on the phones (package com.goldenshine.admin) instead of sitting beside it.
val keystoreFile = rootProject.file("keystore.properties")
val keyProps = Properties().apply { if (keystoreFile.exists()) load(FileInputStream(keystoreFile)) }

// The admin app talks to the payroll Worker only. Supabase is removed by the user's decision
// (25 December 2026): no GoTrue sign-in and no PostgREST reads anywhere in this app.
val gsWorkerBaseUrl = (findProperty("gs.workerBaseUrl") as String?)
    ?: "https://golden-shine-payroll-staging-20261224.morady-eg.workers.dev"

android {
    namespace = "com.goldenshine.admin"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.goldenshine.admin"
        minSdk = 24
        targetSdk = 36
        // The admin app live on the phones is 1.6.4 build 30. Android refuses a lower versionCode.
        versionCode = 31
        versionName = "2.0.0"
        buildConfigField("String", "WORKER_BASE_URL", "\"$gsWorkerBaseUrl\"")
    }

    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keyProps.getProperty("storeFile"))
                storePassword = keyProps.getProperty("storePassword")
                keyAlias = keyProps.getProperty("keyAlias")
                keyPassword = keyProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (keystoreFile.exists()) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86_64")
            isUniversalApk = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

// Same okhttp pin as the technician app: 5.5.1 declares minCompileSdk 37, which is not released, so
// the module would not compile at all against 36. 5.4.0 is the newest build that does.
configurations.all {
    resolutionStrategy {
        force(
            "com.squareup.okhttp3:okhttp:5.4.0",
            "com.squareup.okhttp3:okhttp-android:5.4.0",
        )
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(project(":core"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)

    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
