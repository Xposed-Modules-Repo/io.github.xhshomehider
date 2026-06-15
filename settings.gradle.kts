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
        // 经典 Xposed API 仓库（提供 de.robv.android.xposed:api，仅编译期使用）
        maven { url = uri("https://api.xposed.info/") }
        // 备用：部分依赖可从 JitPack 获取
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "XHSHomeHider"
include(":app")
