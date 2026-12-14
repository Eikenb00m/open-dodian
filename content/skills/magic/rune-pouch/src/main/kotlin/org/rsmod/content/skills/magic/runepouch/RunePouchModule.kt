package org.rsmod.content.skills.magic.runepouch

import org.rsmod.api.death.PlayerDeathStorageHook
import org.rsmod.api.player.hook.PlayerObjTakeStoreHook
import org.rsmod.plugin.module.PluginModule

class RunePouchModule : PluginModule() {
    override fun bind() {
        addSetBinding<PlayerObjTakeStoreHook>(RunePouchTakeHook::class.java)
        addSetBinding<PlayerDeathStorageHook>(RunePouchDeath::class.java)
    }
}
