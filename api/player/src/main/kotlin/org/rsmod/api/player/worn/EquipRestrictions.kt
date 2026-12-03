package org.rsmod.api.player.worn

import dev.openrune.types.ItemServerType
import java.util.concurrent.CopyOnWriteArrayList
import org.rsmod.game.entity.Player

public object EquipRestrictions {
    private val checks = CopyOnWriteArrayList<(Player, ItemServerType) -> String?>()

    /** Registers a check returning the refusal message when [Player] may not equip the obj. */
    public fun register(check: (Player, ItemServerType) -> String?) {
        checks += check
    }

    internal fun failure(player: Player, type: ItemServerType): String? {
        for (check in checks) {
            check(player, type)?.let { return it }
        }
        return null
    }
}
