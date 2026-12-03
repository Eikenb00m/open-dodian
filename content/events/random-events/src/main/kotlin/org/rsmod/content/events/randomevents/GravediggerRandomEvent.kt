package org.rsmod.content.events.randomevents

import dev.openrune.types.ItemServerType
import dev.openrune.types.enums.enum
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.random.GameRandom
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpNpc1
import org.rsmod.game.entity.Npc
import org.rsmod.plugin.scripts.ScriptContext

@Singleton
class GravediggerRandomEvent
@Inject
constructor(
    events: RandomEvents,
    rooms: EventVisits,
    private val rewards: RandomEventRewards,
    private val outfits: EventOutfits,
    private val random: GameRandom,
) : VisitRandomEvent("gravedigger", INVITATION, events, rooms) {
    private class Graveyard(val professions: List<Int>, val coffins: IntArray) {
        fun solved(): Boolean = professions.indices.all { professions[it] == coffins[it] }
    }

    private val professionNames by lazy { enum<Int, String>(PROFESSIONS_ENUM).backing }
    private val coffinItems by lazy {
        enum<ItemServerType, Int>(COFFIN_ITEMS_ENUM).backing.mapNotNull { (item, job) ->
            job?.let { it to rewards.symbol(item) }
        }
    }

    override fun greeting(name: String): String = "Excuse me, $name, can you spare a moment?"

    override fun callouts(name: String): List<String> =
        listOf("Over here, $name!", "I need a hand, $name.", "A word, $name?")

    override fun ScriptContext.eventStartup() {
        onOpNpc1(LEO) { talk(it.npc) }
        for ((index, stone) in GRAVESTONES.withIndex()) {
            onOpLoc1(stone) { read(index) }
        }
        for ((index, grave) in GRAVES.withIndex()) {
            onOpLoc1(grave) { open(index) }
        }
    }

    override suspend fun ProtectedAccess.interact(npc: Npc) {
        startDialogue(npc) {
            chatNpc(
                neutral,
                "Ah, ${player.displayName}. I've made a mess of my graveyard: the coffins are in " +
                    "the wrong graves. Would you help me put them right?",
            )
        }
        val room = rooms.enter(player, EVENT)
        if (room == null) {
            mes("Nothing happens.")
            return
        }
        room.state = shuffled()
        rooms.spawn(room, LEO, EventVisits.HOST)
    }

    private fun shuffled(): Graveyard {
        val jobs = (1..GRAVES.size).toList()
        val professions = jobs.sortedBy { random.of(SHUFFLE_RANGE) }
        var coffins = jobs.sortedBy { random.of(SHUFFLE_RANGE) }
        while (jobs.indices.any { professions[it] == coffins[it] }) {
            coffins = jobs.sortedBy { random.of(SHUFFLE_RANGE) }
        }
        return Graveyard(professions, coffins.toIntArray())
    }

    private fun ProtectedAccess.graveyard(): Graveyard? =
        rooms.roomOf(player)?.state as? Graveyard

    private fun ProtectedAccess.read(index: Int) {
        val yard = graveyard() ?: return
        val job = professionNames[yard.professions[index]] ?: return
        mes("The headstone reads: 'Here lies a faithful $job.'")
    }

    private suspend fun ProtectedAccess.open(index: Int) {
        val yard = graveyard() ?: return
        val job = yard.coffins[index]
        val items = coffinItems.filter { it.first == job }.map { it.second }
        val shown = items.sortedBy { random.of(SHUFFLE_RANGE) }.take(2)
        val others = GRAVES.indices.filter { it != index }
        var target = NONE
        startDialogue {
            if (shown.size == 2) {
                doubleobjbox(
                    shown[0],
                    shown[1],
                    "You open the coffin. Inside are some old bones, and a few belongings that " +
                        "hint at what the person did in life.",
                )
            }
            target =
                choice5(
                    "Move it to grave ${others[0] + 1}",
                    others[0],
                    "Move it to grave ${others[1] + 1}",
                    others[1],
                    "Move it to grave ${others[2] + 1}",
                    others[2],
                    "Move it to grave ${others[3] + 1}",
                    others[3],
                    "Leave it where it is",
                    NONE,
                    "This coffin sits in grave ${index + 1}",
                )
        }
        if (target == NONE) return
        val moved = yard.coffins[index]
        yard.coffins[index] = yard.coffins[target]
        yard.coffins[target] = moved
        mes("You swap the coffins in graves ${index + 1} and ${target + 1}.")
    }

    private suspend fun ProtectedAccess.talk(npc: Npc) {
        val room = hostOf(npc) ?: return
        val yard = room.state as? Graveyard ?: return
        if (yard.solved()) {
            startDialogue(npc) {
                chatNpc(happy, "Every coffin is in its proper grave. Bless you! Take this as thanks.")
            }
            outfits.grant(player, EventOutfits.ZOMBIE, ZOMBIE_PIECES)
            rooms.leave(player)
            return
        }
        var leave = false
        startDialogue(npc) {
            chatNpc(
                neutral,
                "Not yet. Read each headstone, look inside the coffins, and put every coffin " +
                    "under the headstone that matches the trade of the person inside.",
            )
            leave = choice2("I'll keep working.", false, "Take me back.", true)
        }
        if (leave) rooms.leave(player)
    }

    companion object {
        const val INVITATION = "npc.macro_gravedigger_invitation"
        const val LEO = "npc.macro_gravedigger"
        const val PROFESSIONS_ENUM = "random_event_grave_professions"
        const val COFFIN_ITEMS_ENUM = "random_event_coffin_items"
        const val EVENT = 5
        val GRAVESTONES =
            listOf(
                "loc.macro_digger_gravestone_1",
                "loc.macro_digger_gravestone_2",
                "loc.macro_digger_gravestone_3",
                "loc.macro_digger_gravestone_4",
                "loc.macro_digger_gravestone_5",
            )
        val GRAVES =
            listOf(
                "loc.macro_digger_open_grave_coffin_1",
                "loc.macro_digger_open_grave_coffin_2",
                "loc.macro_digger_open_grave_coffin_3",
                "loc.macro_digger_open_grave_coffin_4",
                "loc.macro_digger_open_grave_coffin_5",
            )
        private const val ZOMBIE_PIECES = 2
        private const val SHUFFLE_RANGE = 1_000_000
        private const val NONE = -1
    }
}
