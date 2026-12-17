rootProject.name = "tazza-app"

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

include(":domain", ":design", ":shared", ":androidApp", ":adminWeb")
