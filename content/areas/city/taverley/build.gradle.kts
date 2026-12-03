plugins {
    id("base-conventions")
}

dependencies {
    implementation(projects.api.pluginCommons)
    implementation(projects.content.quest)
    implementation(projects.content.generic.genericLocs)
    implementation(projects.api.dropTable)
    implementation(projects.api.dropTablePlugin)
}
