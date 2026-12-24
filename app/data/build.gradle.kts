import org.openapitools.generator.gradle.plugin.tasks.GenerateTask

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.openapiGenerator)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
    alias(libs.plugins.kover)
}

// Platform and network integration: repositories, the API client, local storage and sync. Depends
// on `:domain` only, never on `:design` or `:presentation`.

// The API client is generated from the spec at build time and never committed. The output lives
// under build/, so spotless and detekt (which only scan `*/src/**`) and Sonar (`**/build/**`
// exclusion) skip it, and it is not part of any Kover list.
val generatedApiDir = layout.buildDirectory.dir("generated/openapi")

val generateApiClient =
    tasks.register<GenerateTask>("generateApiClient") {
        generatorName = "kotlin"
        this.library.set("multiplatform")
        inputSpec = rootProject.file("../api/openapi.json")
        outputDir = generatedApiDir
        packageName = "com.spiderbiggen.tazza.data.api"
        apiPackage = "com.spiderbiggen.tazza.data.api.client"
        modelPackage = "com.spiderbiggen.tazza.data.api.model"
        // The spec lacks response descriptions, which 3.x validation requires; the contract is
        // still usable.
        validateSpec = false
        typeMappings = mapOf("DateTime" to "kotlin.time.Instant")
        inputs.file(rootProject.file("../api/openapi.json"))
        generateApiTests = false
        generateModelTests = false
        generateApiDocumentation = false
        generateModelDocumentation = false
        configOptions =
            mapOf(
                "omitGradleWrapper" to "true",
                "useCoroutines" to "true",
                "dateLibrary" to "kotlinx-datetime",
            )

        // Generated declarations are public; the client must stay an implementation detail of
        // `:data`, so make every top-level declaration module-internal.
        val outputRoot = generatedApiDir
        doLast {
            val topLevel =
                Regex(
                    "^((?:data |open |abstract |sealed |enum |inline |value |annotation )*" +
                        "(?:class|object|interface|fun|val|var|typealias)\\b)",
                    RegexOption.MULTILINE,
                )
            outputRoot
                .get()
                .asFile
                .walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .forEach { file ->
                    file.writeText(file.readText().replace(topLevel) { "internal ${it.value}" })
                }
        }
    }

kotlin {
    jvmToolchain(21)

    android {
        namespace = "com.spiderbiggen.tazza.data"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 26
        // Robolectric runs the tests of the SQLite store.
        withHostTest { isIncludeAndroidResources = true }
    }
    wasmJs { browser() }

    sourceSets {
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.koin.test)
        }
        androidMain.dependencies {
            implementation(libs.androidx.room3.runtime)
            implementation(libs.androidx.sqlite.framework)
            implementation(libs.androidx.datastore)
            implementation(libs.androidx.work.runtime)
            implementation(libs.tink.android)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.androidx.datastore)
            implementation(libs.tink.android)
            implementation(libs.androidx.work.testing)
            implementation(libs.robolectric)
        }
        commonMain {
            kotlin.srcDir(
                generateApiClient.map { generatedApiDir.get().dir("src/commonMain/kotlin") }
            )
            dependencies {
                api(project(":domain"))
                implementation(libs.coil.network.ktor3)
                implementation(libs.ktor.client.core)
                implementation(libs.koin.core)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.ktor.serialization.kotlinx.json)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.datetime)
            }
        }
    }
}

room3 { schemaDirectory("$projectDir/schemas") }

dependencies { add("kspAndroid", libs.androidx.room3.compiler) }

// AGP looks for baseline profiles next to the generated sources, so it must wait for generation
// (release builds fail Gradle's implicit-dependency check otherwise).
tasks
    .matching { it.name == "prepareAndroidMainArtProfile" }
    .configureEach {
        dependsOn(generateApiClient)
    }
