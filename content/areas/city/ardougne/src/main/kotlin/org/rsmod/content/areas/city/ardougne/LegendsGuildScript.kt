package org.rsmod.content.areas.city.ardougne

import jakarta.inject.Inject
import org.rsmod.api.script.onOpLoc1
import org.rsmod.content.generic.locs.passage.WallDoorPass
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class LegendsGuildScript @Inject constructor(private val doors: WallDoorPass) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1("loc.legendsguildgatel") {
            doors.pass(
                this,
                it.loc,
                "loc.legendsguildgateopen_l",
                WallDoorPass.GATE_SOUND,
                partner = "loc.legendsguildgater",
            )
        }
        onOpLoc1("loc.legendsguildgater") {
            doors.pass(this, it.loc, "loc.legendsguildgateopen_r", WallDoorPass.GATE_SOUND)
        }
        onOpLoc1("loc.legendsguilddoorl") {
            doors.pass(
                this,
                it.loc,
                "loc.legendsguilddooropen_l",
                partner = "loc.legendsguilddoorr",
            )
        }
        onOpLoc1("loc.legendsguilddoorr") {
            doors.pass(this, it.loc, "loc.legendsguilddooropen_r")
        }
    }
}
