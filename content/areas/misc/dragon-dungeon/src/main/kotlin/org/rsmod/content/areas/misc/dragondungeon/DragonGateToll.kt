package org.rsmod.content.areas.misc.dragondungeon

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.game.entity.Player

object DragonGateToll {
    const val BONES_REQUIRED = 5
    const val BONES = "obj.dragon_bones"
    const val NOTED_BONES = "obj.cert_dragon_bones"

    fun canPay(player: Player): Boolean =
        player.inv.count(BONES).toLong() + player.inv.count(NOTED_BONES) >= BONES_REQUIRED

    fun pay(player: Player): Boolean {
        if (!canPay(player)) return false
        val loose = minOf(player.inv.count(BONES), BONES_REQUIRED)
        val noted = BONES_REQUIRED - loose
        val result =
            player.invTransaction(player.inv) {
                val inv = select(player.inv)
                if (loose > 0) delete(inv, BONES.asRSCM(RSCMType.OBJ), count = loose)
                if (noted > 0) delete(inv, NOTED_BONES.asRSCM(RSCMType.OBJ), count = noted)
            }
        return result.success
    }
}
