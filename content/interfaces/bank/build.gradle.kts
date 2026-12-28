plugins {
    id("base-conventions")
    id("integration-test-suite")
    id("game-cache-test-conventions")
}

dependencies {
    implementation(projects.api.pluginCommons)
    testImplementation(projects.api.invStorage)
    integrationImplementation(projects.api.pluginCommons)
    integrationImplementation(projects.api.combat.combatWeapon)
}
