package org.rsmod.content.bosses.keydungeon

import org.rsmod.api.combat.commons.npc.NpcAttackHook
import org.rsmod.plugin.module.PluginModule

class KeyDungeonModule : PluginModule() {
    override fun bind() {
        addSetBinding<NpcAttackHook>(KeyDungeonAttackHook::class.java)
    }
}
