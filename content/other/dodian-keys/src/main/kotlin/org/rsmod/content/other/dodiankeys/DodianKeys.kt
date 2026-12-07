package org.rsmod.content.other.dodiankeys

import org.rsmod.game.entity.Player

object DodianKeys {
    const val RED = "obj.redkey"
    const val ORANGE = "obj.orangekey"
    const val YELLOW = "obj.yellowkey"
    const val SHINY = "obj.ikov_shinykey"
    const val CRYSTAL = "obj.crystal_key"
    const val CYAN_CRYSTAL = "obj.powering_crystal3"
    const val GREY_CRYSTAL = "obj.powering_crystal4"

    private const val BANK = "inv.bank"

    private val MASTER_KEY_OPENS = setOf(RED, ORANGE, YELLOW, CRYSTAL)

    fun holdsInInventory(player: Player, key: String): Boolean = key in player.inv

    fun holds(player: Player, key: String): Boolean =
        holdsInInventory(player, key) || player.invMap[BANK]?.contains(key) == true

    fun opens(player: Player, key: String): Boolean =
        holds(player, key) || (key in MASTER_KEY_OPENS && holds(player, SHINY))
}

fun Player.holdsKey(key: String): Boolean = DodianKeys.opens(this, key)
