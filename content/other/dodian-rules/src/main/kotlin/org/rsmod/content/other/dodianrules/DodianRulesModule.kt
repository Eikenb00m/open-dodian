package org.rsmod.content.other.dodianrules

import org.rsmod.api.death.PlayerDeathHook
import org.rsmod.plugin.module.PluginModule

public class DodianRulesModule : PluginModule() {
    override fun bind() {
        addSetBinding<PlayerDeathHook>(DodianDeathHook::class.java)
    }
}
