package org.rsmod.api.combat.commons.ranged

import dev.openrune.types.ItemServerType
import dev.openrune.util.Wearpos
import org.rsmod.api.player.quiver
import org.rsmod.api.player.righthand
import org.rsmod.api.player.worn.DizanasQuiver
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.type.getOrNull

public object DizanasQuiverAmmo {
    /**
     * Makes the stored ammunition fire when the worn ammo slot cannot. The worn slot is always
     * tried first; only when it is empty or does not fit [player]'s weapon, and the stored stack
     * does, the two stacks trade places so every other combat path keeps reading `player.quiver`.
     *
     * @return `true` if the stacks traded places.
     */
    public fun refillWornAmmo(player: Player): Boolean {
        if (!DizanasQuiver.isWorn(player)) {
            return false
        }
        val stored = DizanasQuiver.storedType(player) ?: return false
        val weapon = getOrNull(player.righthand) ?: return false
        if (!weapon.isCategoryType("category.bow") && !weapon.isCategoryType("category.crossbow")) {
            return false
        }
        if (!fits(weapon, stored)) {
            return false
        }

        val worn = player.quiver
        val wornType = getOrNull(worn)
        if (worn != null && wornType != null) {
            if (fits(weapon, wornType) || !DizanasQuiver.isStorable(wornType) || worn.vars != 0) {
                return false
            }
        }

        val amount = DizanasQuiver.storedAmount(player)
        player.worn[Wearpos.Quiver.slot] = InvObj(stored, amount)
        DizanasQuiver.setStored(player, worn?.id ?: -1, worn?.count ?: 0)
        return true
    }

    private fun fits(weapon: ItemServerType, ammo: ItemServerType): Boolean {
        val validation =
            if (weapon.isCategoryType("category.crossbow")) {
                RangedAmmunition.validateBolts(weapon, ammo)
            } else {
                RangedAmmunition.validateArrows(weapon, ammo)
            }
        return validation is RangedAmmunition.Validation.Valid
    }
}
