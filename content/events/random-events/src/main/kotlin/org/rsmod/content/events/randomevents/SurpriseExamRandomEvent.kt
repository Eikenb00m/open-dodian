package org.rsmod.content.events.randomevents

import dev.openrune.types.ItemServerType
import dev.openrune.types.enums.enum
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.game.entity.Npc
import org.rsmod.map.CoordGrid

@Singleton
class SurpriseExamRandomEvent
@Inject
constructor(events: RandomEvents, private val support: RoomSupport) :
    RandomEvent("surprise_exam", INVITATION, null, events) {
    private val eventRooms = support.rooms

    override fun greeting(name: String): String = "Psst, $name! Over here!"

    override fun callouts(name: String): List<String> =
        listOf("Hey, $name!", "Class is starting, $name!", "Ehem... $name?")

    override suspend fun ProtectedAccess.interact(npc: Npc) {
        var accepted = false
        startDialogue(npc) {
            chatNpc(
                happy,
                "Hello, ${player.displayName}! Mr. Mordaut is giving a surprise exam and you're " +
                    "invited. Shall I take you there?",
            )
            accepted = choice2("Yes, take me to the exam.", true, "No thanks.", false)
            if (!accepted) chatNpc(sad, "Suit yourself.")
        }
        if (!accepted) return
        val room =
            eventRooms.enter(player, KIND, SQUARE_X, SQUARE_Z, ARRIVAL, TIME_LIMIT_TICKS)
                ?: return mes("Nothing happens.")
        val teacher = eventRooms.spawn(room, TEACHER, TEACHER_TILE)
        try {
            delay(2)
            teacher.facePlayer(player)
            startDialogue(teacher) {
                chatNpc(
                    neutral,
                    "Welcome to my classroom, ${player.displayName}. Get $QUESTIONS answers right " +
                        "and you may go. Let us begin.",
                )
            }
            var solved = 0
            while (solved < QUESTIONS) {
                val question = question()
                val picked = roomChoose(question.options, "Which belongs with: ${question.hint}?")
                if (picked == question.answer) {
                    solved++
                } else {
                    startDialogue(teacher) { chatNpc(angry, "Wrong! Think again.") }
                }
            }
            startDialogue(teacher) {
                chatNpc(happy, "Well done. You pass. Use any door to leave, and take this.")
            }
            if (eventRooms.leave(player)) support.gift(player, RoomSupport.GIFTS)
        } finally {
            eventRooms.leave(player)
        }
    }

    private class Question(
        val hint: String,
        val options: List<Pair<String, ItemServerType>>,
        val answer: ItemServerType,
    )

    private fun question(): Question {
        val byCategory =
            enum<ItemServerType, Int>(QuizMasterRandomEvent.ITEMS)
                .backing
                .entries
                .mapNotNull { (item, group) -> group?.let { it to item } }
                .groupBy({ it.first }, { it.second })
        val names = support.numbered(CATEGORIES).toMap()
        val groups = support.shuffled(byCategory.keys)
        val answer = support.random.pick(byCategory.getValue(groups[0]))
        val others = support.shuffled(groups.drop(1).flatMap { byCategory.getValue(it) }).take(3)
        val options = support.shuffled(others + answer).map { it.name to it }
        return Question(names.getValue(groups[0]), options, answer)
    }

    companion object {
        const val KIND = "surprise_exam"
        const val INVITATION = "npc.pattern_invitation"
        const val TEACHER = "npc.pattern_teacher"
        const val CATEGORIES = "random_event_quiz_categories"
        const val QUESTIONS = 3
        const val SQUARE_X = 29
        const val SQUARE_Z = 78
        const val TIME_LIMIT_TICKS = 3000
        val ARRIVAL = CoordGrid(1886, 5026)
        val TEACHER_TILE = CoordGrid(1886, 5029)
    }
}
