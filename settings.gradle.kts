pluginManagement {
    repositories {
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/")
    }
}
rootProject.name = "ordel"
include("core", "bukkit", "velocity", "fabric", "test-plugin")
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven("https://repo.redlance.org/public") { content { includeGroup("org.redlance.mochafloats") } }
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://maven.fabricmc.net/")
    }
}
