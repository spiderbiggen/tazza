plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.kover)
}

// Plain Kotlin: no Android, Compose or network dependencies.
kotlin {
    jvmToolchain(21)

    android {
        namespace = "com.spiderbiggen.tazza.domain"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 26
        withHostTest {}
    }
    wasmJs { browser() }

    sourceSets {
        commonMain.dependencies { api(libs.arrow.core) }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
