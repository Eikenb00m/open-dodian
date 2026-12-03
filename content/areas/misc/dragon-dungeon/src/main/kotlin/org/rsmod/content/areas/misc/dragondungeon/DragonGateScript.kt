package org.rsmod.content.areas.misc.dragondungeon

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.script.onOpLoc1
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class DragonGateScript @Inject constructor(private val locRepo: LocRepository) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(LEFT_LEAF) { passGate(it.loc) }
        onOpLoc1(RIGHT_LEAF) { passGate(it.loc) }
    }

    private suspend fun ProtectedAccess.passGate(gate: BoundLocInfo) {
        val entering = coords.x < GATE_X
        val start = CoordGrid(if (entering) GATE_X - 1 else GATE_X, gate.coords.z, gate.coords.level)
        val dest = CoordGrid(if (entering) GATE_X else GATE_X - 1, gate.coords.z, gate.coords.level)
        if (coords != start) {
            walk(start)
            delay(APPROACH_TICKS)
            if (coords != start) return
        }
        if (entering && !payToll()) return
        for (leaf in leaves()) {
            locRepo.del(leaf, OPEN_CYCLES)
        }
        soundSynth(GATE_SOUND)
        playerWalk(dest)
    }

    private suspend fun ProtectedAccess.payToll(): Boolean {
        if (!DragonGateToll.canPay(player)) {
            mes("You need to have ${DragonGateToll.BONES_REQUIRED} dragon bones to sacrifice!")
            return false
        }
        var sacrifice = false
        startDialogue {
            sacrifice = choice2("Sacrifice ${DragonGateToll.BONES_REQUIRED} dragon bones", true, "Stay here", false)
        }
        if (!sacrifice) return false
        if (!DragonGateToll.pay(player)) {
            mes("You need to have ${DragonGateToll.BONES_REQUIRED} dragon bones to sacrifice!")
            return false
        }
        mes("You sacrifice ${DragonGateToll.BONES_REQUIRED} dragon bones!")
        return true
    }

    private fun leaves() =
        GATE_Z.flatMap { z ->
            locRepo.findAll(CoordGrid(GATE_X, z, 0)).filter { it.id in LEAF_IDS }.toList()
        }

    private companion object {
        const val LEFT_LEAF = "loc.fd_fw_metalgateclosed_l"
        const val RIGHT_LEAF = "loc.fd_fw_metalgateclosed_r"
        const val GATE_X = 3305
        val GATE_Z = listOf(9375, 9376)
        val LEAF_IDS = setOf(LEFT_LEAF.asRSCM(RSCMType.LOC), RIGHT_LEAF.asRSCM(RSCMType.LOC))
        const val GATE_SOUND = "synth.gate_open"
        const val OPEN_CYCLES = 2
        const val APPROACH_TICKS = 2
    }
}
