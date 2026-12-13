package org.rsmod.content.interfaces.bank

import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.interf.IfButtonOp
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.ui.ifSetEvents
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.game.entity.Player

private const val LOCKS_INIT_SCRIPT = "clientscript.[clientscript,bank_side_locks_init]"

var Player.slotLockBits by intVarBit("varbit.bank_side_slot_overview")
var Player.invLocksIgnored by boolVarBit("varbit.bank_side_slot_ignoreinvlocks")
var Player.lockOpsShown by boolVarBit("varbit.bank_side_slot_showop")

val Player.lockOpVisible: Boolean
    get() = !invLocksIgnored && lockOpsShown

val Player.lockedInvSlots: Set<Int>
    get() {
        val bits = slotLockBits
        if (invLocksIgnored || bits == 0) {
            return emptySet()
        }
        return inv.indices.filterTo(HashSet()) { bits and (1 shl it) != 0 }
    }

fun Player.toggleSlotLock(slot: Int) {
    if (invLocksIgnored || slot !in inv.indices) {
        return
    }
    slotLockBits = slotLockBits xor (1 shl slot)
}

fun Player.toggleInvLocksIgnored() {
    invLocksIgnored = !invLocksIgnored
}

fun Player.toggleLockOps() {
    if (invLocksIgnored) {
        return
    }
    lockOpsShown = !lockOpsShown
}

/** Op1 opens the lock settings popup in [popupTarget], op2 flips the enable/disable switch. */
suspend fun ProtectedAccess.lockMenuOp(op: IfButtonOp, popupTarget: String) {
    when (op) {
        IfButtonOp.Op1 -> openLockSettings(popupTarget)
        IfButtonOp.Op2 -> player.toggleInvLocksIgnored()
        else -> {}
    }
}

private suspend fun ProtectedAccess.openLockSettings(target: String) =
    popupOverlay("interface.bank_side_locks", target) {
        runClientScript(
            LOCKS_INIT_SCRIPT.asRSCM(RSCMType.CLIENTSCRIPT),
            target.asRSCM(RSCMType.COMPONENT),
        )
        ifSetEvents("component.bank_side_locks:slots", inv.indices, IfEvent.Op1)
        ifSetEvents("component.bank_side_locks:ignorelocks", -1..2, IfEvent.Op1)
        ifSetEvents("component.bank_side_locks:extraoptions", -1..2, IfEvent.Op1)
    }
