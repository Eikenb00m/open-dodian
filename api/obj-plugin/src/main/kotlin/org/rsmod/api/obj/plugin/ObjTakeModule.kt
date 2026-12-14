package org.rsmod.api.obj.plugin

import org.rsmod.api.player.hook.PlayerObjTakeStoreHook
import org.rsmod.plugin.module.PluginModule

public class ObjTakeModule : PluginModule() {
    override fun bind() {
        addSetBinding<PlayerObjTakeStoreHook>(AmmoTakeHook::class.java)
    }
}
