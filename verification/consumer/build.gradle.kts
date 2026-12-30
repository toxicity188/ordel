plugins { application }

val stagedRepository = layout.buildDirectory.dir("repository")
val stageArtifacts by tasks.registering(Sync::class) {
    into(stagedRepository)
    for (module in listOf("engine", "core", "bukkit", "paper", "velocity", "fabric")) {
        val artifact = "ordel-$module"
        val version = providers.gradleProperty("ordelVersion").getOrElse("2.0.0")
        val output = file("../../$module/build")
        into("io/github/toxicity188/ordel/$artifact/$version") {
            from(output.resolve("libs")) { include("$artifact-$version*.jar") }
            from(output.resolve("publications/maven/module.json")) { rename { "$artifact-$version.module" } }
            from(output.resolve("publications/maven/pom-default.xml")) { rename { "$artifact-$version.pom" } }
        }
    }
}
repositories {
    maven {
        url = uri(stagedRepository)
        if (providers.gradleProperty("pomOnly").isPresent) metadataSources {
            mavenPom()
            ignoreGradleMetadataRedirection()
        }
    }
    mavenCentral()
    maven("https://libraries.minecraft.net/") { content { includeGroup("com.mojang") } }
    maven("https://repo.redlance.org/public")
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://maven.fabricmc.net/")
}
val fabricConsumer = configurations.create("fabricConsumer")
val paperConsumer = configurations.create("paperConsumer") {
    attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
}
dependencies {
    val version = providers.gradleProperty("ordelVersion").getOrElse("2.0.0")
    implementation("com.mojang:brigadier:1.3.10")
    implementation("io.github.toxicity188.ordel:ordel-core:$version")
    fabricConsumer("io.github.toxicity188.ordel:ordel-fabric:$version")
    paperConsumer("io.github.toxicity188.ordel:ordel-paper:$version")
}
java.toolchain.languageVersion.set(JavaLanguageVersion.of(21))
application.mainClass.set("Consumer")
val verifyPaper = tasks.register("verifyPaper") {
    val artifacts = paperConsumer.elements
    inputs.files(paperConsumer)
    doLast {
        val files = artifacts.get().map { it.asFile.name }
        check(files.any { it.startsWith("ordel-paper-") })
        check(files.any { it.startsWith("lexel-core-") })
        val unwanted = listOf("ordel-bukkit", "adventure-", "spigot-api", "paper-api", "netty-", "brigadier-")
        check(files.none { file -> unwanted.any { file.startsWith(it) } }) { files }
    }
}
tasks.named("run") { dependsOn(verifyPaper) }
tasks.register("verifyFabric") {
    val artifacts = fabricConsumer.elements
    inputs.files(fabricConsumer)
    doLast { check(artifacts.get().any { it.asFile.name.startsWith("ordel-fabric-") }) }
}
