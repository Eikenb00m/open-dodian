plugins {
    id("base-conventions")
}

dependencies {
    implementation(projects.api.pluginCommons)
    implementation(projects.content.quest)
    implementation(projects.content.generic.genericLocs)
    implementation(projects.content.other.dodianKeys)
    implementation(projects.content.skills.mining)
    implementation(projects.api.dropTable)
    implementation(projects.api.dropTablePlugin)
}
