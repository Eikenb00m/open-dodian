package org.rsmod.content.areas.city.taverley.locs

import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.miningLvl
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.content.skills.mining.scripts.Mining
import org.rsmod.content.skills.mining.scripts.Mining.Companion.pickaxeAnim
import org.rsmod.game.type.getInvObj
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class IceMountainRockslide : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(ROCKSLIDE) { investigate() }
        onOpLoc2(ROCKSLIDE) { mineThrough() }
    }

    private suspend fun ProtectedAccess.investigate() {
        arriveDelay()
        mes("A rockslide blocks the way. You could mine your way through it.")
    }

    private suspend fun ProtectedAccess.mineThrough() {
        arriveDelay()
        if (player.miningLvl < MINING_LEVEL) {
            mes("You need a Mining level of $MINING_LEVEL to mine your way through the rockslide.")
            return
        }
        val pickaxe = Mining.findPickaxe(player)
        if (pickaxe == null) {
            mes("You need a pickaxe to mine your way through the rockslide.")
            return
        }
        anim(RSCM.getReverseMapping(RSCMType.SEQ, getInvObj(pickaxe).pickaxeAnim.id))
        delay(MINE_CYCLES)
        resetAnim()
        mes("You mine your way through the rockslide.")
        telejump(destination())
    }

    private fun ProtectedAccess.destination(): CoordGrid =
        if (coords.x >= EAST_EDGE) {
            CoordGrid(WEST_X, coords.z.coerceIn(WEST_Z_RANGE), coords.level)
        } else {
            CoordGrid(EAST_X, coords.z.coerceIn(EAST_Z_RANGE), coords.level)
        }

    private companion object {
        const val ROCKSLIDE = "loc.herorockslide"
        const val MINING_LEVEL = 40
        const val MINE_CYCLES = 4
        const val EAST_EDGE = 2838
        const val EAST_X = 2840
        const val WEST_X = 2837
        val EAST_Z_RANGE = 3516..3518
        val WEST_Z_RANGE = 3517..3519
    }
}
