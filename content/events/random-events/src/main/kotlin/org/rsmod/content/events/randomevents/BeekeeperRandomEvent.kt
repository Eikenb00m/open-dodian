package org.rsmod.content.events.randomevents

import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.map.CoordGrid

@Singleton
class BeekeeperRandomEvent
@Inject
constructor(events: RandomEvents, private val support: RoomSupport) :
    RandomEvent("beekeeper", INVITATION, null, events) {
    private val eventRooms = support.rooms

    override fun greeting(name: String): String = "Hello, $name! Could you spare a minute?"

    override fun callouts(name: String): List<String> =
        listOf("Over here, $name!", "My hive, $name, please!", "Ehem... $name?")

    override suspend fun ProtectedAccess.interact(npc: Npc) {
        var accepted = false
        startDialogue(npc) {
            chatNpc(
                worried,
                "Oh, ${player.displayName}, a bear has smashed up my beehive! Could you help me put " +
                    "it back together? I'll take you to my field.",
            )
            accepted = choice2("Yes, I'll help.", true, "No, sorry.", false)
            if (!accepted) chatNpc(sad, "Oh well. I'll manage somehow.")
        }
        if (!accepted) return
        val room =
            eventRooms.enter(player, KIND, SQUARE_X, SQUARE_Z, ARRIVAL, TIME_LIMIT_TICKS)
                ?: return mes("Nothing happens.")
        val keeper = eventRooms.spawn(room, KEEPER, KEEPER_TILE)
        try {
            delay(2)
            keeper.facePlayer(player)
            if (rebuild(keeper)) {
                if (eventRooms.leave(player)) award(player)
            } else {
                startDialogue(keeper) {
                    chatNpc(sad, "The bees are angry! Quick, get out of here!")
                }
                eventRooms.leave(player)
                player.mes("The bees chase you off. You get nothing for your trouble.")
            }
        } finally {
            eventRooms.leave(player)
        }
    }

    private suspend fun ProtectedAccess.rebuild(keeper: Npc): Boolean {
        startDialogue(keeper) {
            chatNpc(
                happy,
                "Thank you! The hive goes together from the bottom up: legs, lower middle, upper " +
                    "middle and lid. Pick the part that goes on next. You can get it wrong " +
                    "$ATTEMPTS times.",
            )
        }
        var attempts = ATTEMPTS
        val remaining = support.numbered(PARTS).toMutableList()
        while (remaining.isNotEmpty()) {
            val correct = remaining.first()
            val options = support.shuffled(remaining).map { it.second to it.first }
            val picked = roomChoose(options, "Which part goes on next?")
            if (picked == correct.first) {
                remaining.remove(correct)
                continue
            }
            attempts--
            if (attempts == 0) return false
            mesbox("That part doesn't fit there. You have $attempts attempts left.")
        }
        return true
    }

    fun award(player: Player) {
        val missing =
            support.rewards.table(OUTFIT).map { support.rewards.symbol(it.first) }.filter {
                !player.roomCarries(it)
            }
        if (missing.isEmpty()) {
            support.rewards.give(player, RoomSupport.COINS, support.random.of(MIN_COINS, MAX_COINS))
        } else {
            support.rewards.give(player, support.random.pick(missing))
        }
    }

    companion object {
        const val KIND = "beekeeper"
        const val INVITATION = "npc.macro_beekeeper_invitation"
        const val KEEPER = "npc.macro_beekeeper"
        const val PARTS = "random_event_beehive_parts"
        const val OUTFIT = "random_event_beekeeper_outfit"
        const val ATTEMPTS = 6
        const val MIN_COINS = 30
        const val MAX_COINS = 90
        const val SQUARE_X = 30
        const val SQUARE_Z = 78
        const val TIME_LIMIT_TICKS = 3000
        val ARRIVAL = CoordGrid(1926, 5042)
        val KEEPER_TILE = CoordGrid(1925, 5045)
    }
}
