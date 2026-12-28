package org.rsmod.content.interfaces.bank.scripts

import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onIfOverlayButton
import org.rsmod.content.interfaces.bank.lockMenuOp
import org.rsmod.content.interfaces.bank.slotLockOpVisible
import org.rsmod.content.interfaces.bank.slotLocksDisabled
import org.rsmod.content.interfaces.bank.toggleSlotLock
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class BankSlotLockScript : PluginScript() {
    override fun ScriptContext.startup() {
        onIfModalButton("component.bankmain:locks") { lockMenuOp(it.op, POPUP_TARGET) }
        onIfOverlayButton("component.bank_side_locks:slots") { toggleSlotLock(it.comsub) }
        onIfOverlayButton("component.bank_side_locks:ignorelocks") {
            slotLocksDisabled = !slotLocksDisabled
        }
        onIfOverlayButton("component.bank_side_locks:extraoptions") { toggleLockOpVisible() }
    }

    private fun ProtectedAccess.toggleLockOpVisible() {
        if (!slotLocksDisabled) {
            slotLockOpVisible = !slotLockOpVisible
        }
    }

    private companion object {
        private const val POPUP_TARGET = "component.bankmain:popup"
    }
}
