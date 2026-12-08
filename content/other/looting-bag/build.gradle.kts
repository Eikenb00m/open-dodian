plugins {
    id("base-conventions")
    id("integration-test-suite")
}

dependencies {
    implementation(projects.api.areaChecker)
    implementation(projects.api.market)
    implementation(projects.api.pluginCommons)
    implementation(projects.content.interfaces.settings)
    implementation(projects.content.interfaces.bank)
    integrationImplementation(projects.api.market)
    integrationImplementation(projects.api.pluginCommons)
    integrationImplementation(projects.content.interfaces.settings)
    integrationImplementation(projects.content.interfaces.bank)
}
