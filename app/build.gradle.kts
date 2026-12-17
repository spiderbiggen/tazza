plugins {
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.kover)
}

// Merged coverage of the modules below: `./gradlew koverXmlReport` writes
// build/reports/kover/report.xml.
dependencies {
    kover(project(":domain"))
    kover(project(":design"))
}

// `./gradlew spotlessCheck` verifies formatting, `./gradlew spotlessApply` fixes it.
spotless {
    kotlin {
        target("*/src/**/*.kt")
        ktfmt(libs.versions.ktfmt.get()).kotlinlangStyle()
    }
    kotlinGradle {
        target("*.gradle.kts", "*/*.gradle.kts")
        ktfmt(libs.versions.ktfmt.get()).kotlinlangStyle()
    }
}
