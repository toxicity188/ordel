pluginManagement {
    repositories {
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/")
    }
}
rootProject.name = "ordel"
include("engine", "core", "bukkit", "paper", "velocity", "fabric", "test-plugin")
include("paper-test-plugin")
project(":paper-test-plugin").projectDir = file("verification/paper")
include("velocity-smoke")
project(":velocity-smoke").projectDir = file("verification/velocity")
dependencyResolutionManagement {
    @Suppress("UnstableApiUsage")
    repositories {
        mavenCentral()
        maven("https://libraries.minecraft.net/") { content { includeGroup("com.mojang") } }
        maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/") { content { includeGroup("org.spigotmc") } }
        maven("https://repo.redlance.org/public") { content { includeGroup("org.redlance.mochafloats") } }
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://maven.fabricmc.net/")
    }
}
