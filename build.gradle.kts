// Top-level build file
// AGP 9 内置 Kotlin（默认开）：不用再套 org.jetbrains.kotlin.android
// 插件，也不用声明 KGP 版本——AGP 自带最低 2.2.10。要更新的 KGP
// 版本就用 buildscript classpath 钉住（官方口径，见 AGP 9.0
// release notes 的 "Runtime dependency on Kotlin Gradle plugin"）。
buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
    }
}

plugins {
    id("com.android.application") version "9.5.3" apply false
    // Compose 编译器插件：AGP 9 内置 Kotlin 只管 Kotlin 本身，
    // Compose 编译器从 Kotlin 2.0 起仍要显式套（CI 47533769678
    // 实测：不套就报 "Compose Compiler Gradle plugin is required"）。
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
}
