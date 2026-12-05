// AGP 9 内置 Kotlin：org.jetbrains.kotlin.android 不用再套；
// 但 Compose 编译器插件仍要显式套（Kotlin 2.0 起的硬性要求）。
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.tuxunsentry.android"
    // Compose BOM 2026.11.01（Compose 1.13）要求 compileSdk 至少
    // 37.1——plain 的 37（即 37.0）会在 checkDebugAarMetadata 被
    // 拦（CI 47534102849 实测）。AGP 9 的写法是 minorApiLevel。
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.tuxunsentry.android"
        minSdk = 29
        targetSdk = 37
        versionCode = 6
        versionName = "0.1.5"
    }

    // resConfigs 在 AGP 9.5 已弃用，改走 androidResources.localeFilters。
    androidResources {
        localeFilters += "zh"
    }

    // Pinned signing for every build: the keystore committed at
    // tools/test-signing.keystore is a throwaway TEST key (alias
    // "tuxuntest", shared with TuxunQR / TuxunChat / TuxunLED /
    // TXSpot / NDPlayer). Pinning it explicitly means every CI build
    // is signed with the same certificate, so versions can always be
    // installed over each other. The CI workflow asserts the built
    // APK's certificate SHA-256 against this key's fingerprint.
    signingConfigs {
        create("testPin") {
            storeFile = rootProject.file("tools/test-signing.keystore")
            storePassword = "tuxunqr"
            keyAlias = "tuxuntest"
            keyPassword = "tuxunqr"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("testPin")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("testPin")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "DebugProbesKt.bin"
        }
    }
}

// kotlinOptions 在 KGP 2.2+ 下是编译错误，改走 compilerOptions。
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Compose BOM 2026.11.01（2026-11-18 稳定版）：core Compose 1.13、
    // material3 1.5.0（真正的 M3 Expressive）。注意：Compose BOM
    // 只管 Compose 自己的库，core-ktx / activity / lifecycle
    // 不在 BOM 里，必须手写版本号（CI 47534355051 实测：不写就报
    // "Could not find androidx.core:core-ktx:."）。
    // 以下版本是 2026-12-05 当天 AndroidX 官方最新稳定版。
    val composeBom = platform("androidx.compose:compose-bom:2026.11.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.11.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    // 显式依赖协程（原来只靠 lifecycle 间接带入；存储扫描的裸 Thread
    // 在后面改成协程作用域）。1.11.0 是 2026-12-05 当天最新稳定版。
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    // Shizuku 辅通道（只做检测 + 切回仅充电的 shell 命令，不强制）：
    // api/provider 13.1.5 是 2026-12-05 当天 Maven Central 最新稳定版。
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation("org.json:json:20260719")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    // Real org.json on the unit-test classpath: the android.jar copy
    // is a stub that throws on every call, so without this the
    // RecordStore tests fail with "Stub!".
    testImplementation("org.json:json:20260719")
}
