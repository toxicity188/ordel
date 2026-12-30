plugins {
    id("ordel.java")
    alias(libs.plugins.shadow)
}

dependencies {
    implementation(project(":bukkit"))
    compileOnly(libs.spigot)
}

sourceSets.main { java.srcDir("src/shared/java") }

tasks.processResources {
    val pluginVersion = project.version.toString()
    inputs.property("version", pluginVersion)
    filesMatching("plugin.yml") { expand("version" to pluginVersion) }
}

tasks.shadowJar {
    relocate("net.kyori", "ordeltest.privateapi.kyori")
    mergeServiceFiles()
    filesMatching("META-INF/services/**") { duplicatesStrategy = DuplicatesStrategy.INCLUDE }
}

tasks.assemble { dependsOn(tasks.shadowJar) }

tasks.register("runServer") {
    description = "Start the native Paper fixture with the shared run-paper cache."
    dependsOn(":paper-test-plugin:runServer")
}
