plugins { `kotlin-dsl` }
repositories { gradlePluginPortal(); mavenCentral() }
dependencies {
    constraints { implementation(libs.ant) }
    implementation(libs.publish.plugin)
    implementation(libs.licenser)
}
