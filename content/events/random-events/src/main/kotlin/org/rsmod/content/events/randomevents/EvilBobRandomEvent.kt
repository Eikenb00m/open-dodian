package org.rsmod.content.events.randomevents

import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.invtx.invAddOrDrop
import org.rsmod.api.invtx.invDel
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.statBase
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLocU
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpcU
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.ScriptContext

@Singleton
class EvilBobRandomEvent
@Inject
constructor(
    events: RandomEvents,
    private val support: RoomSupport,
    private val objRepo: ObjRepository,
) : RandomEvent("evil_bob", OUTSIDE, null, events) {
    private val eventRooms = support.rooms

    private class Island(val goodSpot: Int, var mistakes: Int = 0, var fed: Int = 0) {
        val required: Int
            get() = 1 + mistakes
    }

    override fun greeting(name: String): String = "Hey, $name! Come and see my island!"

    override fun callouts(name: String): List<String> =
        listOf("Psst, $name!", "Over here, $name!", "Ehem... $name?")

    override fun ScriptContext.eventStartup() {
        onOpLoc1(FISHING_SPOT) { fish(it.loc.coords) }
        onOpLoc1(PORTAL) { leaveEarly() }
        onOpLocU(POT, CAUGHT_CORRECT) { uncook(CAUGHT_CORRECT, UNCOOKED_CORRECT) }
        onOpLocU(POT, CAUGHT_WRONG) { uncook(CAUGHT_WRONG, UNCOOKED_WRONG) }
        onOpNpc1(BOB) { talkBob(it.npc) }
        onOpNpc1(SERVANT) { talkServant(it.npc) }
        onOpNpcU(BOB) { feed(it.npc, support.rewards.symbol(it.objType)) }
    }

    override suspend fun ProtectedAccess.interact(npc: Npc) {
        var accepted = false
        startDialogue(npc) {
            chatNpc(
                happy,
                "${player.displayName}! I'm Evil Bob, and I'm cranky. Could you help me get to " +
                    "sleep? I'll take you to my island.",
            )
            accepted = choice2("All right.", true, "No thanks.", false)
            if (!accepted) chatNpc(sad, "Hmph. Fine.")
        }
        if (!accepted) return
        val room =
            eventRooms.enter(player, KIND, SQUARE_X, SQUARE_Z, ARRIVAL, TIME_LIMIT_TICKS)
                ?: return mes("Nothing happens.")
        room.state = Island(support.random.of(SPOT_NAMES.size))
        room.onExit = { p -> dropItems(p) }
        eventRooms.spawn(room, BOB, BOB_TILE)
        eventRooms.spawn(room, SERVANT, SERVANT_TILE)
        player.invAddOrDrop(objRepo, NET, 1)
        mes("Bob will only eat fish from the right spot. Ask his servant where, then uncook the fish.")
    }

    private fun island(player: Player): Island? {
        val room = eventRooms.room(player)?.takeIf { it.kind == KIND } ?: return null
        return room.state as? Island
    }

    private suspend fun ProtectedAccess.fish(spotCoords: CoordGrid) {
        val island = island(player) ?: return
        val room = eventRooms.room(player) ?: return
        if (player.inv.count(NET) == 0) {
            mes("You need a net to fish here.")
            return
        }
        mes("You cast your net into the water...")
        delay(3)
        if (eventRooms.room(player) !== room) return
        val spot = spotOf(eventRooms.static(room, spotCoords))
        val fish = if (spot == island.goodSpot) CAUGHT_CORRECT else CAUGHT_WRONG
        player.invAddOrDrop(objRepo, fish, 1)
        mes("You catch a fish.")
    }

    private fun ProtectedAccess.uncook(from: String, to: String) {
        if (invDel(inv, from).failure) return
        player.invAddOrDrop(objRepo, to, 1)
        mes("The pot turns the fish back into an uncooked one.")
    }

    private suspend fun ProtectedAccess.feed(bob: Npc, fish: String) {
        val island = island(player) ?: return
        when (fish) {
            UNCOOKED_CORRECT -> {
                if (invDel(inv, fish).failure) return
                island.fed++
            }
            UNCOOKED_WRONG -> {
                if (invDel(inv, fish).failure) return
                island.mistakes++
                startDialogue(bob) {
                    chatNpc(angry, "Yuck! I won't eat that! You'll have to feed me ${island.required} proper fish now!")
                }
                return
            }
            else -> {
                mes("Bob isn't interested in that.")
                return
            }
        }
        if (island.fed < island.required) {
            startDialogue(bob) { chatNpc(happy, "Mmm, tasty. ${island.required - island.fed} more, please.") }
            return
        }
        startDialogue(bob) { chatNpc(happy, "Zzzz... That was lovely...") }
        if (!eventRooms.leave(player)) return
        val magic = player.statBase("stat.magic") >= MAGIC_MIN && support.random.of(2) == 0
        val stat = if (magic) "stat.magic" else "stat.fishing"
        statAdvance(stat, XP, rate = 1.0, globalRate = 1.0)
        player.mes("Bob is fast asleep. You are rewarded with $XP experience.")
    }

    private fun ProtectedAccess.leaveEarly() {
        if (eventRooms.inRoom(player, KIND) && eventRooms.leave(player)) {
            player.mes("You step through the portal. Bob is still awake.")
        }
    }

    private suspend fun ProtectedAccess.talkBob(bob: Npc) {
        val island = island(player) ?: return
        startDialogue(bob) {
            chatNpc(angry, "I can't sleep! Bring me ${island.required - island.fed} uncooked fish of the right kind.")
        }
    }

    private suspend fun ProtectedAccess.talkServant(servant: Npc) {
        val island = island(player) ?: return
        startDialogue(servant) {
            chatNpc(
                neutral,
                "Master Bob only eats fish from the ${SPOT_NAMES[island.goodSpot]} fishing spots. " +
                    "Catch one, put it in the uncooking pot and give it to him raw.",
            )
        }
    }

    private fun spotOf(static: CoordGrid): Int =
        when {
            static.x < WEST_LIMIT -> WEST
            static.x > EAST_LIMIT -> EAST
            static.z < NORTH_LIMIT -> NORTH
            else -> SOUTH
        }

    private fun dropItems(player: Player) {
        for (item in ISLAND_ITEMS) {
            val count = player.inv.count(item)
            if (count > 0) player.invDel(player.inv, item, count)
        }
    }

    companion object {
        const val KIND = "evil_bob"
        const val OUTSIDE = "npc.macro_evil_bob_outside"
        const val BOB = "npc.macro_evil_bob_island"
        const val SERVANT = "npc.macro_evil_bob_female_servant"
        const val FISHING_SPOT = "loc.macro_evil_bob_fishing_spot"
        const val PORTAL = "loc.macro_evil_bob_portal"
        const val POT = "loc.macro_evil_bob_uncook_pot"
        const val NET = "obj.evil_bob_net"
        const val CAUGHT_CORRECT = "obj.evil_bob_cooked_fish_correct"
        const val CAUGHT_WRONG = "obj.evil_bob_cooked_fish_incorrect"
        const val UNCOOKED_CORRECT = "obj.evil_bob_uncooked_fish_correct"
        const val UNCOOKED_WRONG = "obj.evil_bob_uncooked_fish_incorrect"
        val ISLAND_ITEMS =
            listOf(NET, CAUGHT_CORRECT, CAUGHT_WRONG, UNCOOKED_CORRECT, UNCOOKED_WRONG)
        val SPOT_NAMES = listOf("northern", "western", "eastern", "southern")
        const val NORTH = 0
        const val WEST = 1
        const val EAST = 2
        const val SOUTH = 3
        const val WEST_LIMIT = 2515
        const val EAST_LIMIT = 2540
        const val NORTH_LIMIT = 4770
        const val XP = 650.0
        const val MAGIC_MIN = 51
        const val SQUARE_X = 39
        const val SQUARE_Z = 74
        const val TIME_LIMIT_TICKS = 1500
        val ARRIVAL = CoordGrid(2524, 4775)
        val BOB_TILE = CoordGrid(2527, 4781)
        val SERVANT_TILE = CoordGrid(2521, 4780)
    }
}
