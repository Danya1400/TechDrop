plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val persistentSigningValues = listOf(
    providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull,
    providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull,
    providers.environmentVariable("ANDROID_KEY_ALIAS").orNull,
    providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull
)
val persistentSigningConfigured = persistentSigningValues.all { !it.isNullOrBlank() }
if (persistentSigningValues.any { !it.isNullOrBlank() } && !persistentSigningConfigured) {
    error("All ANDROID_KEYSTORE_* signing environment variables must be configured together.")
}

android {
    namespace = "com.techdrop.phonedrop"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.techdrop.phonedrop"
        minSdk = 23
        targetSdk = 34
        versionCode = 2
        versionName = "1.1"
    }

    signingConfigs {
        if (persistentSigningConfigured) {
            create("persistent") {
                storeFile = file(persistentSigningValues[0]!!)
                storePassword = persistentSigningValues[1]
                keyAlias = persistentSigningValues[2]
                keyPassword = persistentSigningValues[3]
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (persistentSigningConfigured) {
                signingConfig = signingConfigs.getByName("persistent")
            }
        }
    }

    dependencies {
        implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
        implementation("com.google.firebase:firebase-auth")
        implementation("com.google.firebase:firebase-firestore")
        implementation("com.google.firebase:firebase-functions")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
