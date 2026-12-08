plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.medplan"
    compileSdk = 37
    compileSdkMinor = 1

    val releaseKeystore = System.getenv("MEDPLAN_KEYSTORE").orEmpty()
    val releaseVersionCode = System.getenv("MEDPLAN_VERSION_CODE")?.toIntOrNull() ?: 1
    val releaseVersionName = System.getenv("MEDPLAN_VERSION_NAME")?.takeIf { it.isNotBlank() } ?: "1.0"

    defaultConfig {
        applicationId = "com.example.medplan"
        minSdk = 26
        targetSdk = 36
        versionCode = releaseVersionCode
        versionName = releaseVersionName
    }

    signingConfigs {
        if (releaseKeystore.isNotBlank()) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("MEDPLAN_KEYSTORE_PASSWORD").orEmpty()
                keyAlias = System.getenv("MEDPLAN_KEY_ALIAS").orEmpty()
                keyPassword = System.getenv("MEDPLAN_KEY_PASSWORD").orEmpty()
            }
        }
    }

    buildTypes {
        release {
            if (releaseKeystore.isNotBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2026.11.01")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.work:work-runtime-ktx:2.11.2")
}
