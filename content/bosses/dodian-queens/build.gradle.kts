plugins {
    id("base-conventions")
}

dependencies {
    implementation(projects.api.bosses)
    implementation(projects.api.combat.combatCommons)
    implementation(projects.api.death)
    implementation(projects.api.npc)
    implementation(projects.api.pluginCommons)
    implementation(projects.api.script)
    implementation(projects.content.drops)
    implementation(projects.engine.game)
}
