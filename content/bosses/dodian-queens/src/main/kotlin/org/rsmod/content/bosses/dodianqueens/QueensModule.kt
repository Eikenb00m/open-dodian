package org.rsmod.content.bosses.dodianqueens

import org.rsmod.api.combat.commons.npc.NpcAttackStyleHook
import org.rsmod.api.death.NpcDeathKillHook
import org.rsmod.plugin.module.PluginModule

class QueensModule : PluginModule() {
    override fun bind() {
        addSetBinding<NpcAttackStyleHook>(QueenStyleHook::class.java)
        addSetBinding<NpcDeathKillHook>(QueenLootHook::class.java)
    }
}
