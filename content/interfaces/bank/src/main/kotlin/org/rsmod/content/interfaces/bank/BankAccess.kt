package org.rsmod.content.interfaces.bank

import org.rsmod.api.player.ironman.IronmanRestrictions
import org.rsmod.api.player.protect.ProtectedAccess

suspend fun ProtectedAccess.tryOpenBank(): Boolean {
    if (IronmanRestrictions.blockUimBank(player)) {
        return false
    }
    if (!verifyBankPin()) {
        return false
    }
    ifOpenMainSidePair(main = "interface.bankmain", side = "interface.bankside", transparency = -2)
    return true
}

suspend fun ProtectedAccess.openCollectionBox() {
    if (!verifyBankPin()) {
        return
    }
    ifOpenMainModal("interface.ge_collect")
}
