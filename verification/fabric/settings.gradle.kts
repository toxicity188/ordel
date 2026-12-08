pluginManagement {
    repositories { gradlePluginPortal(); maven("https://maven.fabricmc.net/") }
}
dependencyResolutionManagement {
    versionCatalogs { create("libs") { from(files("../../gradle/libs.versions.toml")) } }
}
rootProject.name = "ordel-fabric-smoke"
