plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.sabtain.neonshapemerge"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sabtain.neonshapemerge"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
