package org.rsmod.content.slayer.requirements

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.api.death.NpcAttackValidateResult
import org.rsmod.map.CoordGrid

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class SlayerTaskOnlyGateTest {
    private val outside = CoordGrid(3200, 3200)
    private val keyDungeon = CoordGrid(2600, 9500)
    private val gargoyles = 46
    private val mummies = 202
    private val deny = NpcAttackValidateResult.Deny(SlayerTaskOnlyGate.MESSAGE)

    @Test
    fun `a monster outside the list is open to everyone`() {
        assertEquals(NpcAttackValidateResult.Pass, SlayerTaskOnlyGate.verdict(null, 0, 0, outside))
    }

    @Test
    fun `no task is refused`() {
        assertEquals(deny, SlayerTaskOnlyGate.verdict(gargoyles, 0, 0, outside))
    }

    @Test
    fun `the right task with kills left passes`() {
        assertEquals(
            NpcAttackValidateResult.Pass,
            SlayerTaskOnlyGate.verdict(gargoyles, gargoyles, 12, outside),
        )
    }

    @Test
    fun `another task is refused`() {
        assertEquals(deny, SlayerTaskOnlyGate.verdict(gargoyles, 48, 12, outside))
    }

    @Test
    fun `a finished task is refused`() {
        assertEquals(deny, SlayerTaskOnlyGate.verdict(gargoyles, gargoyles, 0, outside))
    }

    @Test
    fun `mummies in the key dungeon are open to everyone`() {
        assertEquals(NpcAttackValidateResult.Pass, SlayerTaskOnlyGate.verdict(mummies, 0, 0, keyDungeon))
        assertEquals(deny, SlayerTaskOnlyGate.verdict(mummies, 0, 0, outside))
    }

    @Test
    fun `the cache lists the Dodian slayer only monsters`() {
        fun task(symbol: String) =
            SlayerTaskOnlyGate.requiredTask(symbol.asRSCM(RSCMType.NPC))
        assertEquals(46, task("npc.slayer_gargoyle_1"))
        assertEquals(42, task("npc.slayer_abyssal"))
        assertEquals(204, task("npc.brut_angry_spirit3"))
        assertEquals(null, task("npc.green_dragon"))
    }

    companion object {
        @JvmStatic
        @BeforeAll
        fun cache() {
            ServerCacheManager.init(240).close()
        }
    }
}
