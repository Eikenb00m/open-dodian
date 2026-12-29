package org.rsmod.content.areas.wilderness

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.annotations.InternalApi
import org.rsmod.api.player.clearPvpHistory
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.content.areas.wilderness.WildernessAreaScript.Companion.setCanPvp
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.Inventory
import org.rsmod.map.CoordGrid

@ResourceLock("ServerCacheManager")
class WildernessSkullOnAttackTest {
    private val hook = WildernessPvPHook(mockk(relaxed = true))
    private val attacker = player(slot = 1)
    private val target = player(slot = 2)

    @Test
    fun `attacking first gives a skull`() {
        hook.onPlayerAttack(attacker, target)

        assertTrue(attacker.isSkulled())
    }

    @Test
    fun `retaliating gives no skull until the attack is 2000 ticks old`() {
        attackedByTarget()

        attacker.currentMapClock += 2000
        hook.onPlayerAttack(attacker, target)
        assertFalse(attacker.isSkulled())

        attacker.currentMapClock += 1
        hook.onPlayerAttack(attacker, target)
        assertTrue(attacker.isSkulled())
    }

    @Test
    fun `a cleared history no longer counts as retaliation`() {
        attackedByTarget()
        attacker.clearPvpHistory()

        hook.onPlayerAttack(attacker, target)

        assertTrue(attacker.isSkulled())
    }

    private fun attackedByTarget() {
        VarPlayerIntMapSetter.set(attacker, "varp.pk_predator1", target.uid.packed)
        VarPlayerIntMapSetter.set(attacker, "varp.lastcombat_pvp", attacker.currentMapClock)
    }

    @OptIn(InternalApi::class)
    private fun player(slot: Int): Player = Player().apply {
        slotId = slot
        uuid = slot.toLong()
        assignUid()
        coords = CoordGrid(3100, 3600, 0)
        currentMapClock = 100
        inv = Inventory(checkNotNull(ServerCacheManager.getInventory("inv.inv".asRSCM())), arrayOfNulls(28))
        worn = Inventory(checkNotNull(ServerCacheManager.getInventory("inv.worn".asRSCM())), arrayOfNulls(14))
        setCanPvp(true)
    }

    private companion object {
        @JvmStatic
        @BeforeAll
        fun setup() {
            ServerCacheManager.init(242).close()
        }
    }
}
