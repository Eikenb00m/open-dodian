package org.rsmod.content.interfaces.bank.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import dev.openrune.types.aconverted.interf.IfButtonOp
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.config.refs.params
import org.rsmod.api.player.events.interact.HeldDropEvents
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.interfaces.bank.BankFillerMode
import org.rsmod.content.interfaces.bank.BankTab
import org.rsmod.content.interfaces.bank.QuantityMode
import org.rsmod.content.interfaces.bank.TabDisplayMode
import org.rsmod.content.interfaces.bank.bankCapacity
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.type.placeholder

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class BankItemFlowTest {
    @Test
    fun GameTestState.`withdraw all with always placehold leaves exactly one placeholder`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(HELM, 5), InvObj(RUNE, 100))
            player.alwaysPlacehold = true
            val helm = total(HELM)
            val rune = total(RUNE)

            withdraw(0, MAIN_INV_WITHDRAW_ALL)

            assertCount(5, player.inv.sum(HELM))
            assertCount(helm, total(HELM))
            assertCount(rune, total(RUNE))
            assertEquals(placeholderId(HELM), bank[0]?.id)
            assertEquals(1, bank.placeholderCount())
            assertEquals(2, bank.occupiedSpace())
            assertEquals(2, player.bankTabSizeMain)
        }

    @Test
    fun GameTestState.`withdraw placeholder op creates one placeholder without the setting`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 100), InvObj(HELM, 2))
            check(!player.alwaysPlacehold)
            val rune = total(RUNE)

            withdraw(0, MAIN_INV_WITHDRAW_PLACEHOLDER)

            assertCount(100, player.inv.sum(RUNE))
            assertCount(rune, total(RUNE))
            assertEquals(placeholderId(RUNE), bank[0]?.id)
            assertEquals(1, bank.placeholderCount())
            assertEquals(2, player.bankTabSizeMain)
        }

    @Test
    fun GameTestState.`partial withdraw with placehold keeps the stack and makes no placeholder`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 100))
            player.alwaysPlacehold = true
            val rune = total(RUNE)

            withdraw(0, MAIN_INV_WITHDRAW_5)

            assertCount(5, player.inv.sum(RUNE))
            assertCount(95, bank.sum(RUNE))
            assertCount(rune, total(RUNE))
            assertEquals(0, bank.placeholderCount())
        }

    @Test
    fun GameTestState.`withdraw with placehold into a capped stack moves only what fits`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 100))
            player.alwaysPlacehold = true
            player.inv[0] = InvObj(RUNE, Int.MAX_VALUE - 5)
            val rune = total(RUNE)

            withdraw(0, MAIN_INV_WITHDRAW_ALL)

            assertCount(rune, total(RUNE))
            assertCount(Int.MAX_VALUE.toLong(), player.inv.sum(RUNE))
            assertCount(95, bank.sum(RUNE))
            assertEquals(0, bank.placeholderCount())
        }

    @Test
    fun GameTestState.`clicking a placeholder removes only the placeholder`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(HELM, 3), InvObj(RUNE, 100))
            player.alwaysPlacehold = true
            withdraw(0, MAIN_INV_WITHDRAW_ALL)
            val helm = total(HELM)
            val rune = total(RUNE)
            val invBefore = player.inv.occupiedSpace()

            withdraw(0, MAIN_INV_WITHDRAW_DEFAULT)

            assertEquals(0, bank.placeholderCount())
            assertCount(helm, total(HELM))
            assertCount(rune, total(RUNE))
            assertEquals(invBefore, player.inv.occupiedSpace())
            assertEquals(1, bank.occupiedSpace())
            assertEquals(1, player.bankTabSizeMain)
            assertCount(100, bank.sum(RUNE))
        }

    @Test
    fun GameTestState.`release all placeholders leaves real objs in the bank`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank(InvObj(HELM, 3), InvObj(RUNE, 100), InvObj(BEER, 4))
            player.alwaysPlacehold = true
            withdraw(0, MAIN_INV_WITHDRAW_ALL)
            check(bank.placeholderCount() == 1)
            val helm = total(HELM)
            val rune = total(RUNE)
            val beer = total(BEER)

            player.ifButton(bank_components.release_placeholders)
            advance()
            player.resumeCountDialog(1)
            advance()

            assertEquals(0, bank.placeholderCount())
            assertCount(helm, total(HELM))
            assertCount(rune, total(RUNE))
            assertCount(beer, total(BEER))
            assertCount(100, bank.sum(RUNE))
            assertCount(4, bank.sum(BEER))
            assertEquals(2, bank.occupiedSpace())
        }

    @Test
    fun GameTestState.`cancelling release all keeps the placeholders`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank(InvObj(HELM, 3), InvObj(RUNE, 100))
            player.alwaysPlacehold = true
            withdraw(0, MAIN_INV_WITHDRAW_ALL)

            player.ifButton(bank_components.release_placeholders)
            advance()
            player.resumeCountDialog(0)
            advance()

            assertEquals(1, bank.placeholderCount())
            assertEquals(2, bank.occupiedSpace())
        }

    @Test
    fun GameTestState.`left click withdraws the amount of the selected quantity mode`() =
        runGameTest(BankInvScript::class) {
            val expected =
                listOf(
                    QuantityMode.One to 1,
                    QuantityMode.Five to 5,
                    QuantityMode.Ten to 10,
                    QuantityMode.X to 7,
                    QuantityMode.All to 100,
                )
            for ((mode, count) in expected) {
                openBank(player)
            loadBank(InvObj(RUNE, 100))
                player.quantityMode = mode
                player.lastQuantity = 7
                val rune = total(RUNE)

                withdraw(0, MAIN_INV_WITHDRAW_DEFAULT)

                assertCount(count.toLong(), player.inv.sum(RUNE))
                assertCount(rune, total(RUNE))
            }
        }

    @Test
    fun GameTestState.`explicit withdraw ops move the fixed amounts`() =
        runGameTest(BankInvScript::class) {
            val expected =
                listOf(
                    MAIN_INV_WITHDRAW_1 to 1,
                    MAIN_INV_WITHDRAW_5 to 5,
                    MAIN_INV_WITHDRAW_10 to 10,
                    MAIN_INV_WITHDRAW_LAST_X to 7,
                )
            for ((op, count) in expected) {
                openBank(player)
            loadBank(InvObj(RUNE, 100))
                player.lastQuantity = 7
                val rune = total(RUNE)

                withdraw(0, op)

                assertCount(count.toLong(), player.inv.sum(RUNE))
                assertCount(rune, total(RUNE))
            }
        }

    @Test
    fun GameTestState.`withdraw last x without a stored amount takes one`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 100))
            player.lastQuantity = 0

            withdraw(0, MAIN_INV_WITHDRAW_LAST_X)

            assertCount(1, player.inv.sum(RUNE))
            assertCount(99, bank.sum(RUNE))
        }

    @Test
    fun GameTestState.`withdraw all but one leaves exactly one`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 100))
            val rune = total(RUNE)

            withdraw(0, MAIN_INV_WITHDRAW_ALL_BUT_ONE)

            assertCount(99, player.inv.sum(RUNE))
            assertCount(1, bank.sum(RUNE))
            assertCount(rune, total(RUNE))
        }

    @Test
    fun GameTestState.`withdraw all but one of a single obj moves nothing`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 1))
            val rune = total(RUNE)

            withdraw(0, MAIN_INV_WITHDRAW_ALL_BUT_ONE)

            assertCount(rune, total(RUNE))
            assertCount(1, bank.sum(RUNE))
            assertCount(0, player.inv.sum(RUNE))
        }

    @Test
    fun GameTestState.`withdraw x with a chosen amount moves exactly that amount`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 100))
            val rune = total(RUNE)

            withdraw(0, MAIN_INV_WITHDRAW_X)
            player.resumeCountDialog(30)
            advance()

            assertCount(30, player.inv.sum(RUNE))
            assertCount(rune, total(RUNE))
            assertEquals(30, player.lastQuantity)
        }

    @Test
    fun GameTestState.`withdraw x with the minimum amount never creates objs`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 100), InvObj(HELM, 10))
            val rune = total(RUNE)
            val helm = total(HELM)

            withdraw(0, MAIN_INV_WITHDRAW_X)
            player.resumeCountDialog(Int.MIN_VALUE)
            advance()
            withdraw(1, MAIN_INV_WITHDRAW_X)
            player.resumeCountDialog(Int.MIN_VALUE)
            advance()

            assertCount(rune, total(RUNE))
            assertCount(helm, total(HELM))
        }

    @Test
    fun GameTestState.`withdraw with a full inventory rolls back completely`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(HELM, 10), InvObj(RUNE, 100))
            player.fillInv(InvObj(BEER, 1))
            val helm = total(HELM)
            val rune = total(RUNE)
            val beer = total(BEER)

            withdraw(0, MAIN_INV_WITHDRAW_ALL)

            assertCount(helm, total(HELM))
            assertCount(beer, total(BEER))
            assertCount(10, bank.sum(HELM))
            assertCount(0, player.inv.sum(HELM))
            assertMessageSent("You don't have enough inventory space.")

            withdraw(1, MAIN_INV_WITHDRAW_ALL)
            assertCount(rune, total(RUNE))
            assertCount(100, bank.sum(RUNE))
        }

    @Test
    fun GameTestState.`withdraw into a nearly full inventory moves only what fits`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(HELM, 10))
            repeat(27) { player.inv[it] = InvObj(BEER, 1) }
            val helm = total(HELM)

            withdraw(0, MAIN_INV_WITHDRAW_ALL)

            assertCount(1, player.inv.sum(HELM))
            assertCount(9, bank.sum(HELM))
            assertCount(helm, total(HELM))
        }

    @Test
    fun GameTestState.`withdraw into a stack near the int limit conserves the total`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 100))
            player.inv[0] = InvObj(RUNE, Int.MAX_VALUE - 10)
            val rune = total(RUNE)

            withdraw(0, MAIN_INV_WITHDRAW_ALL)

            assertCount(rune, total(RUNE))
            assertCount(Int.MAX_VALUE.toLong(), player.inv.sum(RUNE))
            assertCount(90, bank.sum(RUNE))
        }

    @Test
    fun GameTestState.`withdraw from an emptied slot does nothing`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 100))
            val rune = total(RUNE)

            withdraw(5, MAIN_INV_WITHDRAW_ALL)

            assertCount(rune, total(RUNE))
            assertEquals(0, player.inv.occupiedSpace())
            assertEquals(1, bank.occupiedSpace())
        }

    @Test
    fun GameTestState.`slot emptied while the x dialog is open does not create objs`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 100))

            withdraw(0, MAIN_INV_WITHDRAW_X)
            bank[0] = null
            val rune = total(RUNE)
            player.resumeCountDialog(50)
            advance()

            assertCount(rune, total(RUNE))
            assertCount(0, player.inv.sum(RUNE))
        }

    @Test
    fun GameTestState.`slot replaced while the x dialog is open only moves the new obj`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 100))

            withdraw(0, MAIN_INV_WITHDRAW_X)
            bank[0] = InvObj(HELM, 3)
            val helm = total(HELM)
            player.resumeCountDialog(50)
            advance()

            assertCount(helm, total(HELM))
            assertCount(0, player.inv.sum(RUNE))
            assertCount(0L, total(RUNE))
        }

    @Test
    fun GameTestState.`repeated withdraw clicks in one tick conserve the total`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(HELM, 3), InvObj(RUNE, 100))
            val helm = total(HELM)
            val rune = total(RUNE)

            repeat(3) { player.ifButton(bank_components.main_inventory, 0, MAIN_INV_WITHDRAW_ALL) }
            advance()

            assertCount(helm, total(HELM))
            assertCount(rune, total(RUNE))
            assertEquals(0, bank.occupiedSpace())
            assertEquals(0, player.bankTabSizeMain)
        }

    @Test
    fun GameTestState.`quantity x with an unset amount falls back to one`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 100))
            player.lastQuantity = 0

            player.ifButton(bank_components.quantity_x)
            advance()
            assertEquals(QuantityMode.One, player.quantityMode)

            player.ifButton(bank_components.quantity_x, op = IfButtonOp.Op2)
            advance()
            player.resumeCountDialog(12)
            advance()
            assertEquals(QuantityMode.X, player.quantityMode)
            assertEquals(12, player.lastQuantity)

            withdraw(0, MAIN_INV_WITHDRAW_DEFAULT)
            assertCount(12, player.inv.sum(RUNE))
            assertCount(88, bank.sum(RUNE))
        }

    @Test
    fun GameTestState.`unknown tab display selection is ignored`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 1))

            player.ifButton(bank_components.tab_display, comsub = 3)
            advance()
            assertEquals(TabDisplayMode.Digit, player.tabDisplay)

            player.ifButton(bank_components.tab_display, comsub = 2)
            player.ifButton(bank_components.tab_display, comsub = 99)
            advance()
            assertEquals(TabDisplayMode.Digit, player.tabDisplay)
        }

    @Test
    fun GameTestState.`unknown tab op is ignored`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 1), InvObj(HELM, 1))
            player.bankTabSize1 = 1
            player.bankTabSizeMain = 1
            val tab1 = bank_comsubs.other_tabs.first

            player.ifButton(bank_components.tabs, tab1, IfButtonOp.Op3)
            player.ifButton(bank_components.tabs, tab1, IfButtonOp.Op9)
            advance()

            assertEquals(BankTab.Main, player.selectedTab)
            assertEquals(1, player.bankTabSize1)
            assertEquals(1, player.bankTabSizeMain)
            assertEquals(2, bank.occupiedSpace())
        }

    @Test
    fun GameTestState.`lootingbag one deposit moves only the chosen amount`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank()
            bag[0] = InvObj(RUNE, 500)
            bag[1] = InvObj(HELM, 1)
            val rune = total(RUNE)
            val helm = total(HELM)

            bagOp(0, IfButtonOp.Op3)

            assertCount(5, bank.sum(RUNE))
            assertCount(495, bag.sum(RUNE))
            assertCount(rune, total(RUNE))
            assertCount(helm, total(HELM))
        }

    @Test
    fun GameTestState.`lootingbag deposit all of a stack empties the slot`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank()
            bag[0] = InvObj(RUNE, 500)
            val rune = total(RUNE)

            bagOp(0, IfButtonOp.Op7)

            assertCount(500, bank.sum(RUNE))
            assertEquals(0, bag.occupiedSpace())
            assertCount(rune, total(RUNE))
        }

    @Test
    fun GameTestState.`lootingbag deposit with zero or minimum amount moves nothing`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank()
            bag[0] = InvObj(RUNE, 500)
            val rune = total(RUNE)

            bagOp(0, IfButtonOp.Op6)
            player.resumeCountDialog(0)
            advance()
            bagOp(0, IfButtonOp.Op6)
            player.resumeCountDialog(Int.MIN_VALUE)
            advance()

            assertCount(rune, total(RUNE))
            assertCount(500, bag.sum(RUNE))
        }

    @Test
    fun GameTestState.`lootingbag deposit into a full bank keeps every obj in the bag`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank()
            fillBankWithFillers()
            bag[0] = InvObj(HELM, 1)
            bag[5] = InvObj(HELM, 1)
            val helm = total(HELM)

            bagOp(0, IfButtonOp.Op7)

            assertCount(helm, total(HELM))
            assertCount(2, bag.sum(HELM))
            assertCount(0, bank.sum(HELM))
            assertMessageSent("You don't have enough space in your bank account.")
        }

    @Test
    fun GameTestState.`lootingbag deposit into a capped bank stack conserves the total`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, Int.MAX_VALUE - 5))
            bag[0] = InvObj(RUNE, 100)
            val rune = total(RUNE)

            bagOp(0, IfButtonOp.Op7)

            assertCount(rune, total(RUNE))
            assertCount(Int.MAX_VALUE.toLong(), bank.sum(RUNE))
            assertCount(95, bag.sum(RUNE))
        }

    @Test
    fun GameTestState.`lootingbag deposit from an emptied slot does nothing`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank()
            val before = total(RUNE)

            bagOp(4, IfButtonOp.Op7)

            assertCount(before, total(RUNE))
            assertEquals(0, bank.occupiedSpace())
        }

    @Test
    fun GameTestState.`lootingbag bank all with an empty bag says so`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5))

            player.ifButton(bank_components.looting_bag_bank_all)
            advance()

            assertMessageSent("You have nothing to deposit.")
            assertCount(5, bank.sum(RUNE))
        }

    @Test
    fun GameTestState.`lootingbag bank all keeps unbankable objs in the bag`() =
        runGameTest(BankInvScript::class) {
            val unbankable = firstItemServerType { it.param(params.no_bank) != 0 && !it.isStackable }
            openBank(player)
            loadBank(InvObj(RUNE, 10))
            bag[0] = InvObj(RUNE, 500)
            bag[1] = InvObj(HELM, 1)
            bag[3] = InvObj(HELM, 1)
            bag[2] = InvObj(unbankable, 1)
            val rune = total(RUNE)
            val helm = total(HELM)
            val unbankableTotal = total(unbankable)

            player.ifButton(bank_components.looting_bag_bank_all)
            advance()

            assertCount(rune, total(RUNE))
            assertCount(helm, total(HELM))
            assertCount(unbankableTotal, total(unbankable))
            assertCount(510, bank.sum(RUNE))
            assertCount(2, bank.sum(HELM))
            assertCount(1, bag.sum(unbankable))
            assertCount(0, bank.sum(unbankable))
        }

    @Test
    fun GameTestState.`lootingbag bank all into a full bank loses nothing`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank()
            fillBankWithFillers()
            bag[0] = InvObj(HELM, 1)
            bag[5] = InvObj(HELM, 1)
            bag[1] = InvObj(RUNE, 7)
            val helm = total(HELM)
            val rune = total(RUNE)

            player.ifButton(bank_components.looting_bag_bank_all)
            advance()

            assertCount(helm, total(HELM))
            assertCount(rune, total(RUNE))
        }

    @Test
    fun GameTestState.`filler fill one adds a single filler to the main tab`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5), InvObj(HELM, 2))
            val rune = total(RUNE)
            val helm = total(HELM)

            fillFillers(BankFillerMode.One)

            assertEquals(1, bank.fillerCount())
            assertEquals(3, bank.occupiedSpace())
            assertEquals(3, player.bankTabSizeMain)
            assertCount(rune, total(RUNE))
            assertCount(helm, total(HELM))
            assertEquals(0, player.inv.fillerCount())
            assertMessageSent("You add 1 bank filler to your bank.")
        }

    @Test
    fun GameTestState.`filler fill all stops at the bank capacity`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5), InvObj(HELM, 2))
            val capacity = player.bankCapacity
            val rune = total(RUNE)

            fillFillers(BankFillerMode.All)

            assertEquals(capacity, bank.occupiedSpace())
            assertEquals(capacity - 2, bank.fillerCount())
            assertEquals(capacity, player.bankTabSizeMain)
            assertCount(rune, total(RUNE))
            assertCount(5, bank.sum(RUNE))
        }

    @Test
    fun GameTestState.`filler fill x above the free space only fills the free space`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank()
            val capacity = player.bankCapacity
            for (slot in 0 until capacity - 3) {
                bank[slot] = InvObj(FILLER, 1, 1)
            }
            player.bankTabSizeMain = capacity - 3

            fillFillers(BankFillerMode.X, amount = 10)

            assertEquals(capacity, bank.occupiedSpace())
            assertEquals(capacity, player.bankTabSizeMain)
        }

    @Test
    fun GameTestState.`filler fill x with a zero or minimum amount adds nothing`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5))

            fillFillers(BankFillerMode.X, amount = 0)
            fillFillers(BankFillerMode.X, amount = Int.MIN_VALUE)

            assertEquals(0, bank.fillerCount())
            assertEquals(1, bank.occupiedSpace())
            assertEquals(1, player.bankTabSizeMain)
        }

    @Test
    fun GameTestState.`filler fill on a full bank adds nothing`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank()
            fillBankWithFillers()
            val before = bank.fillerCount()

            fillFillers(BankFillerMode.All)

            assertEquals(before, bank.fillerCount())
            assertMessageSent(
                "Your bank is already full, so there is no reason to add any bank fillers."
            )
        }

    @Test
    fun GameTestState.`filler fill leaves other tabs untouched`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5), InvObj(HELM, 2), InvObj(BEER, 3))
            player.bankTabSize1 = 2
            player.bankTabSizeMain = 1
            val rune = total(RUNE)
            val helm = total(HELM)
            val beer = total(BEER)

            fillFillers(BankFillerMode.Ten)

            assertEquals(10, bank.fillerCount())
            assertEquals(2, player.bankTabSize1)
            assertEquals(11, player.bankTabSizeMain)
            assertCount(rune, total(RUNE))
            assertCount(helm, total(HELM))
            assertCount(beer, total(BEER))
            assertEquals(InvObj(RUNE, 5), bank[0])
            assertEquals(InvObj(HELM, 2), bank[1])
            assertEquals(InvObj(BEER, 3), bank[2])
        }

    @Test
    fun GameTestState.`clicking a filler never gives an obj`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5))
            fillFillers(BankFillerMode.Ten)
            val rune = total(RUNE)
            val bankObjs = bank.occupiedSpace()

            for (op in listOf(MAIN_INV_WITHDRAW_DEFAULT, MAIN_INV_WITHDRAW_5, MAIN_INV_WITHDRAW_10)) {
                withdraw(1, op)
            }

            assertEquals(0, player.inv.fillerCount())
            assertCount(rune, total(RUNE))
            assertEquals(bankObjs, bank.occupiedSpace())
        }

    @Test
    fun GameTestState.`releasing one filler removes only that filler`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5))
            fillFillers(BankFillerMode.Ten)
            val rune = total(RUNE)

            withdraw(3, BANK_FILLER_RELEASE)

            assertEquals(9, bank.fillerCount())
            assertEquals(10, bank.occupiedSpace())
            assertCount(rune, total(RUNE))
            assertEquals(0, player.inv.fillerCount())
        }

    @Test
    fun GameTestState.`clear all fillers keeps every real obj`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5), InvObj(HELM, 2))
            player.alwaysPlacehold = true
            withdraw(1, MAIN_INV_WITHDRAW_ALL)
            fillFillers(BankFillerMode.Fifty)
            val rune = total(RUNE)
            val helm = total(HELM)

            withdraw(10, BANK_FILLER_CLEAR_ALL)
            player.resumeCountDialog(1)
            advance()

            assertEquals(0, bank.fillerCount())
            assertCount(rune, total(RUNE))
            assertCount(helm, total(HELM))
            assertCount(5, bank.sum(RUNE))
            assertEquals(1, bank.placeholderCount())
            assertEquals(2, bank.occupiedSpace())
            assertEquals(2, player.bankTabSizeMain)
        }

    @Test
    fun GameTestState.`cancelling clear all fillers keeps them`() =
        runGameTest(BankInvScript::class, BankSettingsScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5))
            fillFillers(BankFillerMode.Ten)

            withdraw(3, BANK_FILLER_CLEAR_ALL)
            player.resumeCountDialog(0)
            advance()

            assertEquals(10, bank.fillerCount())
            assertEquals(11, bank.occupiedSpace())
        }

    @Test
    fun GameTestState.`incinerator removes the obj and publishes dispose`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5), InvObj(HELM, 2))
            val disposed = collectDisposed()

            incinerate(slot = 0, obj = RUNE)

            assertCount(0, total(RUNE))
            assertCount(2, bank.sum(HELM))
            assertEquals(1, bank.occupiedSpace())
            assertEquals(1, player.bankTabSizeMain)
            assertCount(0, player.inv.sum(RUNE))
            assertEquals(1, disposed.size)
            assertEquals(InvObj(RUNE, 5), disposed.single().obj)
            assertEquals(0, disposed.single().invSlot)
        }

    @Test
    fun GameTestState.`incinerator ignores an obj that does not match the slot`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5), InvObj(HELM, 2))
            val disposed = collectDisposed()
            val rune = total(RUNE)
            val helm = total(HELM)

            incinerate(slot = 0, obj = HELM)

            assertCount(rune, total(RUNE))
            assertCount(helm, total(HELM))
            assertEquals(2, bank.occupiedSpace())
            assertEquals(0, disposed.size)
        }

    @Test
    fun GameTestState.`incinerator ignores an empty slot`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5))
            val disposed = collectDisposed()

            incinerate(slot = 7, obj = RUNE)

            assertCount(5, bank.sum(RUNE))
            assertEquals(1, bank.occupiedSpace())
            assertEquals(0, disposed.size)
        }

    @Test
    fun GameTestState.`incinerator never burns a placeholder`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(HELM, 2), InvObj(RUNE, 5))
            player.alwaysPlacehold = true
            withdraw(0, MAIN_INV_WITHDRAW_ALL)
            val disposed = collectDisposed()
            val helm = total(HELM)

            incinerate(slot = 0, objId = placeholderId(HELM))
            incinerate(slot = 0, obj = HELM)

            assertCount(helm, total(HELM))
            assertEquals(placeholderId(HELM), bank[0]?.id)
            assertEquals(2, bank.occupiedSpace())
            assertEquals(0, disposed.size)
        }

    @Test
    fun GameTestState.`incinerator without an obj does nothing`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5))
            val disposed = collectDisposed()

            player.ifButton(bank_components.incinerator_confirm, comsub = 1)
            advance()

            assertCount(5, bank.sum(RUNE))
            assertEquals(0, disposed.size)
        }

    @Test
    fun GameTestState.`repeated incinerator clicks in one tick burn the obj once`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 5), InvObj(HELM, 2))
            val disposed = collectDisposed()
            val id = type(RUNE).id

            repeat(3) {
                player.ifButton(bank_components.incinerator_confirm, comsub = 1, obj = id)
            }
            advance()

            assertCount(0, total(RUNE))
            assertCount(2, bank.sum(HELM))
            assertEquals(1, disposed.size)
        }

    @Test
    fun GameTestState.`collapse tab moves every obj into the main tab`() =
        runGameTest(BankInvScript::class) {
            val (a, b, c, d, e) = distinctObjs(5)
            openBank(player)
            loadBank(InvObj(a, 1), InvObj(b, 4), InvObj(c, 1), InvObj(d, 1), InvObj(e, 1))
            player.bankTabSize1 = 2
            player.bankTabSize2 = 1
            player.bankTabSizeMain = 2
            val totals = listOf(a, b, c, d, e).map { total(it) }

            tabOp(0, BANK_TAB_COLLAPSE)

            assertEquals(totals, listOf(a, b, c, d, e).map { total(it) })
            assertEquals(5, bank.occupiedSpace())
            assertEquals(1, player.bankTabSize1)
            assertEquals(0, player.bankTabSize2)
            assertEquals(4, player.bankTabSizeMain)
            assertTabsConsistent()
        }

    @Test
    fun GameTestState.`collapse tab with a gap in the main tab fills the gap first`() =
        runGameTest(BankInvScript::class) {
            val (a, b, c, d) = distinctObjs(4)
            openBank(player)
            loadBank(InvObj(a, 1), InvObj(b, 1), InvObj(c, 1), null, InvObj(d, 1))
            player.bankTabSize1 = 2
            player.bankTabSizeMain = 3
            val totals = listOf(a, b, c, d).map { total(it) }

            tabOp(0, BANK_TAB_COLLAPSE)

            assertEquals(totals, listOf(a, b, c, d).map { total(it) })
            assertEquals(4, bank.occupiedSpace())
            assertEquals(0, player.bankTabSize1)
            assertTabsConsistent()
        }

    @Test
    fun GameTestState.`collapse the last tab resets the selected tab`() =
        runGameTest(BankInvScript::class) {
            val (a, b) = distinctObjs(2)
            openBank(player)
            loadBank(InvObj(a, 3), InvObj(b, 1))
            player.bankTabSize1 = 1
            player.bankTabSizeMain = 1
            player.selectedTab = BankTab.Tab1
            val totals = listOf(a, b).map { total(it) }

            tabOp(0, BANK_TAB_COLLAPSE)

            assertEquals(totals, listOf(a, b).map { total(it) })
            assertEquals(BankTab.Main, player.selectedTab)
            assertEquals(0, player.bankTabSize1)
            assertEquals(2, player.bankTabSizeMain)
            assertTabsConsistent()
        }

    @Test
    fun GameTestState.`collapse an empty tab changes nothing`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 3))
            val rune = total(RUNE)

            tabOp(2, BANK_TAB_COLLAPSE)

            assertCount(rune, total(RUNE))
            assertEquals(1, bank.occupiedSpace())
            assertEquals(1, player.bankTabSizeMain)
            assertMessageSent("To create a new tab, drag items from your bank onto this tab.")
        }

    @Test
    fun GameTestState.`release placeholders of one tab leaves other tabs alone`() =
        runGameTest(BankInvScript::class) {
            val (a, b, c, d, e) = distinctObjs(5)
            openBank(player)
            loadBank(InvObj(a, 1), InvObj(b, 1), InvObj(c, 1), InvObj(d, 1), InvObj(e, 1))
            player.bankTabSize1 = 2
            player.bankTabSize2 = 1
            player.bankTabSizeMain = 2
            player.alwaysPlacehold = true
            withdraw(0, MAIN_INV_WITHDRAW_ALL)
            withdraw(2, MAIN_INV_WITHDRAW_ALL)
            withdraw(3, MAIN_INV_WITHDRAW_ALL)
            check(bank.placeholderCount() == 3)
            val totals = listOf(a, b, c, d, e).map { total(it) }

            tabOp(0, BANK_TAB_RELEASE_PLACEHOLDERS)

            assertEquals(totals, listOf(a, b, c, d, e).map { total(it) })
            assertEquals(2, bank.placeholderCount())
            assertEquals(4, bank.occupiedSpace())
            assertEquals(1, player.bankTabSize1)
            assertEquals(1, player.bankTabSize2)
            assertEquals(2, player.bankTabSizeMain)
            assertTabsConsistent()
        }

    @Test
    fun GameTestState.`release placeholders of the main tab leaves the other tabs alone`() =
        runGameTest(BankInvScript::class) {
            val (a, b, c, d) = distinctObjs(4)
            openBank(player)
            loadBank(InvObj(a, 1), InvObj(b, 1), InvObj(c, 1), InvObj(d, 1))
            player.bankTabSize1 = 2
            player.bankTabSizeMain = 2
            player.alwaysPlacehold = true
            withdraw(0, MAIN_INV_WITHDRAW_ALL)
            withdraw(2, MAIN_INV_WITHDRAW_ALL)
            val totals = listOf(a, b, c, d).map { total(it) }

            player.ifButton(
                bank_components.tabs,
                bank_comsubs.main_tab,
                BANK_TAB_RELEASE_PLACEHOLDERS,
            )
            advance()

            assertEquals(totals, listOf(a, b, c, d).map { total(it) })
            assertEquals(1, bank.placeholderCount())
            assertEquals(3, bank.occupiedSpace())
            assertEquals(2, player.bankTabSize1)
            assertEquals(1, player.bankTabSizeMain)
            assertTabsConsistent()
        }

    @Test
    fun GameTestState.`release placeholders without any placeholder changes nothing`() =
        runGameTest(BankInvScript::class) {
            openBank(player)
            loadBank(InvObj(RUNE, 3), InvObj(HELM, 1))
            player.bankTabSize1 = 1
            player.bankTabSizeMain = 1
            val rune = total(RUNE)
            val helm = total(HELM)

            tabOp(0, BANK_TAB_RELEASE_PLACEHOLDERS)

            assertCount(rune, total(RUNE))
            assertCount(helm, total(HELM))
            assertEquals(2, bank.occupiedSpace())
            assertMessageSent("You don't have any placeholders to release.")
        }

    private fun assertCount(expected: Number, actual: Number) {
        Assertions.assertEquals(expected.toLong(), actual.toLong())
    }

    private fun GameTestScope.loadBank(vararg objs: InvObj?) {
        player.clearAllInvs()
        bank.fillNulls()
        objs.forEachIndexed { slot, obj -> bank[slot] = obj }
        player.bankTabSize1 = 0
        player.bankTabSize2 = 0
        player.bankTabSize3 = 0
        player.bankTabSizeMain = objs.size
        player.alwaysPlacehold = false
        player.quantityMode = QuantityMode.One
        player.selectedTab = BankTab.Main
        player.withdrawCert = false
        player.insertMode = false
        player.lastQuantity = 0
    }

    private fun GameTestScope.withdraw(slot: Int, op: IfButtonOp) {
        player.ifButton(bank_components.main_inventory, comsub = slot, op = op)
        advance()
    }

    private fun GameTestScope.bagOp(slot: Int, op: IfButtonOp) {
        player.ifButton(bank_components.looting_bag_inventory, comsub = slot, op = op)
        advance()
    }

    private fun GameTestScope.tabOp(tabIndex: Int, op: IfButtonOp) {
        val comsub = bank_comsubs.other_tabs.first + tabIndex
        player.ifButton(bank_components.tabs, comsub = comsub, op = op)
        advance()
    }

    private fun GameTestScope.fillFillers(mode: BankFillerMode, amount: Int? = null) {
        player.fillerMode = mode
        player.ifButton(bank_components.bank_filler_confirm)
        advance()
        if (mode == BankFillerMode.X) {
            player.resumeCountDialog(checkNotNull(amount))
            advance()
        }
    }

    private fun GameTestScope.fillBankWithFillers() {
        val capacity = player.bankCapacity
        for (slot in 0 until capacity) {
            bank[slot] = InvObj(FILLER, 1, 1)
        }
        player.bankTabSizeMain = capacity
    }

    private fun GameTestScope.incinerate(slot: Int, obj: String) =
        incinerate(slot, type(obj).id)

    private fun GameTestScope.incinerate(slot: Int, objId: Int) {
        player.ifButton(bank_components.incinerator_confirm, comsub = slot + 1, obj = objId)
        advance()
    }

    private fun GameTestScope.collectDisposed(): List<HeldDropEvents.Dispose> {
        val owner = player
        val disposed = mutableListOf<HeldDropEvents.Dispose>()
        eventBus.subscribeUnbound(HeldDropEvents.Dispose::class.java) {
            if (this.player === owner) {
                disposed += this
            }
        }
        return disposed
    }

    private fun GameTestScope.assertTabsConsistent() {
        val sizes = BankTab.entries.sumOf { it.occupiedSpace(player) }
        assertEquals(bank.occupiedSpace(), sizes)
        assertEquals(bank.occupiedSpace(), bank.lastOccupiedSlot())
    }

    private fun GameTestScope.distinctObjs(count: Int): List<String> {
        val types =
            findObjType {
                    !it.isStackable &&
                        !it.isCert &&
                        !it.isPlaceholder &&
                        it.hasPlaceholder &&
                        it.param(params.no_bank) == 0
                }
                .take(count)
                .toList()
        check(types.size == count) { "Not enough items with placeholders." }
        return types.map { it.internalName }
    }

    private val GameTestScope.bank: Inventory
        get() = player.invMap.getOrPut(BANK)

    private val GameTestScope.bag: Inventory
        get() = player.invMap.getOrPut(LOOTING_BAG)

    private fun GameTestScope.total(obj: String): Long =
        player.inv.sum(obj) + bank.sum(obj) + bag.sum(obj)

    private fun GameTestScope.total(type: ItemServerType): Long = total(type.internalName)

    private fun type(name: String): ItemServerType =
        checkNotNull(ServerCacheManager.getItem(name.asRSCM(RSCMType.OBJ))) { "Missing obj: $name" }

    private fun placeholderId(name: String): Int {
        val type = type(name)
        check(type.hasPlaceholder) { "Obj has no placeholder: $name" }
        return placeholder(type).id
    }

    private fun Inventory.sum(name: String): Long = sum(type(name).id)

    private fun Inventory.sum(type: ItemServerType): Long = sum(type.id)

    private fun Inventory.sum(id: Int): Long = objs.sumOf { if (it?.id == id) it.count.toLong() else 0L }

    private fun Inventory.fillerCount(): Int = objs.count { it?.id == type(FILLER).id }

    private fun Inventory.placeholderCount(): Int =
        objs.count { it != null && ServerCacheManager.getItem(it.id)?.isPlaceholder == true }

    private companion object {
        const val RUNE = "obj.firerune"
        const val HELM = "obj.adamant_full_helm"
        const val BEER = "obj.beer"
        const val FILLER = "obj.bank_filler"
        const val BANK = "inv.bank"
        const val LOOTING_BAG = "inv.looting_bag"
    }
}
