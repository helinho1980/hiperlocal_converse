plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.hiperlocal"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.hiperlocal"
        minSdk = 31
        targetSdk = 34
        versionCode = 1
        versionName = "0.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Confira se há versão mais recente em developers.google.com/nearby
    implementation("com.google.android.gms:play-services-nearby:19.3.0")
}