package org.rsmod.content.other.skillcapes

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.testing.GameTestState
import org.rsmod.game.inv.InvObj

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class SkillcapeHoodTest {
    @Test
    fun GameTestState.`hood is added and the cape is kept`() = runGameTest {
        player.inv[0] = InvObj(CAPE, 1)

        assertTrue(player.receiveHood(hoodType()))

        assertEquals(1, player.inv.count(HOOD))
        assertEquals(1, player.inv.count(CAPE))
        assertEquals(2, player.inv.occupiedSpace())
    }

    @Test
    fun GameTestState.`full inventory gets no hood and loses nothing`() = runGameTest {
        val axe = AXE
        repeat(player.inv.size - 1) { player.inv[it] = InvObj(axe, 1) }
        player.inv[player.inv.size - 1] = InvObj(CAPE, 1)

        assertFalse(player.receiveHood(hoodType()))

        assertEquals(0, player.inv.count(HOOD))
        assertEquals(1, player.inv.count(CAPE))
        assertEquals(player.inv.size - 1, player.inv.count(AXE))
        assertEquals(player.inv.size, player.inv.occupiedSpace())
        assertMessageSent(NO_HOOD_SPACE)
    }

    @Test
    fun GameTestState.`repeated hood requests never remove the cape`() = runGameTest {
        player.inv[0] = InvObj(CAPE, 1)

        repeat(3) { assertTrue(player.receiveHood(hoodType())) }

        assertEquals(3, player.inv.count(HOOD))
        assertEquals(1, player.inv.count(CAPE))
    }

    private fun hoodType() = checkNotNull(ServerCacheManager.getItem(HOOD.asRSCM(RSCMType.OBJ)))

    private companion object {
        const val CAPE = "obj.skillcape_attack"
        const val HOOD = "obj.skillcape_attack_hood"
        const val AXE = "obj.bronze_axe"
    }
}
