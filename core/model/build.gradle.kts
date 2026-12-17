plugins {
    alias(libs.plugins.jvm)
    alias(libs.plugins.serialization)
}
dependencies { api(libs.serialization) }
