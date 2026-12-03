package org.rsmod.content.areas.city.ardougne.npcs

import org.rsmod.api.script.onOpNpc3
import org.rsmod.content.skills.runecrafting.essence.teleportToRuneEssenceMine
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class WizardCromperty : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc3("npc.cromperty_pre_diary") { teleportToRuneEssenceMine(it.npc) }
    }
}
