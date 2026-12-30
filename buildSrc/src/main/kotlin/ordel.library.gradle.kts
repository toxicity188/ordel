plugins { id("ordel.java"); id("com.vanniktech.maven.publish") }
java { withJavadocJar(); withSourcesJar() }
tasks.withType<Jar>().configureEach { from(rootProject.file("LICENSE.md")) { into("META-INF") } }
base.archivesName.set("ordel-${project.name}")

val repositoryUrl = "https://github.com/toxicity188/ordel"
if (providers.gradleProperty("release").map(String::toBooleanStrict).getOrElse(false)) {
    mavenPublishing.publishToMavenCentral()
    mavenPublishing.signAllPublications()
    publishing.repositories.maven {
        name = "GitHubPackages"
        url = uri("https://maven.pkg.github.com/toxicity188/ordel")
        credentials {
            username = providers.environmentVariable("GITHUB_ACTOR").orNull
            password = providers.environmentVariable("GITHUB_TOKEN").orNull
        }
    }
}

mavenPublishing {
    configure(com.vanniktech.maven.publish.JavaLibrary(com.vanniktech.maven.publish.JavadocJar.None(), com.vanniktech.maven.publish.SourcesJar.None()))
    coordinates(project.group.toString(), "ordel-${project.name}", project.version.toString())
    pom {
        name.set("Ordel ${project.name}")
        description.set("Brigadier commands and localized Adventure messages")
        inceptionYear.set("2026")
        url.set(repositoryUrl)
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/license/mit")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("toxicity188")
                name.set("toxicity188")
                url.set("https://github.com/toxicity188")
            }
        }
        scm {
            url.set(repositoryUrl)
            connection.set("scm:git:$repositoryUrl.git")
            developerConnection.set("scm:git:ssh://git@github.com/toxicity188/ordel.git")
        }
    }
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.withXml {
        val dependencies = asElement().getElementsByTagName("dependency")
        for (index in 0 until dependencies.length) {
            val dependency = dependencies.item(index) as org.w3c.dom.Element
            val artifact = dependency.getElementsByTagName("artifactId").item(0).textContent
            val group = dependency.getElementsByTagName("groupId").item(0).textContent
            if (artifact in setOf("annotations", "brigadier", "spigot-api", "paper-api", "velocity-api", "fabric-loader") || group == "net.fabricmc.fabric-api") {
                dependency.getElementsByTagName("scope").item(0).textContent = "provided"
            }
        }
    }
}
