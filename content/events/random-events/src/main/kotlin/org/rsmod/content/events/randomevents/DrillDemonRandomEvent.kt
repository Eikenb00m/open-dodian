package org.rsmod.content.events.randomevents

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.enums.enum
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.random.GameRandom
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpNpc1
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.ScriptContext

private var Player.postOne by intVarBit("varbit.macro_drilldemon_post_1")
private var Player.postTwo by intVarBit("varbit.macro_drilldemon_post_2")
private var Player.postThree by intVarBit("varbit.macro_drilldemon_post_3")
private var Player.postFour by intVarBit("varbit.macro_drilldemon_post_4")

private fun Player.setPost(mat: Int, value: Int) {
    when (mat) {
        1 -> postOne = value
        2 -> postTwo = value
        3 -> postThree = value
        else -> postFour = value
    }
}

@Singleton
class DrillDemonRandomEvent
@Inject
constructor(
    events: RandomEvents,
    rooms: EventVisits,
    private val outfits: EventOutfits,
    private val random: GameRandom,
) : VisitRandomEvent("drill_demon", INVITATION, events, rooms) {
    private class Drill(var signs: List<Int>, var target: Int, var streak: Int = 0)

    private val names by lazy { enum<Int, String>(NAMES_ENUM).backing }
    private val anims by lazy {
        enum<Int, Int>(ANIMS_ENUM).backing.mapNotNull { (key, seq) ->
            seq?.let { key to RSCM.getReverseMapping(RSCMType.SEQ, it) }
        }.toMap()
    }
    private val posts by lazy { enum<Int, Int>(POSTS_ENUM).backing }

    override fun greeting(name: String): String = "Hey, you there, $name! Eyes front!"

    override fun callouts(name: String): List<String> =
        listOf("Move it, $name!", "Over here, maggot!", "I'm talking to you, $name!")

    override fun ScriptContext.eventStartup() {
        onOpNpc1(DEMON) { talk(it.npc) }
        for ((index, mat) in MATS.withIndex()) {
            onOpLoc1(mat) { useMat(index + 1) }
        }
    }

    override suspend fun ProtectedAccess.interact(npc: Npc) {
        startDialogue(npc) {
            chatNpc(
                angry,
                "${player.displayName}! You look like you need some discipline. Get down to the " +
                    "training ground, now!",
            )
        }
        val room = rooms.enter(player, EVENT)
        if (room == null) {
            mes("Nothing happens.")
            return
        }
        val demon = rooms.spawn(room, DEMON, EventVisits.HOST)
        val drill = Drill(emptyList(), 0)
        room.state = drill
        newRound(player, drill, demon)
    }

    private fun newRound(player: Player, drill: Drill, demon: Npc?) {
        drill.signs = (1..EXERCISES).sortedBy { random.of(SHUFFLE_RANGE) }
        drill.target = random.pick((1..EXERCISES).toList())
        for ((index, exercise) in drill.signs.withIndex()) {
            player.setPost(index + 1, postValue(POST_LOCS[index], exercise))
        }
        demon?.say("Give me ${names[drill.target]}!")
    }

    private fun postValue(post: String, exercise: Int): Int {
        val loc = posts[exercise] ?: return 0
        val multi = ServerCacheManager.getObject(post.asRSCM(RSCMType.LOC))?.multiLoc ?: return 0
        return multi.indexOfFirst { (it and LOC_ID_MASK) == loc }.coerceAtLeast(0)
    }

    private suspend fun ProtectedAccess.useMat(mat: Int) {
        val room = rooms.roomOf(player) ?: return
        val drill = room.state as? Drill ?: return
        val demon = room.npcs.firstOrNull()
        val exercise = drill.signs[mat - 1]
        val anim = anims[exercise] ?: return
        anim(anim)
        delayBySeq(anim)
        resetAnim()
        if (exercise == drill.target) {
            drill.streak++
            mes("You complete the exercise correctly. (${drill.streak}/$GOAL)")
        } else {
            drill.streak = 0
            demon?.say("Wrong mat, ${player.displayName}! Start over!")
            mes("That was the wrong exercise. Your count starts again.")
        }
        if (drill.streak >= GOAL) {
            startDialogue {
                mesbox("Sergeant Damien nods. 'Not bad, recruit. Dismissed.'")
            }
            outfits.grant(player, EventOutfits.CAMO, 1)
            finish()
            return
        }
        newRound(player, drill, demon)
    }

    private fun ProtectedAccess.finish() {
        for (mat in 1..MATS.size) {
            player.setPost(mat, 0)
        }
        rooms.leave(player)
    }

    private suspend fun ProtectedAccess.talk(npc: Npc) {
        val room = hostOf(npc) ?: return
        val drill = room.state as? Drill ?: return
        var leave = false
        startDialogue(npc) {
            chatNpc(
                angry,
                "Drop and give me ${names[drill.target]}, ${player.displayName}! Use the mat " +
                    "whose sign shows it.",
            )
            leave = choice2("Yes, sir!", false, "I want out of here.", true)
        }
        if (leave) finish()
    }

    companion object {
        const val INVITATION = "npc.macro_drilldemon_invitation"
        const val DEMON = "npc.macro_drilldemon"
        const val EVENT = 3
        const val NAMES_ENUM = "random_event_drill_exercise_names"
        const val ANIMS_ENUM = "random_event_drill_exercise_anims"
        const val POSTS_ENUM = "random_event_drill_exercise_posts"
        val MATS =
            listOf(
                "loc.barrack_mat_1",
                "loc.barrack_mat_2",
                "loc.barrack_mat_3",
                "loc.barrack_mat_4",
            )
        val POST_LOCS =
            listOf(
                "loc.barrack_mat_post_1",
                "loc.barrack_mat_post_2",
                "loc.barrack_mat_post_3",
                "loc.barrack_mat_post_4",
            )
        private const val EXERCISES = 4
        private const val GOAL = 4
        private const val SHUFFLE_RANGE = 1_000_000
        private const val LOC_ID_MASK = 0xFFFF
    }
}
