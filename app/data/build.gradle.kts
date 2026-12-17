plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
}

// Platform and network integration: repositories, the API client, local storage and sync. Depends
// on `:domain` only, never on `:design` or `:presentation`.
kotlin {
    jvmToolchain(21)

    android {
        namespace = "com.spiderbiggen.tazza.data"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 26
    }
    wasmJs { browser() }

    sourceSets {
        commonMain.dependencies {
            api(project(":domain"))
        }
    }
}
