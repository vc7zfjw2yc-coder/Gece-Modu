plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.alikiyak.gecemodu"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.alikiyak.gecemodu"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    // Sabit anahtar: her derlemede aynı imza -> güncelleme yaparken kaldırmaya gerek yok
    signingConfigs {
        create("sabit") {
            storeFile = file("gecemodu.jks")
            storePassword = "gecemodu123"
            keyAlias = "gecemodu"
            keyPassword = "gecemodu123"
        }
    }

    buildTypes {
        getByName("debug") { signingConfig = signingConfigs.getByName("sabit") }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("sabit")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}
