plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.wnormcor.fthangouts"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.wnormcor.fthangouts"
        // Android 12: the first version with PhoneNumberUtils.areSamePhoneNumber (see Db.kt).
        minSdk = 31
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// No external libraries on purpose: the subject forbids them.
