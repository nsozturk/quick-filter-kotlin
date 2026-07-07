// Root build file. Declares plugin versions once (resolved here, applied in subprojects)
// so every module shares a single consistent AGP/Kotlin/Compose-compiler version.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
