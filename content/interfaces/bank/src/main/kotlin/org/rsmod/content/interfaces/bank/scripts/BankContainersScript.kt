package org.rsmod.content.interfaces.bank.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import dev.openrune.types.aconverted.interf.IfButtonOp
import dev.openrune.util.Wearpos
import jakarta.inject.Inject
import org.rsmod.api.player.events.bank.BankDepositSink
import org.rsmod.api.player.events.bank.BankEmptyContainers
import org.rsmod.api.player.output.objExamine
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.ui.ifSetHide
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onIfOpen
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.type.cert
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/**
 * Bank-side handlers for "Empty containers" and Dizana's quiver extra ammo slot, and hiding of the
 * Dodian-less storage buttons (potion store, group ironman storage, popup storage tabs).
 */
class BankContainersScript @Inject constructor(private val bankScript: BankInvScript) :
    PluginScript() {
    override fun ScriptContext.startup() {
        onIfOpen("interface.bankmain") { player.hideUnsupportedButtons() }
        onIfModalButton("component.bankmain:depositcontainers") { emptyContainers() }
        onIfModalButton("component.bankmain:extra_quiver_ammo") { quiverOp(it.op) }
    }

    private fun Player.hideUnsupportedButtons() {
        for (component in HIDDEN_COMPONENTS) {
            ifSetHide(component, true)
        }
    }

    private fun ProtectedAccess.emptyContainers() {
        var deposited = 0
        val sink =
            BankDepositSink { obj, count ->
                val moved = depositToBank(obj.asRSCM(RSCMType.OBJ), count)
                deposited += moved
                moved
            }
        publish(BankEmptyContainers(player, sink))
        if (deposited == 0) {
            mes("You have no containers with items to empty.")
        }
    }

    /**
     * Banks up to [count] of [objId] using the regular bank deposit path (tab, placeholders, stack
     * limits and capacity all behave as for a normal deposit). Returns how many arrived in the
     * bank; the rest is never touched, so callers can remove exactly the returned amount.
     */
    internal fun ProtectedAccess.depositToBank(objId: Int, count: Int): Int {
        if (count <= 0) {
            return 0
        }
        val type = ServerCacheManager.getItem(objId) ?: return 0
        val stage = Inventory(player.inv.type, arrayOfNulls(1))
        if (type.isStackable) {
            return depositStaged(stage, InvObj(type, count), count)
        }
        if (type.canCert) {
            val noted = cert(InvObj(type, count))
            return depositStaged(stage, noted, count)
        }
        var moved = 0
        while (moved < count) {
            if (depositStaged(stage, InvObj(type, 1), 1) == 0) {
                break
            }
            moved++
        }
        return moved
    }

    private fun ProtectedAccess.depositStaged(stage: Inventory, obj: InvObj, count: Int): Int {
        stage[0] = obj
        with(bankScript) { invDeposit(0, count, stage) }
        val left = stage[0]?.count ?: 0
        stage[0] = null
        return count - left
    }

    private fun ProtectedAccess.quiverOp(op: IfButtonOp) {
        if (!hasDizanasQuiver(player)) {
            return
        }
        when (op) {
            IfButtonOp.Op1 -> quiverRemoveToBank()
            IfButtonOp.Op2 -> quiverSwapWithWorn()
            IfButtonOp.Op10 -> quiverExamine()
            else -> {}
        }
    }

    private fun ProtectedAccess.quiverRemoveToBank() {
        val type = quiverAmmoType(player) ?: return
        val amount = player.vars[QUIVER_AMOUNT]
        val moved = depositToBank(type.id, amount)
        if (moved <= 0) {
            return
        }
        setQuiverAmmo(player, type.id, amount - moved)
    }

    private fun ProtectedAccess.quiverSwapWithWorn() {
        val slot = Wearpos.Quiver.slot
        val worn = player.worn
        val wornObj = worn[slot]
        val storedType = quiverAmmoType(player)
        val storedAmount = player.vars[QUIVER_AMOUNT]
        if (wornObj == null && storedType == null) {
            return
        }
        if (wornObj != null && wornObj.vars != 0) {
            return
        }
        worn[slot] = storedType?.let { InvObj(it, storedAmount) }
        setQuiverAmmo(player, wornObj?.id ?: -1, wornObj?.count ?: 0)
    }

    private fun ProtectedAccess.quiverExamine() {
        val type = quiverAmmoType(player) ?: return
        player.objExamine(type, player.vars[QUIVER_AMOUNT], 0)
    }

    private companion object {
        const val QUIVER_OBJ = "varp.dizanas_quiver_temp_ammo"
        const val QUIVER_AMOUNT = "varp.dizanas_quiver_temp_ammo_amount"

        val HIDDEN_COMPONENTS =
            listOf(
                "component.bankmain:potionstore_button",
                "component.bankmain:gim_storage",
                "component.bankmain:depositpotion_toggle",
                "component.bankmain:chuggingbarrel_toggle",
                "component.bankmain:popup_tab_forgetpos",
            )

        val DIZANAS_QUIVERS =
            listOf(
                "obj.dizanas_quiver_uncharged",
                "obj.dizanas_quiver_uncharged_trouver",
                "obj.dizanas_quiver_charged",
                "obj.dizanas_quiver_charged_trouver",
                "obj.dizanas_quiver_infinite",
                "obj.dizanas_quiver_infinite_trouver",
                "obj.skillcape_max_dizanas",
                "obj.skillcape_max_dizanas_trouver",
            )

        fun hasDizanasQuiver(player: Player): Boolean =
            DIZANAS_QUIVERS.any { it in player.inv || it in player.worn }

        fun quiverAmmoType(player: Player): ItemServerType? {
            val id = player.vars[QUIVER_OBJ]
            if (id <= 0 || player.vars[QUIVER_AMOUNT] <= 0) {
                return null
            }
            return ServerCacheManager.getItem(id)
        }

        fun setQuiverAmmo(player: Player, objId: Int, amount: Int) {
            val empty = amount <= 0 || objId <= 0
            VarPlayerIntMapSetter.set(player, QUIVER_OBJ, if (empty) -1 else objId)
            VarPlayerIntMapSetter.set(player, QUIVER_AMOUNT, if (empty) 0 else amount)
        }
    }
}
