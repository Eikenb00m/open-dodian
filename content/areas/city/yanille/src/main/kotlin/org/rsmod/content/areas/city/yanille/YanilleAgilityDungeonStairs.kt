package org.rsmod.content.areas.city.yanille

import com.github.michaelbull.logging.InlineLogger
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.script.onGameStartup
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLocU
import org.rsmod.content.other.dodiankeys.DodianKeys
import org.rsmod.content.other.dodiankeys.holdsKey
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/**
 * The stairs down into the Yanille agility dungeon. The map's staircase is shared with many others,
 * so it is swapped at startup for a copy of its own that only leads down for players carrying the
 * yellow key.
 */
class YanilleAgilityDungeonStairs @Inject constructor(private val locRepo: LocRepository) :
    PluginScript() {
    private val logger = InlineLogger()

    override fun ScriptContext.startup() {
        onGameStartup { replaceMapStairs() }
        onOpLoc1(KEY_STAIRS) { climbDown() }
        for (key in listOf(DodianKeys.YELLOW, DodianKeys.SHINY)) {
            onOpLocU(KEY_STAIRS, key) { climbDown() }
        }
    }

    private fun replaceMapStairs() {
        val mapStairs = MAP_STAIRS.asRSCM(RSCMType.LOC)
        val stairs = locRepo.findAll(STAIRS_COORDS).firstOrNull { it.id == mapStairs }
        if (stairs == null) {
            logger.warn { "Yanille: no '$MAP_STAIRS' at $STAIRS_COORDS; the stairs stay unlocked." }
            return
        }
        locRepo.del(stairs, Int.MAX_VALUE)
        locRepo.add(stairs.coords, KEY_STAIRS, Int.MAX_VALUE, stairs.angle, stairs.shape)
    }

    private suspend fun ProtectedAccess.climbDown() {
        arriveDelay()
        if (!player.holdsKey(DodianKeys.YELLOW)) {
            mes("You need a yellow key to use this staircase!")
            return
        }
        telejump(DUNGEON_COORDS)
    }

    private companion object {
        const val MAP_STAIRS = "loc.stairs_cellar"
        const val KEY_STAIRS = "loc.yanille_yellow_key_stairs"

        val STAIRS_COORDS = CoordGrid(2569, 3122, 0)
        val DUNGEON_COORDS = CoordGrid(2570, 9525, 0)
    }
}
