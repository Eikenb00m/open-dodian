package org.rsmod.content.interfaces.bank

import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.interf.IfButtonOp
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.ui.ifSetEvents

private const val LOCKS_INIT_SCRIPT = "clientscript.[clientscript,bank_side_locks_init]"

/** Op1 opens the lock settings popup in [popupTarget], op2 flips the enable/disable switch. */
suspend fun ProtectedAccess.lockMenuOp(op: IfButtonOp, popupTarget: String) {
    when (op) {
        IfButtonOp.Op1 -> openLockSettings(popupTarget)
        IfButtonOp.Op2 -> slotLocksDisabled = !slotLocksDisabled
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
