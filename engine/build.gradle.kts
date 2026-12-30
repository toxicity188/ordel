plugins { id("ordel.library") }
dependencies {
    compileOnlyApi(libs.brigadier)
    testImplementation(libs.brigadier)
}
