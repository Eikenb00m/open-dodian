package org.rsmod.content.bosses.keydungeon

object KeyDungeonBoss {
    const val SAN_TOJALON = "npc.san_tojalon"
    const val BLACK_KNIGHT_TITAN = "npc.black_knight_titan"
    const val JUNGLE_DEMON = "npc.mm_demon"

    const val SAN_TOJALON_SHOUT = "Let the shadow protect me!"
    const val BLACK_KNIGHT_TITAN_SHOUT = "GRRRRR!"

    const val BOOST_ONE_IN = 5
    const val BOOST_AMOUNT = 60
    const val BOOST_EXTRA_DELAY = 1

    const val MAGIC_ONE_IN = 5
    const val HEAL_ONE_IN = 2
    const val WEAK_MAGIC_PERCENT = 90
    const val HEAL_MAGIC_PERCENT = 110

    /** Self-boosts fire only while the stat is at or below half of its base, one attack in five. */
    fun boostTriggers(current: Int, base: Int, roll: (maxExclusive: Int) -> Int): Boolean =
        current <= base / 2 && roll(BOOST_ONE_IN) == 0

    fun boosted(current: Int): Int = current + BOOST_AMOUNT

    fun magicTriggers(roll: (maxExclusive: Int) -> Int): Boolean = roll(MAGIC_ONE_IN) == 0

    fun heals(roll: (maxExclusive: Int) -> Int): Boolean = roll(HEAL_ONE_IN) == 0

    fun magicMaxHit(baseMaxHit: Int, heals: Boolean): Int =
        baseMaxHit * (if (heals) HEAL_MAGIC_PERCENT else WEAK_MAGIC_PERCENT) / 100

    /** A healing cast restores as many hitpoints as it deals; the weak cast heals nothing. */
    fun healAmount(damage: Int, heals: Boolean): Int = if (heals) damage else 0
}
