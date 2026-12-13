package org.rsmod.content.interfaces.bank.scripts

import dev.openrune.types.aconverted.interf.IfButtonOp
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onIfOverlayButton
import org.rsmod.content.interfaces.bank.lockMenuOp
import org.rsmod.content.interfaces.bank.toggleInvLocksIgnored
import org.rsmod.content.interfaces.bank.toggleLockOps
import org.rsmod.content.interfaces.bank.toggleSlotLock
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class BankLocksScript : PluginScript() {
    override fun ScriptContext.startup() {
        onIfModalButton("component.bankmain:locks") { lockMenuOp(it.op, "component.bankmain:popup") }
        onIfOverlayButton("component.bank_side_locks:slots") {
            if (it.op == IfButtonOp.Op1) player.toggleSlotLock(it.comsub)
        }
        onIfOverlayButton("component.bank_side_locks:ignorelocks") {
            if (it.op == IfButtonOp.Op1) player.toggleInvLocksIgnored()
        }
        onIfOverlayButton("component.bank_side_locks:extraoptions") {
            if (it.op == IfButtonOp.Op1) player.toggleLockOps()
        }
    }
}
