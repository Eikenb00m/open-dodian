package org.rsmod.content.events.randomevents

import dev.openrune.types.ItemServerType
import dev.openrune.types.enums.enum
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpHeld1
import org.rsmod.game.entity.Npc
import org.rsmod.plugin.scripts.ScriptContext

@Singleton
class QuizMasterRandomEvent
@Inject
constructor(events: RandomEvents, private val support: RoomSupport) :
    RandomEvent("quiz_master", QUIZ_MASTER, null, events) {
    override fun greeting(name: String): String = "Ah, $name! Care to join my quiz?"

    override fun callouts(name: String): List<String> =
        listOf("A contestant, $name?", "Step right up, $name!", "Ehem... $name?")

    override fun ScriptContext.eventStartup() {
        onOpHeld1(MYSTERY_BOX) { openBox() }
    }

    override suspend fun ProtectedAccess.interact(npc: Npc) {
        var accepted = false
        startDialogue(npc) {
            chatNpc(
                happy,
                "Welcome, ${player.displayName}! It's Odd One Out. Name the odd item four times in a " +
                    "row and you win a prize. Want to play?",
            )
            accepted = choice2("Yes, let's play.", true, "No thanks.", false)
            if (!accepted) chatNpc(sad, "A pity. Another time, then.")
        }
        if (!accepted) return
        var streak = 0
        while (streak < ROUNDS) {
            val question = question()
            val picked = roomChoose(question.options, "Which one is the odd one out?")
            if (picked == question.odd) {
                streak++
                mesbox("Correct! That's $streak in a row.")
            } else {
                streak = 0
                mesbox("Wrong, that one belongs with another. The count starts again.")
            }
        }
        val coins = roomChoose(listOf("1,000 coins" to true, "A mystery box" to false), "Choose your prize")
        if (coins) {
            support.rewards.give(player, RoomSupport.COINS, PRIZE_COINS)
        } else {
            support.rewards.give(player, MYSTERY_BOX)
        }
        startDialogue(npc) { chatNpc(happy, "Congratulations! Enjoy your prize.") }
    }

    private class Question(val options: List<Pair<String, ItemServerType>>, val odd: ItemServerType)

    private fun question(): Question {
        val byCategory =
            enum<ItemServerType, Int>(ITEMS).backing.entries.mapNotNull { (item, group) ->
                group?.let { it to item }
            }.groupBy({ it.first }, { it.second })
        val groups = support.shuffled(byCategory.keys)
        val pair = support.shuffled(byCategory.getValue(groups[0])).take(2)
        val odd = support.random.pick(byCategory.getValue(groups[1]))
        val options = support.shuffled(pair + odd).map { it.name to it }
        return Question(options, odd)
    }

    private suspend fun ProtectedAccess.openBox() {
        if (invDel(inv, MYSTERY_BOX).failure) return
        support.rewards.give(player, support.rewards.pick(BOX_CONTENTS))
    }

    companion object {
        const val QUIZ_MASTER = "npc.quiz_master"
        const val MYSTERY_BOX = "obj.macro_quiz_mystery_box"
        const val ITEMS = "random_event_quiz_items"
        const val BOX_CONTENTS = "random_event_mystery_box"
        const val ROUNDS = 4
        const val PRIZE_COINS = 1000
    }
}
