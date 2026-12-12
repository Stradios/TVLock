plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// When these are set (the GitHub build sets them from repository secrets), the APK is signed
// with your own key. Updates installed over an older version need the same key every time.
val keystorePath: String? = System.getenv("KEYSTORE_PATH")
val keystorePassword: String? = System.getenv("KEYSTORE_PASSWORD")
val hasReleaseKey = !keystorePath.isNullOrEmpty() && !keystorePassword.isNullOrEmpty()

android {
    namespace = "com.tvlock.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.tvlock.app"
        minSdk = 23
        targetSdk = 34
        versionCode = 3
        versionName = "1.2"
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("tvlock") {
                storeFile = file(keystorePath!!)
                storePassword = keystorePassword
                keyAlias = "tvlock"
                keyPassword = keystorePassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (hasReleaseKey) {
                signingConfigs.getByName("tvlock")
            } else {
                // Local builds without your key: signed with the standard debug key.
                signingConfigs.getByName("debug")
            }
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    // Draws the QR code for the Ko-fi link.
    implementation("com.google.zxing:core:3.5.3")
}
