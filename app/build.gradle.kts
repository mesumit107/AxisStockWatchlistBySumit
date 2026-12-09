plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.axis.watchlist"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.axis.watchlist"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.11"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // Core & Lifecycle
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx-android:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose-android:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose-android:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4")

    // Jetpack Compose
    implementation("androidx.compose.ui:ui-android:1.9.4")
    implementation("androidx.compose.ui:ui-graphics-android:1.9.4")
    implementation("androidx.compose.ui:ui-tooling-preview-android:1.9.4")
    implementation("androidx.compose.foundation:foundation-android:1.9.4")
    implementation("androidx.compose.foundation:foundation-layout-android:1.9.4")
    implementation("androidx.compose.animation:animation-android:1.9.4")
    implementation("androidx.compose.animation:animation-core-android:1.9.4")
    implementation("androidx.compose.runtime:runtime-android:1.9.4")
    implementation("androidx.compose.runtime:runtime-saveable-android:1.9.4")
    implementation("androidx.compose.material3:material3-android:1.3.1")
    implementation("androidx.compose.material:material-icons-core-android:1.7.8")

    // Kotlin Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Networking & WebSocket (OkHttp + Gson)
    implementation("com.squareup.okhttp3:okhttp:3.14.9")
    implementation("com.google.code.gson:gson:2.10.1")

    // Dependency Injection annotations (JSR-330)
    implementation("javax.inject:javax.inject:1")

    // Unit Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test-jvm:1.8.1")

    debugImplementation("androidx.compose.ui:ui-tooling-android:1.9.4")
}