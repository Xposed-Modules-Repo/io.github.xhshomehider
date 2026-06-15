plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "io.github.xhshomehider"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.github.xhshomehider"
        minSdk = 26          // Android 8.0
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            // Hook 模块不建议开混淆，避免入口类被改名导致 LSPosed 找不到
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        buildConfig = true   // 需要 BuildConfig.APPLICATION_ID 给 XSharedPreferences 使用
    }
}

dependencies {
    // 经典 Xposed API：仅编译期依赖，运行时由 LSPosed 注入提供。
    // 注意是 compileOnly，绝不能用 implementation，否则会把 XposedBridge 打进 APK 导致冲突。
    compileOnly("de.robv.android.xposed:api:82")
}
