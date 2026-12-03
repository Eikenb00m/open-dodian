package org.rsmod.content.bosses.dodianspecials

import org.rsmod.api.combat.commons.npc.NpcAttackHook
import org.rsmod.api.script.onEvent
import org.rsmod.game.entity.npc.NpcStateEvents
import org.rsmod.plugin.module.PluginModule
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class DodianSpecialsModule : PluginModule() {
    override fun bind() {
        addSetBinding<NpcAttackHook>(DodianSpecialsHook::class.java)
    }
}

class DodianSpecialsRespawnScript : PluginScript() {
    private val boosted: Set<String> by lazy {
        DodianSpecials.ALL.filter { it.boost != null }
            .map { it.npc }
            .toSet()
    }

    override fun ScriptContext.startup() {
        onEvent<NpcStateEvents.Respawn> {
            if (boosted.any { npc.isType(it) }) {
                npc.attackLvl = npc.baseAttackLvl
                npc.strengthLvl = npc.baseStrengthLvl
                npc.defenceLvl = npc.baseDefenceLvl
                npc.rangedLvl = npc.baseRangedLvl
                npc.magicLvl = npc.baseMagicLvl
            }
        }
    }
}
