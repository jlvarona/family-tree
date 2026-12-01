import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":app:shared"))

    implementation(libs.androidx.activity.compose)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

/**
 * FT-020: the Keycloak issuer, client, API and sign-in redirect the app uses, from Gradle
 * properties (`-PfamilyTree.android.issuer=…` or ~/.gradle/gradle.properties). The defaults
 * are the local stack reached through `adb reverse` (README "Running the Android app"); a
 * release build must set HTTPS values, or the app shows its configuration error.
 */
fun androidSetting(name: String, default: String): String =
    providers.gradleProperty("familyTree.android.$name").getOrElse(default)

android {
    namespace = "com.moxietech.family_tree"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.moxietech.family_tree"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "OIDC_ISSUER", "\"${androidSetting("issuer", "http://localhost:8081/realms/family-tree")}\"")
        buildConfigField("String", "OIDC_CLIENT_ID", "\"${androidSetting("clientId", "family-tree-android")}\"")
        buildConfigField("String", "API_BASE_URL", "\"${androidSetting("apiBaseUrl", "http://localhost:8080")}\"")
        // Must match the manifest's intent filter scheme and the Keycloak client's redirect URI.
        buildConfigField("String", "OAUTH_REDIRECT_URI", "\"com.moxietech.familytree:/oauth/callback\"")
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
}
