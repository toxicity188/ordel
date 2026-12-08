plugins { application }

val stagedRepository = layout.buildDirectory.dir("repository")
val stageArtifacts by tasks.registering(Sync::class) {
    into(stagedRepository)
    for (module in listOf("core", "bukkit", "velocity", "fabric")) {
        val artifact = "ordel-$module"
        val version = providers.gradleProperty("ordelVersion").getOrElse("1.0.0")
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
    maven("https://repo.redlance.org/public")
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://maven.fabricmc.net/")
}
val fabricConsumer by configurations.creating
dependencies {
    val version = providers.gradleProperty("ordelVersion").getOrElse("1.0.0")
    implementation("io.github.toxicity188.ordel:ordel-core:$version")
    fabricConsumer("io.github.toxicity188.ordel:ordel-fabric:$version")
}
java.toolchain.languageVersion.set(JavaLanguageVersion.of(25))
application.mainClass.set("Consumer")
tasks.register("verifyFabric") {
    val artifacts = fabricConsumer.elements
    inputs.files(fabricConsumer)
    doLast { check(artifacts.get().any { it.asFile.name.startsWith("ordel-fabric-") }) }
}
