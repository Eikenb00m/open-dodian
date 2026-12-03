package org.rsmod.content.events.randomevents

import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc2
import org.rsmod.game.entity.Npc
import org.rsmod.plugin.scripts.ScriptContext

@Singleton
class ForesterRandomEvent
@Inject
constructor(
    events: RandomEvents,
    rooms: EventVisits,
    private val outfits: EventOutfits,
) : VisitRandomEvent("forester", INVITATION, events, rooms) {
    override fun greeting(name: String): String = "Hey there, $name! Got a minute?"

    override fun callouts(name: String): List<String> =
        listOf("Psst, $name!", "Over here, $name!", "I need a hand, $name!")

    override fun ScriptContext.eventStartup() {
        onOpNpc1(FORESTER) { talk(it.npc) }
        for (pheasant in PHEASANTS) {
            onOpNpc2(pheasant) { kill(it.npc, pheasant) }
        }
    }

    override suspend fun ProtectedAccess.interact(npc: Npc) {
        startDialogue(npc) {
            chatNpc(
                happy,
                "Ah, ${player.displayName}! I'm after a pheasant for my supper, and my legs aren't " +
                    "what they were. Come to my clearing and bring me one.",
            )
        }
        val room = rooms.enter(player, EVENT)
        if (room == null) {
            mes("Nothing happens.")
            return
        }
        rooms.spawn(room, FORESTER, EventVisits.HOST)
        for ((index, pheasant) in PHEASANTS.withIndex()) {
            rooms.spawn(room, pheasant, FIRST_PHEASANT_ROLE + index)
        }
    }

    private suspend fun ProtectedAccess.kill(npc: Npc, type: String) {
        val room = hostOf(npc) ?: return
        if (inv.count(CARCASS) > 0) {
            mes("You already carry a pheasant carcass. Take it to the Freaky Forester.")
            return
        }
        if (inv.freeSpace() == 0) {
            mes("You don't have enough inventory space.")
            return
        }
        val role = FIRST_PHEASANT_ROLE + PHEASANTS.indexOf(type)
        delay(2)
        if (!npc.isSlotAssigned || invAdd(inv, CARCASS, 1).failure) return
        rooms.despawn(room, npc)
        rooms.spawn(room, type, role)
        mes("You kill the pheasant and pick up its carcass.")
    }

    private suspend fun ProtectedAccess.talk(npc: Npc) {
        if (hostOf(npc) == null) return
        if (inv.count(CARCASS) == 0) {
            var leave = false
            startDialogue(npc) {
                chatNpc(
                    neutral,
                    "I need a pheasant carcass, any pheasant will do. Kill one and bring it to me.",
                )
                leave = choice2("I'll find one.", false, "Take me back.", true)
            }
            if (leave) rooms.leave(player)
            return
        }
        if (invDel(inv, CARCASS, 1).failure) return
        startDialogue(npc) {
            chatNpc(happy, "Splendid! That'll make a fine supper. Here, take these as thanks.")
        }
        outfits.grant(player, EventOutfits.LEDERHOSEN, LEDERHOSEN_PIECES)
        rooms.leave(player)
    }

    companion object {
        const val INVITATION = "npc.macro_forester_invitation"
        const val FORESTER = "npc.macro_forester_m"
        const val CARCASS = "obj.raw_macro_pheasant"
        const val EVENT = 2
        val PHEASANTS =
            listOf(
                "npc.macro_pheasant_model_1",
                "npc.macro_pheasant_model_2",
                "npc.macro_pheasant_model_3",
                "npc.macro_pheasant_model_4",
            )
        private const val FIRST_PHEASANT_ROLE = 3
        private const val LEDERHOSEN_PIECES = 3
    }
}
