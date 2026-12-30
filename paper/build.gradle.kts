plugins { id("ordel.library") }

sourceSets.main { java.srcDir(rootProject.file("bukkit/src/shared/java")) }

dependencies {
    api(project(":core")) {
        exclude(group = "net.kyori")
        exclude(group = "io.netty")
    }
    compileOnly(libs.paper)
    testImplementation(libs.paper)
    testImplementation(libs.mockito)
}
