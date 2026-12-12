package org.rsmod.content.interfaces.bank.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.interf.IfButtonOp
import dev.openrune.util.Wearpos
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.player.events.bank.BankEmptyContainers
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.script.onEvent
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.interfaces.bank.BankTab
import org.rsmod.content.interfaces.bank.QuantityMode
import org.rsmod.content.interfaces.bank.bankCapacity
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

/** Stand-in for coal bag / plank sack / fish barrel: a map of obj symbol to stored count. */
object FakeContainerStore {
    var contents = linkedMapOf<String, Int>()
}

class FakeContainerScript : PluginScript() {
    override fun ScriptContext.startup() {
        onEvent<BankEmptyContainers> {
            val iterator = FakeContainerStore.contents.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                val moved = sink.deposit(entry.key, entry.value)
                if (moved >= entry.value) {
                    iterator.remove()
                } else {
                    entry.setValue(entry.value - moved)
                }
            }
        }
    }
}

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class BankContainersTest {
    @Test
    fun GameTestState.`empty containers banks an unstackable obj and conserves the total`() =
        runContainers {
            loadBank()
            FakeContainerStore.contents[COAL] = 27

            emptyContainers()

            assertEquals(27L, bank.sum(COAL))
            assertEquals(0, FakeContainerStore.contents.size)
            assertEquals(1, bank.occupiedSpace())
            assertTabsConsistent()
        }

    @Test
    fun GameTestState.`empty containers merges into an existing bank stack`() = runContainers {
        loadBank(InvObj(COAL, 100), InvObj(RUNE, 5))
        FakeContainerStore.contents[COAL] = 27
        val before = 127L

        emptyContainers()

        assertEquals(before, bank.sum(COAL))
        assertEquals(2, bank.occupiedSpace())
        assertEquals(0, FakeContainerStore.contents.size)
        assertTabsConsistent()
    }

    @Test
    fun GameTestState.`empty containers stops at the max stack and keeps the rest in the container`() =
        runContainers {
            loadBank(InvObj(RUNE, Int.MAX_VALUE - 10))
            FakeContainerStore.contents[RUNE] = 100
            val before = bank.sum(RUNE) + FakeContainerStore.contents.getValue(RUNE)

            emptyContainers()

            assertEquals(Int.MAX_VALUE.toLong(), bank.sum(RUNE))
            assertEquals(90, FakeContainerStore.contents.getValue(RUNE))
            assertEquals(before, bank.sum(RUNE) + FakeContainerStore.contents.getValue(RUNE))
            assertTabsConsistent()
        }

    @Test
    fun GameTestState.`empty containers with a full bank loses nothing`() = runContainers {
        loadBank()
        val capacity = player.bankCapacity
        for (slot in 0 until capacity) {
            bank[slot] = InvObj(FILLER, 1, 1)
        }
        player.bankTabSizeMain = capacity
        FakeContainerStore.contents[COAL] = 27
        FakeContainerStore.contents[RUNE] = 400

        emptyContainers()

        assertEquals(27, FakeContainerStore.contents.getValue(COAL))
        assertEquals(400, FakeContainerStore.contents.getValue(RUNE))
        assertEquals(0L, bank.sum(COAL))
        assertEquals(0L, bank.sum(RUNE))
        assertEquals(capacity, bank.occupiedSpace())
    }

    @Test
    fun GameTestState.`empty containers with one free slot banks one obj and keeps the other`() =
        runContainers {
            loadBank()
            val capacity = player.bankCapacity
            for (slot in 0 until capacity - 1) {
                bank[slot] = InvObj(FILLER, 1, 1)
            }
            player.bankTabSizeMain = capacity - 1
            FakeContainerStore.contents[COAL] = 27
            FakeContainerStore.contents[RUNE] = 400

            emptyContainers()

            val bankedCoal = bank.sum(COAL)
            val bankedRune = bank.sum(RUNE)
            assertEquals(1, listOf(bankedCoal, bankedRune).count { it > 0 })
            assertEquals(27L, bankedCoal + (FakeContainerStore.contents[COAL] ?: 0))
            assertEquals(400L, bankedRune + (FakeContainerStore.contents[RUNE] ?: 0))
            assertEquals(capacity, bank.occupiedSpace())
        }

    @Test
    fun GameTestState.`pressing empty containers twice in one tick does not duplicate`() =
        runContainers {
            loadBank()
            FakeContainerStore.contents[COAL] = 27

            player.ifButton(bank_components_containers.deposit_containers)
            player.ifButton(bank_components_containers.deposit_containers)
            advance()

            assertEquals(27L, bank.sum(COAL))
            assertEquals(0, FakeContainerStore.contents.size)
        }

    @Test
    fun GameTestState.`empty containers leaves a stackable obj in a non-empty tab consistent`() =
        runContainers {
            loadBank(InvObj(RUNE, 5))
            player.selectedTab = BankTab.Tab1
            player.bankTabSize1 = 0
            FakeContainerStore.contents[COAL] = 10

            emptyContainers()

            assertEquals(10L, bank.sum(COAL))
            assertTabsConsistent()
        }

    @Test
    fun GameTestState.`quiver remove banks the stored ammo and clears the slot`() = runContainers {
        loadBank()
        giveQuiver(ARROW, 1000)

        quiverOp(IfButtonOp.Op1)

        assertEquals(1000L, bank.sum(ARROW))
        assertEquals(0, player.vars[QUIVER_AMOUNT])
        assertEquals(-1, player.vars[QUIVER_OBJ])
    }

    @Test
    fun GameTestState.`quiver remove merges into the bank stack and stops at max stack`() =
        runContainers {
            loadBank(InvObj(ARROW, Int.MAX_VALUE - 400))
            giveQuiver(ARROW, 1000)

            quiverOp(IfButtonOp.Op1)

            assertEquals(Int.MAX_VALUE.toLong(), bank.sum(ARROW))
            assertEquals(600, player.vars[QUIVER_AMOUNT])
            assertEquals(type(ARROW).id, player.vars[QUIVER_OBJ])
            assertEquals(Int.MAX_VALUE.toLong() + 600, bank.sum(ARROW) + player.vars[QUIVER_AMOUNT])
        }

    @Test
    fun GameTestState.`quiver remove with a full bank keeps the ammo`() = runContainers {
        loadBank()
        val capacity = player.bankCapacity
        for (slot in 0 until capacity) {
            bank[slot] = InvObj(FILLER, 1, 1)
        }
        player.bankTabSizeMain = capacity
        giveQuiver(ARROW, 1000)

        quiverOp(IfButtonOp.Op1)

        assertEquals(0L, bank.sum(ARROW))
        assertEquals(1000, player.vars[QUIVER_AMOUNT])
        assertEquals(type(ARROW).id, player.vars[QUIVER_OBJ])
    }

    @Test
    fun GameTestState.`quiver remove twice in one tick does not duplicate`() = runContainers {
        loadBank()
        giveQuiver(ARROW, 1000)

        player.ifButton(bank_components_containers.quiver_ammo, op = IfButtonOp.Op1)
        player.ifButton(bank_components_containers.quiver_ammo, op = IfButtonOp.Op1)
        advance()

        assertEquals(1000L, bank.sum(ARROW))
        assertEquals(0, player.vars[QUIVER_AMOUNT])
    }

    @Test
    fun GameTestState.`quiver remove without a quiver does nothing`() = runContainers {
        loadBank()
        giveQuiver(ARROW, 1000)
        player.inv[0] = null

        quiverOp(IfButtonOp.Op1)

        assertEquals(0L, bank.sum(ARROW))
        assertEquals(1000, player.vars[QUIVER_AMOUNT])
    }

    @Test
    fun GameTestState.`quiver swap exchanges the stored and worn ammo without loss`() =
        runContainers {
            loadBank()
            giveQuiver(ARROW, 1000)
            player.worn[Wearpos.Quiver.slot] = InvObj(BOLT, 300)

            quiverOp(IfButtonOp.Op2)

            assertEquals(InvObj(ARROW, 1000), player.worn[Wearpos.Quiver.slot])
            assertEquals(type(BOLT).id, player.vars[QUIVER_OBJ])
            assertEquals(300, player.vars[QUIVER_AMOUNT])
        }

    @Test
    fun GameTestState.`quiver fill moves the worn ammo into the empty slot`() = runContainers {
        loadBank()
        giveQuiver(ARROW, 0)
        player.worn[Wearpos.Quiver.slot] = InvObj(BOLT, 300)

        quiverOp(IfButtonOp.Op2)

        assertEquals(null, player.worn[Wearpos.Quiver.slot])
        assertEquals(type(BOLT).id, player.vars[QUIVER_OBJ])
        assertEquals(300, player.vars[QUIVER_AMOUNT])
    }

    @Test
    fun GameTestState.`potion store and group storage stay disabled for a new player`() =
        runContainers {
            assertEquals(0, player.vars["varbit.mm_potion_storage_unlocked"])
            assertEquals(0, player.vars["varbit.gim_storage_access_level"])
        }

    private fun GameTestState.runContainers(block: GameTestScope.() -> Unit) {
        FakeContainerStore.contents = linkedMapOf()
        runGameTest(
            BankInvScript::class,
            BankContainersScript::class,
            BankSettingsScript::class,
            FakeContainerScript::class,
        ) {
            openBank(player)
            block()
        }
    }

    private fun GameTestScope.emptyContainers() {
        player.ifButton(bank_components_containers.deposit_containers)
        advance()
    }

    private fun GameTestScope.quiverOp(op: IfButtonOp) {
        player.ifButton(bank_components_containers.quiver_ammo, op = op)
        advance()
    }

    private fun GameTestScope.giveQuiver(ammo: String, amount: Int) {
        player.inv[0] = InvObj(QUIVER)
        VarPlayerIntMapSetter.set(player, QUIVER_OBJ_VARP, type(ammo).id)
        VarPlayerIntMapSetter.set(player, QUIVER_AMOUNT_VARP, amount)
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
    }

    private fun GameTestScope.assertTabsConsistent() {
        val sizes = BankTab.entries.sumOf { it.occupiedSpace(player) }
        assertEquals(bank.occupiedSpace(), sizes)
        assertEquals(bank.occupiedSpace(), bank.lastOccupiedSlot())
    }

    private val GameTestScope.bank: Inventory
        get() = player.invMap.getOrPut("inv.bank")

    private fun type(name: String) =
        checkNotNull(ServerCacheManager.getItem(name.asRSCM(RSCMType.OBJ))) { "Missing obj: $name" }

    private fun Inventory.sum(name: String): Long =
        objs.sumOf { if (it?.id == type(name).id) it.count.toLong() else 0L }

    private companion object {
        const val COAL = "obj.coal"
        const val RUNE = "obj.firerune"
        const val ARROW = "obj.bronze_arrow"
        const val BOLT = "obj.iron_arrow"
        const val FILLER = "obj.bank_filler"
        const val QUIVER = "obj.dizanas_quiver_charged"
        const val QUIVER_OBJ_VARP = "varp.dizanas_quiver_temp_ammo"
        const val QUIVER_AMOUNT_VARP = "varp.dizanas_quiver_temp_ammo_amount"
        const val QUIVER_OBJ = QUIVER_OBJ_VARP
        const val QUIVER_AMOUNT = QUIVER_AMOUNT_VARP
    }
}

object bank_components_containers {
    val deposit_containers = component("component.bankmain:depositcontainers")
    val quiver_ammo = component("component.bankmain:extra_quiver_ammo")
}
