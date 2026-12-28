package org.rsmod.content.interfaces.bank.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.interf.IfButtonOp
import dev.openrune.types.varp.VarpLifetime
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.interfaces.bank.BankTab
import org.rsmod.content.interfaces.bank.QuantityMode
import org.rsmod.content.interfaces.bank.bankCapacity
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory

private var Player.lockBits by intVarBit("varbit.bank_side_slot_overview")
private var Player.locksIgnored by boolVarBit("varbit.bank_side_slot_ignoreinvlocks")
private var Player.lockOps by boolVarBit("varbit.bank_side_slot_showop")

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class BankLocksTest {
    @Test
    fun GameTestState.`deposit inventory leaves exactly the locked slots`() = locksTest {
        player.inv[0] = InvObj(RUNE, 50)
        player.inv[1] = InvObj(HELM, 1)
        player.inv[2] = InvObj(BEER, 1)
        player.inv[3] = InvObj(BEER, 1)
        player.inv[4] = InvObj(HELM, 1)
        lock(1, 3)
        val rune = total(RUNE)
        val helm = total(HELM)
        val beer = total(BEER)

        depositInv()

        assertEquals(InvObj(HELM, 1), player.inv[1])
        assertEquals(InvObj(BEER, 1), player.inv[3])
        assertEquals(null, player.inv[0])
        assertEquals(null, player.inv[2])
        assertEquals(null, player.inv[4])
        assertEquals(2, player.inv.occupiedSpace())
        assertCount(50, bank.sum(RUNE))
        assertCount(1, bank.sum(BEER))
        assertCount(1, bank.sum(HELM))
        assertCount(rune, total(RUNE))
        assertCount(helm, total(HELM))
        assertCount(beer, total(BEER))
        assertEquals(3, player.bankTabSizeMain)
    }

    @Test
    fun GameTestState.`locked stack stays while an equal obj in an unlocked slot is deposited`() =
        locksTest {
            player.inv[0] = InvObj(HELM, 1)
            player.inv[1] = InvObj(HELM, 1)
            lock(0)
            val helm = total(HELM)

            depositInv()

            assertEquals(InvObj(HELM, 1), player.inv[0])
            assertEquals(null, player.inv[1])
            assertCount(1, bank.sum(HELM))
            assertCount(helm, total(HELM))
        }

    @Test
    fun GameTestState.`disabled locks deposit everything`() = locksTest {
        player.inv[0] = InvObj(RUNE, 50)
        player.inv[1] = InvObj(HELM, 1)
        lock(0, 1)
        player.locksIgnored = true
        val rune = total(RUNE)
        val helm = total(HELM)

        depositInv()

        assertEquals(0, player.inv.occupiedSpace())
        assertCount(rune, total(RUNE))
        assertCount(helm, total(HELM))
        assertEquals(2, bank.occupiedSpace())
    }

    @Test
    fun GameTestState.`locks on empty slots change nothing`() = locksTest {
        player.inv[0] = InvObj(RUNE, 50)
        lock(5, 9)

        depositInv()

        assertEquals(0, player.inv.occupiedSpace())
        assertCount(50, bank.sum(RUNE))
    }

    @Test
    fun GameTestState.`deposit inventory with every obj locked moves nothing`() = locksTest {
        player.inv[0] = InvObj(RUNE, 50)
        player.inv[1] = InvObj(HELM, 1)
        lock(0, 1)
        val rune = total(RUNE)
        val helm = total(HELM)

        depositInv()

        assertCount(50, player.inv.sum(RUNE))
        assertCount(1, player.inv.sum(HELM))
        assertEquals(0, bank.occupiedSpace())
        assertCount(rune, total(RUNE))
        assertCount(helm, total(HELM))
        assertMessageSent("You have nothing to deposit.")
    }

    @Test
    fun GameTestState.`deposit inventory into a full bank keeps every obj with locks`() =
        locksTest {
            fillBankExceptOne()
            player.inv[0] = InvObj(HELM, 1)
            player.inv[1] = InvObj(RUNE, 50)
            player.inv[2] = InvObj(BEER, 1)
            lock(2)
            val helm = total(HELM)
            val rune = total(RUNE)
            val beer = total(BEER)

            depositInv()

            assertCount(helm, total(HELM))
            assertCount(rune, total(RUNE))
            assertCount(beer, total(BEER))
            assertEquals(InvObj(BEER, 1), player.inv[2])
        }

    @Test
    fun GameTestState.`deposit inventory into a stack at the int limit conserves with locks`() =
        locksTest {
            bank[0] = InvObj(RUNE, Int.MAX_VALUE - 5)
            player.bankTabSizeMain = 1
            player.inv[0] = InvObj(RUNE, 100)
            player.inv[1] = InvObj(HELM, 1)
            lock(1)
            val rune = total(RUNE)
            val helm = total(HELM)

            depositInv()

            assertCount(rune, total(RUNE))
            assertCount(helm, total(HELM))
            assertEquals(InvObj(HELM, 1), player.inv[1])
        }

    @Test
    fun GameTestState.`deposit inventory with locks into a secondary tab`() = locksTest {
        bank[0] = InvObj(BEER, 1)
        player.bankTabSizeMain = 1
        player.selectedTab = BankTab.Tab1
        player.inv[0] = InvObj(RUNE, 50)
        player.inv[1] = InvObj(HELM, 1)
        player.inv[2] = InvObj(HELM, 1)
        lock(1)
        val rune = total(RUNE)
        val helm = total(HELM)

        depositInv()

        assertEquals(InvObj(HELM, 1), player.inv[1])
        assertEquals(null, player.inv[0])
        assertCount(rune, total(RUNE))
        assertCount(helm, total(HELM))
        assertCount(50, bank.sum(RUNE))
    }

    @Test
    fun GameTestState.`single deposit still works on a locked slot`() = locksTest {
        player.inv[0] = InvObj(RUNE, 50)
        lock(0)
        val rune = total(RUNE)

        player.ifButton(bank_components.side_inventory, comsub = 0, op = SIDE_INV_DEPOSIT_ALL)
        advance()

        assertEquals(0, player.inv.occupiedSpace())
        assertCount(50, bank.sum(RUNE))
        assertCount(rune, total(RUNE))
    }

    @Test
    fun GameTestState.`deposit worn is not affected by locks`() = locksTest {
        player.worn[3] = InvObj(HELM, 1)
        player.inv[3] = InvObj(RUNE, 5)
        lock(3)
        val helm = total(HELM)

        player.ifButton(bank_components.deposit_worn)
        advance()

        assertEquals(null, player.worn[3])
        assertCount(1, bank.sum(HELM))
        assertCount(5, player.inv.sum(RUNE))
    }

    @Test
    fun GameTestState.`lock menu op1 opens the popup and slot ops toggle bits`() = locksTest {
        player.ifButton(components.locks, op = IfButtonOp.Op1)
        advance()
        assertEquals(true, player.ui.containsOverlay("interface.bank_side_locks"))

        slotOp(5)
        slotOp(9)
        assertEquals((1 shl 5) or (1 shl 9), player.lockBits)

        slotOp(5)
        assertEquals(1 shl 9, player.lockBits)

        player.resumeCountDialog(0)
        advance()
        assertEquals(false, player.ui.containsOverlay("interface.bank_side_locks"))
        assertEquals(1 shl 9, player.lockBits)
    }

    @Test
    fun GameTestState.`slot ops outside the popup are ignored`() = locksTest {
        slotOp(5)

        assertEquals(0, player.lockBits)
    }

    @Test
    fun GameTestState.`non primary slot ops and out of range slots change nothing`() = locksTest {
        player.ifButton(components.locks, op = IfButtonOp.Op1)
        advance()

        player.ifButton(components.slots, comsub = 3, op = IfButtonOp.Op2)
        advance()
        player.ifButton(components.slots, comsub = 28, op = IfButtonOp.Op1)
        advance()

        assertEquals(0, player.lockBits)
    }

    @Test
    fun GameTestState.`ignore switch in the popup disables locking and showop`() = locksTest {
        player.ifButton(components.locks, op = IfButtonOp.Op1)
        advance()
        slotOp(2)

        player.ifButton(components.ignoreLocks)
        advance()
        assertEquals(true, player.locksIgnored)

        slotOp(4)
        player.ifButton(components.extraOptions)
        advance()
        assertEquals(1 shl 2, player.lockBits)
        assertEquals(false, player.lockOps)

        player.ifButton(components.ignoreLocks)
        advance()
        assertEquals(false, player.locksIgnored)

        player.ifButton(components.extraOptions)
        advance()
        assertEquals(true, player.lockOps)
        player.ifButton(components.extraOptions)
        advance()
        assertEquals(false, player.lockOps)
    }

    @Test
    fun GameTestState.`extra options toggle works through its dynamic children`() = locksTest {
        player.ifButton(components.locks, op = IfButtonOp.Op1)
        advance()

        player.ifButton(components.extraOptions, comsub = 1)
        advance()

        assertEquals(true, player.lockOps)
    }

    @Test
    fun GameTestState.`lock menu op2 flips the enable switch`() = locksTest {
        player.ifButton(components.locks, op = IfButtonOp.Op2)
        advance()
        assertEquals(true, player.locksIgnored)
        assertEquals(false, player.ui.containsOverlay("interface.bank_side_locks"))

        player.ifButton(components.locks, op = IfButtonOp.Op2)
        advance()
        assertEquals(false, player.locksIgnored)
    }

    @Test
    fun GameTestState.`op10 examines unless the lock options are shown`() = locksTest {
        player.inv[0] = InvObj(RUNE, 50)

        sideOp(0, IfButtonOp.Op10)
        assertEquals(0, player.lockBits)
        assertEquals(1, player.inv.occupiedSpace())

        player.lockOps = true
        sideOp(0, IfButtonOp.Op10)
        assertEquals(1, player.lockBits)
        sideOp(0, IfButtonOp.Op10)
        assertEquals(0, player.lockBits)

        assertCount(50, player.inv.sum(RUNE))
        assertEquals(0, bank.occupiedSpace())
    }

    @Test
    fun GameTestState.`op10 on an empty slot unlocks it and never locks while ignored`() =
        locksTest {
            player.lockOps = true
            lock(7)

            sideOp(7, IfButtonOp.Op10)
            assertEquals(0, player.lockBits)

            player.locksIgnored = true
            sideOp(7, IfButtonOp.Op10)
            assertEquals(0, player.lockBits)
        }

    @Test
    fun GameTestState.`lock bits persist with the account`() = locksTest {
        for (symbol in listOf("varp.bank_locked_slots")) {
            val id = symbol.asRSCM(RSCMType.VARP)
            assertEquals(VarpLifetime.Perm, ServerCacheManager.getVarp(id)?.scope)
        }
    }

    private fun GameTestState.locksTest(body: GameTestScope.() -> Unit) =
        runGameTest(BankInvScript::class, BankSlotLockScript::class) {
            player.clearAllInvs()
            bank.fillNulls()
            player.bankCapacity = CAPACITY
            player.bankTabSizeMain = 0
            player.bankTabSize1 = 0
            player.selectedTab = BankTab.Main
            player.quantityMode = QuantityMode.One
            player.lockBits = 0
            player.locksIgnored = false
            player.lockOps = false
            openBank(player)
            body()
        }

    private fun GameTestScope.lock(vararg slots: Int) {
        player.lockBits = slots.fold(0) { bits, slot -> bits or (1 shl slot) }
    }

    private fun GameTestScope.depositInv() {
        player.ifButton(bank_components.deposit_inventory)
        advance()
    }

    private fun GameTestScope.slotOp(slot: Int) {
        player.ifButton(components.slots, comsub = slot, op = IfButtonOp.Op1)
        advance()
    }

    private fun GameTestScope.sideOp(slot: Int, op: IfButtonOp) {
        player.ifButton(bank_components.side_inventory, comsub = slot, op = op)
        advance()
    }

    private fun GameTestScope.fillBankExceptOne() {
        for (slot in 0 until CAPACITY - 1) {
            bank[slot] = InvObj(FILLER, 1, 1)
        }
        player.bankTabSizeMain = CAPACITY - 1
    }

    private val GameTestScope.bank: Inventory
        get() = player.invMap.getOrPut(BANK)

    private fun GameTestScope.total(obj: String): Long = player.inv.sum(obj) + bank.sum(obj)

    private fun Inventory.sum(name: String): Long {
        val id = name.asRSCM(RSCMType.OBJ)
        return objs.sumOf { if (it?.id == id) it.count.toLong() else 0L }
    }

    private fun assertCount(expected: Number, actual: Number) {
        Assertions.assertEquals(expected.toLong(), actual.toLong())
    }

    private fun assertEquals(expected: Any?, actual: Any?) {
        Assertions.assertEquals(expected, actual)
    }

    private object components {
        val locks = component("component.bankmain:locks")
        val slots = component("component.bank_side_locks:slots")
        val ignoreLocks = component("component.bank_side_locks:ignorelocks")
        val extraOptions = component("component.bank_side_locks:extraoptions")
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
