package org.rsmod.content.minigames.duelarena

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.entity.Player
import org.rsmod.game.interact.InteractionOp
import org.rsmod.game.interact.InteractionPlayerOp
import org.rsmod.map.CoordGrid
import org.rsmod.routefinder.collision.CollisionFlagMap

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class DuelPlayerOpTest {
    private fun GameTestScope.players(): Pair<Player, Player> {
        val a = registerPlayer(coords = CoordGrid(0, 50, 50, 10, 10))
        val b = registerPlayer(coords = CoordGrid(0, 50, 50, 11, 10))
        advance(30)
        return a to b
    }

    @Test
    fun GameTestState.`accept challenge in the chatbox opens the duel`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (challenger, target) = players()
            assertEquals(
                "Sending duel request...",
                manager.challenge(challenger, target, challenger.currentMapClock),
            )

            target.interaction =
                InteractionPlayerOp(
                    target = challenger,
                    op = InteractionOp.Op1,
                    hasOpTrigger = true,
                    hasApTrigger = false,
                )
            advance(2)

            assertTrue(manager.inDuel(target))
            assertEquals(manager.sessionOf(challenger), manager.sessionOf(target))
        }

    @Test
    fun GameTestState.`attacks in a duel are forgotten when it ends`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            manager.challenge(a, b, 0)
            manager.challenge(b, a, 1)
            manager.acceptRules(a)
            manager.acceptRules(b)
            manager.acceptStake(a)
            manager.acceptStake(b)
            advance(DuelCountdown.FIGHT_DELAY_TICKS)
            a.setVarp("varp.pk_prey1", b.uid.packed)
            b.setVarp("varp.pk_predator1", a.uid.packed)

            manager.onLogout(b)

            assertEquals(0, a.vars["varp.pk_prey1"])
            assertEquals(0, b.vars["varp.pk_predator1"])
        }

    @Test
    fun GameTestState.`the attack option slot follows the duel and the wilderness`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val hook = DuelPostTickHook(manager, CollisionFlagMap())
            val (a, b) = players()
            fun option(): String? {
                hook.onPostTick(a)
                return a.options.getOrNull(2)
            }

            assertEquals("Challenge", option())
            manager.challenge(a, b, 0)
            manager.challenge(b, a, 1)
            manager.acceptRules(a)
            manager.acceptRules(b)
            manager.acceptStake(a)
            manager.acceptStake(b)
            assertEquals("Fight", option())
            manager.onLogout(b)
            assertEquals("Challenge", option())

            a.options[2] = "Attack"
            assertEquals("Attack", option())
            a.options[2] = null
            assertEquals("Challenge", option())
        }
}
