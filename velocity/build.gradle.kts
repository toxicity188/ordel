plugins { id("ordel.library") }
dependencies {
    api(project(":core"))
    api(libs.cloud.velocity)
    compileOnly(libs.velocity)
    testImplementation(libs.velocity)
    testImplementation(libs.mockito)
}
