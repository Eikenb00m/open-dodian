package org.rsmod.content.bosses.dodianqueens

enum class AttackStyle(val noun: String) {
    Melee("melee"),
    Ranged("ranged"),
    Magic("magic"),
}

object QueenStyle {
    const val VENENATIS = "npc.dodian_venenatis"
    const val KALPHITE_QUEEN = "npc.dodian_kalphite_queen"

    val ONLY_STYLE: Map<String, AttackStyle> =
        mapOf(VENENATIS to AttackStyle.Magic, KALPHITE_QUEEN to AttackStyle.Melee)

    fun denial(only: AttackStyle, used: AttackStyle): String? =
        if (only == used) null else "This monster can only be harmed by ${only.noun}."
}
