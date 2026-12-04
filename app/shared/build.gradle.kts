import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }
    jvm()
    js {
        browser()
        binaries.executable()
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }
    android {
        namespace = "com.moxietech.family_tree.app.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        androidMain.dependencies {
            // FT-020: the Android HTTP engine and Custom Tabs for the Keycloak sign-in.
            implementation(libs.ktor.clientOkhttp)
            implementation(libs.androidx.browser)
            // FT-023: FileProvider, for the camera app to write the photo into the app's cache.
            implementation(libs.androidx.core.ktx)
            implementation(libs.sqldelight.androidDriver)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
        }
        iosMain.dependencies {
            // FT-021: the iOS HTTP engine (NSURLSession).
            implementation(libs.ktor.clientDarwin)
            implementation(libs.sqldelight.nativeDriver)
        }
        commonMain.dependencies {
            api(project(":core"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            // FT-117: Back inside the phone editor sheet goes through the editor (common BackHandler).
            implementation(libs.compose.uiBackhandler)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.kotlinx.coroutinesCore)
            implementation(libs.kotlinx.serializationJson)
            // FT-005: the API client and the OIDC token calls. Bodies are (de)serialized
            // with explicit kotlinx serializers. Engines are per platform: JS on the web
            // (webMain below), OkHttp on Android (androidMain, FT-020), Darwin on iOS (iosMain, FT-021).
            implementation(libs.ktor.clientCore)
            // FT-022: the offline cache's generated queries; the driver is per platform
            // (Android, iOS; the SQLite JDBC driver in JVM tests). The web keeps no cache.
            implementation(libs.sqldelight.runtime)
        }
        jvmTest.dependencies {
            implementation(libs.sqldelight.sqliteDriver)
            // FT-115 review: rendered canvas tests (taps, focus actions, scrolling) on the desktop JVM.
            implementation(libs.compose.uiTest)
            implementation(compose.desktop.currentOs)
            // FT-117 review: sends the system's Back to the rendered app, as a platform does.
            implementation(libs.navigationevent.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutinesTest)
            implementation(libs.ktor.clientMock)
        }
        // Shared by the js and wasmJs targets (Kotlin's default "web" hierarchy group).
        webMain.dependencies {
            implementation(libs.ktor.clientJs)
        }
        jsMain.dependencies {
            implementation(libs.wrappers.browser)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

// FT-022: the offline cache's schema (src/commonMain/sqldelight).
sqldelight {
    databases {
        create("OfflineDatabase") {
            packageName.set("com.moxietech.family_tree.cache.db")
        }
    }
}
