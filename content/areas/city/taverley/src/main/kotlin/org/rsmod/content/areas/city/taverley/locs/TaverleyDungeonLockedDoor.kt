package org.rsmod.content.areas.city.taverley.locs

import jakarta.inject.Inject
import org.rsmod.api.script.onOpLoc1
import org.rsmod.content.generic.locs.doors.DoubleDoorScript
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class TaverleyDungeonLockedDoor @Inject constructor(private val doors: DoubleDoorScript) :
    PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1("loc.castledoubledoorl") {
            if (it.loc.isSealed()) mes(LOCKED) else with(doors) { openLeftDoor(it.loc, it.type) }
        }
        onOpLoc1("loc.castledoubledoorr") {
            if (it.loc.isSealed()) mes(LOCKED) else with(doors) { openRightDoor(it.loc, it.type) }
        }
    }

    private fun BoundLocInfo.isSealed(): Boolean = coords in SEALED_DOORS

    private companion object {
        const val LOCKED = "This door is locked."
        val SEALED_DOORS = setOf(CoordGrid(2907, 9698, 0), CoordGrid(2908, 9698, 0))
    }
}
