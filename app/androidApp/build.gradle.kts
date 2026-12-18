plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvmToolchain(21)
}

android {
    buildFeatures { buildConfig = true }
    namespace = "com.spiderbiggen.tazza.android"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig {
        applicationId = "com.spiderbiggen.tazza"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }
    buildTypes {
        debug {
            // The emulator's alias for the host machine; the API listens on :8080 by default.
            buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8080\"")
        }
        release {
            // Placeholder until the base URL is configurable for release builds (tasks.md 4.2).
            buildConfigField("String", "API_BASE_URL", "\"\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(project(":presentation"))
    implementation(project(":data"))
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation(libs.koin.core)
    implementation(libs.ktor.client.okhttp)
}
