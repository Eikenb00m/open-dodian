package org.rsmod.content.interfaces.depositbox

import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.widget.ComponentType
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.interf.IfButtonOp
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.player.vars.enumVarBit
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.interfaces.bank.BankTab
import org.rsmod.content.interfaces.bank.bankCapacity
import org.rsmod.content.interfaces.bank.scripts.BankInvScript
import org.rsmod.content.interfaces.bank.scripts.BankSlotLockScript
import org.rsmod.content.interfaces.depositbox.scripts.DepositBoxInterfaceScript
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory

private var Player.lockBits by intVarBit("varbit.bank_side_slot_overview")
private var Player.locksIgnored by boolVarBit("varbit.bank_side_slot_ignoreinvlocks")
private var Player.lockOps by boolVarBit("varbit.bank_side_slot_showop")
private var Player.mainTabSize by intVarBit(BankTab.Main.sizeVarBit)
private var Player.tabSize1 by intVarBit(BankTab.Tab1.sizeVarBit)
private var Player.currentTab by enumVarBit<BankTab>("varbit.bank_currenttab")

private fun comp(name: String): ComponentType =
    ServerCacheManager.fromComponent(name.asRSCM(RSCMType.COMPONENT))

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class DepositBoxLocksTest {
    @Test
    fun GameTestState.`deposit inventory skips locked slots`() = boxTest {
        player.inv[0] = InvObj(RUNE, 50)
        player.inv[1] = InvObj(HELM, 1)
        player.inv[2] = InvObj(BEER, 1)
        player.inv[3] = InvObj(BEER, 1)
        player.lockBits = (1 shl 1) or (1 shl 3)
        val rune = total(RUNE)
        val helm = total(HELM)
        val beer = total(BEER)

        player.ifButton(components.depositInv)
        advance()

        assertEquals(InvObj(HELM, 1), player.inv[1])
        assertEquals(InvObj(BEER, 1), player.inv[3])
        assertEquals(2, player.inv.occupiedSpace())
        assertCount(rune, total(RUNE))
        assertCount(helm, total(HELM))
        assertCount(beer, total(BEER))
        assertCount(50, bank.sum(RUNE))
    }

    @Test
    fun GameTestState.`deposit inventory ignores locks while they are disabled`() = boxTest {
        player.inv[0] = InvObj(RUNE, 50)
        player.inv[1] = InvObj(HELM, 1)
        player.lockBits = 0b11
        player.locksIgnored = true

        player.ifButton(components.depositInv)
        advance()

        assertEquals(0, player.inv.occupiedSpace())
        assertEquals(2, bank.occupiedSpace())
    }

    @Test
    fun GameTestState.`deposit inventory into a full bank with locks loses nothing`() = boxTest {
        for (slot in 0 until CAPACITY) {
            bank[slot] = InvObj(FILLER, 1, 1)
        }
        player.mainTabSize = CAPACITY
        player.inv[0] = InvObj(HELM, 1)
        player.inv[1] = InvObj(BEER, 1)
        player.lockBits = 1 shl 1
        val helm = total(HELM)
        val beer = total(BEER)

        player.ifButton(components.depositInv)
        advance()

        assertCount(helm, total(HELM))
        assertCount(beer, total(BEER))
        assertEquals(InvObj(BEER, 1), player.inv[1])
        assertEquals(CAPACITY, bank.occupiedSpace())
    }

    @Test
    fun GameTestState.`single item deposit refuses a locked slot`() = boxTest {
        player.inv[0] = InvObj(RUNE, 100)
        player.lockBits = 1
        val rune = total(RUNE)

        itemOp(0, IfButtonOp.Op6)

        assertEquals(InvObj(RUNE, 100), player.inv[0])
        assertCount(0, bank.sum(RUNE))
        assertCount(rune, total(RUNE))
    }

    @Test
    fun GameTestState.`op10 locks only while the options are shown`() = boxTest {
        player.inv[0] = InvObj(RUNE, 100)

        itemOp(0, IfButtonOp.Op10)
        assertEquals(0, player.lockBits)

        player.lockOps = true
        itemOp(0, IfButtonOp.Op10)
        assertEquals(1, player.lockBits)
        itemOp(0, IfButtonOp.Op10)
        assertEquals(0, player.lockBits)

        itemOp(9, IfButtonOp.Op10)
        assertEquals(1 shl 9, player.lockBits)
        itemOp(9, IfButtonOp.Op10)
        assertEquals(0, player.lockBits)

        player.locksIgnored = true
        itemOp(0, IfButtonOp.Op10)
        assertEquals(0, player.lockBits)
        assertCount(100, player.inv.sum(RUNE))
        assertEquals(0, bank.occupiedSpace())
    }

    @Test
    fun GameTestState.`lock menu opens the popup and toggles slots`() = boxTest {
        player.ifButton(components.lockMenu, op = IfButtonOp.Op1)
        advance()
        assertEquals(true, player.ui.containsOverlay("interface.bank_side_locks"))

        player.ifButton(components.lockSlots, comsub = 4, op = IfButtonOp.Op1)
        advance()
        assertEquals(1 shl 4, player.lockBits)

        player.resumeCountDialog(0)
        advance()
        assertEquals(false, player.ui.containsOverlay("interface.bank_side_locks"))
    }

    @Test
    fun GameTestState.`lock menu op2 flips the enable switch`() = boxTest {
        player.ifButton(components.lockMenu, op = IfButtonOp.Op2)
        advance()
        assertEquals(true, player.locksIgnored)

        player.ifButton(components.lockMenu, op = IfButtonOp.Op2)
        advance()
        assertEquals(false, player.locksIgnored)
    }

    private fun GameTestState.boxTest(body: GameTestScope.() -> Unit) =
        runGameTest(BankInvScript::class, BankSlotLockScript::class, DepositBoxInterfaceScript::class) {
            player.clearAllInvs()
            bank.fillNulls()
            player.bankCapacity = CAPACITY
            player.mainTabSize = 0
            player.tabSize1 = 0
            player.currentTab = BankTab.Main
            player.lockBits = 0
            player.locksIgnored = false
            player.lockOps = false
            player.ifOpenMain("interface.bank_depositbox")
            advance()
            body()
        }

    private fun GameTestScope.itemOp(slot: Int, op: IfButtonOp) {
        player.ifButton(components.items, comsub = slot, op = op)
        advance()
    }

    private val GameTestScope.bank: Inventory
        get() = player.invMap.getOrPut(BANK)

    private fun GameTestScope.total(obj: String): Long = player.inv.sum(obj) + bank.sum(obj)

    private fun Inventory.sum(name: String): Long {
        val id = name.asRSCM(RSCMType.OBJ)
        return objs.sumOf { if (it?.id == id) it.count.toLong() else 0L }
    }

    private object components {
        val items = comp("component.bank_depositbox:inventory")
        val depositInv = comp("component.bank_depositbox:deposit_inv")
        val lockMenu = comp("component.bank_depositbox:lock_menu")
        val lockSlots = comp("component.bank_side_locks:slots")
    }

    private fun assertCount(expected: Number, actual: Number) {
        Assertions.assertEquals(expected.toLong(), actual.toLong())
    }

    private fun assertEquals(expected: Any?, actual: Any?) {
        Assertions.assertEquals(expected, actual)
    }

    private companion object {
        const val RUNE = "obj.firerune"
        const val HELM = "obj.adamant_full_helm"
        const val BEER = "obj.beer"
        const val FILLER = "obj.bank_filler"
        const val BANK = "inv.bank"
        const val CAPACITY = 800
    }
}
