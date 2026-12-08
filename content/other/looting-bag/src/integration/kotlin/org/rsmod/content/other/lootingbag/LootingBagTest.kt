package org.rsmod.content.other.lootingbag

import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.interf.IfButtonOp
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.player.ui.ifSetEvents
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.content.interfaces.bank.openBank
import org.rsmod.content.interfaces.bank.scripts.BankInvScript
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
class LootingBagTest {
    private val GameTestScope.bag: Inventory
        get() = LootingBag.contents(player)

    @Test
    fun GameTestState.`opening and closing swaps the bag in its slot`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            player.inv[3] = InvObj(LootingBag.BAG, 1)

            player.withProtectedAccess { opHeld1(3) }
            val opened = player.inv[3]?.id
            val open = LootingBag.isOpen(player)
            player.withProtectedAccess { opHeld1(3) }

            assertEquals(InvObj(LootingBag.OPEN_BAG, 1).id, opened)
            assertTrue(open)
            assertEquals(InvObj(LootingBag.BAG, 1), player.inv[3])
            assertFalse(LootingBag.isOpen(player))
            assertEquals(1, player.inv.objs.count { it != null })
        }

    @Test
    fun GameTestState.`adding fills the bag with every obj`() = runGameTest {
        player.clearAllInvs()

        val added = LootingBag.add(player, listOf(InvObj(COAL_NOTE, 5), InvObj(HELM, 1)))

        assertTrue(added)
        assertEquals(5, bag.count(COAL_NOTE))
        assertEquals(1, bag.count(HELM))
    }

    @Test
    fun GameTestState.`a bag without room for every obj takes none`() = runGameTest {
        player.clearAllInvs()
        repeat(bag.size - 1) { bag[it] = InvObj(BEER, 1) }

        val added = LootingBag.add(player, listOf(InvObj(COAL_NOTE, 5), InvObj(HELM, 1)))

        assertFalse(added)
        assertEquals(0, bag.count(COAL_NOTE))
        assertEquals(0, bag.count(HELM))
        assertEquals(bag.size - 1, bag.count(BEER))
    }

    @Test
    fun GameTestState.`a stack that would overflow takes nothing`() = runGameTest {
        player.clearAllInvs()
        bag[0] = InvObj(COAL_NOTE, Int.MAX_VALUE)

        val added = LootingBag.add(player, listOf(InvObj(HELM, 1), InvObj(COAL_NOTE, 1)))

        assertFalse(added)
        assertEquals(Int.MAX_VALUE, bag.count(COAL_NOTE))
        assertEquals(0, bag.count(HELM))
    }

    @Test
    fun GameTestState.`adding merges into the stacks the bag holds`() = runGameTest {
        player.clearAllInvs()
        bag[0] = InvObj(COAL_NOTE, 5)

        val added = LootingBag.add(player, listOf(InvObj(COAL_NOTE, 3), InvObj(HELM, 1)))

        assertTrue(added)
        assertEquals(8, bag.count(COAL_NOTE))
        assertEquals(1, bag.count(HELM))
        assertEquals(2, bag.objs.count { it != null })
    }

    @Test
    fun GameTestState.`a failed add rolls back the stack it merged into`() = runGameTest {
        player.clearAllInvs()
        bag[0] = InvObj(COAL_NOTE, 5)
        for (slot in 1 until bag.size) {
            bag[slot] = InvObj(BEER, 1)
        }
        val before = bag.objs.toList()

        val added = LootingBag.add(player, listOf(InvObj(COAL_NOTE, 3), InvObj(HELM, 1)))

        assertFalse(added)
        assertEquals(before, bag.objs.toList())
    }

    @Test
    fun GameTestState.`opening and closing keeps what the bag holds`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            player.inv[3] = InvObj(LootingBag.BAG, 1)
            bag[0] = InvObj(COAL_NOTE, 5)

            player.withProtectedAccess { opHeld1(3) }
            player.withProtectedAccess { opHeld1(3) }

            assertEquals(5, bag.count(COAL_NOTE))
            assertEquals(1, bag.objs.count { it != null })
            assertEquals(1, player.inv.objs.count { it != null })
        }

    @Test
    fun GameTestState.`a bag in the bank counts as owned`() = runGameTest {
        player.clearAllInvs()
        val unowned = LootingBag.owns(player)
        player.invMap.getOrPut(BANK)[0] = InvObj(LootingBag.OPEN_BAG, 1)

        assertFalse(unowned)
        assertTrue(LootingBag.owns(player))
    }

    private fun GameTestScope.enterWilderness() {
        player.teleport(WILDERNESS)
        advance()
    }

    private fun GameTestScope.deposit(slot: Int, count: Int) {
        player.withProtectedAccess { LootingBag.deposit(this, slot, count) }
    }

    private val GameTestScope.bank: Inventory
        get() = player.invMap.getOrPut(BANK)

    private fun GameTestScope.total(obj: String): Int =
        player.inv.count(obj) + bag.count(obj) + bank.count(obj)

    private fun GameTestScope.pressBankAll() {
        player.ifButton(ServerCacheManager.fromComponent(BANK_ALL.asRSCM(RSCMType.COMPONENT)))
        advance()
    }

    @Test
    fun GameTestState.`using an obj on the bag in the wilderness stores it`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            player.inv[0] = InvObj(HELM, 1)
            player.inv[1] = InvObj(LootingBag.BAG, 1)

            deposit(0, Int.MAX_VALUE)

            assertEquals(1, bag.count(HELM))
            assertEquals(0, player.inv.count(HELM))
            assertEquals(1, total(HELM))
        }

    @Test
    fun GameTestState.`storing outside the wilderness moves nothing`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            player.teleport(CoordGrid(3222, 3218))
            advance()
            player.inv[0] = InvObj(HELM, 1)

            deposit(0, Int.MAX_VALUE)

            assertEquals(1, player.inv.count(HELM))
            assertEquals(0, bag.count(HELM))
            assertMessageSent("You can only add items to the bag in the Wilderness.")
        }

    @Test
    fun GameTestState.`the bag refuses itself and untradeables`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            val untradeable = firstObjType { !it.tradeable && !it.isStackable && !it.isCert }
            player.inv[0] = InvObj(LootingBag.OPEN_BAG, 1)
            player.inv[1] = InvObj(untradeable, 1)

            deposit(0, Int.MAX_VALUE)
            deposit(1, Int.MAX_VALUE)

            assertEquals(0, bag.objs.count { it != null })
            assertEquals(2, player.inv.objs.count { it != null })
        }

    @Test
    fun GameTestState.`store-all moves every copy of a non-stackable obj`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            repeat(5) { player.inv[it] = InvObj(HELM, 1) }

            deposit(2, Int.MAX_VALUE)

            assertEquals(5, bag.count(HELM))
            assertEquals(0, player.inv.count(HELM))
        }

    @Test
    fun GameTestState.`a full bag takes nothing and loses nothing`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            repeat(bag.size) { bag[it] = InvObj(BEER, 1) }
            player.inv[0] = InvObj(HELM, 3)
            val before = total(HELM)

            deposit(0, Int.MAX_VALUE)

            assertEquals(0, bag.count(HELM))
            assertEquals(before, total(HELM))
            assertEquals(bag.size, bag.count(BEER))
        }

    @Test
    fun GameTestState.`a stack that would overflow the bag keeps the rest in the inventory`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            bag[0] = InvObj(RUNE, Int.MAX_VALUE - 2)
            player.inv[0] = InvObj(RUNE, 10)

            deposit(0, Int.MAX_VALUE)

            val held = bag.count(RUNE).toLong() + player.inv.count(RUNE).toLong()
            assertEquals(Int.MAX_VALUE.toLong() + 8L, held)
            assertTrue(bag.count(RUNE) >= Int.MAX_VALUE - 2)
        }

    @Test
    fun GameTestState.`an obj that left the slot before the store is not duplicated`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            player.inv[0] = InvObj(HELM, 1)
            player.inv[0] = null

            deposit(0, Int.MAX_VALUE)

            assertEquals(0, total(HELM))
        }

    @Test
    fun GameTestState.`storing one moves a single copy of a non-stackable obj`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            repeat(3) { player.inv[it] = InvObj(HELM, 1) }

            deposit(1, 1)

            assertEquals(1, bag.count(HELM))
            assertEquals(2, player.inv.count(HELM))
            assertEquals(3, total(HELM))
        }

    @Test
    fun GameTestState.`storing five moves five copies and leaves the rest`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            repeat(8) { player.inv[it] = InvObj(HELM, 1) }

            deposit(0, 5)

            assertEquals(5, bag.count(HELM))
            assertEquals(3, player.inv.count(HELM))
            assertEquals(8, total(HELM))
        }

    @Test
    fun GameTestState.`storing a count above what is held moves only what is held`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            repeat(2) { player.inv[it] = InvObj(HELM, 1) }

            deposit(0, 5)

            assertEquals(2, bag.count(HELM))
            assertEquals(0, player.inv.count(HELM))
        }

    @Test
    fun GameTestState.`storing a chosen amount of a stack splits the stack`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            player.inv[0] = InvObj(RUNE, 100)

            deposit(0, 37)

            assertEquals(37, bag.count(RUNE))
            assertEquals(63, player.inv.count(RUNE))
            assertEquals(100, total(RUNE))
        }

    @Test
    fun GameTestState.`storing one or five of a stack moves exactly that many`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            player.inv[0] = InvObj(RUNE, 100)

            deposit(0, 1)
            deposit(0, 5)

            assertEquals(6, bag.count(RUNE))
            assertEquals(94, player.inv.count(RUNE))
        }

    @Test
    fun GameTestState.`storing all of a stack empties the slot`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            player.inv[0] = InvObj(RUNE, 100)

            deposit(0, Int.MAX_VALUE)

            assertEquals(100, bag.count(RUNE))
            assertEquals(null, player.inv[0])
        }

    @Test
    fun GameTestState.`a bag with room for only some copies keeps the rest in the inventory`() =
        runGameTest(LootingBagScript::class) {
            player.clearAllInvs()
            enterWilderness()
            repeat(bag.size - 2) { bag[it] = InvObj(BEER, 1) }
            repeat(5) { player.inv[it] = InvObj(HELM, 1) }
            val before = total(HELM)

            deposit(0, Int.MAX_VALUE)

            assertEquals(before, total(HELM))
            assertEquals(bag.size - 2, bag.count(BEER))
            assertTrue(bag.count(HELM) <= 2)
            assertEquals(5 - bag.count(HELM), player.inv.count(HELM))
        }

    @Test
    fun GameTestState.`deposit loot banks everything and keeps the totals`() =
        runGameTest(LootingBagScript::class, BankInvScript::class) {
            player.clearAllInvs()
            bag[0] = InvObj(RUNE, 500)
            bag[1] = InvObj(HELM, 1)
            bag[2] = InvObj(BEER, 1)
            player.openBank(eventBus)

            pressBankAll()

            assertEquals(500, bank.count(RUNE))
            assertEquals(1, bank.count(HELM))
            assertEquals(1, bank.count(BEER))
            assertEquals(0, bag.objs.count { it != null })
        }

    @Test
    fun GameTestState.`deposit loot into a full bank never loses an obj`() =
        runGameTest(LootingBagScript::class, BankInvScript::class) {
            player.clearAllInvs()
            player.openBank(eventBus)
            for (slot in bank.indices) {
                bank[slot] = InvObj("obj.cert_coal", 1)
            }
            bag[0] = InvObj(HELM, 2)
            bag[1] = InvObj(BEER, 1)
            val before = total(HELM) + total(BEER)

            pressBankAll()

            assertEquals(before, total(HELM) + total(BEER))
        }

    @Test
    fun GameTestState.`deposit loot stacks past the int limit without losing the excess`() =
        runGameTest(LootingBagScript::class, BankInvScript::class) {
            player.clearAllInvs()
            player.openBank(eventBus)
            bank[0] = InvObj(RUNE, Int.MAX_VALUE - 5)
            bag[0] = InvObj(RUNE, 100)

            pressBankAll()

            val held = bank.count(RUNE).toLong() + bag.count(RUNE).toLong()
            assertEquals(Int.MAX_VALUE.toLong() + 95L, held)
        }

    @Test
    fun GameTestState.`banking one obj from the bag moves only that obj`() =
        runGameTest(LootingBagScript::class, BankInvScript::class) {
            player.clearAllInvs()
            bag[0] = InvObj(RUNE, 500)
            bag[1] = InvObj(HELM, 1)
            player.openBank(eventBus)
            player.ifSetEvents(BANK_ITEMS, bag.indices, IfEvent.Op7)

            player.ifButton(
                ServerCacheManager.fromComponent(BANK_ITEMS.asRSCM(RSCMType.COMPONENT)),
                comsub = 0,
                op = IfButtonOp.Op7,
                obj = RUNE.asRSCM(RSCMType.OBJ),
            )
            advance()

            assertEquals(500, bank.count(RUNE))
            assertEquals(0, bag.count(RUNE))
            assertEquals(1, bag.count(HELM))
        }

    private companion object {
        val WILDERNESS = CoordGrid(3100, 3700)
        const val BANK_ALL = "component.bankside:lootingbag_bankall"
        const val BANK_ITEMS = "component.bankside:lootingbag_items"
        const val RUNE = "obj.firerune"
        const val BANK = "inv.bank"
        const val BEER = "obj.beer"
        const val HELM = "obj.adamant_full_helm"
        const val COAL_NOTE = "obj.cert_coal"
    }
}
