plugins {
    id("ordel.java")
    alias(libs.plugins.shadow)
}

dependencies {
    implementation(project(":velocity"))
    compileOnly(libs.velocity)
}

tasks.shadowJar {
    archiveFileName.set("velocity-smoke-all.jar")
    dependencies { exclude(dependency("net.kyori:.*:.*")) }
}

tasks.assemble { dependsOn(tasks.shadowJar) }
