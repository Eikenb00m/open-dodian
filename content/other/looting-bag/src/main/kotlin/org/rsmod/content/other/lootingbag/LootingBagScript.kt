package org.rsmod.content.other.lootingbag

import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.interf.IfButtonOp
import jakarta.inject.Inject
import org.rsmod.api.market.MarketPrices
import org.rsmod.api.player.events.interact.HeldBanksideEvents
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.startInvTransmit
import org.rsmod.api.player.stopInvTransmit
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onIfClose
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onIfOpen
import org.rsmod.api.script.onOpHeld1
import org.rsmod.api.script.onOpHeld2
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeld4
import org.rsmod.api.script.onOpHeldU
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.ui.ifSetEvents
import org.rsmod.content.interfaces.settings.scripts.SettingsSearch
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.type.getInvObj
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class LootingBagScript @Inject constructor(private val marketPrices: MarketPrices) :
    PluginScript() {
    private var Player.bankView by intVarBit("varbit.bank_viewcontainer")
    private var Player.storeAll by boolVarBit("varbit.lootingbag_useallitems")

    override fun ScriptContext.startup() {
        for (bag in listOf(LootingBag.BAG, LootingBag.OPEN_BAG)) {
            onOpHeld2(bag) { open(CHECK_MODE, CHECK_TITLE) }
            onOpHeld3(bag) { open(DEPOSIT_MODE, DEPOSIT_TITLE) }
            onOpHeld4(bag) { SettingsSearch.open(this, SETTINGS_SEARCH) }
            onOpHeldU(bag) { useOnBag(it.secondSlot) }
            onEvent<HeldBanksideEvents.Type>(bag.asRSCM(RSCMType.OBJ)) { player.bankView = 1 }
        }
        onOpHeld1(LootingBag.BAG) { swap(it.slot, LootingBag.OPEN_BAG, OPENED) }
        onOpHeld1(LootingBag.OPEN_BAG) { swap(it.slot, LootingBag.BAG, CLOSED) }

        onIfOpen(INTERFACE) { player.startInvTransmit(LootingBag.contents(player)) }
        onIfClose(INTERFACE) { player.stopInvTransmit(LootingBag.contents(player)) }
        onIfModalButton(ITEMS) { itemOp(it.comsub, it.op) }
    }

    private fun ProtectedAccess.open(mode: Int, title: String) {
        val bag = LootingBag.contents(player)
        player.sendPrices(if (mode == DEPOSIT_MODE) inv else bag)
        if (INTERFACE !in player.ui) {
            ifOpenSide(INTERFACE)
        }
        runClientScript(SETUP.asRSCM(RSCMType.CLIENTSCRIPT), mode, title)
        val events =
            if (mode == DEPOSIT_MODE) {
                arrayOf(IfEvent.Op1, IfEvent.Op2, IfEvent.Op3, IfEvent.Op4, IfEvent.Op9)
            } else {
                arrayOf(IfEvent.Op10)
            }
        ifSetEvents(ITEMS, bag.indices, *events)
    }

    private suspend fun ProtectedAccess.useOnBag(slot: Int) {
        val obj = inv[slot] ?: return
        val count =
            if (player.storeAll) {
                Int.MAX_VALUE
            } else {
                choice3("Store 1", 1, "Store 5", 5, "Store All", Int.MAX_VALUE, STORE_TITLE)
            }
        if (inv[slot]?.id != obj.id) {
            return
        }
        LootingBag.deposit(this, slot, count)
        if (INTERFACE in player.ui) {
            open(DEPOSIT_MODE, DEPOSIT_TITLE)
        }
    }

    private suspend fun ProtectedAccess.itemOp(slot: Int, op: IfButtonOp) {
        when (op) {
            IfButtonOp.Op1 -> store(slot, 1)
            IfButtonOp.Op2 -> store(slot, 5)
            IfButtonOp.Op3 -> store(slot, Int.MAX_VALUE)
            IfButtonOp.Op4 -> {
                val obj = inv[slot] ?: return
                val amount = countDialog()
                if (amount > 0 && inv[slot]?.id == obj.id) {
                    store(slot, amount)
                }
            }
            IfButtonOp.Op9 -> objExamine(inv, slot)
            IfButtonOp.Op10 -> objExamine(LootingBag.contents(player), slot)
            else -> {}
        }
    }

    private fun ProtectedAccess.store(slot: Int, count: Int) {
        LootingBag.deposit(this, slot, count)
        player.sendPrices(inv)
    }

    private fun Player.sendPrices(source: Inventory) {
        val prices = ArrayList<Any>(PRICE_SLOTS + 1)
        prices += source.type.id
        for (slot in 0 until PRICE_SLOTS) {
            prices += priceOf(source[slot])
        }
        runClientScript(SET_PRICES.asRSCM(RSCMType.CLIENTSCRIPT), *prices.toTypedArray())
    }

    private fun priceOf(obj: InvObj?): Long {
        if (obj == null) {
            return 0L
        }
        val type = getInvObj(obj)
        return if (type.tradeable) (marketPrices[type] ?: 0).toLong() else UNPRICED
    }

    private fun ProtectedAccess.swap(slot: Int, into: String, message: String) {
        val type = checkNotNull(ServerCacheManager.getItem(into.asRSCM(RSCMType.OBJ)))
        if (invReplaceSlot(inv, slot, count = 1, type).failure) {
            return
        }
        mes(message)
    }

    private companion object {
        const val INTERFACE = "interface.wilderness_lootingbag"
        const val ITEMS = "component.wilderness_lootingbag:items"
        const val SETUP = "clientscript.[clientscript,wilderness_lootingbag_setup]"
        const val SET_PRICES = "clientscript.[clientscript,script1235]"
        const val UNPRICED = -1L
        const val PRICE_SLOTS = 28
        const val SETTINGS_SEARCH = "looting bag"
        const val STORE_TITLE = "Store how many?"

        const val CHECK_MODE = 0
        const val DEPOSIT_MODE = 1
        const val CHECK_TITLE = "Looting bag"
        const val DEPOSIT_TITLE = "Add to bag"

        const val OPENED = "You open your looting bag, ready to fill it."

        // UNVERIFIED: wording guessed.
        const val CLOSED = "You close your looting bag."
    }
}
