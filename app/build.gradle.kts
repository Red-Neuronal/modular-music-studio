plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.nehuronal.modularmusicstudio"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.nehuronal.modularmusicstudio"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.9.0"
    }
}
dependencies { implementation("androidx.documentfile:documentfile:1.0.1") }
