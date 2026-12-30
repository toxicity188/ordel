plugins { id("ordel.library") }

val adventure4Runtime = configurations.create("adventure4Runtime") {
    isCanBeConsumed = false
    extendsFrom(configurations.testImplementation.get(), configurations.testRuntimeOnly.get())
    attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
}

dependencies {
    api(project(":engine"))
    api(libs.lexel.core)
    implementation(libs.lexel.gaml)
    testImplementation(libs.brigadier)
    adventure4Runtime(enforcedPlatform(libs.adventure.legacy))
}

// Run the same compiled code against the Adventure version hosted by Paper 1.21.4.
val testAdventure4 = tasks.register<Test>("testAdventure4") {
    description = "Run core tests with Java 21 and Paper 1.21.4's Adventure version."
    group = "verification"
    useJUnitPlatform()
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().output + sourceSets.main.get().output + adventure4Runtime
}
tasks.check { dependsOn(testAdventure4) }
