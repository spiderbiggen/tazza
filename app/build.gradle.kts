plugins {
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.detekt)
    alias(libs.plugins.kover)
}

// Merged coverage of the modules below: `./gradlew koverXmlReport` writes
// build/reports/kover/report.xml.
dependencies {
    kover(project(":domain"))
    kover(project(":design"))
    kover(project(":data"))
    kover(project(":presentation"))
}

// `./gradlew detekt` analyses the sources of every module, without type resolution.
detekt {
    buildUponDefaultConfig = true
    config.setFrom("config/detekt/detekt.yml")
    source.setFrom(fileTree(".") { include("*/src/**/*.kt") })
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

// The generated API client lives in the same module as the repositories; its coverage is noise.
kover {
    reports {
        filters {
            excludes {
                packages("com.spiderbiggen.tazza.data.api", "com.spiderbiggen.tazza.data.api.*")
            }
        }
    }
}
