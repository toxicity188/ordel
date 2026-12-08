plugins { id("ordel.library") }
dependencies {
    api(project(":core"))
    api(libs.cloud.paper)
    compileOnly(libs.paper)
    testImplementation(libs.paper)
    testImplementation(libs.mockito)
}
