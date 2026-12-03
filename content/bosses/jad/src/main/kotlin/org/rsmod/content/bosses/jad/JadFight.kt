package org.rsmod.content.bosses.jad

object JadFight {
    const val NPC = "npc.dodian_tztok_jad"
    const val ATTACK_RATE = 8
    const val RADIUS = 12
    const val MAX_HIT = 97

    const val MELEE_WEIGHT = 10
    const val MAGIC_WEIGHT = 1
    const val RANGED_WEIGHT = 1
    const val MAX_LOOT_ROLLS = 4

    /**
     * The players that get a loot roll besides [hero]: the biggest damage dealers after the hero,
     * so that the kill hands out at most [MAX_LOOT_ROLLS] rolls in total.
     */
    fun extraRollRecipients(damageByPlayer: List<Pair<Long, Int>>, hero: Long): List<Long> =
        damageByPlayer
            .filter { (player, damage) -> player != hero && damage > 0 }
            .sortedByDescending { (_, damage) -> damage }
            .map { (player, _) -> player }
            .take(MAX_LOOT_ROLLS - 1)
}
