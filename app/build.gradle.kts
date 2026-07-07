// Example app exercising both the :views (classic Android Views) and :compose (Jetpack
// Compose) UI modules end-to-end against the shared :core FilterStore.
plugins {
    alias(libs.plugins.android.application)
    // AGP 9's built-in Kotlin support compiles Kotlin sources directly;
    // org.jetbrains.kotlin.android is no longer applied.
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.nsozturk.quickfilter.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.nsozturk.quickfilter.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":core"))
    implementation(project(":views"))
    implementation(project(":compose"))

    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.cardview)
    implementation(libs.androidx.recyclerview)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.androidx.activity.compose)
    debugImplementation(libs.compose.ui.tooling)
}
