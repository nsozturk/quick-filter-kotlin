// Jetpack Compose UI layer on top of the headless :core FilterStore state machine.
plugins {
    alias(libs.plugins.android.library)
    // AGP 9's built-in Kotlin support compiles Kotlin sources directly;
    // org.jetbrains.kotlin.android is no longer applied.
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.nsozturk.quickfilter.compose"
    compileSdk = 37

    defaultConfig {
        minSdk = 24
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Robolectric-backed Compose UI tests (testDebugUnitTest) run headlessly on the JVM --
    // no emulator/device is assumed to be available in this environment. This flag lets
    // AndroidX resource-backed shadows (ripple/theme attrs pulled in by Material3 widgets)
    // resolve correctly under Robolectric.
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":core"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.runtime.compose)

    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    // Compose UI tests (createComposeRule + onNodeWithText/assertIsDisplayed) run via
    // Robolectric on the JVM (testDebugUnitTest) -- see module README notes in the PR
    // description for why: no emulator/device is available in this environment, and
    // AndroidJUnit4 transparently delegates to RobolectricTestRunner when Robolectric is
    // on the classpath, so the exact same test source works unmodified on a real device
    // or emulator via :compose:connectedCheck if one is ever attached.
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.androidx.activity.compose)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.junit4)
}
