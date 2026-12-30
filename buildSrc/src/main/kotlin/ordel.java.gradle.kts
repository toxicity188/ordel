plugins {
    `java-library`
    id("dev.yumi.gradle.licenser")
}
group = "io.github.toxicity188.ordel"
version = providers.gradleProperty("project_version").get()
license {
    rule(rootProject.file("LICENSE_HEADER"))
    include("**/*.java")
}
val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")
java.toolchain.languageVersion.set(JavaLanguageVersion.of(25))
// Resolve host APIs with the compiler's JVM while keeping the published bytecode at Java 21.
if (project.name in setOf("paper", "paper-test-plugin", "bukkit", "test-plugin")) {
    configurations.matching { it.name in setOf("compileClasspath", "testCompileClasspath", "testRuntimeClasspath") }
        .configureEach {
            attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
            resolutionStrategy.cacheDynamicVersionsFor(0, "seconds")
            resolutionStrategy.cacheChangingModulesFor(0, "seconds")
        }
}
tasks.withType<JavaCompile>().configureEach {
    options.release.set(if (project.name in setOf("fabric", "velocity", "velocity-smoke")) 25 else 21)
    options.encoding = "UTF-8"
}
dependencies {
    compileOnlyApi(catalog.findLibrary("annotations").get())
    testImplementation(platform(catalog.findLibrary("junit").get()))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
tasks.test { useJUnitPlatform() }
