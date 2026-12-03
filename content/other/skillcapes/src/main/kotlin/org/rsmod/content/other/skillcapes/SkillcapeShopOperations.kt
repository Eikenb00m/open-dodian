package org.rsmod.content.other.skillcapes

import org.rsmod.api.player.output.mes
import org.rsmod.api.shops.operation.StandardShopOperations
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.Inventory
import org.rsmod.game.shop.Shop
import org.rsmod.game.type.getInvObj

class SkillcapeShopOperations(
    private val delegate: StandardShopOperations,
    private val rules: SkillcapeShopRules,
) : StandardShopOperations {
    override fun shopBuy(player: Player, sideInv: Inventory, shop: Shop, slot: Int, request: Int) {
        val obj = shop.inv[slot] ?: return
        val failure = rules.buyFailure(player, getInvObj(obj))
        if (failure != null) {
            player.mes(failure)
            return
        }
        delegate.shopBuy(player, sideInv, shop, slot, request)
    }

    override fun examineShopValue(player: Player, shop: Shop, slot: Int) =
        delegate.examineShopValue(player, shop, slot)

    override fun examineInvValue(player: Player, sideInv: Inventory, shop: Shop, slot: Int) =
        delegate.examineInvValue(player, sideInv, shop, slot)

    override fun invSell(player: Player, sideInv: Inventory, shop: Shop, slot: Int, request: Int) =
        delegate.invSell(player, sideInv, shop, slot, request)

    override fun examineDesc(player: Player, inv: Inventory, shop: Shop, slot: Int) =
        delegate.examineDesc(player, inv, shop, slot)
}
