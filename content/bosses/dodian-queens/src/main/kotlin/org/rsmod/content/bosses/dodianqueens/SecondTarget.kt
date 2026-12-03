package org.rsmod.content.bosses.dodianqueens

data class Contender<T>(val player: T, val damage: Int, val eligible: Boolean)

object SecondTarget {
    fun <T> pick(contenders: List<Contender<T>>, first: T?): T? =
        contenders
            .filter { it.eligible && it.player != first }
            .maxByOrNull { it.damage }
            ?.player
}
