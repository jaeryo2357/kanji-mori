plugins {
    alias(libs.plugins.application) apply false
    alias(libs.plugins.library) apply false
    alias(libs.plugins.androidTest) apply false
    alias(libs.plugins.android) apply false
    alias(libs.plugins.jvm) apply false
    alias(libs.plugins.compose) apply false
    alias(libs.plugins.serialization) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.baseline) apply false
}

subprojects {
    if (path.startsWith(":feature:") || path == ":core:designsystem") {
        pluginManager.apply("com.android.library")
        pluginManager.apply("org.jetbrains.kotlin.android")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        apply(plugin = "kanji.feature")
    }
}
