package org.rsmod.content.other.skillcapes

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import jakarta.inject.Inject
import org.rsmod.api.enums.DodianSkillcapeEnums.dodian_skillcape_hoods
import org.rsmod.api.enums.DodianSkillcapeEnums.dodian_skillcape_prices
import org.rsmod.api.enums.DodianSkillcapeEnums.dodian_skillcape_trimmed_xp
import org.rsmod.api.enums.DodianSkillcapeEnums.dodian_skillcape_trims
import org.rsmod.api.market.MarketPrices
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.output.mes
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
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/**
 * Dodian's Cape Shop at the Legends' Guild salesman (plus the hood handed out when a cape is used on
 * him) and the team cape shop run by Dori in Edgeville.
 * Wearing requirements live in the equip op, see [SkillcapeRequirements].
 */
class SkillcapesScript
@Inject
constructor(
    private val shops: Shops,
    private val shopOps: ShopOperationMap,
    private val restockProcess: ShopRestockProcess,
    private val marketPrices: MarketPrices,
    private val eventBus: EventBus,
) : PluginScript() {
    override fun ScriptContext.startup() {
        registerShopOperations()
        EquipRestrictions.register(SkillcapeRequirements::failure)
        onOpNpc1(CAPE_SELLER) { startDialogue(it.npc) { capeSellerDialogue() } }
        onOpNpc3(CAPE_SELLER) { player.openCapeShop() }
        onOpNpcU(CAPE_SELLER) { giveHood(it.npc, it.objType) }
        onOpNpc1(TEAM_CAPE_SELLER) { player.openTeamCapeShop() }
        onOpNpc3(TEAM_CAPE_SELLER) { player.openTeamCapeShop() }
    }

    private val hoods by lazy {
        dodian_skillcape_hoods.backing.entries.associate { it.key.id to it.value }
    }

    private val trimmedXp by lazy {
        dodian_skillcape_trimmed_xp.backing.entries.associate { it.key.id to it.value }
    }

    private val capeStock by lazy {
        val trimmed = dodian_skillcape_trims.backing.entries.associate { it.key.id to it.value }
        SkillcapeShopStock(
            capes = dodian_skillcape_trims.backing.keys.toList(),
            trimmedOf = { cape -> trimmed[cape.id] },
            trimmedXp = { type -> trimmedXp[type.id] },
        )
    }

    private fun registerShopOperations() {
        val prices = dodian_skillcape_prices.backing.entries.associate { it.key.id to it.value }
        val standard =
            StandardCurrencyShopOperations(
                currency = InvObjShopCurrency("obj.coins", "coin"),
                restockProcess = restockProcess,
                marketPrices = marketPrices,
                eventBus = eventBus,
                costOf = { type -> prices[type.id] ?: type.cost },
            )
        val rules = SkillcapeShopRules { type -> trimmedXp[type.id] }
        shopOps.register(CURRENCY, SkillcapeShopOperations(standard, rules))
    }

    private fun Player.openCapeShop() {
        if (capeStock.restock(this, invMap.getOrPut(SHOP_INV)) == 0) {
            mes(NO_CAPES)
            return
        }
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

    private fun Player.openTeamCapeShop() {
        shops.open(
            player = this,
            title = "Team Cape Shop",
            shopInv = TEAM_SHOP_INV,
            buyPercentage = 100.0,
            sellPercentage = 100.0,
            changePercentage = 0.0,
        )
    }

    private suspend fun Dialogue.capeSellerDialogue() {
        chatNpc(happy, "Welcome! I sell capes of accomplishment to those who have truly mastered a skill.")
        val mastered = capeStock.capesFor(player).size
        if (mastered == 0) {
            chatNpc(neutral, "Come back once you have reached level 99 in a skill. I will have a cape ready for you.")
            return
        }
        val skills = if (mastered == 1) "a skill" else "$mastered skills"
        chatNpc(happy, "I can see you have mastered $skills. Impressive!")
        when (
            choice4(
                "Show me your capes.",
                CapeTopic.Shop,
                "Can I have a hood for my cape?",
                CapeTopic.Hood,
                "What is a trimmed cape?",
                CapeTopic.Trimmed,
                "No thanks.",
                CapeTopic.Leave,
            )
        ) {
            CapeTopic.Shop -> {
                chatPlayer(quiz, "Could you show me your capes?")
                chatNpc(happy, "Of course! Each one costs 1.5 million coins.")
                player.openCapeShop()
            }
            CapeTopic.Hood -> {
                chatPlayer(quiz, "Can I have a hood for my cape?")
                chatNpc(happy, "Certainly! Just hand me your cape and I will give you a matching hood.")
            }
            CapeTopic.Trimmed -> {
                chatPlayer(quiz, "What is a trimmed cape?")
                chatNpc(
                    neutral,
                    "Once you have 50 million experience in a skill, I sell you the trimmed " +
                        "version of its cape instead.",
                )
            }
            CapeTopic.Leave -> chatPlayer(neutral, "No thanks.")
        }
    }

    private enum class CapeTopic {
        Shop,
        Hood,
        Trimmed,
        Leave,
    }

    private suspend fun ProtectedAccess.giveHood(npc: Npc, obj: ItemServerType) {
        val hood = hoods[obj.id]
        if (hood == null || obj.id == maxCapeId) {
            mes("Nothing interesting happens.")
            return
        }
        if (player.receiveHood(hood)) {
            startDialogue(npc) { chatNpc(happy, "Here, have a skillcape hood from me.") }
        }
    }

    private val maxCapeId by lazy { MAX_CAPE.asRSCM(RSCMType.OBJ) }

    private companion object {
        const val CAPE_SELLER = "npc.ranging_guild_armour_salesman"
        const val TEAM_CAPE_SELLER = "npc.dori"
        const val TEAM_SHOP_INV = "inv.dodian_team_cape_shop"
        const val SHOP_INV = "inv.dodian_cape_shop"
        const val NO_CAPES = "You need level 99 in a skill before you can buy its cape."
        const val CURRENCY = "currency.dodian_cape_gp"
        const val SELL_BACK_PERCENTAGE = 1_000_000.0 / 1_500_000.0 * 100.0
    }
}
