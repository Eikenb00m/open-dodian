package org.rsmod.content.bosses.dodianqueens

enum class LootOutcome {
    NotEligible,
    Won,
    Lost,
}

object QueenLoot {
    const val BASE_PERCENT = 10.0
    const val MIN_SHARE_PERCENT = 5.0

    const val WON = "You managed to roll for the loot!"
    const val LOST = "Unlucky! Better luck next time."
    const val NOT_ELIGIBLE = "You were not eligible for the drop!"

    fun sharePercent(dealt: Int, maxHealth: Int): Double = dealt * 100.0 / maxHealth

    fun chancePercent(dealt: Int, maxHealth: Int): Double =
        BASE_PERCENT + sharePercent(dealt, maxHealth)

    /** [rollPercent] is in `(0, 100]`; the roll wins when it is at or below the chance. */
    fun outcome(dealt: Int, maxHealth: Int, rollPercent: Double): LootOutcome =
        when {
            sharePercent(dealt, maxHealth) < MIN_SHARE_PERCENT -> LootOutcome.NotEligible
            rollPercent <= chancePercent(dealt, maxHealth) -> LootOutcome.Won
            else -> LootOutcome.Lost
        }

    fun message(outcome: LootOutcome): String =
        when (outcome) {
            LootOutcome.NotEligible -> NOT_ELIGIBLE
            LootOutcome.Won -> WON
            LootOutcome.Lost -> LOST
        }
}
