package org.rsmod.content.bosses.headmourner

object HeadMournerTrueDamage {
    const val NPC = "npc.head_mourner"
    const val ONE_IN = 5
    const val MAX_HIT = 24
    const val SHOUT = "Get out of my farm!"

    private const val MIN_FRACTION = 0.2
    private const val SPREAD_FRACTION = 0.6

    fun triggers(roll: (maxExclusive: Int) -> Int): Boolean = roll(ONE_IN) == 0

    fun damage(maxHit: Int, roll: (maxInclusive: Int) -> Int): Int {
        val min = (maxHit * MIN_FRACTION).toInt()
        val spread = (maxHit * SPREAD_FRACTION).toInt() - min
        return min + roll(spread)
    }
}
