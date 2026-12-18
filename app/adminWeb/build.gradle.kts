plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    wasmJs {
        browser()
        binaries.executable()
    }
    sourceSets {
        wasmJsMain.dependencies {
            implementation(project(":presentation"))
            implementation(project(":data"))
            implementation(libs.koin.core)
            implementation(libs.ktor.client.js)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
        }
    }
}
