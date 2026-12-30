plugins { id("ordel.library") }

dependencies {
    api(project(":core")) {
        exclude(group = "net.kyori")
        exclude(group = "io.netty")
    }
    compileOnly(libs.paper)
    testImplementation(libs.paper)
    testImplementation(libs.mockito)
}
