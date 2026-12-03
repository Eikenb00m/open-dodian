package org.rsmod.content.events.randomevents

import dev.openrune.types.enums.enum
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.game.entity.Npc
import org.rsmod.map.CoordGrid

@Singleton
class PilloryRandomEvent
@Inject
constructor(events: RandomEvents, private val support: RoomSupport) :
    RandomEvent("pillory", GUARD, null, events) {
    private val eventRooms = support.rooms

    override fun greeting(name: String): String = "Halt, $name! You're under arrest!"

    override fun callouts(name: String): List<String> =
        listOf("Come here, $name!", "You, $name! Don't make me ask twice!", "Ehem... $name?")

    override fun ignoredLine(): String = "Have it your way."

    override suspend fun ProtectedAccess.interact(npc: Npc) {
        var arrested = false
        startDialogue(npc) {
            chatNpc(
                angry,
                "${player.displayName}, you've been seen acting suspiciously. I'm locking you in " +
                    "the pillory until you've picked the lock.",
            )
            arrested = choice2("Fine, lock me up.", true, "I'd rather not.", false)
            if (!arrested) chatNpc(neutral, "Then be on your way.")
        }
        if (!arrested) return
        val cages = enum<Int, CoordGrid>(CAGES).backing.values.filterNotNull()
        val cage = support.random.pick(cages)
        eventRooms.enter(player, KIND, -1, -1, cage, TIME_LIMIT_TICKS) ?: return mes("Nothing happens.")
        try {
            delay(2)
            mesbox("The guard locks you in the pillory. A tramp starts throwing rotten tomatoes.")
            pickLocks()
            if (eventRooms.leave(player)) support.gift(player, RoomSupport.GIFTS)
        } finally {
            eventRooms.leave(player)
        }
    }

    private suspend fun ProtectedAccess.pickLocks() {
        val shapes = support.numbered(SHAPES)
        var locks = START_LOCKS
        var opened = 0
        while (opened < locks) {
            val lock = support.random.pick(shapes)
            val wrong = support.shuffled(shapes.filter { it != lock }).take(KEYS - 1)
            val keys = support.shuffled(wrong + lock).map { "${it.second} key" to it }
            val title = "${lock.second} lock (${opened + 1} of $locks)"
            if (roomChoose(keys, title) == lock) {
                opened++
            } else {
                locks = minOf(MAX_LOCKS, locks + 1)
                opened = 0
                mesbox("Wrong key! Another lock appears and you must start over.")
            }
        }
    }

    companion object {
        const val KIND = "pillory"
        const val GUARD = "npc.macro_pillory_guard"
        const val CAGES = "random_event_pillory_cages"
        const val SHAPES = "random_event_pillory_shapes"
        const val START_LOCKS = 3
        const val MAX_LOCKS = 6
        const val KEYS = 3
        const val TIME_LIMIT_TICKS = 3000
    }
}
