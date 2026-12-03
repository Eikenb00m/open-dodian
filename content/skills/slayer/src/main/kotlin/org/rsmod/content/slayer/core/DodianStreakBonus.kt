package org.rsmod.content.slayer.core

object DodianStreakBonus {

    const val FACTOR_DIVISOR = 11.0

    fun factor(streak: Int, factorByInterval: Map<Int, Int>): Int? {
        if (streak <= 0) return null
        return factorByInterval.keys
            .filter { it > 0 && streak % it == 0 }
            .maxOrNull()
            ?.let(factorByInterval::get)
    }

    fun xp(factor: Int, kills: Int, hitpoints: Int): Double =
        factor / FACTOR_DIVISOR * kills * hitpoints

    fun message(streak: Int): String =
        "You have gained some bonus experience from finishing your $streak task in a row."
}
