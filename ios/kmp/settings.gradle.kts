// The iPhone app: the Android sources (../../app) compiled for iOS over a small compatibility layer.
val fast = listOf("https://maven-central.storage-download.googleapis.com/maven2", "https://cache-redirector.jetbrains.com/repo1.maven.org/maven2")
pluginManagement { repositories { google(); maven("https://maven-central.storage-download.googleapis.com/maven2"); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); fast.forEach { maven(it) }; mavenCentral() } }
rootProject.name = "ZujajIos"
include(":shared", ":appkit", ":widgetkit")
