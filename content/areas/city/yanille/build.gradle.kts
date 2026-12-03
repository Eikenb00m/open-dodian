plugins {
    id("base-conventions")
}

dependencies {
    implementation(projects.api.pluginCommons)
    implementation(projects.api.repo)
    implementation(projects.content.generic.genericLocs)
    implementation(projects.content.other.dodianKeys)
    implementation(projects.content.skills.runecrafting)
}
