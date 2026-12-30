plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Release signing comes from environment variables so that no keystore or
// password ever lives in this repository. When they are not set (normal local
// debug builds, forks), the debug build type is untouched and a release build
// is simply left unsigned.
val releaseKeystorePath: String? = System.getenv("KEYSTORE_FILE")?.trim()?.takeIf { it.isNotEmpty() }
val releaseKeystorePassword: String? = System.getenv("KEYSTORE_PASSWORD")?.takeIf { it.isNotEmpty() }
val releaseKeyAlias: String? = System.getenv("KEY_ALIAS")?.trim()?.takeIf { it.isNotEmpty() }
val releaseKeyPassword: String? = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotEmpty() } ?: releaseKeystorePassword
val hasReleaseSigning: Boolean =
    releaseKeystorePath != null && releaseKeystorePassword != null && releaseKeyAlias != null

android {
    namespace = "com.amirkhorasani.triptreasurer"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.amirkhorasani.triptreasurer"
        minSdk = 24
        targetSdk = 34
        versionCode = 6
        versionName = "1.2.2"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                val keystore = file(releaseKeystorePath!!)
                require(keystore.exists()) { "KEYSTORE_FILE does not exist: ${keystore.absolutePath}" }
                storeFile = keystore
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                storeType = "PKCS12"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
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
        viewBinding = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
}
