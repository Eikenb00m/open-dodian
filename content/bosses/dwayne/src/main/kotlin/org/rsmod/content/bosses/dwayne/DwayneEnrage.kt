package org.rsmod.content.bosses.dwayne

object DwayneEnrage {
    const val NPC = "npc.dodian_dwayne"
    const val ENRAGED_UNTIL_VARN = "varn.dwayne_enraged_until"
    const val HITPOINTS_PERCENT = 40
    const val DURATION_TICKS = 33
    const val ATTACK_PERCENT = 115
    const val ATTACK_RATE = 2

    enum class Event {
        Enraged,
        Calmed,
    }

    data class Update(val enragedUntil: Int, val enraged: Boolean, val event: Event?)

    /** [enragedUntil] is 0 until the one enrage of this life starts, then the tick it ends. */
    fun update(
        enragedUntil: Int,
        clock: Int,
        hitpoints: Int,
        maxHitpoints: Int,
        boosted: Boolean,
    ): Update {
        if (enragedUntil == 0) {
            val belowThreshold = hitpoints * 100 < maxHitpoints * HITPOINTS_PERCENT
            return if (belowThreshold) {
                Update(clock + DURATION_TICKS, enraged = true, event = Event.Enraged)
            } else {
                Update(0, enraged = false, event = null)
            }
        }
        if (clock < enragedUntil) {
            return Update(enragedUntil, enraged = true, event = null)
        }
        return Update(enragedUntil, enraged = false, event = if (boosted) Event.Calmed else null)
    }

    fun enragedAttack(baseAttack: Int): Int = baseAttack * ATTACK_PERCENT / 100
}
