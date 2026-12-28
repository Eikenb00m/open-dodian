package org.rsmod.content.areas.city.portsarim.travel

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.content.quest.area.varrock.dragonslayer.DragonSlayerQuest
import org.rsmod.content.quest.manager.menu
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class KaramjaFerryScript
@Inject
constructor(
    private val dragonSlayer: DragonSlayerQuest,
) : PluginScript() {
    override fun ScriptContext.startup() {
        for (sailor in SARIM_CREW) {
            onOpNpc1(sailor) { startDialogue(it.npc) { offerTrip() } }
            onOpNpc3(sailor) { payAndSail(MUSA_POINT, MUSA_POINT_NAME) }
        }
    }

    private suspend fun Dialogue.offerTrip() {
        chatNpc(
            quiz,
            "Hello there. Do you want to go on a trip to Karamja? We can take you to Musa Point " +
                "for only $FARE coins.",
        )
        val options = buildList {
            if (dragonSlayer.isSeekingCrandor(player)) {
                add("I'd rather go to Crandor." to FerryTopic.Crandor)
            }
            add("Yes please." to FerryTopic.Yes)
            add("No thank you." to FerryTopic.No)
        }
        when (menu(options)) {
            FerryTopic.Crandor -> {
                chatPlayer(neutral, "I'd rather go to Crandor.")
                chatNpc(angry, "Crandor? No chance! You may have a death wish, but we don't!")
                return
            }
            FerryTopic.No -> {
                chatPlayer(neutral, "No thank you.")
                chatNpc(neutral, "Fair enough.")
                return
            }
            FerryTopic.Yes -> Unit
        }
        chatPlayer(happy, "Yes please.")
        board(MUSA_POINT, MUSA_POINT_NAME)
    }

    private suspend fun Dialogue.board(dest: CoordGrid, destName: String) {
        if (!access.payFare(FARE)) {
            chatPlayer(sad, "Oh dear, I don't seem to have enough money.")
            return
        }
        access.sailFerry(dest, destName, FARE)
    }

    private suspend fun ProtectedAccess.payAndSail(dest: CoordGrid, destName: String) {
        if (!payFare(FARE)) {
            mes("You do not have enough coins to pay passage, you need $FARE.")
            return
        }
        sailFerry(dest, destName, FARE)
    }

    private enum class FerryTopic {
        Crandor,
        Yes,
        No,
    }

    private companion object {
        const val FARE = 30
        const val MUSA_POINT_NAME = "Musa Point"

        val SARIM_CREW = listOf("npc.seaman_lorris", "npc.seaman_thresnor", "npc.captain_tobias")
        val MUSA_POINT = CoordGrid(2956, 3146, 0)
    }
}
