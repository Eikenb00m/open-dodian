package org.rsmod.content.areas.misc.wizards_tower

import org.rsmod.api.script.onOpLoc1
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class MagicTowerPortals : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1("loc.wiztowerportal") { mes(DISABLED) }
        onOpLoc1("loc.darkwizportal") { mes(DISABLED) }
        onOpLoc1("loc.thormacportal") { mes(DISABLED) }
    }

    private companion object {
        const val DISABLED = "The portal doesn't seem to be working right now."
    }
}
