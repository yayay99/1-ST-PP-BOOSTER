plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.stpp.booster"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.stpp.booster"
        minSdk = 29
        targetSdk = 35
        versionCode = 7
        versionName = "0.1.6"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
