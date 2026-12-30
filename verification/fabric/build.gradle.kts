plugins {
    alias(libs.plugins.loom)
    alias(libs.plugins.resource.fabric)
}
version = "2.0.0"
fabricModJson {
    id = "ordel_smoke"
    name = "Ordel integration fixture"
    version = project.version.toString()
    environment = xyz.jpenilla.resourcefactory.fabric.Environment.SERVER
    entrypoints = listOf(mainEntrypoint("io.github.toxicity188.ordel.fixture.SmokeMod"))
    depends("ordel", project.version.toString())
    depends("minecraft", "~${libs.fabric.minecraft.get().version!!}")
    depends("java", ">=25")
}
repositories {
    maven { url = uri("../consumer/build/repository") }
    mavenCentral()
    maven("https://libraries.minecraft.net/") { content { includeGroup("com.mojang") } }
    maven("https://maven.fabricmc.net/")
    maven("https://repo.redlance.org/public")
}
java.toolchain.languageVersion.set(JavaLanguageVersion.of(25))
dependencies {
    minecraft(libs.minecraft)
    implementation(libs.loader)
    implementation(fabricApi.module("fabric-permission-api-v1", libs.versions.fabricApi.get()))
    implementation("io.github.toxicity188.ordel:ordel-fabric:2.0.0")
}
