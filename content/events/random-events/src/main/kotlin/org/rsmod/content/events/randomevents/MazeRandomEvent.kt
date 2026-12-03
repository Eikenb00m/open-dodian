package org.rsmod.content.events.randomevents

import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpLoc1
import org.rsmod.game.MapClock
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.ScriptContext

@Singleton
class MazeRandomEvent
@Inject
constructor(events: RandomEvents, private val support: RoomSupport, private val clock: MapClock) :
    RandomEvent("maze", INVITATION, null, events) {
    private val eventRooms = support.rooms

    override fun greeting(name: String): String = "Ah, $name! I have a challenge for you."

    override fun callouts(name: String): List<String> =
        listOf("A moment, $name.", "Will you not hear me out, $name?", "Hello, $name?")

    override fun ScriptContext.eventStartup() {
        onOpLoc1(SHRINE) { touch() }
    }

    override suspend fun ProtectedAccess.interact(npc: Npc) {
        var accepted = false
        startDialogue(npc) {
            chatNpc(
                neutral,
                "${player.displayName}, would you try my maze? Reach the strange shrine in the " +
                    "middle and you'll be rewarded. The longer you take, the less you get.",
            )
            accepted = choice2("I'll try it.", true, "No thanks.", false)
            if (!accepted) chatNpc(neutral, "Perhaps another time.")
        }
        if (!accepted) return
        val start = support.random.pick(STARTS)
        eventRooms.enter(player, KIND, SQUARE_X, SQUARE_Z, start, TIME_LIMIT_TICKS)
            ?: return mes("Nothing happens.")
        mes("Find the strange shrine in the middle of the maze. Your reward shrinks as time passes.")
    }

    private fun ProtectedAccess.touch() {
        val room = eventRooms.room(player)?.takeIf { it.kind == KIND } ?: return
        val potential = potential(clock.cycle - room.startCycle)
        if (!eventRooms.leave(player)) return
        if (potential <= 0) {
            player.mes("You took too long and the shrine gives you nothing.")
            return
        }
        player.mes("The shrine sends you back. Your reward potential was $potential%.")
        reward(player, potential)
    }

    private fun reward(player: Player, potential: Int) {
        val table = support.rewards.table(REWARDS)
        val level = player.roomTotalLevel().coerceIn(1, ROOM_MAX_TOTAL_LEVEL)
        for ((item, base) in support.shuffled(table).take(PICKS)) {
            val count = amount(base, level, potential)
            support.rewards.give(player, item, count)
        }
    }

    companion object {
        const val KIND = "maze"
        const val INVITATION = "npc.macro_maze_invitation"
        const val SHRINE = "loc.macro_maze_complete"
        const val REWARDS = "random_event_maze_rewards"
        const val SQUARE_X = 45
        const val SQUARE_Z = 71
        const val PICKS = 3
        const val TICKS_PER_PERCENT = 5
        const val TIME_LIMIT_TICKS = 100 * TICKS_PER_PERCENT
        val STARTS = listOf(CoordGrid(2937, 4551), CoordGrid(2887, 4601), CoordGrid(2937, 4601))

        fun potential(elapsedTicks: Int): Int = 100 - elapsedTicks / TICKS_PER_PERCENT

        fun amount(base: Int, totalLevel: Int, potential: Int): Int =
            maxOf(1, (base.toLong() * totalLevel * potential / (ROOM_MAX_TOTAL_LEVEL * 100L)).toInt())
    }
}
