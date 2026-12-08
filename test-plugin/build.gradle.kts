plugins {
    id("ordel.java")
    alias(libs.plugins.shadow)
    alias(libs.plugins.resource.paper)
    alias(libs.plugins.run.paper)
}
dependencies {
    implementation(project(":bukkit"))
    compileOnly(libs.paper)
}
paperPluginYaml {
    name = "OrdelTest"
    main = "io.github.toxicity188.ordel.example.OrdelTest"
    version = project.version.toString()
    apiVersion = "26.3"
    for (path in listOf("help", "heal", "give", "reload", "world.help", "world.time")) {
        permissions.create("ordeltest.$path") { default = xyz.jpenilla.resourcefactory.bukkit.Permission.Default.OP }
    }
}
tasks.shadowJar {
    dependencies {
        exclude(dependency("net.kyori:.*:.*"))
        exclude(dependency("io.netty:.*:.*"))
    }
    mergeServiceFiles()
    filesMatching("META-INF/services/**") { duplicatesStrategy = DuplicatesStrategy.INCLUDE }
}
tasks.assemble { dependsOn(tasks.shadowJar) }
tasks.runServer {
    minecraftVersion("26.3")
    runDirectory.set(layout.projectDirectory.dir("run"))
    pluginJars.setFrom(tasks.shadowJar.flatMap { it.archiveFile })
    args("--host", "127.0.0.1")
}
