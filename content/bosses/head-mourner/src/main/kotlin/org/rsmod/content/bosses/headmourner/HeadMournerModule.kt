package org.rsmod.content.bosses.headmourner

import org.rsmod.api.combat.commons.npc.NpcAttackOverrideHook
import org.rsmod.plugin.module.PluginModule

class HeadMournerModule : PluginModule() {
    override fun bind() {
        addSetBinding<NpcAttackOverrideHook>(HeadMournerTrueDamageHook::class.java)
    }
}
