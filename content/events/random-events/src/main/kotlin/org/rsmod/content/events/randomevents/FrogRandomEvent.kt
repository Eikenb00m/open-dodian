package org.rsmod.content.events.randomevents

import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.game.entity.Npc
import org.rsmod.plugin.scripts.ScriptContext

@Singleton
class FrogRandomEvent
@Inject
constructor(events: RandomEvents, rooms: EventVisits, private val rewards: RandomEventRewards) :
    VisitRandomEvent("frog", INVITATION, events, rooms) {
    override fun greeting(name: String): String = "Ribbit! Ribbit, $name!"

    override fun callouts(name: String): List<String> =
        listOf("Ribbit, $name?", "Ribbit ribbit!", "Please, $name, ribbit!")

    override fun ScriptContext.eventStartup() {
        onOpNpc1(ROYAL) { royal(it.npc) }
        onOpNpc1(DECOY) { decoy(it.npc) }
    }

    override suspend fun ProtectedAccess.interact(npc: Npc) {
        startDialogue(npc) {
            chatNpc(
                sad,
                "Ribbit... ${player.displayName}, I'm not really a frog! A wizard cursed me. " +
                    "Please come to the swamp and find the royal frog among us.",
            )
        }
        val room = rooms.enter(player, EVENT)
        if (room == null) {
            mes("Nothing happens.")
            return
        }
        rooms.spawn(room, ROYAL, EventVisits.HOST)
        for (role in DECOY_ROLES) {
            rooms.spawn(room, DECOY, role)
        }
    }

    private suspend fun ProtectedAccess.royal(npc: Npc) {
        if (hostOf(npc) == null) return
        var kissed = false
        startDialogue(npc) {
            chatNpc(sad, "Ribbit... only a kind soul can break this spell.")
            val choice =
                choice3("Kiss the frog", KISS, "Pat the frog", PAT, "Leave the swamp", LEAVE)
            if (choice == LEAVE) {
                chatPlayer(neutral, "I should be going.")
                return@startDialogue
            }
            kissed = true
            chatPlayer(happy, if (choice == KISS) "*Mwah*" else "*Pat pat*")
            chatNpc(
                happy,
                "I'm free! Thank you, ${player.displayName}! Take this frog token. The clothes " +
                    "shop in Varrock will trade it for a royal frog outfit or a frog mask.",
            )
        }
        if (kissed) rewards.give(player, TOKEN)
        rooms.leave(player)
    }

    private suspend fun ProtectedAccess.decoy(npc: Npc) {
        if (hostOf(npc) == null) return
        var leave = false
        startDialogue(npc) {
            chatNpc(neutral, "Ribbit.")
            leave = choice2("Keep looking", false, "Leave the swamp", true)
        }
        if (leave) rooms.leave(player)
    }

    companion object {
        const val INVITATION = "npc.macro_frog_crier"
        const val ROYAL = "npc.macro_frog_sulking"
        const val DECOY = "npc.macro_frog_noncombat"
        const val TOKEN = "obj.macro_frog_token"
        const val EVENT = 1
        private val DECOY_ROLES = 3..6
        private const val KISS = 1
        private const val PAT = 2
        private const val LEAVE = 3
    }
}
