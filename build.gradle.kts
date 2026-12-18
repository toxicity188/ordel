plugins {
    base
    id("dev.yumi.gradle.licenser")
}

group = "io.github.toxicity188.ordel"
version = providers.gradleProperty("project_version").get()

license {
    rule(file("LICENSE_HEADER"))
    registerTasks("verification", fileTree("verification") {
        include("consumer/src/**/*.java", "fabric/src/**/*.java")
    })
}
