package org.rsmod.content.areas.city.edgeville.npcs

import jakarta.inject.Inject
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.area.checker.isInWilderness
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.game.entity.PlayerList
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/** Town crier in Edgeville who reports how many players are in the Wilderness and in Edgeville. */
class PopulationAnnouncerScript @Inject constructor(
    private val players: PlayerList,
    private val areas: AreaChecker,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1(ANNOUNCER) { startDialogue(it.npc) { populationReport() } }
    }

    private suspend fun Dialogue.populationReport() {
        val count = countPopulation(players.map { it.coords }) { it.isInWilderness(areas) }
        chatNpc(
            neutral,
            "There is currently ${count.wilderness} ${playerWord(count.wilderness)} in the wild!" +
                "<br>There is ${count.edgeville} ${playerWord(count.edgeville)} in Edgeville!",
        )
    }

    private fun playerWord(amount: Int): String = if (amount == 1) "player" else "players"

    private companion object {
        const val ANNOUNCER = "npc.pmod_town_crier_varrock"
    }
}

internal data class PopulationCount(val wilderness: Int, val edgeville: Int)

/** Players in the Wilderness never count towards Edgeville, even on its northern border. */
internal fun countPopulation(
    positions: Iterable<CoordGrid>,
    isInWilderness: (CoordGrid) -> Boolean,
): PopulationCount {
    var wilderness = 0
    var edgeville = 0
    for (position in positions) {
        if (isInWilderness(position)) {
            wilderness++
        } else if (position.isInEdgeville()) {
            edgeville++
        }
    }
    return PopulationCount(wilderness, edgeville)
}

private fun CoordGrid.isInEdgeville(): Boolean =
    x in EDGEVILLE_MIN_X..EDGEVILLE_MAX_X && z in EDGEVILLE_MIN_Z..EDGEVILLE_MAX_Z

private const val EDGEVILLE_MIN_X = 3065
private const val EDGEVILLE_MAX_X = 3133
private const val EDGEVILLE_MIN_Z = 3463
private const val EDGEVILLE_MAX_Z = 3521
