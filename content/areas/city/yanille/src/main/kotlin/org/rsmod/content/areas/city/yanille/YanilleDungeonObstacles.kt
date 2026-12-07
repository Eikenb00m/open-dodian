package org.rsmod.content.areas.city.yanille

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.BasType
import kotlin.math.abs
import kotlin.math.sign
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.output.ChatType
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.protect.forcedWalk
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLocU
import org.rsmod.content.other.dodiankeys.DodianKeys
import org.rsmod.content.other.dodiankeys.holdsKey
import org.rsmod.game.entity.util.EntityFaceAngle
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/**
 * The Yanille dungeon's obstacles. On Dodian they need no Agility: the monkey bars and the pipe
 * ask for the orange key, the balancing ledge for the yellow key. The timings follow the
 * Agility skill's captures of the same obstacles: the bars and the ledge swap the walk animation
 * for their balance sequence and step a tile a tick, the pipe glides three tiles at a time.
 */
class YanilleDungeonObstacles : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(MONKEYBARS) { swingAcross() }
        onOpLoc1(LEDGE) { walkAcross() }
        onOpLoc1(PIPE) { squeezeThrough() }
        for (key in listOf(DodianKeys.ORANGE, DodianKeys.SHINY)) {
            onOpLocU(MONKEYBARS, key) { swingAcross() }
            onOpLocU(PIPE, key) { squeezeThrough() }
        }
        for (key in listOf(DodianKeys.YELLOW, DodianKeys.SHINY)) {
            onOpLocU(LEDGE, key) { walkAcross() }
        }
    }

    private suspend fun ProtectedAccess.swingAcross() {
        if (!player.holdsKey(DodianKeys.ORANGE)) {
            mes("You need a orange key to use these bars!")
            return
        }
        val x = if (abs(coords.x - MONKEYBARS_WEST_X) <= abs(coords.x - MONKEYBARS_EAST_X)) {
            MONKEYBARS_WEST_X
        } else {
            MONKEYBARS_EAST_X
        }
        val north = coords.z < MONKEYBARS_MID_Z
        val from = CoordGrid(x, if (north) MONKEYBARS_SOUTH_Z else MONKEYBARS_NORTH_Z, coords.level)
        val to = CoordGrid(x, if (north) MONKEYBARS_NORTH_Z else MONKEYBARS_SOUTH_Z, coords.level)
        walkToStart(from)
        balance { clearBalance ->
            anim(MONKEYBARS_ON_SEQ)
            setBalance(MONKEYBARS_WALK_SEQ)
            soundSynth(MONKEYBARS_ON_SYNTH)
            step(from.toward(to, 1))
            delay(1)
            soundSynth(MONKEYBARS_SYNTH, loops = 4, delay = 40)
            walkTo(to)
            soundSynth(MONKEYBARS_SYNTH, loops = 3)
            delay(1)
            player.pendingFaceAngle = EntityFaceAngle(if (north) FACE_SOUTH else FACE_NORTH)
            delay(1)
            clearBalance()
            anim(MONKEYBARS_OFF_SEQ)
            soundSynth(MONKEYBARS_OFF_SYNTH)
        }
    }

    /** Edged sideways a tile a tick; going south leads with the right foot, two tiles at once. */
    private suspend fun ProtectedAccess.walkAcross() {
        if (!player.holdsKey(DodianKeys.YELLOW)) {
            mes("You need a yellow key to use this ledge!")
            return
        }
        val north = coords.z < LEDGE_MID_Z
        val from = CoordGrid(LEDGE_X, if (north) LEDGE_SOUTH_Z else LEDGE_NORTH_Z, coords.level)
        val to = CoordGrid(LEDGE_X, if (north) LEDGE_NORTH_Z else LEDGE_SOUTH_Z, coords.level)
        walkToStart(from)
        val first = if (north) 1 else 2
        val rest = abs(to.z - from.z) - first
        balance { clearBalance ->
            mes("You put your foot on the ledge and try to edge across...", ChatType.Spam)
            anim(if (north) INTO_SIDESTEP_LEFT else INTO_SIDESTEP_RIGHT)
            setBalance(if (north) SIDESTEP_LEFT else SIDESTEP_RIGHT)
            soundSynth(LEDGE_SYNTH, loops = 4)
            step(from.toward(to, first))
            for (walked in 1..rest) {
                delay(1)
                step(from.toward(to, first + walked))
                if (walked == rest - 3 || walked == rest) {
                    soundSynth(LEDGE_SYNTH, loops = 2)
                }
            }
            delay(2)
            mes("You skillfully edge across the gap.", ChatType.Spam)
            anim(if (north) OUT_OF_SIDESTEP_LEFT else OUT_OF_SIDESTEP_RIGHT)
            clearBalance()
        }
    }

    private suspend fun ProtectedAccess.squeezeThrough() {
        if (!player.holdsKey(DodianKeys.ORANGE)) {
            mes("You need a orange key to use this pipe!")
            return
        }
        val west = coords.x > PIPE_MID_X
        val from = CoordGrid(if (west) PIPE_EAST_X else PIPE_WEST_X, PIPE_Z, coords.level)
        val to = CoordGrid(if (west) PIPE_WEST_X else PIPE_EAST_X, PIPE_Z, coords.level)
        walkToStart(from)
        val face = if (west) FACE_WEST else FACE_EAST
        var at = from
        while (at != to) {
            val next = at.toward(to, PIPE_GLIDE_TILES)
            exactMove(at, next, PIPE_GLIDE_START, PIPE_GLIDE_END, face)
            anim(PIPE_SEQ, delay = PIPE_GLIDE_START)
            delay(PIPE_GLIDE_TICKS)
            soundSynth(SQUEEZE_SYNTH)
            at = next
            if (at != to) {
                delay(1)
            }
        }
    }

    private suspend fun ProtectedAccess.walkToStart(start: CoordGrid) {
        arriveDelay()
        if (coords != start) {
            forcedWalk(start, crossTiles = abs(start.x - coords.x) + abs(start.z - coords.z))
        }
    }

    private suspend fun ProtectedAccess.balance(
        crossing: suspend ProtectedAccess.(clearBalance: () -> Unit) -> Unit
    ) {
        val previous = player.bas
        try {
            crossing {
                player.bas = previous
                rebuildAppearance()
            }
        } finally {
            if (player.bas !== previous) {
                player.bas = previous
                rebuildAppearance()
            }
        }
    }

    private fun ProtectedAccess.setBalance(seq: String) {
        val id = seq.asRSCM(RSCMType.SEQ)
        player.bas = BasType(-1, id, id, id, id, id, id, id)
        rebuildAppearance()
    }

    private fun ProtectedAccess.step(dest: CoordGrid) {
        teleport(dest, TeleportType.Exempt)
    }

    private suspend fun ProtectedAccess.walkTo(dest: CoordGrid) {
        var first = true
        while (coords != dest) {
            if (!first) {
                delay(1)
            }
            step(coords.translate((dest.x - coords.x).sign, (dest.z - coords.z).sign))
            first = false
        }
    }

    private fun CoordGrid.toward(dest: CoordGrid, tiles: Int): CoordGrid {
        val dx = (dest.x - x).sign * minOf(tiles, abs(dest.x - x))
        val dz = (dest.z - z).sign * minOf(tiles, abs(dest.z - z))
        return translate(dx, dz)
    }

    private companion object {
        const val MONKEYBARS = "loc.monkeybars_end2"
        const val LEDGE = "loc.balancing_ledge3"
        const val PIPE = "loc.obstical_pipe4"

        const val MONKEYBARS_ON_SEQ = "seq.human_monkeybars_on"
        const val MONKEYBARS_WALK_SEQ = "seq.human_monkeybars_walk"
        const val MONKEYBARS_OFF_SEQ = "seq.human_monkeybars_off"
        const val MONKEYBARS_ON_SYNTH = "synth.monkeybars_on"
        const val MONKEYBARS_SYNTH = "synth.monkeybars_loop"
        const val MONKEYBARS_OFF_SYNTH = "synth.monkeybars_off"

        const val SIDESTEP_LEFT = "seq.human_walk_sidestepl"
        const val INTO_SIDESTEP_LEFT = "seq.human_into_sidestepl"
        const val OUT_OF_SIDESTEP_LEFT = "seq.human_outof_sidestepl"
        const val SIDESTEP_RIGHT = "seq.human_walk_sidestep"
        const val INTO_SIDESTEP_RIGHT = "seq.human_into_sidestep"
        const val OUT_OF_SIDESTEP_RIGHT = "seq.human_outof_sidestep"
        const val LEDGE_SYNTH = "synth.balancing_ledge"

        const val PIPE_SEQ = "seq.human_doublepipesqueeze"
        const val SQUEEZE_SYNTH = "synth.squeeze_in"
        const val PIPE_GLIDE_TILES = 3
        const val PIPE_GLIDE_START = 30
        const val PIPE_GLIDE_END = 126
        const val PIPE_GLIDE_TICKS = 4

        const val FACE_SOUTH = 0
        const val FACE_WEST = 512
        const val FACE_NORTH = 1024
        const val FACE_EAST = 1536

        const val MONKEYBARS_WEST_X = 2598
        const val MONKEYBARS_EAST_X = 2599
        const val MONKEYBARS_SOUTH_Z = 9489
        const val MONKEYBARS_NORTH_Z = 9494
        const val MONKEYBARS_MID_Z = 9492

        const val LEDGE_X = 2580
        const val LEDGE_SOUTH_Z = 9512
        const val LEDGE_NORTH_Z = 9520
        const val LEDGE_MID_Z = 9516

        const val PIPE_Z = 9506
        const val PIPE_WEST_X = 2572
        const val PIPE_EAST_X = 2578
        const val PIPE_MID_X = 2575
    }
}
