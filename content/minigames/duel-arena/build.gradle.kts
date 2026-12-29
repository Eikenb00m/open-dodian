plugins {
    id("base-conventions")
    id("integration-test-suite")
}

dependencies {
    implementation(libs.rsprot.api)
    implementation(projects.api.db)
    implementation(projects.api.dbGateway)
    implementation(projects.api.scriptAdvanced)
    implementation(projects.content.other.consumables)
    integrationImplementation(libs.rsprot.api)
    integrationImplementation(projects.api.pluginCommons)
    integrationImplementation(projects.api.db)
    integrationImplementation(projects.api.dbGateway)
    integrationImplementation(projects.content.other.consumables)
}
