import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// --- NEWS_API_KEY codegen: reads local.properties (fallback: env var), writes a generated
// commonMain Kotlin file so both Android and iOS Ktor clients can read the same constant. ---
val generatedApiKeysDir = layout.buildDirectory.dir("generated/apiKeys/commonMain/kotlin")

val generateApiKeys by tasks.registering {
    val localPropsFile = rootProject.file("local.properties")
    val envKey = providers.environmentVariable("NEWS_API_KEY")
    inputs.file(localPropsFile).optional()
    inputs.property("newsApiKeyEnv", envKey.orElse(""))
    outputs.dir(generatedApiKeysDir)

    doLast {
        val props = Properties().apply {
            if (localPropsFile.exists()) localPropsFile.inputStream().use(::load)
        }
        val apiKey = props.getProperty("NEWS_API_KEY") ?: envKey.orNull ?: ""
        if (apiKey.isBlank()) {
            logger.warn("NEWS_API_KEY not set in local.properties or env — NewsAPI calls will fail with 401.")
        }

        val pkgDir = generatedApiKeysDir.get().asFile
            .resolve("com/deepak/offlinenewsapplication/generated")
        pkgDir.mkdirs()
        pkgDir.resolve("ApiKeys.kt").writeText(
            """
            package com.deepak.offlinenewsapplication.generated

            internal const val NEWS_API_KEY: String = "$apiKey"

            """.trimIndent()
        )
    }
}

kotlin {
    androidTarget {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateApiKeys)
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.ui)
                implementation(compose.components.resources)
                implementation(compose.components.uiToolingPreview)

                implementation(libs.androidx.lifecycle.viewmodel)
                implementation(libs.androidx.lifecycle.viewmodel.compose)
                implementation(libs.androidx.lifecycle.runtime.compose)

                implementation(libs.koin.core)
                implementation(libs.koin.compose)
                implementation(libs.koin.compose.viewmodel)

                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.ktor.serialization.kotlinx.json)

                implementation(libs.room.runtime)
                implementation(libs.room.paging)
                implementation(libs.sqlite.bundled)

                implementation(libs.paging.common)
                implementation(libs.paging.compose)

                implementation(libs.coil.compose)
                implementation(libs.coil.network.ktor3)

                implementation(libs.navigation.compose)

                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.datetime)
            }
        }
        androidMain {
            dependencies {
                implementation(libs.androidx.core.ktx)
                implementation(libs.androidx.activity.compose)
                implementation(libs.ktor.client.okhttp)
                implementation(libs.koin.android)
            }
        }
        iosMain {
            dependencies {
                implementation(libs.ktor.client.darwin)
            }
        }
    }
}

android {
    namespace = "com.deepak.offlinenewsapplication"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.deepak.offlinenewsapplication"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")
    sourceSets["main"].res.srcDirs("src/androidMain/res")

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)

    debugImplementation(compose.uiTooling)
}
