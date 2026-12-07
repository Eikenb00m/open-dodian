package org.rsmod.content.areas.city.taverley.locs

import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpLoc1
import org.rsmod.content.generic.locs.passage.WallDoorPass
import org.rsmod.content.other.dodiankeys.DodianKeys
import org.rsmod.content.other.dodiankeys.holdsKey
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class TaverleyDungeonCrystalGate @Inject constructor(private val doors: WallDoorPass) :
    PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(GATE) { passThrough(it.loc) }
    }

    private suspend fun ProtectedAccess.passThrough(gate: BoundLocInfo) {
        if (!player.holdsKey(DodianKeys.CRYSTAL)) {
            mes("You need the crystal key to enter")
            mes("The crystal key is made from 2 crystal pieces")
            return
        }
        val dest = doors.destination(this, gate)
        arriveDelay()
        telejump(dest)
    }

    private companion object {
        const val GATE = "loc.deepdungeondoor"
    }
}
