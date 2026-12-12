package org.rsmod.content.events.randomevents

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.or2.central.account.Rights
import jakarta.inject.Inject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.player.input.ResumePauseButtonInput
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.cheat.CheatCommandMap
import org.rsmod.game.entity.Npc
import org.rsmod.map.CoordGrid
import org.rsmod.map.zone.ZoneKey

@Execution(ExecutionMode.SAME_THREAD)
class RandomEventsTest {
    @Test
    fun GameTestState.`the drunken dwarf hands over exactly one beer and one kebab`() =
        runEventTest { deps ->
            val npc = talkTo(deps, "drunken_dwarf", "npc.macro_dwarf")
            assertEquals(1, player.inv.count("obj.beer"))
            assertEquals(1, player.inv.count("obj.kebab"))

            player.ifClose()
            talkAgain(npc)

            assertEquals(1, player.inv.count("obj.beer"))
            assertEquals(1, player.inv.count("obj.kebab"))
        }

    @Test
    fun GameTestState.`rick turpentine gives one reward from his table once`() =
        runEventTest { deps ->
            val npc = talkTo(deps, "rick_turpentine", "npc.macro_highwayman")
            val table = deps.rewards.table(RickTurpentineRandomEvent.REWARDS)
            val held = table.map { deps.rewards.symbol(it.first) }.filter { player.inv.count(it) > 0 }
            assertEquals(1, held.size)
            val coins = player.inv.count(held.single())
            if (held.single() == RickTurpentineRandomEvent.COINS) {
                assertTrue(coins in RickTurpentineRandomEvent.MIN_COINS..RickTurpentineRandomEvent.MAX_COINS)
            } else {
                assertEquals(1, coins)
            }

            player.ifClose()
            talkAgain(npc)

            assertEquals(coins, player.inv.count(held.single()))
        }

    @Test
    fun GameTestState.`dr jekyll gives one potion from his table once`() =
        runEventTest { deps ->
            val npc = talkTo(deps, "dr_jekyll", "npc.macro_jekyll")
            val table = deps.rewards.table(DrJekyllRandomEvent.REWARDS)
            assertEquals(1, table.sumOf { player.inv.count(deps.rewards.symbol(it.first)) })

            player.ifClose()
            talkAgain(npc)

            assertEquals(1, table.sumOf { player.inv.count(deps.rewards.symbol(it.first)) })
        }

    @Test
    fun GameTestState.`the mysterious old man gives one gift from his table once`() =
        runEventTest { deps ->
            val npc = talkTo(deps, "mysterious_old_man", "npc.macro_mysterious_old_man")
            val table = deps.rewards.table(MysteriousOldManRandomEvent.REWARDS)
            assertEquals(1, table.sumOf { player.inv.count(deps.rewards.symbol(it.first)) })

            player.ifClose()
            talkAgain(npc)

            assertEquals(1, table.sumOf { player.inv.count(deps.rewards.symbol(it.first)) })
        }

    @Test
    fun GameTestState.`the sandwich lady gives at most one food and only once`() =
        runEventTest { deps ->
            val npc = talkTo(deps, "sandwich_lady", "npc.macro_sandwich_lady_npc")
            player.activeCoroutine?.resumeWith(ResumePauseButtonInput(NPC_CONTINUE, -1))
            player.activeCoroutine?.resumeWith(ResumePauseButtonInput(CHAT_OPTIONS, 1))
            val table = deps.rewards.table(SandwichLadyRandomEvent.FOODS)
            val foods = { table.sumOf { player.inv.count(deps.rewards.symbol(it.first)) } }
            assertTrue(foods() <= 1)
            val after = foods()

            player.ifClose()
            talkAgain(npc)

            assertEquals(after, foods())
        }

    @Test
    fun GameTestState.`a full inventory drops the dwarf's rewards under the player`() =
        runEventTest { deps ->
            player.fillInv()
            val filled = player.inv.objs.toList()

            talkTo(deps, "drunken_dwarf", "npc.macro_dwarf")

            assertEquals(filled, player.inv.objs.toList())
            val ground = deps.objs.findAll(player.coords).map { it.type }
            assertTrue("obj.beer".asRSCM(RSCMType.OBJ) in ground)
            assertTrue("obj.kebab".asRSCM(RSCMType.OBJ) in ground)
        }

    @Test
    fun GameTestState.`an ignored event teleports the player to the Yanille square`() =
        runEventTest { deps ->
            deps.cheats.execute(player, "randomevent", listOf("dr_jekyll"))
            advance(ticks = 3)
            val npc = findNpc("npc.macro_jekyll")

            advance(ticks = 140)

            assertFalse(npc.isSlotAssigned)
            assertEquals(0, player.coords.level)
            assertTrue(player.coords.x in YANILLE_X)
            assertTrue(player.coords.z in YANILLE_Z)
            assertEquals(0, player.inv.count("obj.4dose2restore") + player.inv.count("obj.4dose2energy"))
        }

    @Test
    fun GameTestState.`talking to an event does not teleport the player`() =
        runEventTest { deps ->
            val start = player.coords
            talkTo(deps, "dr_jekyll", "npc.macro_jekyll")
            player.ifClose()

            advance(ticks = 140)

            assertEquals(start, player.coords)
        }

    private fun GameTestScope.findNpc(type: String): Npc =
        checkNotNull(
            npcRepo.findAll(ZoneKey.from(player.coords), 1).firstOrNull { it.isType(type) }
        )

    private fun GameTestScope.talkTo(deps: Deps, key: String, type: String): Npc {
        deps.cheats.execute(player, "randomevent", listOf(key))
        advance(ticks = 3)
        val npc = findNpc(type)
        player.opNpc1(npc)
        advanceUntil({ player.ui.containsModal("interface.chat_left") })
        return npc
    }

    private fun GameTestScope.talkAgain(npc: Npc) {
        player.opNpc1(npc)
        advance(ticks = 3)
    }

    private fun GameTestState.runEventTest(body: GameTestScope.(Deps) -> Unit) =
        runInjectedGameTest(
            Deps::class,
            null,
            RandomEvents::class,
            DrunkenDwarfRandomEvent::class,
            RickTurpentineRandomEvent::class,
            DrJekyllRandomEvent::class,
            MysteriousOldManRandomEvent::class,
            SandwichLadyRandomEvent::class,
        ) { deps ->
            player.placeAt(START)
            for (x in -1..1) {
                for (z in -1..1) {
                    allocZoneCollision(START.translate(x * 8, z * 8))
                }
            }
            for (x in 2600..2616 step 8) {
                for (z in 3088..3104 step 8) {
                    allocZoneCollision(CoordGrid(x, z, 0))
                }
            }
            player.clearAllInvs()
            player.modLevel = Rights.ADMINISTRATOR
            player.dev = true
            player.observerUUID = 1L
            body(deps)
        }

    class Deps
    @Inject
    constructor(
        val cheats: CheatCommandMap,
        val objs: ObjRepository,
        val rewards: RandomEventRewards,
    )

    private companion object {
        const val CHAT_OPTIONS = "component.chatmenu:options"
        const val NPC_CONTINUE = "component.chat_left:continue"
        val YANILLE_X = 2604..2608
        val YANILLE_Z = 3091..3095
        val START = CoordGrid(0, 50, 50, 20, 20)
    }
}
