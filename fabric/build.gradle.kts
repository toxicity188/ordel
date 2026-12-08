plugins {
    id("ordel.library")
    alias(libs.plugins.loom)
    alias(libs.plugins.resource.fabric)
}
fabricModJson {
    id = "ordel"
    name = "Ordel"
    version = project.version.toString()
    environment = xyz.jpenilla.resourcefactory.fabric.Environment.ANY
    mitLicense()
    contact { sources = "https://github.com/toxicity188/ordel" }
    depends("minecraft", libs.minecraft.get().version!!)
    depends("java", ">=25")
    depends("fabricloader", ">=${libs.loader.get().version}")
    depends("fabric-command-api-v2", "*")
    depends("fabric-networking-api-v1", "*")
    depends("fabric-lifecycle-events-v1", "*")
}
dependencies {
    minecraft(libs.minecraft)
    implementation(libs.loader)
    implementation(fabricApi.module("fabric-lifecycle-events-v1", libs.versions.fabricApi.get()))
    implementation(fabricApi.module("fabric-networking-api-v1", libs.versions.fabricApi.get()))
    implementation(fabricApi.module("fabric-command-api-v2", libs.versions.fabricApi.get()))
    api(project(":core")); include(project(":core"))
    api(libs.cloud.fabric); include(libs.cloud.fabric)
    api(libs.adventure.fabric); include(libs.adventure.fabric)
    include(libs.lexel.core)
    include(libs.lexel.gaml)
    include(libs.cloud.extras)
    include(libs.gaml)
    include(libs.mocha.runtime)
    include(libs.mocha.parser)
    include(libs.mocha.lexer)
}
