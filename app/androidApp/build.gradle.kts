import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvmToolchain(21)
}

val localProperties =
    Properties().apply {
        providers
            .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
            .asText
            .orNull
            ?.let { load(it.reader()) }
    }

/** A setting that is not committed: a Gradle property, `local.properties` or the environment. */
fun localSetting(property: String, environmentVariable: String): String =
    sequenceOf(
            providers.gradleProperty(property).orNull,
            localProperties.getProperty(property),
            providers.environmentVariable(environmentVariable).orNull,
        )
        .map { it.orEmpty().trim() }
        .firstOrNull { it.isNotEmpty() }
        .orEmpty()

val releaseApiBaseUrl = localSetting("tazza.apiBaseUrl", "TAZZA_API_BASE_URL")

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
            "or set it in local.properties or as TAZZA_API_BASE_URL"
    }
    require(releaseApiBaseUrl.startsWith("https://")) {
        "The release API base URL must start with https://, but it is: $releaseApiBaseUrl"
    }
}

// The version code follows from the version (0.2.0 is 200), so there is no counter to bump. A
// prerelease shares the code of its final version, which Android accepts as an update.
val appVersion = providers.gradleProperty("tazza.version").get()
val appVersionCode =
    requireNotNull(Regex("""(\d+)\.(\d+)\.(\d+)(-[0-9A-Za-z.-]+)?""").matchEntire(appVersion)) {
            "tazza.version must look like 1.2.3 or 1.2.3-rc.1, but it is: $appVersion"
        }
        .let { match ->
            val (major, minor, patch) = match.groupValues.drop(1).take(3).map(String::toInt)
            require(minor <= 99 && patch <= 99) {
                "The version code has room for minor and patch up to 99, but tazza.version is: " +
                    appVersion
            }
            major * 10_000 + minor * 100 + patch
        }

// Without a keystore the release build stays unsigned.
val signingKeystore = localSetting("tazza.signing.keystore", "SIGNING_KEYSTORE")
val signingAlias = localSetting("tazza.signing.alias", "SIGNING_ALIAS")
val signingPassword = localSetting("tazza.signing.password", "SIGNING_PASSWORD")

require(signingKeystore.isEmpty() || (signingAlias.isNotEmpty() && signingPassword.isNotEmpty())) {
    "Signing with tazza.signing.keystore also needs tazza.signing.alias and tazza.signing.password"
}

android {
    buildFeatures { buildConfig = true }
    namespace = "com.spiderbiggen.tazza.android"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        applicationId = "com.spiderbiggen.tazza"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersion
    }
    signingConfigs {
        if (signingKeystore.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(signingKeystore)
                storePassword = signingPassword
                keyAlias = signingAlias
                keyPassword = signingPassword
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            optimization {
                enable = true
            }
            // Not committed: comes from tazza.apiBaseUrl or TAZZA_API_BASE_URL.
            // Release tasks refuse to configure without it (see above), and the app checks again
            // at start-up.
            buildConfigField("String", "API_BASE_URL", "\"${releaseApiBaseUrl}\"")
        }
        debug {
            // Lets it be on a device next to the release build.
            applicationIdSuffix = ".debug"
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
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.core)
    implementation(libs.ktor.client.okhttp)
}
