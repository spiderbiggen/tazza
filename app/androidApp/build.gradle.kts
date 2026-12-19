plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvmToolchain(21)
}

val releaseApiBaseUrl =
    providers
        .gradleProperty("tazza.apiBaseUrl")
        .orElse(providers.environmentVariable("TAZZA_API_BASE_URL"))
        .orElse("")
        .get()
        .trim()

require(releaseApiBaseUrl.none { it == '"' || it == '\\' }) {
    "tazza.apiBaseUrl must not contain quotes or backslashes"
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
        release {
            // Not committed: pass -Ptazza.apiBaseUrl=https://... or set TAZZA_API_BASE_URL. Without
            // it
            // the release app stops at start-up with a message instead of calling a wrong host.
            buildConfigField("String", "API_BASE_URL", "\"${releaseApiBaseUrl}\"")
        }
        debug {
            // The emulator's alias for the host machine; the API listens on :8080 by default.
            buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8080\"")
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
