plugins { id("ordel.library") }
dependencies {
    api(project(":core")) {
        exclude(group = "com.mojang", module = "brigadier")
    }
    compileOnlyApi(libs.velocity)
    testImplementation(libs.velocity)
    testImplementation(libs.mockito)
}
