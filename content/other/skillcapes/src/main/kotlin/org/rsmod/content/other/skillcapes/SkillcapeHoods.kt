package org.rsmod.content.other.skillcapes

import dev.openrune.types.ItemServerType
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.player.output.mes
import org.rsmod.game.entity.Player

fun Player.receiveHood(hood: ItemServerType): Boolean {
    if (!invAdd(inv, hood.internalName, 1).success) {
        mes(NO_HOOD_SPACE)
        return false
    }
    return true
}

const val NO_HOOD_SPACE = "Not enough of space to get a skillcape hood."
