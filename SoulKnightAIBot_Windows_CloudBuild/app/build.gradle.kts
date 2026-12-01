plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "tw.soulknight.aibot"
    compileSdk = 36
    defaultConfig {
        applicationId = "tw.soulknight.aibot"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }
}
