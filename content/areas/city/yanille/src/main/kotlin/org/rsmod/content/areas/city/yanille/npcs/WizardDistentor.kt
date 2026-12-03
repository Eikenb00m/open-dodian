package org.rsmod.content.areas.city.yanille.npcs

import org.rsmod.api.script.onOpNpc3
import org.rsmod.content.skills.runecrafting.essence.teleportToRuneEssenceMine
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class WizardDistentor : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc3("npc.guild_wizard") { teleportToRuneEssenceMine(it.npc) }
    }
}
