plugins { alias(libs.plugins.jvm) }
dependencies {
    api(project(":core:model"))
    api(libs.coroutines)
    testImplementation(libs.junit)
    testImplementation(libs.coroutinesTest)
    testImplementation(libs.turbine)
    testImplementation(project(":core:testing"))
}
