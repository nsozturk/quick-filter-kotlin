// Classic Android Views UI layer: ChipView / QuickFilterBarView / facet body views /
// FilterDropdownView / FilterSidePanelView / FilterSheetFragment, all built on top of the
// headless :core FilterStore. No Jetpack Compose here -- that's the sibling :compose module.
plugins {
    alias(libs.plugins.android.library)
    // AGP 9's built-in Kotlin support compiles Kotlin sources directly;
    // org.jetbrains.kotlin.android is no longer applied.
}

android {
    namespace = "dev.nsozturk.quickfilter.views"
    compileSdk = 37

    defaultConfig {
        minSdk = 24
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":core"))

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.cardview)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.fragment.ktx)

    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
