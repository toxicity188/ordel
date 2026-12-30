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
    depends("minecraft", "~${libs.fabric.minecraft.get().version!!}")
    depends("java", ">=25")
    depends("fabricloader", ">=${libs.loader.get().version}")
    depends("fabric-command-api-v2", "*")
    depends("fabric-permission-api-v1", "*")
    depends("fabric-networking-api-v1", "*")
    depends("fabric-lifecycle-events-v1", "*")
}
dependencies {
    minecraft(libs.fabric.minecraft)
    implementation(libs.loader)
    compileOnly(libs.fabric.permissions) { isTransitive = false }
    // Loom adds PermissionContextOwner to Minecraft types used by downstream Kotlin code.
    api(fabricApi.module("fabric-permission-api-v1", libs.versions.fabricApi.get()))
    implementation(fabricApi.module("fabric-lifecycle-events-v1", libs.versions.fabricApi.get()))
    implementation(fabricApi.module("fabric-networking-api-v1", libs.versions.fabricApi.get()))
    implementation(fabricApi.module("fabric-command-api-v2", libs.versions.fabricApi.get()))
    api(project(":core")); include(project(":core"))
    include(project(":engine"))
    api(libs.adventure.fabric); include(libs.adventure.fabric)
    include(libs.lexel.core)
    include(libs.lexel.gaml)
    include(libs.gaml)
    include(libs.mocha.runtime)
    include(libs.mocha.parser)
    include(libs.mocha.lexer)
}
