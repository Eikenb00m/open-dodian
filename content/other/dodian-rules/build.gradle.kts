plugins {
    id("base-conventions")
    id("integration-test-suite")
}

dependencies {
    implementation(projects.api.death)
    implementation(projects.api.serverConfig)
    implementation(projects.api.pluginCommons)
    integrationImplementation(projects.api.death)
    integrationImplementation(projects.api.deathPlugin)
    integrationImplementation(projects.api.serverConfig)
    integrationImplementation(projects.api.pluginCommons)
}
