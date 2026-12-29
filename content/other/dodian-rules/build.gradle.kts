plugins {
    id("base-conventions")
    id("integration-test-suite")
}

dependencies {
    implementation(projects.api.death)
    implementation(projects.api.serverConfig)
    integrationImplementation(projects.api.death)
    integrationImplementation(projects.api.areaChecker)
    integrationImplementation(projects.api.deathPlugin)
    integrationImplementation(projects.api.mechanics.burn)
    integrationImplementation(projects.api.serverConfig)
    integrationImplementation(projects.api.pluginCommons)
}
