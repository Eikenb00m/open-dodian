package org.rsmod.content.areas.city.taverley.locs

import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpLoc1
import org.rsmod.content.generic.locs.passage.WallDoorPass
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class HeroesGuildDoors @Inject constructor(private val doors: WallDoorPass) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1("loc.herodoor_l") {
            enter(it.loc, "loc.herodoor_open_l", partner = "loc.herodoor_r")
        }
        onOpLoc1("loc.herodoor_r") { enter(it.loc, "loc.herodoor_open_r") }
    }

    private suspend fun ProtectedAccess.enter(
        door: BoundLocInfo,
        openLoc: String,
        partner: String? = null,
    ) {
        val entering = doors.destination(this, door) == door.coords
        if (entering && !QuestRequirements.hasCompleted(player, HEROES_QUEST)) {
            mes("You need to have completed Heroes' Quest to enter the Heroes' Guild.")
            return
        }
        doors.pass(this, door, openLoc, partner = partner)
    }

    private companion object {
        const val HEROES_QUEST = "quest_heroes"
    }
}
