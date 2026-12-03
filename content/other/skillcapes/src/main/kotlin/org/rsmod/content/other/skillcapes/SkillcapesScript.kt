package org.rsmod.content.other.skillcapes

import dev.openrune.types.ItemServerType
import jakarta.inject.Inject
import org.rsmod.api.enums.DodianSkillcapeEnums.dodian_skillcape_hoods
import org.rsmod.api.enums.DodianSkillcapeEnums.dodian_skillcape_prices
import org.rsmod.api.enums.DodianSkillcapeEnums.dodian_skillcape_trimmed_xp
import org.rsmod.api.market.MarketPrices
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.worn.EquipRestrictions
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.script.onOpNpcU
import org.rsmod.api.shops.Shops
import org.rsmod.api.shops.currency.InvObjShopCurrency
import org.rsmod.api.shops.operation.ShopOperationMap
import org.rsmod.api.shops.operation.StandardCurrencyShopOperations
import org.rsmod.api.shops.restock.ShopRestockProcess
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/**
 * Dodian's Cape Shop, plus the skillcape hood handed out when a cape is used on the salesman.
 * Wearing requirements live in the equip op, see [SkillcapeRequirements].
 */
class SkillcapesScript
@Inject
constructor(
    private val shops: Shops,
    private val shopOps: ShopOperationMap,
    private val restockProcess: ShopRestockProcess,
    private val marketPrices: MarketPrices,
) : PluginScript() {
    override fun ScriptContext.startup() {
        registerShopOperations()
        EquipRestrictions.register(SkillcapeRequirements::failure)
        onOpNpc1(CAPE_SELLER) { player.openCapeShop() }
        onOpNpc3(CAPE_SELLER) { player.openCapeShop() }
        onOpNpcU(HOOD_GIVER) { giveHood(it.npc, it.objType) }
    }

    private val hoods by lazy {
        dodian_skillcape_hoods.backing.entries.associate { it.key.id to it.value }
    }

    private fun registerShopOperations() {
        val prices = dodian_skillcape_prices.backing.entries.associate { it.key.id to it.value }
        val trimmedXp = dodian_skillcape_trimmed_xp.backing.entries.associate { it.key.id to it.value }
        val standard =
            StandardCurrencyShopOperations(
                currency = InvObjShopCurrency("obj.coins", "coin"),
                restockProcess = restockProcess,
                marketPrices = marketPrices,
                costOf = { type -> prices[type.id] ?: type.cost },
            )
        val rules = SkillcapeShopRules { type -> trimmedXp[type.id] }
        shopOps.register(CURRENCY, SkillcapeShopOperations(standard, rules))
    }

    private fun Player.openCapeShop() {
        shops.open(
            player = this,
            title = "Cape Shop",
            shopInv = SHOP_INV,
            buyPercentage = SELL_BACK_PERCENTAGE,
            sellPercentage = 100.0,
            changePercentage = 0.0,
            currency = CURRENCY,
        )
    }

    private suspend fun ProtectedAccess.giveHood(npc: Npc, obj: ItemServerType) {
        val hood = hoods[obj.id]
        if (hood == null) {
            mes("Nothing interesting happens.")
            return
        }
        if (player.receiveHood(hood)) {
            startDialogue(npc) { chatNpc(happy, "Here, have a skillcape hood from me.") }
        }
    }

    private companion object {
        const val CAPE_SELLER = "npc.myths_guild_cape_seller"
        const val HOOD_GIVER = "npc.ranging_guild_armour_salesman"
        const val SHOP_INV = "inv.dodian_cape_shop"
        const val CURRENCY = "currency.dodian_cape_gp"
        const val SELL_BACK_PERCENTAGE = 1_000_000.0 / 1_500_000.0 * 100.0
    }
}
