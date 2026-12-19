plugins {
    id("com.android.application") version "8.7.3"
    id("org.jetbrains.kotlin.android") version "2.1.0"
}

val releaseKeystorePath = System.getenv("GFN_KEYSTORE_PATH")
val releaseKeystorePassword = System.getenv("GFN_KEYSTORE_PASSWORD")
val releaseKeyAlias = System.getenv("GFN_KEY_ALIAS")
val releaseKeyPassword = System.getenv("GFN_KEY_PASSWORD")
val hasReleaseSigningConfig = listOf(
    releaseKeystorePath,
    releaseKeystorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all { !it.isNullOrBlank() }

android {
    namespace = "pl.xadix0wy.gfnqueue"
    compileSdk = 35

    defaultConfig {
        applicationId = "pl.xadix0wy.gfnqueue"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        if (hasReleaseSigningConfig) {
            create("release") {
                storeFile = file(releaseKeystorePath.orEmpty())
                storePassword = releaseKeystorePassword.orEmpty()
                keyAlias = releaseKeyAlias.orEmpty()
                keyPassword = releaseKeyPassword.orEmpty()
            }
        }
    }

    buildTypes {
        getByName("release") {
            if (signingConfigs.findByName("release") != null) {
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
}
