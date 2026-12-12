package org.rsmod.content.interfaces.depositbox

import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.widget.ComponentType
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import dev.openrune.types.aconverted.interf.IfButtonOp
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.config.refs.params
import org.rsmod.api.player.vars.enumVarBit
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.interfaces.bank.BankTab
import org.rsmod.content.interfaces.bank.QuantityMode
import org.rsmod.content.interfaces.bank.bankCapacity
import org.rsmod.content.interfaces.bank.scripts.BankInvScript
import org.rsmod.content.interfaces.depositbox.scripts.DepositBoxInterfaceScript
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory

private var Player.bankTabSizeMain by intVarBit(BankTab.Main.sizeVarBit)
private var Player.bankTabSize1 by intVarBit(BankTab.Tab1.sizeVarBit)
private var Player.currentTab by enumVarBit<BankTab>("varbit.bank_currenttab")
private var Player.boxQuantityMode by intVarBit("varbit.depositbox_mode")

private fun comp(name: String): ComponentType =
    ServerCacheManager.fromComponent(name.asRSCM(RSCMType.COMPONENT))

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class DepositBoxItemFlowTest {
    @Test
    fun GameTestState.`left click deposits the selected quantity`() = boxTest {
        player.inv[0] = InvObj(RUNE, 100)
        player.inv[1] = InvObj(HELM, 1)
        val rune = total(RUNE)

        player.ifButton(components.quantity5)
        advance()
        assertEquals(QuantityMode.Five, quantityMode())
        itemOp(0, IfButtonOp.Op1)
        assertCount(5, bank.sum(RUNE))
        assertCount(95, player.inv.sum(RUNE))
        assertCount(rune, total(RUNE))

        player.ifButton(components.quantityAll)
        advance()
        assertEquals(QuantityMode.All, quantityMode())
        itemOp(0, IfButtonOp.Op1)
        assertCount(100, bank.sum(RUNE))
        assertCount(0, player.inv.sum(RUNE))
        assertCount(rune, total(RUNE))
    }

    @Test
    fun GameTestState.`explicit ops deposit the fixed amounts`() = boxTest {
        player.inv[0] = InvObj(RUNE, 1000)
        val rune = total(RUNE)

        itemOp(0, IfButtonOp.Op2)
        assertCount(1, bank.sum(RUNE))
        itemOp(0, IfButtonOp.Op3)
        assertCount(6, bank.sum(RUNE))
        itemOp(0, IfButtonOp.Op4)
        assertCount(16, bank.sum(RUNE))
        itemOp(0, IfButtonOp.Op6)
        assertCount(1000, bank.sum(RUNE))
        assertEquals(0, player.inv.occupiedSpace())
        assertCount(rune, total(RUNE))
        assertEquals(1, bank.occupiedSpace())
        assertEquals(1, player.bankTabSizeMain)
    }

    @Test
    fun GameTestState.`x op deposits exactly the chosen amount`() = boxTest {
        player.inv[0] = InvObj(RUNE, 100)
        val rune = total(RUNE)

        itemOp(0, IfButtonOp.Op5)
        player.resumeCountDialog(37)
        advance()

        assertCount(37, bank.sum(RUNE))
        assertCount(63, player.inv.sum(RUNE))
        assertCount(rune, total(RUNE))
    }

    @Test
    fun GameTestState.`x op with zero or negative amount moves nothing`() = boxTest {
        player.inv[0] = InvObj(RUNE, 100)
        val rune = total(RUNE)

        for (amount in intArrayOf(0, Int.MIN_VALUE)) {
            itemOp(0, IfButtonOp.Op5)
            player.resumeCountDialog(amount)
            advance()
        }

        assertCount(rune, total(RUNE))
        assertCount(100, player.inv.sum(RUNE))
        assertEquals(0, bank.occupiedSpace())
    }

    @Test
    fun GameTestState.`x quantity button with a negative amount keeps the mode`() = boxTest {
        player.ifButton(components.quantityX)
        advance()
        player.resumeCountDialog(Int.MIN_VALUE)
        advance()
        assertEquals(QuantityMode.One, quantityMode())

        player.ifButton(components.quantityX)
        advance()
        player.resumeCountDialog(25)
        advance()
        assertEquals(QuantityMode.X, quantityMode())

        player.inv[0] = InvObj(RUNE, 100)
        itemOp(0, IfButtonOp.Op1)
        assertCount(25, bank.sum(RUNE))
    }

    @Test
    fun GameTestState.`x quantity matching a preset selects the preset button`() = boxTest {
        player.ifButton(components.quantityX)
        advance()
        player.resumeCountDialog(10)
        advance()
        assertEquals(QuantityMode.Ten, quantityMode())
    }

    @Test
    fun GameTestState.`deposit more than held moves only what is held`() = boxTest {
        player.inv[0] = InvObj(RUNE, 7)
        val rune = total(RUNE)

        itemOp(0, IfButtonOp.Op4)

        assertCount(7, bank.sum(RUNE))
        assertEquals(0, player.inv.occupiedSpace())
        assertCount(rune, total(RUNE))
    }

    @Test
    fun GameTestState.`unstackable deposit all takes every copy`() = boxTest {
        player.inv[0] = InvObj(HELM, 1)
        player.inv[3] = InvObj(HELM, 1)
        player.inv[9] = InvObj(HELM, 1)
        val helm = total(HELM)

        itemOp(3, IfButtonOp.Op6)

        assertCount(helm, total(HELM))
        assertCount(3, bank.sum(HELM))
        assertCount(0, player.inv.sum(HELM))
    }

    @Test
    fun GameTestState.`unstackable deposit five takes exactly five`() = boxTest {
        for (slot in 0 until 8) {
            player.inv[slot] = InvObj(HELM, 1)
        }
        val helm = total(HELM)

        itemOp(4, IfButtonOp.Op3)

        assertCount(helm, total(HELM))
        assertCount(5, bank.sum(HELM))
        assertCount(3, player.inv.sum(HELM))
    }

    @Test
    fun GameTestState.`unbankable obj stays in the inventory`() = boxTest {
        val unbankable = firstObjType { it.param(params.no_bank) != 0 && !it.isStackable }
        player.inv[0] = InvObj(unbankable, 1)
        player.inv[1] = InvObj(RUNE, 5)

        itemOp(0, IfButtonOp.Op6)
        assertCount(1, player.inv.sum(unbankable.id))
        assertCount(0, bank.sum(unbankable.id))

        player.ifButton(components.depositInv)
        advance()
        assertCount(1, player.inv.sum(unbankable.id))
        assertCount(0, bank.sum(unbankable.id))
        assertCount(5, bank.sum(RUNE))
    }

    @Test
    fun GameTestState.`deposit into a full bank keeps every obj in the inventory`() = boxTest {
        fillBank()
        player.inv[0] = InvObj(HELM, 1)
        player.inv[5] = InvObj(HELM, 1)
        player.inv[6] = InvObj(RUNE, 50)
        val helm = total(HELM)
        val rune = total(RUNE)

        itemOp(0, IfButtonOp.Op6)
        itemOp(6, IfButtonOp.Op6)
        player.ifButton(components.depositInv)
        advance()

        assertCount(helm, total(HELM))
        assertCount(rune, total(RUNE))
        assertCount(2, player.inv.sum(HELM))
        assertCount(50, player.inv.sum(RUNE))
        assertEquals(player.bankCapacity, bank.occupiedSpace())
    }

    @Test
    fun GameTestState.`deposit into an existing stack at the int limit conserves the total`() =
        boxTest {
            bank[0] = InvObj(RUNE, Int.MAX_VALUE - 5)
            player.bankTabSizeMain = 1
            player.inv[0] = InvObj(RUNE, 100)
            val rune = total(RUNE)

            itemOp(0, IfButtonOp.Op6)

            assertCount(rune, total(RUNE))
            assertCount(Int.MAX_VALUE.toLong(), bank.sum(RUNE))
            assertCount(95, player.inv.sum(RUNE))
            assertEquals(1, bank.occupiedSpace())
        }

    @Test
    fun GameTestState.`deposit into a placeholder slot fills that slot`() = boxTest {
        val helm = type(HELM)
        bank[0] = InvObj(org.rsmod.game.type.placeholder(type(HELM)), 0)
        bank[1] = InvObj(RUNE, 3)
        player.bankTabSizeMain = 2
        player.inv[0] = InvObj(HELM, 1)
        val total = total(HELM)

        itemOp(0, IfButtonOp.Op6)

        assertEquals(helm.id, bank[0]?.id)
        assertCount(1, bank.sum(HELM))
        assertCount(total, total(HELM))
        assertEquals(2, bank.occupiedSpace())
        assertEquals(2, player.bankTabSizeMain)
    }

    @Test
    fun GameTestState.`deposit always goes to the main tab and restores the selected tab`() =
        boxTest {
            bank[0] = InvObj(RUNE, 3)
            bank[1] = InvObj(BEER, 3)
            player.bankTabSize1 = 1
            player.bankTabSizeMain = 1
            player.currentTab = BankTab.Tab1
            player.inv[0] = InvObj(HELM, 1)
            val helm = total(HELM)

            itemOp(0, IfButtonOp.Op6)

            assertEquals(BankTab.Tab1, player.currentTab)
            assertCount(helm, total(HELM))
            assertEquals(1, player.bankTabSize1)
            assertEquals(2, player.bankTabSizeMain)
            assertEquals(3, bank.occupiedSpace())
        }

    @Test
    fun GameTestState.`deposit inventory moves every bankable obj`() = boxTest {
        player.inv[0] = InvObj(RUNE, 50)
        player.inv[1] = InvObj(HELM, 1)
        player.inv[2] = InvObj(HELM, 1)
        player.inv[3] = InvObj(BEER, 1)
        player.inv[4] = InvObj(BEER, 1)
        val rune = total(RUNE)
        val helm = total(HELM)
        val beer = total(BEER)

        player.ifButton(components.depositInv)
        advance()

        assertEquals(0, player.inv.occupiedSpace())
        assertCount(rune, total(RUNE))
        assertCount(helm, total(HELM))
        assertCount(beer, total(BEER))
        assertEquals(3, bank.occupiedSpace())
    }

    @Test
    fun GameTestState.`deposit worn moves worn objs and keeps unbankable ones`() = boxTest {
        val unbankable = firstObjType { it.param(params.no_bank) != 0 && it.wearpos1 !in setOf(-1, 3, 12) }
        player.worn[3] = InvObj(HELM, 1)
        player.worn[12] = InvObj(RUNE, 100)
        player.worn[unbankable.wearpos1] = InvObj(unbankable, 1)

        player.ifButton(components.depositWorn)
        advance()

        assertCount(1, bank.sum(HELM))
        assertCount(100, bank.sum(RUNE))
        assertCount(0, player.worn.sum(HELM))
        assertCount(0, player.worn.sum(RUNE))
        assertCount(1, player.worn.sum(unbankable.id))
        assertCount(0, bank.sum(unbankable.id))
        assertEquals(1, player.worn.occupiedSpace())
    }

    @Test
    fun GameTestState.`deposit worn into a full bank loses nothing`() = boxTest {
        fillBank()
        player.worn[3] = InvObj(HELM, 1)
        player.worn[12] = InvObj(RUNE, 100)

        player.ifButton(components.depositWorn)
        advance()

        assertCount(1, player.worn.sum(HELM))
        assertCount(100, player.worn.sum(RUNE))
        assertCount(0, bank.sum(HELM))
        assertCount(0, bank.sum(RUNE))
    }

    @Test
    fun GameTestState.`repeated deposit clicks in one tick conserve the total`() = boxTest {
        player.inv[0] = InvObj(RUNE, 100)
        player.inv[1] = InvObj(HELM, 1)
        val rune = total(RUNE)
        val helm = total(HELM)

        repeat(4) { player.ifButton(components.items, comsub = 0, op = IfButtonOp.Op6) }
        repeat(4) { player.ifButton(components.items, comsub = 1, op = IfButtonOp.Op6) }
        advance()

        assertCount(rune, total(RUNE))
        assertCount(helm, total(HELM))
        assertCount(100, bank.sum(RUNE))
        assertCount(1, bank.sum(HELM))
        assertEquals(0, player.inv.occupiedSpace())
    }

    @Test
    fun GameTestState.`slot emptied while the x dialog is open does not create objs`() = boxTest {
        player.inv[0] = InvObj(RUNE, 100)
        val rune = total(RUNE)

        itemOp(0, IfButtonOp.Op5)
        player.inv[0] = null
        bank.fillNulls()
        player.resumeCountDialog(50)
        advance()

        assertCount(0, bank.sum(RUNE))
        assertCount(0, player.inv.sum(RUNE))
        assertCount(rune - 100, total(RUNE))
    }

    @Test
    fun GameTestState.`deposit from an empty slot does nothing`() = boxTest {
        player.inv[0] = InvObj(RUNE, 5)
        val rune = total(RUNE)

        itemOp(9, IfButtonOp.Op6)

        assertCount(rune, total(RUNE))
        assertEquals(0, bank.occupiedSpace())
    }

    private fun GameTestState.boxTest(body: GameTestScope.() -> Unit) =
        runGameTest(BankInvScript::class, DepositBoxInterfaceScript::class) {
            player.clearAllInvs()
            bank.fillNulls()
            player.bankCapacity = CAPACITY
            player.bankTabSizeMain = 0
            player.bankTabSize1 = 0
            player.currentTab = BankTab.Main
            player.boxQuantityMode = 0
            player.ifOpenMain("interface.bank_depositbox")
            advance()
            body()
        }

    private fun GameTestScope.itemOp(slot: Int, op: IfButtonOp) {
        player.ifButton(components.items, comsub = slot, op = op)
        advance()
    }

    private fun GameTestScope.quantityMode(): QuantityMode {
        val raw = player.boxQuantityMode
        return when (raw) {
            QuantityMode.Ten.varValue -> QuantityMode.All
            QuantityMode.All.varValue -> QuantityMode.Ten
            else -> QuantityMode.entries.first { it.varValue == raw }
        }
    }

    private fun GameTestScope.fillBank() {
        for (slot in 0 until CAPACITY) {
            bank[slot] = InvObj(FILLER, 1, 1)
        }
        player.bankTabSizeMain = CAPACITY
    }

    private val GameTestScope.bank: Inventory
        get() = player.invMap.getOrPut(BANK)

    private fun GameTestScope.total(obj: String): Long =
        player.inv.sum(obj) + bank.sum(obj)

    private fun type(name: String): ItemServerType =
        checkNotNull(ServerCacheManager.getItem(name.asRSCM(RSCMType.OBJ))) { "Missing obj: $name" }

    private fun placeholderId(name: String): Int = org.rsmod.game.type.placeholder(type(name)).id

    private fun Inventory.sum(name: String): Long = sum(type(name).id)

    private fun Inventory.sum(id: Int): Long =
        objs.sumOf { if (it?.id == id) it.count.toLong() else 0L }

    private object components {
        val items = comp("component.bank_depositbox:inventory")
        val depositInv = comp("component.bank_depositbox:deposit_inv")
        val depositWorn = comp("component.bank_depositbox:deposit_worn")
        val quantity5 = comp("component.bank_depositbox:5")
        val quantityAll = comp("component.bank_depositbox:all")
        val quantityX = comp("component.bank_depositbox:x")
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
