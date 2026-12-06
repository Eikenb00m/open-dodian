package org.rsmod.content.areas.city.yanille.npcs

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.shops.Shops
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class YanilleShops @Inject constructor(private val shops: Shops) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1(SHOPKEEPER) { startDialogue(it.npc) { generalStoreDialogue() } }
        onOpNpc3(SHOPKEEPER) { player.openGeneralStore() }
        onOpNpc1(HORVIK) { startDialogue(it.npc) { horvikDialogue() } }
        onOpNpc3(HORVIK) { player.openWeaponShop() }
        onOpNpc1(BOW_SALESMAN) { startDialogue(it.npc) { bowSalesmanDialogue() } }
        onOpNpc3(BOW_SALESMAN) { player.openRangeStore() }
    }

    private suspend fun Dialogue.generalStoreDialogue() {
        chatNpc(happy, "Can I help you at all?")
        if (choice2("Yes please. What are you selling?", true, "No thanks.", false)) {
            player.openGeneralStore()
        } else {
            chatPlayer(neutral, "No thanks.")
        }
    }

    private suspend fun Dialogue.horvikDialogue() {
        chatNpc(happy, "Hello there! I have the finest weapons and armour in all of Yanille.")
        if (choice2("Let me see what you have.", true, "No thanks. I'm just looking around.", false)) {
            player.openWeaponShop()
        } else {
            chatPlayer(neutral, "No thanks. I'm just looking around.")
            chatNpc(neutral, "Well, come and see me if you're ever in need of a new sword!")
        }
    }

    private suspend fun Dialogue.bowSalesmanDialogue() {
        chatNpc(happy, "Good day! Bows, arrows and leather for every archer. Care to take a look?")
        if (choice2("Yes please.", true, "No thanks.", false)) {
            player.openRangeStore()
        } else {
            chatPlayer(neutral, "No thanks.")
            chatNpc(neutral, "Come back when you're running low on arrows.")
        }
    }

    private fun Player.openGeneralStore() =
        openShop("General Store", "inv.dodian_general_store", GENERAL_BUY_PERCENTAGE)

    private fun Player.openWeaponShop() =
        openShop("Weapon and Armour", "inv.dodian_weapon_armour_shop", SPECIALIST_BUY_PERCENTAGE)

    private fun Player.openRangeStore() =
        openShop("Range Store", "inv.dodian_range_store", SPECIALIST_BUY_PERCENTAGE)

    private fun Player.openShop(title: String, inv: String, buyPercentage: Double) {
        shops.open(
            player = this,
            title = title,
            shopInv = inv,
            buyPercentage = buyPercentage,
            sellPercentage = SELL_PERCENTAGE,
            changePercentage = CHANGE_PERCENTAGE,
        )
    }

    private companion object {
        const val SHOPKEEPER = "npc.yanille_shopkeeper"
        const val HORVIK = "npc.yanille_horvik"
        const val BOW_SALESMAN = "npc.yanille_bow_salesman"
        const val SELL_PERCENTAGE = 100.0
        const val GENERAL_BUY_PERCENTAGE = 40.0
        const val SPECIALIST_BUY_PERCENTAGE = 60.0
        const val CHANGE_PERCENTAGE = 3.0
    }
}
