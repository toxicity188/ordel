plugins { `kotlin-dsl` }
repositories { gradlePluginPortal(); mavenCentral() }
dependencies {
    constraints {
        implementation(libs.ant)
        implementation(libs.codec)
    }
    implementation(libs.publish.plugin)
    implementation(libs.licenser)
}
