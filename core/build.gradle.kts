// Headless core: the FilterReducer/FilterSelectors/FilterStore state machine.
// Plain Kotlin/JVM module -- no Android dependency, so it can be unit tested with the JVM
// test runner and reused unchanged by the Views and Compose UI layers.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(kotlin("test"))
    testImplementation(kotlin("test-junit5"))
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
