plugins { id("ordel.library") }
sourceSets.main { java.srcDir(rootProject.file("bukkit/src/shared/java")) }

dependencies {
    api(project(":core"))
    api(libs.adventure.bukkit)
    compileOnly(libs.spigot)
    testImplementation(libs.spigot)
    testImplementation(libs.mockito)
    testRuntimeOnly(libs.brigadier)
}
