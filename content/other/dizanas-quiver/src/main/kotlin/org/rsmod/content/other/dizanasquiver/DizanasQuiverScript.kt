package org.rsmod.content.other.dizanasquiver

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import dev.openrune.types.aconverted.interf.IfButtonOp
import dev.openrune.util.Wearpos
import org.rsmod.api.player.output.objExamine
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.quiver
import org.rsmod.api.player.ui.ifSetText
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.player.worn.DizanasQuiver
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onIfOpen
import org.rsmod.api.script.onIfOverlayButton
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeld4
import org.rsmod.api.script.onOpHeld5
import org.rsmod.api.script.onOpHeldU
import org.rsmod.api.script.onPlayerLogin
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class DizanasQuiverScript : PluginScript() {
    override fun ScriptContext.startup() {
        for (quiver in DizanasQuiver.ALL) {
            onOpHeld3(quiver) { openQuiver() }
        }
        for (quiver in DizanasQuiver.UNCHARGED + DizanasQuiver.BLESSED) {
            onOpHeld4(quiver) { emptyToInventory() }
        }
        for (quiver in DizanasQuiver.CHARGED) {
            onOpHeld4(quiver) { uncharge(it.slot) }
            onOpHeld5(quiver) { emptyToInventory() }
        }
        for (quiver in DizanasQuiver.UNCHARGED + DizanasQuiver.CHARGED) {
            onOpHeldU(SPLINTERS, quiver) { charge(it.secondSlot) }
        }

        onIfOverlayButton("component.wornitems:extra_quiver_ammo") { slotOp(it.op) }
        onIfModalButton("component.equipment:extra_quiver_ammo") { slotOp(it.op) }
        onIfModalButton("component.dizanas_quiver:ammo_obj") {
            if (it.op == IfButtonOp.Op1) {
                emptyToInventory()
            }
        }
        onIfOpen("interface.dizanas_quiver") { player.refreshChargesText() }
        onPlayerLogin {
            if (DizanasQuiver.storedType(player) == null) {
                DizanasQuiver.setStored(player, -1, 0)
            }
        }
    }

    fun ProtectedAccess.slotOp(op: IfButtonOp) {
        if (!DizanasQuiver.isCarried(player)) {
            return
        }
        when (op) {
            IfButtonOp.Op1 -> emptyToInventory()
            IfButtonOp.Op2 -> fillOrSwap()
            IfButtonOp.Op10 -> examineStored()
            else -> {}
        }
    }

    private fun ProtectedAccess.openQuiver() {
        ifOpenMainModal("interface.dizanas_quiver")
    }

    private fun Player.refreshChargesText() {
        val text =
            when {
                DizanasQuiver.BLESSED.any { it in inv || it in worn } -> "Charges: Unlimited"
                else -> "Charges: ${vars[DizanasQuiver.CHARGES]}"
            }
        ifSetText("component.dizanas_quiver:charges_text", text)
    }

    fun ProtectedAccess.emptyToInventory() {
        if (!DizanasQuiver.isCarried(player)) {
            return
        }
        val type = DizanasQuiver.storedType(player) ?: return
        val stored = DizanasQuiver.storedAmount(player)
        val moved = minOf(stored, stackRoom(type))
        if (moved <= 0) {
            mes("You don't have enough inventory space.")
            return
        }
        if (invAdd(inv, InvObj(type, moved)).failure) {
            mes("You don't have enough inventory space.")
            return
        }
        DizanasQuiver.setStored(player, type.id, stored - moved)
    }

    fun ProtectedAccess.fillOrSwap() {
        val slot = Wearpos.Quiver.slot
        val worn = player.quiver
        val storedType = DizanasQuiver.storedType(player)
        if (worn == null && storedType == null) {
            mes("You have no ammunition equipped to put in your quiver.")
            return
        }
        if (worn != null) {
            val wornType = ammoType(worn)
            if (!DizanasQuiver.isStorable(wornType) || worn.vars != 0) {
                mes("Your quiver can only hold arrows and bolts.")
                return
            }
        }
        val storedAmount = DizanasQuiver.storedAmount(player)
        player.worn[slot] = storedType?.let { InvObj(it, storedAmount) }
        DizanasQuiver.setStored(player, worn?.id ?: -1, worn?.count ?: 0)
    }

    private fun ProtectedAccess.examineStored() {
        val type = DizanasQuiver.storedType(player) ?: return
        player.objExamine(type, DizanasQuiver.storedAmount(player), 0)
    }

    fun ProtectedAccess.charge(quiverSlot: Int) {
        val current = player.vars[DizanasQuiver.CHARGES]
        val room = DizanasQuiver.MAX_CHARGES - current
        if (room <= 0) {
            mes("Your quiver is already fully charged.")
            return
        }
        val held = inv.physicalCount(SPLINTERS)
        val amount = minOf(held, room)
        if (amount <= 0) {
            return
        }
        if (invDel(inv, SPLINTERS, amount, ignoreVirtualStorage = true).failure) {
            return
        }
        VarPlayerIntMapSetter.set(player, DizanasQuiver.CHARGES, current + amount)
        val slotObj = inv[quiverSlot]
        val index = DizanasQuiver.UNCHARGED.indexOfFirst { slotObj.isObj(it) }
        if (index >= 0) {
            inv[quiverSlot] = InvObj(DizanasQuiver.CHARGED[index])
        }
        mes("You add $amount sunfire charges to your quiver.")
    }

    fun ProtectedAccess.uncharge(quiverSlot: Int) {
        val charges = player.vars[DizanasQuiver.CHARGES]
        val slotObj = inv[quiverSlot]
        val index = DizanasQuiver.CHARGED.indexOfFirst { slotObj.isObj(it) }
        if (index < 0) {
            return
        }
        val splinters = SPLINTERS.asRSCM(RSCMType.OBJ)
        val splinterType = checkNotNull(ServerCacheManager.getItem(splinters))
        if (charges > 0) {
            if (stackRoom(splinterType) < charges) {
                mes("You don't have enough inventory space.")
                return
            }
            if (invAdd(inv, InvObj(splinterType, charges)).failure) {
                mes("You don't have enough inventory space.")
                return
            }
        }
        VarPlayerIntMapSetter.set(player, DizanasQuiver.CHARGES, 0)
        inv[quiverSlot] = InvObj(DizanasQuiver.UNCHARGED[index])
        mes("You remove the sunfire charges from your quiver.")
    }

    private fun ProtectedAccess.stackRoom(type: ItemServerType): Int {
        val existing = inv.physicalCount(RSCM.getReverseMapping(RSCMType.OBJ, type.id))
        return when {
            existing > 0 -> Int.MAX_VALUE - existing
            inv.hasFreeSpace() -> Int.MAX_VALUE
            else -> 0
        }
    }

    private fun ammoType(obj: InvObj): ItemServerType =
        checkNotNull(ServerCacheManager.getItem(obj.id))

    private fun InvObj?.isObj(name: String): Boolean =
        this != null && id == name.asRSCM(RSCMType.OBJ)

    private companion object {
        const val SPLINTERS = "obj.sunfiresplinter"
    }
}
