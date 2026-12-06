package org.rsmod.content.events.randomevents

import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.enums.enum
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.random.GameRandom
import org.rsmod.api.script.onOpNpc1
import org.rsmod.game.entity.Npc
import org.rsmod.plugin.scripts.ScriptContext

@Singleton
class MimeRandomEvent
@Inject
constructor(
    events: RandomEvents,
    rooms: EventVisits,
    private val outfits: EventOutfits,
    private val random: GameRandom,
) : VisitRandomEvent("mime", INVITATION, events, rooms) {
    private class Performance(var correct: Int = 0)

    private val names by lazy { enum<Int, String>(NAMES_ENUM).backing }
    private val anims by lazy {
        enum<Int, Int>(ANIMS_ENUM).backing.mapNotNull { (key, seq) ->
            seq?.let { key to RSCM.getReverseMapping(RSCMType.SEQ, it) }
        }.toMap()
    }

    override fun greeting(name: String): String = "Greetings, $name."

    override fun callouts(name: String): List<String> =
        listOf("A moment, $name.", "Do come along, $name.", "Hello, $name?")

    override fun ScriptContext.eventStartup() {
        onOpNpc1(MIME) { perform(it.npc) }
    }

    override suspend fun ProtectedAccess.interact(npc: Npc) {
        startDialogue(npc) {
            chatNpc(
                happy,
                "${player.displayName}, I know a mime who needs an audience, and someone to copy " +
                    "his moves. Would you step through?",
            )
        }
        val room = rooms.enter(player, EVENT)
        if (room == null) {
            mes("Nothing happens.")
            return
        }
        room.state = Performance()
        rooms.spawn(room, MIME, EventVisits.HOST)
        mes("The Mime bows. Talk to him to begin the performance.")
    }

    private suspend fun ProtectedAccess.perform(npc: Npc) {
        val room = hostOf(npc) ?: return
        val show = room.state as? Performance ?: return
        while (show.correct < GOAL) {
            val emote = random.pick(names.keys.toList())
            val anim = anims[emote] ?: return
            npc.anim(anim)
            delayBySeq(anim)
            var picked = 0
            startDialogue(npc) { picked = pickEmote() }
            val picture = anims[picked]
            if (picture != null) {
                anim(picture)
                delayBySeq(picture)
                resetAnim()
            }
            if (picked == emote) {
                show.correct++
                npc.anim(CHEER)
                mes("The Mime cheers. (${show.correct}/$GOAL)")
            } else {
                npc.anim(CRY)
                mes("That wasn't the move. The Mime cries.")
            }
            delay(2)
        }
        outfits.grant(player, EventOutfits.MIME, random.of(1, 2))
        rooms.leave(player)
    }

    private suspend fun Dialogue.pickEmote(): Int {
        var page = 0
        while (true) {
            val first = page * PAGE_SIZE + 1
            val picked =
                choice5(
                    names.getValue(first).orEmpty(),
                    first,
                    names.getValue(first + 1).orEmpty(),
                    first + 1,
                    names.getValue(first + 2).orEmpty(),
                    first + 2,
                    names.getValue(first + 3).orEmpty(),
                    first + 3,
                    if (page == 0) "More..." else "Previous...",
                    SWITCH_PAGE,
                    "Which move did the Mime make?",
                )
            if (picked != SWITCH_PAGE) return picked
            page = 1 - page
        }
    }

    companion object {
        const val INVITATION = "npc.macro_mime_invitation"
        const val MIME = "npc.macro_mime"
        const val NAMES_ENUM = "random_event_mime_emote_names"
        const val ANIMS_ENUM = "random_event_mime_emote_anims"
        const val CHEER = "seq.emote_cheer"
        const val CRY = "seq.emote_cry"
        const val EVENT = 4
        private const val GOAL = 4
        private const val PAGE_SIZE = 4
        private const val SWITCH_PAGE = -1
    }
}
