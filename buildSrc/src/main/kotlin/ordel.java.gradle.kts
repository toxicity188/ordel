plugins { `java-library` }
group = "io.github.toxicity188.ordel"
version = providers.gradleProperty("project_version").get()
val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")
java.toolchain.languageVersion.set(JavaLanguageVersion.of(25))
tasks.withType<JavaCompile>().configureEach {
    options.release.set(if (project.name in setOf("core", "velocity")) 21 else 25)
    options.encoding = "UTF-8"
}
dependencies {
    compileOnlyApi(catalog.findLibrary("annotations").get())
    testImplementation(platform(catalog.findLibrary("junit").get()))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
tasks.test { useJUnitPlatform() }
