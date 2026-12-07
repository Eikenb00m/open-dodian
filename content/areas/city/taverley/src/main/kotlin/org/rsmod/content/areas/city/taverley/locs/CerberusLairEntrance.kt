package org.rsmod.content.areas.city.taverley.locs

import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpLoc1
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class CerberusLairEntrance : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1("loc.hellhound_cave_entrance_a_01") { closed() }
        onOpLoc1("loc.hellhound_cave_entrance_b_02") { closed() }
        onOpLoc1("loc.hellhound_cave_entrance_c_03") { closed() }
    }

    private fun ProtectedAccess.closed() {
        mes("It looks scary in there, you better stay out for now.")
    }
}
