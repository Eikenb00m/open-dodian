plugins {
    id("base-conventions")
    id("integration-test-suite")
    id("game-cache-test-conventions")

}

dependencies {
    implementation(projects.api.combat.combatManager)
    implementation(projects.api.death)
    implementation(projects.api.invStorage)
    implementation(projects.api.invtx)
    implementation(projects.api.player)
    implementation(projects.api.registry)
    implementation(projects.api.script)
    implementation(projects.api.scriptAdvanced)
    implementation(projects.api.spells)
    implementation(projects.api.stats.xpmod)
    implementation(projects.content.skills.utils)
    integrationImplementation(projects.api.death)
}
