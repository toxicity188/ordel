plugins { id("ordel.library") }
dependencies {
    api(project(":core"))
    api(libs.adventure.bukkit)
    compileOnlyApi(libs.spigot)
    constraints { testImplementation(libs.guava) }
    testImplementation(libs.spigot)
    testImplementation(libs.brigadier)
    testImplementation(libs.mockito)
}
