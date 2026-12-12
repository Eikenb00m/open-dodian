package org.rsmod.content.other.dizanasquiver

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.util.Wearpos
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.combat.commons.ranged.DizanasQuiverAmmo
import org.rsmod.api.combat.commons.ranged.RangedAmmunition
import org.rsmod.api.player.back
import org.rsmod.api.player.bonus.WornBonuses
import org.rsmod.api.player.quiver
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.player.worn.DizanasQuiver
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.inv.InvObj

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class DizanasQuiverTest {
    private val script = DizanasQuiverScript()

    @Test
    fun GameTestState.`remove moves the stored ammo into the inventory`() = runQuiver {
        giveQuiver(CHARGED, ARROW, 1000)

        player.withProtectedAccess { with(script) { emptyToInventory() } }

        assertEquals(1000L, carried(ARROW))
        assertStored(null, 0)
    }

    @Test
    fun GameTestState.`remove stops at the max stack and keeps the rest stored`() = runQuiver {
        giveQuiver(CHARGED, ARROW, 1000)
        player.inv[1] = InvObj(ARROW, Int.MAX_VALUE - 400)

        player.withProtectedAccess { with(script) { emptyToInventory() } }

        assertEquals(Int.MAX_VALUE.toLong(), carried(ARROW))
        assertStored(ARROW, 600)
    }

    @Test
    fun GameTestState.`remove with a full inventory keeps the ammo stored`() = runQuiver {
        giveQuiver(CHARGED, ARROW, 1000)
        for (slot in 1 until player.inv.size) {
            player.inv[slot] = InvObj(FILLER, 1)
        }

        player.withProtectedAccess { with(script) { emptyToInventory() } }

        assertEquals(0L, carried(ARROW))
        assertStored(ARROW, 1000)
    }

    @Test
    fun GameTestState.`remove twice in one tick does not duplicate`() = runQuiver {
        giveQuiver(CHARGED, ARROW, 1000)

        player.withProtectedAccess {
            with(script) {
                emptyToInventory()
                emptyToInventory()
            }
        }

        assertEquals(1000L, carried(ARROW))
        assertStored(null, 0)
    }

    @Test
    fun GameTestState.`remove without a quiver does nothing`() = runQuiver {
        player.inv[0] = null
        setStored(ARROW, 1000)

        player.withProtectedAccess { with(script) { emptyToInventory() } }

        assertEquals(0L, carried(ARROW))
        assertStored(ARROW, 1000)
    }

    @Test
    fun GameTestState.`fill moves the worn ammo into the empty slot`() = runQuiver {
        giveQuiver(CHARGED, null, 0)
        player.worn[Wearpos.Quiver.slot] = InvObj(ARROW, 300)

        player.withProtectedAccess { with(script) { fillOrSwap() } }

        assertEquals(null, player.quiver)
        assertStored(ARROW, 300)
    }

    @Test
    fun GameTestState.`fill with nothing worn and nothing stored does nothing`() = runQuiver {
        giveQuiver(CHARGED, null, 0)

        player.withProtectedAccess { with(script) { fillOrSwap() } }

        assertEquals(null, player.quiver)
        assertStored(null, 0)
    }

    @Test
    fun GameTestState.`fill refuses ammo that is not arrows or bolts`() = runQuiver {
        giveQuiver(CHARGED, null, 0)
        player.worn[Wearpos.Quiver.slot] = InvObj(JAVELIN, 50)

        player.withProtectedAccess { with(script) { fillOrSwap() } }

        assertEquals(InvObj(JAVELIN, 50), player.quiver)
        assertStored(null, 0)
    }

    @Test
    fun GameTestState.`swap exchanges the stacks without loss at max stack`() = runQuiver {
        giveQuiver(CHARGED, ARROW, Int.MAX_VALUE)
        player.worn[Wearpos.Quiver.slot] = InvObj(OTHER_ARROW, Int.MAX_VALUE)

        player.withProtectedAccess { with(script) { fillOrSwap() } }

        assertEquals(InvObj(ARROW, Int.MAX_VALUE), player.quiver)
        assertStored(OTHER_ARROW, Int.MAX_VALUE)
    }

    @Test
    fun GameTestState.`the stored ammo fires when the worn slot is empty`() = runQuiver {
        giveQuiver(CHARGED, ARROW, 1000, worn = true)
        player.worn[Wearpos.RightHand.slot] = InvObj(BOW)

        val traded = DizanasQuiverAmmo.refillWornAmmo(player)

        assertTrue(traded)
        assertEquals(InvObj(ARROW, 1000), player.quiver)
        assertStored(null, 0)

        val type = checkNotNull(ServerCacheManager.getItem(ARROW.asRSCM(RSCMType.OBJ)))
        RangedAmmunition.detractAmmo(player, Wearpos.Quiver, type, 1, eventBus)
        assertEquals(InvObj(ARROW, 999), player.quiver)
    }

    @Test
    fun GameTestState.`the stored ammo fires when the worn ammo does not fit the weapon`() =
        runQuiver {
            giveQuiver(CHARGED, ARROW, 1000, worn = true)
            player.worn[Wearpos.RightHand.slot] = InvObj(BOW)
            player.worn[Wearpos.Quiver.slot] = InvObj(BOLT, 40)

            assertTrue(DizanasQuiverAmmo.refillWornAmmo(player))

            assertEquals(InvObj(ARROW, 1000), player.quiver)
            assertStored(BOLT, 40)
        }

    @Test
    fun GameTestState.`the worn ammo is used first when it fits the weapon`() = runQuiver {
        giveQuiver(CHARGED, ARROW, 1000, worn = true)
        player.worn[Wearpos.RightHand.slot] = InvObj(BOW)
        player.worn[Wearpos.Quiver.slot] = InvObj(OTHER_ARROW, 40)

        assertFalse(DizanasQuiverAmmo.refillWornAmmo(player))

        assertEquals(InvObj(OTHER_ARROW, 40), player.quiver)
        assertStored(ARROW, 1000)
    }

    @Test
    fun GameTestState.`a quiver that is not worn never feeds the weapon`() = runQuiver {
        giveQuiver(CHARGED, ARROW, 1000)
        player.worn[Wearpos.RightHand.slot] = InvObj(BOW)

        assertFalse(DizanasQuiverAmmo.refillWornAmmo(player))

        assertEquals(null, player.quiver)
        assertStored(ARROW, 1000)
    }

    @Test
    fun GameTestState.`stored arrows are not fired from a crossbow`() = runQuiver {
        giveQuiver(CHARGED, ARROW, 1000, worn = true)
        player.worn[Wearpos.RightHand.slot] = InvObj(CROSSBOW)

        assertFalse(DizanasQuiverAmmo.refillWornAmmo(player))

        assertEquals(null, player.quiver)
        assertStored(ARROW, 1000)
    }

    @Test
    fun GameTestState.`charging adds charges, turns the quiver charged and respects the cap`() =
        runQuiver {
            giveQuiver(UNCHARGED, null, 0)
            player.inv[1] = InvObj(SPLINTERS, 19_990)

            player.withProtectedAccess { with(script) { charge(0) } }

            assertEquals(19_990, player.vars[DizanasQuiver.CHARGES])
            assertEquals(InvObj(CHARGED), player.inv[0])
            assertEquals(null, player.inv[1])

            player.inv[1] = InvObj(SPLINTERS, 100)
            player.withProtectedAccess { with(script) { charge(0) } }

            assertEquals(DizanasQuiver.MAX_CHARGES, player.vars[DizanasQuiver.CHARGES])
            assertEquals(InvObj(SPLINTERS, 90), player.inv[1])
        }

    @Test
    fun GameTestState.`uncharging refunds every splinter and turns the quiver uncharged`() =
        runQuiver {
            giveQuiver(CHARGED, null, 0)
            VarPlayerIntMapSetter.set(player, DizanasQuiver.CHARGES, 5_000)

            player.withProtectedAccess { with(script) { uncharge(0) } }

            assertEquals(0, player.vars[DizanasQuiver.CHARGES])
            assertEquals(InvObj(UNCHARGED), player.inv[0])
            assertEquals(5_000L, carried(SPLINTERS))
        }

    @Test
    fun GameTestState.`uncharging with a full inventory keeps the charges`() = runQuiver {
        giveQuiver(CHARGED, null, 0)
        VarPlayerIntMapSetter.set(player, DizanasQuiver.CHARGES, 5_000)
        for (slot in 1 until player.inv.size) {
            player.inv[slot] = InvObj(FILLER, 1)
        }

        player.withProtectedAccess { with(script) { uncharge(0) } }

        assertEquals(5_000, player.vars[DizanasQuiver.CHARGES])
        assertEquals(InvObj(CHARGED), player.inv[0])
        assertEquals(0L, carried(SPLINTERS))
    }

    @Test
    fun GameTestState.`the last charge turns a worn quiver uncharged`() = runQuiver {
        giveQuiver(CHARGED, null, 0, worn = true)
        VarPlayerIntMapSetter.set(player, DizanasQuiver.CHARGES, 2)

        DizanasQuiver.spendCharge(player)
        assertEquals(1, player.vars[DizanasQuiver.CHARGES])
        assertEquals(InvObj(CHARGED), player.back)

        DizanasQuiver.spendCharge(player)
        assertEquals(0, player.vars[DizanasQuiver.CHARGES])
        assertEquals(InvObj(UNCHARGED), player.back)
    }

    @Test
    fun GameTestState.`a charged quiver adds ten ranged attack and one ranged strength`() =
        runQuiver {
            player.worn[Wearpos.RightHand.slot] = InvObj(BOW)
            giveQuiver(UNCHARGED, null, 0, worn = true)
            val plain = WornBonuses().calculate(player)

            giveQuiver(CHARGED, null, 0, worn = true)
            VarPlayerIntMapSetter.set(player, DizanasQuiver.CHARGES, 100)
            val charged = WornBonuses().calculate(player)

            giveQuiver(BLESSED, null, 0, worn = true)
            val blessed = WornBonuses().calculate(player)

            assertEquals(plain.offRange + 10, charged.offRange)
            assertEquals(plain.rangedStr + 1, charged.rangedStr)
            assertEquals(charged.offRange, blessed.offRange)
            assertEquals(charged.rangedStr, blessed.rangedStr)
        }

    @Test
    fun GameTestState.`a charged quiver with no charges adds nothing`() = runQuiver {
        player.worn[Wearpos.RightHand.slot] = InvObj(BOW)
        giveQuiver(UNCHARGED, null, 0, worn = true)
        val plain = WornBonuses().calculate(player)

        giveQuiver(CHARGED, null, 0, worn = true)
        VarPlayerIntMapSetter.set(player, DizanasQuiver.CHARGES, 0)
        val empty = WornBonuses().calculate(player)

        assertEquals(plain.offRange, empty.offRange)
    }

    private fun GameTestState.runQuiver(block: GameTestScope.() -> Unit) =
        runGameTest(DizanasQuiverScript::class) {
            player.clearAllInvs()
            setStored(null, 0)
            VarPlayerIntMapSetter.set(player, DizanasQuiver.CHARGES, 0)
            block()
        }

    private fun GameTestScope.giveQuiver(
        quiver: String,
        ammo: String?,
        amount: Int,
        worn: Boolean = false,
    ) {
        if (worn) {
            player.inv[0] = null
            player.worn[Wearpos.Back.slot] = InvObj(quiver)
        } else {
            player.worn[Wearpos.Back.slot] = null
            player.inv[0] = InvObj(quiver)
        }
        setStored(ammo, amount)
    }

    private fun GameTestScope.setStored(ammo: String?, amount: Int) {
        val id = ammo?.let { it.asRSCM(RSCMType.OBJ) } ?: -1
        DizanasQuiver.setStored(player, id, amount)
    }

    private fun GameTestScope.assertStored(ammo: String?, amount: Int) {
        val id = ammo?.let { it.asRSCM(RSCMType.OBJ) } ?: -1
        assertEquals(id, if (amount == 0) -1 else player.vars[DizanasQuiver.AMMO_OBJ])
        assertEquals(amount, player.vars[DizanasQuiver.AMMO_AMOUNT])
    }

    private fun GameTestScope.carried(obj: String): Long {
        val id = obj.asRSCM(RSCMType.OBJ)
        return player.inv.objs.sumOf { if (it?.id == id) it.count.toLong() else 0L } +
            player.worn.objs.sumOf { if (it?.id == id) it.count.toLong() else 0L }
    }

    private companion object {
        const val UNCHARGED = "obj.dizanas_quiver_uncharged"
        const val CHARGED = "obj.dizanas_quiver_charged"
        const val BLESSED = "obj.dizanas_quiver_infinite"
        const val SPLINTERS = "obj.sunfiresplinter"
        const val ARROW = "obj.bronze_arrow"
        const val OTHER_ARROW = "obj.iron_arrow"
        const val BOLT = "obj.xbows_crossbow_bolts_runite"
        const val JAVELIN = "obj.bronze_javelin"
        const val BOW = "obj.shortbow"
        const val CROSSBOW = "obj.xbows_crossbow_bronze"
        const val FILLER = "obj.bank_filler"
    }
}
