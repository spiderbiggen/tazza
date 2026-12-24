plugins {
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room3) apply false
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

kover {
    reports {
        filters {
            excludes {
                // The generated API client lives in the same module as the repositories.
                packages("com.spiderbiggen.tazza.data.api", "com.spiderbiggen.tazza.data.api.*")
                // Previews are for Android Studio, not behaviour, and so is their shared helper.
                annotatedBy(
                    "androidx.compose.ui.tooling.preview.Preview",
                    "androidx.compose.ui.tooling.preview.PreviewLightDark",
                    "androidx.compose.ui.tooling.preview.PreviewFontScale",
                )
                packages(
                    "com.spiderbiggen.tazza.design.preview",
                    "com.spiderbiggen.tazza.presentation.preview",
                )
                // Generated: Compose compiler lambda holders and the compose-resources accessors.
                classes("*.ComposableSingletons\$*")
                packages(
                    "com.spiderbiggen.tazza.design.resources",
                    "com.spiderbiggen.tazza.presentation.resources",
                )
            }
        }
    }
}
