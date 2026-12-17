plugins {
    alias(libs.plugins.androidTest)
    alias(libs.plugins.android)
    alias(libs.plugins.baseline)
}
android {
    namespace = "dev.kanjimori.benchmark"
    compileSdk = 36
    targetProjectPath = ":app"
    defaultConfig {
        minSdk = 28
        targetSdk = 35
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
baselineProfile { useConnectedDevices = true }
dependencies {
    implementation(libs.macro)
    implementation(libs.androidJunit)
    implementation(libs.uiautomator)
    implementation(libs.runner)
}
