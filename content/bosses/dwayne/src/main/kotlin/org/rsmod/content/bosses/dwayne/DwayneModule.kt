package org.rsmod.content.bosses.dwayne

import org.rsmod.api.combat.commons.npc.NpcAttackOverrideHook
import org.rsmod.api.script.onEvent
import org.rsmod.game.entity.npc.NpcStateEvents
import org.rsmod.plugin.module.PluginModule
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class DwayneModule : PluginModule() {
    override fun bind() {
        addSetBinding<NpcAttackOverrideHook>(DwayneEnrageHook::class.java)
    }
}

class DwayneRespawnScript : PluginScript() {
    override fun ScriptContext.startup() {
        onEvent<NpcStateEvents.Respawn> {
            if (npc.isType(DwayneEnrage.NPC)) resetDwayneEnrage(npc)
        }
    }
}
