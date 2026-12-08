plugins { id("ordel.library") }
dependencies {
    api(libs.cloud.core)
    api(libs.lexel.core)
    implementation(libs.lexel.gaml)
    implementation(libs.cloud.extras)
}
