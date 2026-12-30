plugins {
    id("ordel.java")
    alias(libs.plugins.shadow)
    alias(libs.plugins.run.paper)
}

dependencies {
    implementation(project(":paper"))
    compileOnly(libs.paper) {
        exclude(group = "org.apache.maven", module = "maven-resolver-provider")
        exclude(group = "org.apache.logging.log4j", module = "log4j-api")
    }
}

sourceSets.main {
    java.srcDir(rootProject.file("test-plugin/src/shared/java"))
    resources.srcDir(rootProject.file("test-plugin/src/main/resources"))
}

tasks.processResources {
    val pluginVersion = project.version.toString()
    inputs.property("version", pluginVersion)
    filesMatching("plugin.yml") { expand("version" to pluginVersion) }
}

tasks.assemble { dependsOn(tasks.shadowJar) }

val paperVersion = providers.gradleProperty("paperVersion").getOrElse(libs.minecraft.get().version!!)
tasks.runServer {
    jvmArgs("-XX:ActiveProcessorCount=3", "-Xmx1200m")
    if (paperVersion.startsWith("1.")) {
        javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    }
    minecraftVersion(paperVersion)
    runDirectory.set(rootProject.layout.projectDirectory.dir("test-plugin/run/$paperVersion"))
    args("--host", "127.0.0.1")
}
