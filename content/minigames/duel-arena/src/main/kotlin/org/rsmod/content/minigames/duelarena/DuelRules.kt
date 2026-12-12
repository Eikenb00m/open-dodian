package org.rsmod.content.minigames.duelarena

enum class DuelStyle {
    Melee,
    Ranged,
    Magic,
}

enum class DuelRule(val bit: Int, val label: String, val component: String) {
    NoForfeit(0, "No Forfeit", "component.pvp_arena_legacyduel_options:option_forfeit"),
    NoMovement(1, "No Movement", "component.pvp_arena_legacyduel_options:option_movement"),
    NoWeaponSwitch(2, "No Weapon Switch", "component.pvp_arena_legacyduel_options:option_noswitch"),
    ShowInventories(3, "Show Inventories", "component.pvp_arena_legacyduel_options:option_showinv"),
    NoRanged(4, "No Ranged", "component.pvp_arena_legacyduel_options:option_ranged"),
    NoMelee(5, "No Melee", "component.pvp_arena_legacyduel_options:option_melee"),
    NoMagic(6, "No Magic", "component.pvp_arena_legacyduel_options:option_magic"),
    NoDrinks(7, "No Drinks", "component.pvp_arena_legacyduel_options:option_potions"),
    NoFood(8, "No Food", "component.pvp_arena_legacyduel_options:option_food"),
    NoPrayer(9, "No Prayer", "component.pvp_arena_legacyduel_options:option_prayer"),
    FunWeapons(12, "Fun Weapons", "component.pvp_arena_legacyduel_options:option_funweapons"),
    NoSpecialAttacks(
        13,
        "No Special Attacks",
        "component.pvp_arena_legacyduel_options:option_specialattacks",
    ),
}

/** Worn slots the legacy interface can switch off; the bit in the rules is [WORN_BIT_BASE] + slot. */
val WORN_OPTION_SLOTS: List<Int> = listOf(0, 1, 2, 3, 4, 5, 7, 9, 10, 12, 13)

const val WORN_BIT_BASE = 14

val WORN_OPTION_COMPONENTS: Map<Int, String> =
    mapOf(
        0 to "component.pvp_arena_legacyduel_options:duel_wornoption0",
        1 to "component.pvp_arena_legacyduel_options:duel_wornoption1",
        2 to "component.pvp_arena_legacyduel_options:duel_wornoption2",
        3 to "component.pvp_arena_legacyduel_options:duel_wornoption3",
        4 to "component.pvp_arena_legacyduel_options:duel_wornoption4",
        5 to "component.pvp_arena_legacyduel_options:duel_wornoption5",
        7 to "component.pvp_arena_legacyduel_options:duel_wornoption7",
        9 to "component.pvp_arena_legacyduel_options:duel_wornoption9",
        10 to "component.pvp_arena_legacyduel_options:duel_wornoption10",
        12 to "component.pvp_arena_legacyduel_options:duel_wornoption12",
        13 to "component.pvp_arena_legacyduel_options:duel_wornoption13",
    )

val WORN_SLOT_NAMES: Map<Int, String> =
    mapOf(
        0 to "head",
        1 to "cape",
        2 to "amulet",
        3 to "weapon",
        4 to "body",
        5 to "shield",
        7 to "legs",
        9 to "hands",
        10 to "feet",
        12 to "ring",
        13 to "ammunition",
    )

@JvmInline
value class DuelRules(val bits: Int) {
    fun has(rule: DuelRule): Boolean = bits and (1 shl rule.bit) != 0

    fun wornBlocked(slot: Int): Boolean =
        slot in WORN_OPTION_SLOTS && bits and (1 shl (WORN_BIT_BASE + slot)) != 0

    fun blockedWornSlots(): List<Int> = WORN_OPTION_SLOTS.filter(::wornBlocked)

    fun toggled(bit: Int): DuelRules = DuelRules(bits xor (1 shl bit))

    fun isValidBit(bit: Int): Boolean =
        DuelRule.entries.any { it.bit == bit } ||
            bit - WORN_BIT_BASE in WORN_OPTION_SLOTS

    fun blocks(style: DuelStyle): Boolean =
        when (style) {
            DuelStyle.Melee -> has(DuelRule.NoMelee)
            DuelStyle.Ranged -> has(DuelRule.NoRanged)
            DuelStyle.Magic -> has(DuelRule.NoMagic)
        }

    fun hasUsableStyle(): Boolean = DuelStyle.entries.any { !blocks(it) }

    fun activeRules(): List<String> =
        DuelRule.entries.filter(::has).map { it.label } +
            blockedWornSlots().map { "No ${WORN_SLOT_NAMES.getValue(it)}" }

    fun describe(): String = activeRules().ifEmpty { listOf("Standard rules") }.joinToString(", ")

    companion object {
        val NONE = DuelRules(0)
    }
}

object DuelOutcome {
    /**
     * @param firstZero the player whose hitpoints reached zero first; it only matters when both are
     *   down in the same tick, and that player loses.
     * @return `true` when the player at index 0 loses.
     */
    fun firstLoses(hp0: Int, hp1: Int, firstZero: Int): Boolean =
        when {
            hp0 <= 0 && hp1 <= 0 -> firstZero == 0
            else -> hp0 <= 0
        }
}

object DuelCountdown {
    /** Forced-chat lines, one every [TICKS_PER_LINE] ticks, ending with the tick the fight begins. */
    val LINES: List<String> = listOf("It is time to D-D-D-DUEL!", "3", "2", "1", "Fight!")

    const val TICKS_PER_LINE: Int = 2

    const val FIGHT_DELAY_TICKS: Int = (5 - 1) * TICKS_PER_LINE + 1

    fun lineAt(ticksSinceStart: Int): String? =
        if (ticksSinceStart % TICKS_PER_LINE != 0) null
        else LINES.getOrNull(ticksSinceStart / TICKS_PER_LINE)

    fun finished(ticksSinceStart: Int): Boolean = ticksSinceStart >= FIGHT_DELAY_TICKS

    fun fightBegun(ticksSinceStart: Int): Boolean = ticksSinceStart >= FIGHT_DELAY_TICKS - 1
}
