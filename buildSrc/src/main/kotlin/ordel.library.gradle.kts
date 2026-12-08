plugins { id("ordel.java"); id("com.vanniktech.maven.publish") }
java { withJavadocJar(); withSourcesJar() }
tasks.withType<Jar>().configureEach { from(rootProject.file("LICENSE.md")) { into("META-INF") } }
base.archivesName.set("ordel-${project.name}")
mavenPublishing {
    configure(com.vanniktech.maven.publish.JavaLibrary(com.vanniktech.maven.publish.JavadocJar.None(), com.vanniktech.maven.publish.SourcesJar.None()))
    coordinates(project.group.toString(), "ordel-${project.name}", project.version.toString())
    publishToMavenCentral()
    if (providers.environmentVariable("ORG_GRADLE_PROJECT_signingInMemoryKey").isPresent) signAllPublications()
    pom {
        name.set("Ordel ${project.name}")
        description.set("Hierarchical Cloud commands and localized Adventure messages")
        url.set("https://github.com/toxicity188/ordel")
        licenses { license { name.set("MIT License"); url.set("https://opensource.org/licenses/MIT") } }
        developers { developer { id.set("toxicity188"); name.set("toxicity188") } }
        scm { url.set("https://github.com/toxicity188/ordel") }
    }
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.withXml {
        val dependencies = asElement().getElementsByTagName("dependency")
        for (index in 0 until dependencies.length) {
            val dependency = dependencies.item(index) as org.w3c.dom.Element
            val artifact = dependency.getElementsByTagName("artifactId").item(0).textContent
            val group = dependency.getElementsByTagName("groupId").item(0).textContent
            if (artifact in setOf("annotations", "paper-api", "velocity-api", "fabric-loader") || group == "net.fabricmc.fabric-api") {
                dependency.getElementsByTagName("scope").item(0).textContent = "provided"
            }
        }
    }
}
