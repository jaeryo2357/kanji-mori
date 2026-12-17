pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "KanjiMori"
include(":app")
include(":core:model", ":core:domain", ":core:data", ":core:designsystem", ":core:testing")
include(":feature:home", ":feature:study", ":feature:quiz", ":feature:dictionary", ":feature:statistics")
include(":benchmark")
