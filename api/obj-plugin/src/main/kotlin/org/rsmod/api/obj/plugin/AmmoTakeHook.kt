package org.rsmod.api.obj.plugin

import dev.openrune.types.ItemServerType
import dev.openrune.util.Wearpos
import jakarta.inject.Inject
import org.rsmod.api.player.hook.PlayerObjTakeStoreHook
import org.rsmod.api.player.quiver
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.player.worn.DizanasQuiver
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj

/**
 * "Ammo-picking behaviour": ammo picked up from the ground joins the matching stack in the worn
 * ammo slot, or in a worn Dizana's quiver, instead of the inventory.
 */
public class AmmoTakeHook @Inject constructor() : PlayerObjTakeStoreHook {
    private val Player.takeAmmo by boolVarBit("varbit.take_ammo_toggle")

    override fun canStore(player: Player, type: ItemServerType, count: Int): Boolean =
        player.takeAmmo && target(player, type, count) != null

    override fun store(player: Player, type: ItemServerType, count: Int): Boolean {
        if (!player.takeAmmo) {
            return false
        }
        when (target(player, type, count) ?: return false) {
            Target.Worn -> {
                val worn = checkNotNull(player.quiver)
                player.worn[Wearpos.Quiver.slot] = InvObj(type, worn.count + count)
            }
            Target.Quiver ->
                DizanasQuiver.setStored(player, type.id, DizanasQuiver.storedAmount(player) + count)
        }
        return true
    }

    private fun target(player: Player, type: ItemServerType, count: Int): Target? {
        if (count <= 0) {
            return null
        }
        val worn = player.quiver
        if (worn != null && worn.id == type.id && worn.vars == 0 && fits(worn.count, count)) {
            return Target.Worn
        }
        if (
            DizanasQuiver.isWorn(player) &&
                DizanasQuiver.storedType(player)?.id == type.id &&
                fits(DizanasQuiver.storedAmount(player), count)
        ) {
            return Target.Quiver
        }
        return null
    }

    private fun fits(current: Int, added: Int): Boolean =
        current.toLong() + added <= Int.MAX_VALUE

    private enum class Target {
        Worn,
        Quiver,
    }
}
