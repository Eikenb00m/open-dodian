package org.rsmod.content.skills.runecrafting.essencepouch

import jakarta.inject.Inject
import org.rsmod.api.death.PlayerDeathStorageHook
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj

/**
 * "Always empty essence pouches on death": the essence in every carried pouch goes to the grave
 * even when the pouch is kept, and always on a PvP death.
 */
class EssencePouchDeath @Inject constructor() : PlayerDeathStorageHook {
    private val Player.emptyEssencePouchOnDeath by boolVarBit("varbit.emptyondeath_essencepouch")

    override fun empty(player: Player, isPvpDeath: Boolean): List<InvObj> {
        if (!isPvpDeath && !player.emptyEssencePouchOnDeath) {
            return emptyList()
        }
        val contents = mutableListOf<InvObj>()
        for (tier in EssencePouch.Tier.entries) {
            if (tier.items.none { it in player.inv }) {
                continue
            }
            val amount = EssencePouch.storedAmount(player, tier)
            if (amount <= 0) {
                continue
            }
            val essence = EssencePouch.storedEssenceTypeName(player, tier) ?: EssencePouch.RUNE_ESSENCE
            contents += InvObj(essence, amount)
            EssencePouch.clearStorage(player, tier)
        }
        return contents
    }
}
