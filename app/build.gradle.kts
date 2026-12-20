plugins {
    alias(libs.plugins.application)
    alias(libs.plugins.android)
    alias(libs.plugins.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.baseline)
}
val updateBuild = providers.environmentVariable("KANJI_UPDATE").orNull == "true"
android {
    namespace = "dev.kanjimori"
    compileSdk = 36
    defaultConfig {
        applicationId = "dev.kanjimori"
        minSdk = 26
        targetSdk = 35
        versionCode = if (updateBuild) providers.environmentVariable("GITHUB_RUN_NUMBER").get().toInt() else 1
        versionName = "0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        debug {
            applicationIdSuffix = when {
                updateBuild -> ".personal"
                System.getenv("GITHUB_ACTIONS") == "true" -> ".preview"
                else -> ".quiz"
            }
            if (updateBuild) {
                versionNameSuffix = "-personal"
                signingConfig = null // Signed separately after tests. Never use the runner's debug key.
            }
        }
        release { isMinifyEnabled = false }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    listOf("home","study","quiz","dictionary","statistics").forEach {
        implementation(project(":feature:$it"))
    }
    implementation(platform(libs.bom))
    implementation(libs.material)
    implementation(libs.icons)
    implementation(libs.activity)
    implementation(libs.nav)
    implementation(libs.lifecycleCompose)
    implementation(libs.viewmodel)
    implementation(libs.hilt)
    ksp(libs.hiltCompiler)
    implementation(libs.profile)
    baselineProfile(project(":benchmark"))
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.bom))
    androidTestImplementation(libs.androidJunit)
    androidTestImplementation(libs.runner)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
