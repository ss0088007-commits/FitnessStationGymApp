plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.fitnessstation.gym"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.fitnessstation.gym"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
Kotlin
dependencies {
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
}
