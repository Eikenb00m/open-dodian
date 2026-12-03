package org.rsmod.content.events.randomevents

import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.game.entity.Npc
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.ScriptContext

@Singleton
class PrisonPeteRandomEvent
@Inject
constructor(events: RandomEvents, private val support: RoomSupport) :
    RandomEvent("prison_pete", INVITATION, null, events) {
    private val eventRooms = support.rooms

    private class Puzzle(var round: Int, var legs: Int, val balloons: Map<Npc, Int>)

    override fun greeting(name: String): String = "Hello, $name! Got a minute?"

    override fun callouts(name: String): List<String> =
        listOf("Please, $name, I need a hand!", "Over here, $name!", "Ehem... $name?")

    override fun ScriptContext.eventStartup() {
        onOpNpc1(PETE) { talkPete(it.npc) }
        for (balloon in BALLOONS.values) {
            onOpNpc1(balloon) { pop(it.npc) }
        }
    }

    override suspend fun ProtectedAccess.interact(npc: Npc) {
        var accepted = false
        startDialogue(npc) {
            chatNpc(
                worried,
                "${player.displayName}, I've been locked up in Prison Pete's cell and the balloon " +
                    "animals hold the key. Will you help me pop the right ones?",
            )
            accepted = choice2("Yes, I'll help.", true, "No thanks.", false)
            if (!accepted) chatNpc(sad, "Oh dear. I'll wait for someone else.")
        }
        if (!accepted) return
        val room =
            eventRooms.enter(player, KIND, SQUARE_X, SQUARE_Z, ARRIVAL, TIME_LIMIT_TICKS)
                ?: return mes("Nothing happens.")
        val pete = eventRooms.spawn(room, PETE, PETE_TILE)
        val balloons = HashMap<Npc, Int>()
        for ((legs, type) in BALLOONS) {
            balloons[eventRooms.spawn(room, type, BALLOON_TILES.getValue(legs))] = legs
        }
        room.state = Puzzle(0, support.random.of(1, BALLOONS.size), balloons)
        pete.facePlayer(player)
        mes("Talk to Pete, then pop the balloon animal he asks for.")
    }

    private suspend fun ProtectedAccess.talkPete(pete: Npc) {
        val puzzle = puzzle() ?: return
        startDialogue(pete) {
            chatNpc(
                happy,
                "Pop the balloon animal with ${puzzle.legs} legs, please. ${ROUNDS - puzzle.round} " +
                    "more to go.",
            )
        }
    }

    private suspend fun ProtectedAccess.pop(balloon: Npc) {
        val room = eventRooms.room(player)?.takeIf { it.kind == KIND } ?: return
        val puzzle = room.state as? Puzzle ?: return
        val legs = puzzle.balloons[balloon] ?: return
        val pete = room.npcs.firstOrNull { it.isType(PETE) } ?: return
        if (legs != puzzle.legs) {
            startDialogue(pete) { chatNpc(angry, "No, no, that one has $legs legs! I asked for ${puzzle.legs}.") }
            return
        }
        puzzle.round++
        if (puzzle.round < ROUNDS) {
            puzzle.legs = support.random.of(1, BALLOONS.size)
            startDialogue(pete) { chatNpc(happy, "Pop! Well done. Now the one with ${puzzle.legs} legs.") }
            return
        }
        startDialogue(pete) { chatNpc(happy, "That's the last one! The cell door opens. Thank you!") }
        if (!eventRooms.leave(player)) return
        val (item, count) = support.random.pick(support.rewards.table(REWARDS))
        support.rewards.give(player, item, count)
    }

    private fun ProtectedAccess.puzzle(): Puzzle? {
        val room = eventRooms.room(player)?.takeIf { it.kind == KIND } ?: return null
        return room.state as? Puzzle
    }

    companion object {
        const val KIND = "prison_pete"
        const val INVITATION = "npc.macro_evil_bob_prison"
        const val PETE = "npc.prisonpete_pete"
        const val REWARDS = "random_event_prison_pete_rewards"
        const val ROUNDS = 3
        const val SQUARE_X = 32
        const val SQUARE_Z = 69
        const val TIME_LIMIT_TICKS = 3000
        val BALLOONS =
            mapOf(
                1 to "npc.prisonpete_balloon1",
                2 to "npc.prisonpete_balloon2",
                3 to "npc.prisonpete_balloon3",
                4 to "npc.prisonpete_balloon4",
            )
        val ARRIVAL = CoordGrid(2099, 4462)
        val PETE_TILE = CoordGrid(2099, 4464)
        val BALLOON_TILES =
            mapOf(
                1 to CoordGrid(2097, 4460),
                2 to CoordGrid(2101, 4460),
                3 to CoordGrid(2097, 4464),
                4 to CoordGrid(2101, 4464),
            )
    }
}
