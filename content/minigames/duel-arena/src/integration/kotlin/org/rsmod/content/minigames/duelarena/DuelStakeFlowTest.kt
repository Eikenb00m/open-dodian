package org.rsmod.content.minigames.duelarena

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.map.CoordGrid

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class DuelStakeFlowTest {
    private val coins = "obj.coins"
    private val scimitar = "obj.rune_scimitar"
    private val lobster = "obj.lobster"
    private val mindRune = "obj.bronze_arrow"

    private fun id(obj: String): Int = obj.asRSCM(RSCMType.OBJ)

    private class Duel(val manager: DuelManager, val a: Player, val b: Player) {
        val session: DuelSession
            get() = checkNotNull(manager.sessionOf(a))
    }

    private fun GameTestScope.total(id: Int, vararg players: Player): Long =
        players.sumOf { p ->
            listOf(p.inv, p.stakeInv, p.pendingInv, p.worn).sumOf { inv -> sum(inv, id) }
        }

    private fun sum(inv: Inventory, id: Int): Long =
        inv.objs.sumOf { if (it?.id == id) it.count.toLong() else 0L }

    private fun GameTestScope.players(): Pair<Player, Player> {
        val a = registerPlayer(coords = CoordGrid(0, 50, 50, 10, 10))
        val b = registerPlayer(coords = CoordGrid(0, 50, 50, 11, 10))
        for (p in listOf(a, b)) {
            p.clearAllInvs()
        }
        advance(30)
        return a to b
    }

    private fun GameTestScope.openStake(manager: DuelManager, a: Player, b: Player): Duel {
        assertEquals("Sending duel request...", manager.challenge(a, b, 0))
        assertEquals("Duel request accepted.", manager.challenge(b, a, 1))
        manager.acceptRules(a)
        manager.acceptRules(b)
        assertEquals(DuelPhase.Stake, manager.sessionOf(a)?.phase)
        return Duel(manager, a, b)
    }

    private fun GameTestScope.startFight(duel: Duel) {
        duel.manager.acceptStake(duel.a)
        duel.manager.acceptStake(duel.b)
        if (duel.session.phase == DuelPhase.Confirm) {
            duel.manager.acceptConfirm(duel.a)
            duel.manager.acceptConfirm(duel.b)
        }
        assertEquals(DuelPhase.Countdown, duel.session.phase)
        advance(DuelCountdown.FIGHT_DELAY_TICKS)
        assertTrue(duel.manager.fightBegun(duel.session, duel.a.currentMapClock))
        assertEquals(DuelPhase.Fight, duel.session.phase)
    }

    @Test
    fun GameTestState.`offering and removing keeps every item accounted for`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            a.inv[0] = InvObj(coins, 1_000)
            a.inv[1] = InvObj(scimitar, 1)
            val before = total(id(coins), a, b)
            openStake(manager, a, b)

            manager.offer(a, 0, 400)
            assertEquals(400L, sum(a.stakeInv, id(coins)))
            assertEquals(600L, sum(a.inv, id(coins)))
            manager.offer(a, 1, 1)
            manager.remove(a, 0, 150)
            assertEquals(250L, sum(a.stakeInv, id(coins)))
            assertEquals(before, total(id(coins), a, b))
            assertEquals(1L, total(id(scimitar), a, b))
        }

    @Test
    fun GameTestState.`removing more than staked or from an empty slot changes nothing`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            a.inv[0] = InvObj(coins, 100)
            openStake(manager, a, b)
            manager.offer(a, 0, 100)

            manager.remove(a, 5, 1)
            manager.offer(a, 0, 1)
            manager.remove(a, 0, 0)

            assertEquals(100L, sum(a.stakeInv, id(coins)))
            assertEquals(0L, sum(a.inv, id(coins)))
        }

    @Test
    fun GameTestState.`both players staking the same item type stay separate`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            a.inv[0] = InvObj(coins, 500)
            b.inv[0] = InvObj(coins, 300)
            val before = total(id(coins), a, b)
            openStake(manager, a, b)

            manager.offer(a, 0, 500)
            manager.offer(b, 0, 300)

            assertEquals(500L, sum(a.stakeInv, id(coins)))
            assertEquals(300L, sum(b.stakeInv, id(coins)))
            assertEquals(before, total(id(coins), a, b))
        }

    @Test
    fun GameTestState.`an offer that would overflow the stake stack is refused whole`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            a.stakeInv[0] = InvObj(coins, Int.MAX_VALUE - 5)
            a.inv[0] = InvObj(coins, 100)
            val before = total(id(coins), a, b)
            openStake(manager, a, b)

            manager.offer(a, 0, 100)

            assertEquals(100L, sum(a.inv, id(coins)))
            assertEquals(Int.MAX_VALUE - 5L, sum(a.stakeInv, id(coins)))
            assertEquals(before, total(id(coins), a, b))
        }

    @Test
    fun GameTestState.`changing the stake after the other accepted resets both accepts`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            a.inv[0] = InvObj(coins, 100)
            b.inv[0] = InvObj(coins, 5)
            val duel = openStake(manager, a, b)

            manager.acceptStake(a)
            assertTrue(duel.session.accepted[0])
            manager.offer(b, 0, 5)
            assertFalse(duel.session.accepted[0])
            assertFalse(duel.session.accepted[1])

            manager.acceptStake(a)
            assertTrue(duel.session.accepted[0])
            manager.remove(b, 0, 2)
            assertFalse(duel.session.accepted[0])
            assertEquals(DuelPhase.Stake, duel.session.phase)
            assertEquals(3L, sum(b.stakeInv, id(coins)))
            assertEquals(2L, sum(b.inv, id(coins)))
        }

    @Test
    fun GameTestState.`accepting twice in the same tick advances the duel only once`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            a.inv[0] = InvObj(coins, 100)
            val before = total(id(coins), a, b)
            val duel = openStake(manager, a, b)
            manager.offer(a, 0, 100)

            manager.acceptStake(a)
            manager.acceptStake(a)
            manager.acceptStake(b)
            manager.acceptStake(b)
            assertEquals(DuelPhase.Confirm, duel.session.phase)

            manager.acceptConfirm(a)
            manager.acceptConfirm(a)
            manager.acceptConfirm(b)
            manager.acceptConfirm(b)
            val start = duel.session.countdownStartTick

            assertEquals(DuelPhase.Countdown, duel.session.phase)
            assertEquals(start, duel.session.countdownStartTick)
            assertEquals(before, total(id(coins), a, b))
        }

    @Test
    fun GameTestState.`declining at the stake screen returns both stakes`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            a.inv[0] = InvObj(coins, 100)
            b.inv[0] = InvObj(scimitar, 1)
            openStake(manager, a, b)
            manager.offer(a, 0, 100)
            manager.offer(b, 0, 1)

            manager.decline(a)

            assertNull(manager.sessionOf(a))
            assertNull(manager.sessionOf(b))
            assertEquals(100L, sum(a.inv, id(coins)))
            assertEquals(1L, sum(b.inv, id(scimitar)))
            assertTrue(a.stakeInv.isEmpty() && b.stakeInv.isEmpty())
        }

    @Test
    fun GameTestState.`logging out at the stake screen returns both stakes`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            a.inv[0] = InvObj(coins, 100)
            b.inv[0] = InvObj(lobster, 7)
            openStake(manager, a, b)
            manager.offer(a, 0, 100)
            manager.offer(b, 0, 7)

            manager.onLogout(b)

            assertNull(manager.sessionOf(a))
            assertEquals(100L, sum(a.inv, id(coins)))
            assertEquals(7L, sum(b.inv, id(lobster)))
            assertTrue(a.stakeInv.isEmpty() && b.stakeInv.isEmpty())
        }

    @Test
    fun GameTestState.`the loser of a fight by death pays both stakes to the winner`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            a.inv[0] = InvObj(coins, 1_000)
            b.inv[0] = InvObj(scimitar, 1)
            val coinsBefore = total(id(coins), a, b)
            val duel = openStake(manager, a, b)
            manager.offer(a, 0, 1_000)
            manager.offer(b, 0, 1)
            startFight(duel)

            a.setCurrentLevel("stat.hitpoints", 0)
            manager.onZeroHitpoints(a)

            assertNull(manager.sessionOf(a))
            assertEquals(1_000L, sum(b.inv, id(coins)))
            assertEquals(1L, sum(b.inv, id(scimitar)))
            assertEquals(0L, total(id(coins), a))
            assertEquals(0L, total(id(scimitar), a))
            assertEquals(coinsBefore, total(id(coins), a, b))
            assertTrue(manager.keepsEverythingOnDeath(a))
        }

    @Test
    fun GameTestState.`logging out mid fight is a loss and pays the stake out`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            a.inv[0] = InvObj(coins, 250)
            b.inv[0] = InvObj(coins, 750)
            val before = total(id(coins), a, b)
            val duel = openStake(manager, a, b)
            manager.offer(a, 0, 250)
            manager.offer(b, 0, 750)
            startFight(duel)

            manager.onLogout(a)

            assertEquals(1_000L, sum(b.inv, id(coins)))
            assertEquals(0L, total(id(coins), a))
            assertEquals(before, total(id(coins), a, b))
            assertNull(manager.sessionOf(b))
        }

    @Test
    fun GameTestState.`a full inventory at payout keeps the winnings pending instead of losing them`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            a.inv[0] = InvObj(scimitar, 1)
            a.inv[1] = InvObj(mindRune, 4)
            val duel = openStake(manager, a, b)
            manager.offer(a, 0, 1)
            manager.offer(a, 1, 4)
            startFight(duel)
            b.fillInv(InvObj(scimitar, 1))
            val scimitars = total(id(scimitar), a, b)
            val mindRunes = total(id(mindRune), a, b)

            manager.forfeit(a)

            assertEquals(scimitars, total(id(scimitar), a, b))
            assertEquals(mindRunes, total(id(mindRune), a, b))
            assertEquals(4L, sum(b.pendingInv, id(mindRune)))
            assertTrue(a.stakeInv.isEmpty())
            assertEquals(0L, total(id(mindRune), a))
        }

    @Test
    fun GameTestState.`winnings that overflow a stack wait in the pending inventory`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            a.inv[0] = InvObj(coins, 100)
            b.inv[0] = InvObj(coins, Int.MAX_VALUE - 5)
            val duel = openStake(manager, a, b)
            manager.offer(a, 0, 100)
            startFight(duel)
            val before = total(id(coins), a, b)

            manager.forfeit(a)

            assertEquals(Int.MAX_VALUE - 5L, sum(b.inv, id(coins)))
            assertEquals(100L, sum(b.pendingInv, id(coins)))
            assertEquals(before, total(id(coins), a, b))

            b.inv[0] = InvObj(coins, 10)
            assertEquals(0, DuelStakes.settlePending(b))
            assertEquals(110L, sum(b.inv, id(coins)))
            assertEquals(before - (Int.MAX_VALUE - 5L) + 10L, total(id(coins), a, b))
        }

    @Test
    fun GameTestState.`a stake left behind by a crash returns to its owner on login`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, _) = players()
            a.stakeInv[0] = InvObj(coins, 500)
            a.stakeInv[1] = InvObj(scimitar, 1)
            val coinsBefore = total(id(coins), a)

            manager.onLogin(a)

            assertTrue(a.stakeInv.isEmpty())
            assertEquals(coinsBefore, total(id(coins), a))
            assertEquals(500L, sum(a.inv, id(coins)))
            assertEquals(1L, sum(a.inv, id(scimitar)))
        }

    @Test
    fun GameTestState.`forfeit is refused with no forfeit and allowed otherwise`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            assertEquals("Sending duel request...", manager.challenge(a, b, 0))
            manager.challenge(b, a, 1)
            manager.toggleRule(a, DuelRule.NoForfeit.bit)
            manager.acceptRules(a)
            manager.acceptRules(b)
            val duel = Duel(manager, a, b)
            startFight(duel)

            manager.forfeit(a)
            assertEquals(DuelPhase.Fight, duel.session.phase)

            manager.toggleRule(a, DuelRule.NoForfeit.bit)
            assertEquals(DuelPhase.Fight, duel.session.phase)
        }

    @Test
    fun GameTestState.`a challenge expires after thirty seconds`() =
        runInjectedGameTest(DuelManager::class, null, DuelScript::class) { manager ->
            val (a, b) = players()
            assertEquals("Sending duel request...", manager.challenge(a, b, 0))

            assertEquals(
                "Sending duel request...",
                manager.challenge(b, a, DuelManager.CHALLENGE_TICKS + 1),
            )
            assertNull(manager.sessionOf(a))
        }
}
