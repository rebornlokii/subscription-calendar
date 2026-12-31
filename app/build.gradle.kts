plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// CI enables ABI split APKs (arm64-v8a + armeabi-v7a), like Meloa's PR build.
// Local builds keep one universal APK unless the property is set to true.
val enableAbiSplits = providers.gradleProperty("sc.enableAbiSplits")
    .getOrElse("false")
    .toBoolean()

android {
    namespace = "org.example.subscriptioncalendar"
    // 37.1: required by the vendored :glass module (Compose 1.13 era APIs).
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "org.example.subscriptioncalendar"
        minSdk = 34 // The AGSL glass engine requires Android 14 (API 34).
        targetSdk = 37
        versionCode = (project.findProperty("APP_VERSION_CODE") as? String)?.toIntOrNull() ?: 13
        versionName = (project.findProperty("APP_VERSION_NAME") as? String)?.takeIf { it.isNotBlank() } ?: "2.0.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // Signed with the debug key so release builds install locally; swap for a real key before distributing.
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    splits {
        abi {
            isEnable = enableAbiSplits
            reset()
            if (enableAbiSplits) {
                include("arm64-v8a", "armeabi-v7a")
                isUniversalApk = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlin {
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
            // ModalBottomSheet, DatePicker and a few other Material 3 APIs are
            // still marked @ExperimentalMaterial3Api; the app opts into them
            // at the module level rather than annotating each composable.
            freeCompilerArgs.add("-opt-in=androidx.compose.material3.ExperimentalMaterial3Api")
            freeCompilerArgs.add("-opt-in=androidx.compose.foundation.ExperimentalFoundationApi")
        }
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // The Liquid Glass rendering engine (vendored, MIT).
    implementation(project(":glass"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(libs.junit)
    debugImplementation(libs.androidx.ui.test.manifest)
}
