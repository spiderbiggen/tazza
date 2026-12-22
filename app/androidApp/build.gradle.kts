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

// A release build without a usable URL would install and then crash at start-up, so refuse to
// configure it. Debug builds, lint and tests never need the URL. Task names are matched loosely:
// anything with "release" in it, plus the bare assemble, bundle and build tasks, which include the
// release variant.
val releaseRequested =
    gradle.startParameter.taskNames.any { requested ->
        val name = requested.substringAfterLast(':').lowercase()
        "release" in name || name in setOf("assemble", "bundle", "build")
    }

if (releaseRequested) {
    require(releaseApiBaseUrl.isNotBlank()) {
        "A release build needs the API base URL: pass -Ptazza.apiBaseUrl=https://... " +
            "or set TAZZA_API_BASE_URL"
    }
    require(releaseApiBaseUrl.startsWith("https://")) {
        "The release API base URL must start with https://, but it is: $releaseApiBaseUrl"
    }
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
            optimization {
                enable = true
            }
            // Not committed: pass -Ptazza.apiBaseUrl=https://... or set TAZZA_API_BASE_URL.
            // Release tasks refuse to configure without it (see above), and the app checks again
            // at start-up.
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
