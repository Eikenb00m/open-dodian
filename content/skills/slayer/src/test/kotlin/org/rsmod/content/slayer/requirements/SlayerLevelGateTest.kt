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
import org.rsmod.content.slayer.core.DodianTask

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class SlayerLevelGateTest {
    private fun required(symbol: String) =
        SlayerLevelGate.required(ServerCacheManager.getNpc(symbol.asRSCM(RSCMType.NPC))!!)

    @Test
    fun `a gargoyle needs the level Dodian hands the task out at`() {
        assertEquals(63, required("npc.slayer_gargoyle_1"))
        assertEquals(NpcAttackValidateResult.Pass, SlayerLevelGate.verdict(63, 63))
        assertEquals(
            NpcAttackValidateResult.Deny(SlayerLevelGate.MESSAGE),
            SlayerLevelGate.verdict(62, checkNotNull(required("npc.slayer_gargoyle_1"))),
        )
    }

    @Test
    fun `dagannoth prime needs 86`() {
        assertEquals(86, required("npc.dagcave_magic_boss"))
    }

    @Test
    fun `venenatis and the kalphite queen need 88`() {
        assertEquals(88, required("npc.venenatis"))
        assertEquals(88, required("npc.swan_kalphite_1"))
        assertEquals(88, required("npc.swan_kalphite_2"))
    }

    @Test
    fun `an explicit Dodian attack level beats the osrs task`() {
        assertEquals(65, required("npc.harmless_island_cave_horror_alpha"))
        assertEquals(45, required("npc.harmless_island_jungle_horror_guard"))
        assertEquals(25, required("npc.harmless_island_albino_bat"))
    }

    @Test
    fun `a Dodian task level never raises an osrs requirement`() {
        assertEquals(60, required("npc.slayer_aberrantspectre_1_strongholdcave"))
    }

    @Test
    fun `a monster without an osrs requirement stays open to everyone`() {
        assertEquals(1, required("npc.green_dragon"))
    }

    @Test
    fun `an npc without a Dodian task or level keeps its osrs level`() {
        assertEquals(60, required("npc.basilisk_knight"))
    }

    @Test
    fun `the lowest level a master hands a task out at is the Dodian level`() {
        val tasks =
            listOf(
                DodianTask(2, 46, "Gargoyles", 1, 70, 200, 1, 2),
                DodianTask(3, 46, "Gargoyles", 1, 63, 200, 1, 2),
                DodianTask(3, 48, "Bloodveld", 1, 53, 93, 1, 2),
            )
        assertEquals(mapOf(46 to 63, 48 to 53), SlayerLevelGate.dodianTaskLevels(tasks))
    }

    @Test
    fun `a player below the required level is refused with the wound message`() {
        assertEquals(
            NpcAttackValidateResult.Deny(SlayerLevelGate.MESSAGE),
            SlayerLevelGate.verdict(74, 75),
        )
        assertEquals(NpcAttackValidateResult.Pass, SlayerLevelGate.verdict(75, 75))
    }

    companion object {
        @JvmStatic
        @BeforeAll
        fun cache() {
            ServerCacheManager.init(240).close()
        }
    }
}
