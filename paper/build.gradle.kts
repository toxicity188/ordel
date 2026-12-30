plugins { id("ordel.library") }

sourceSets.main { java.srcDir(rootProject.file("bukkit/src/shared/java")) }

dependencies {
    api(project(":core")) {
        exclude(group = "net.kyori")
        exclude(group = "io.netty")
    }
    // Command bindings do not use Paper's plugin library loader or Log4j.
    val excludeHostLibraries: ExternalModuleDependency.() -> Unit = {
        exclude(group = "org.apache.maven", module = "maven-resolver-provider")
        exclude(group = "org.apache.logging.log4j", module = "log4j-api")
    }
    compileOnly(libs.paper, excludeHostLibraries)
    testImplementation(libs.paper, excludeHostLibraries)
    testImplementation(libs.mockito)
}
