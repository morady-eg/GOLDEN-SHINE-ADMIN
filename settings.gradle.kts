pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

// 25 Dec 2026 — تطبيق الإدارة لوحده في ريبو مستقل: مفيش موديول الموظفين ولا الويب هنا.
rootProject.name = "goldenshine-admin"
include(":admin")
include(":core")
