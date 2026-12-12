package org.rsmod.content.minigames.duelarena

import com.github.michaelbull.logging.InlineLogger
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.invtx.invTransfer
import org.rsmod.api.player.disablePrayers
import org.rsmod.api.player.ironman.isSoloIronman
import org.rsmod.api.player.isInCombat
import org.rsmod.api.player.output.GameMessage
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.stat.baseHitpointsLvl
import org.rsmod.api.player.stat.hitpoints
import org.rsmod.api.player.stat.statRestore
import org.rsmod.api.player.stat.statRestoreAll
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerPersistenceHints
import org.rsmod.game.staff.WorldToggles

/**
 * Owns every duel and the pending challenges. Everything runs on the game thread. A session is
 * ended exactly once: [finish] and [cancel] flip the phase to [DuelPhase.Ended] before they touch
 * any item, so a second trigger (logout after death, double click) finds nothing left to do.
 */
@Singleton
class DuelManager
@Inject
constructor(
    private val screens: DuelScreens,
    private val log: DuelDatabase,
) {
    private val logger = InlineLogger()

    private val sessions = HashMap<Player, DuelSession>()
    private val challenges = HashMap<Player, Challenge>()
    private val deathExempt = HashSet<Player>()

    private data class Challenge(val target: Player, val tick: Int)

    fun sessionOf(player: Player): DuelSession? = sessions[player]

    fun inDuel(player: Player): Boolean = sessions.containsKey(player)

    fun activeSession(player: Player): DuelSession? = sessions[player]?.takeIf { it.isActive() }

    fun fightBegun(session: DuelSession, now: Int): Boolean {
        if (session.phase == DuelPhase.Countdown &&
            DuelCountdown.fightBegun(now - session.countdownStartTick)
        ) {
            session.phase = DuelPhase.Fight
        }
        return session.phase == DuelPhase.Fight
    }

    fun keepsEverythingOnDeath(player: Player): Boolean =
        player in deathExempt || sessions[player]?.isActive() == true

    fun clearDeathExemption(player: Player) {
        deathExempt.remove(player)
    }

    fun challenge(from: Player, target: Player, now: Int): String {
        if (!WorldToggles.duel) {
            return "Dueling has been temporarily disabled."
        }
        if (from === target) {
            return "You can't duel yourself."
        }
        if (from.isBusy || inDuel(from)) {
            return "You are currently busy."
        }
        if (target.isBusy || inDuel(target)) {
            return "${target.displayName} is currently busy!"
        }
        if (from.isInCombat() || target.isInCombat()) {
            return "You can't duel while in combat."
        }
        if (from.vars["varbit.inside_wilderness"] != 0 || target.vars["varbit.inside_wilderness"] != 0) {
            return "You cant duel in the wilderness!"
        }
        if (from.accountId == target.accountId) {
            return "You can't duel your own account."
        }
        val reply = challenges[target]
        if (reply != null && reply.target === from && now - reply.tick <= CHALLENGE_TICKS) {
            challenges.remove(target)
            challenges.remove(from)
            open(target, from)
            return "Duel request accepted."
        }
        challenges[from] = Challenge(target, now)
        GameMessage.requestMes(target, "wishes to duel with you.", from.displayName)
        return "Sending duel request..."
    }

    private fun open(first: Player, second: Player) {
        val session = DuelSession(first, second)
        sessions[first] = session
        sessions[second] = session
        screens.openRules(first, second, session.rules)
        screens.openRules(second, first, session.rules)
    }

    fun toggleRule(player: Player, bit: Int) {
        val session = sessions[player] ?: return
        if (session.phase != DuelPhase.Rules || !session.rules.isValidBit(bit)) {
            screens.sendRules(player, session.rules)
            return
        }
        session.rules = session.rules.toggled(bit)
        session.clearAccepts()
        for (p in session.players) {
            screens.sendRules(p, session.rules)
            screens.setRulesAccepted(p, false)
            screens.setRulesStatus(p, "")
        }
    }

    fun acceptRules(player: Player) {
        val session = sessions[player] ?: return
        if (session.phase != DuelPhase.Rules) {
            return
        }
        val refusal = rulesRefusal(session, player)
        if (refusal != null) {
            player.mes(refusal)
            screens.setRulesAccepted(player, false)
            return
        }
        val index = session.indexOf(player)
        if (session.accepted[index]) {
            return
        }
        session.accepted[index] = true
        screens.setRulesAccepted(player, true)
        val other = session.other(player)
        screens.setRulesStatus(other, "Other player has accepted.")
        screens.setRulesStatus(player, "Waiting for other player...")
        if (session.bothAccepted()) {
            session.clearAccepts()
            if (canStake(session)) {
                enterStake(session)
            } else {
                beginCountdown(session)
            }
        }
    }

    private fun rulesRefusal(session: DuelSession, player: Player): String? {
        if (!session.rules.hasUsableStyle()) {
            return "At least one combat style must be enabled!"
        }
        if (player.hitpoints < player.baseHitpointsLvl) {
            return "You are low on health, so please heal up!"
        }
        if (session.rules.has(DuelRule.NoMovement) &&
            player.coords.chebyshevDistance(session.other(player).coords) > 1
        ) {
            return "You need to stand next to each other to use No Movement."
        }
        return null
    }

    private fun canStake(session: DuelSession): Boolean =
        session.players.none { it.isSoloIronman }

    private fun enterStake(session: DuelSession) {
        session.phase = DuelPhase.Stake
        for (p in session.players) {
            screens.openStake(p, session.other(p))
        }
        refreshStake(session)
    }

    private fun refreshStake(session: DuelSession) {
        for (p in session.players) {
            val other = session.other(p)
            screens.sendOffers(p, p.stakeInv, other.stakeInv, other.inv.freeSpace())
            val modified = session.removedStake[session.indexOf(other)]
            screens.setStakeStatus(p, if (modified) STAKE_MODIFIED else "")
        }
    }

    fun offer(player: Player, invSlot: Int, count: Int) {
        val session = sessions[player] ?: return
        if (session.phase != DuelPhase.Stake) {
            return
        }
        if (!DuelStakes.offer(player, invSlot, count)) {
            player.mes("You can't stake that.")
            return
        }
        stakeChanged(session)
    }

    fun remove(player: Player, stakeSlot: Int, count: Int) {
        val session = sessions[player] ?: return
        if (session.phase != DuelPhase.Stake) {
            return
        }
        if (!DuelStakes.remove(player, stakeSlot, count)) {
            return
        }
        session.removedStake[session.indexOf(player)] = true
        stakeChanged(session)
    }

    private fun stakeChanged(session: DuelSession) {
        session.clearAccepts()
        refreshStake(session)
    }

    fun acceptStake(player: Player) {
        val session = sessions[player] ?: return
        if (session.phase != DuelPhase.Stake) {
            return
        }
        val index = session.indexOf(player)
        if (session.accepted[index]) {
            return
        }
        session.accepted[index] = true
        screens.setStakeStatus(player, "Waiting for other player...")
        screens.setStakeStatus(session.other(player), "Other player has accepted.")
        if (!session.bothAccepted()) {
            return
        }
        session.clearAccepts()
        val refusal = spaceRefusal(session)
        if (refusal != null) {
            session.players.forEach { it.mes(refusal) }
            refreshStake(session)
            return
        }
        val empty = session.players.all { it.stakeInv.isEmpty() }
        if (empty) {
            beginCountdown(session)
        } else {
            session.phase = DuelPhase.Confirm
            for (p in session.players) {
                val other = session.other(p)
                val removed = session.removedStake[session.indexOf(other)]
                screens.openConfirm(p, other, session.rules, removed)
                p.mes("Your stake: ${DuelStakes.describe(p.stakeInv)}.")
                p.mes("Their stake: ${DuelStakes.describe(session.other(p).stakeInv)}.")
                p.mes("Rules: ${session.rules.describe()}.")
            }
        }
    }

    fun acceptConfirm(player: Player) {
        val session = sessions[player] ?: return
        if (session.phase != DuelPhase.Confirm) {
            return
        }
        val index = session.indexOf(player)
        if (session.accepted[index]) {
            return
        }
        session.accepted[index] = true
        if (session.bothAccepted()) {
            session.clearAccepts()
            val refusal = spaceRefusal(session)
            if (refusal != null) {
                session.players.forEach { it.mes(refusal) }
                cancel(session, null, DuelEndReason.Declined)
                return
            }
            beginCountdown(session)
        }
    }

    private fun spaceRefusal(session: DuelSession): String? {
        for (p in session.players) {
            val worn = session.rules.blockedWornSlots().count { p.worn[it] != null }
            val needed =
                DuelStakes.slotsNeeded(p, p.stakeInv, session.other(p).stakeInv) + worn
            if (needed > p.inv.freeSpace()) {
                return "${p.displayName} doesn't have enough free inventory space for the duel."
            }
        }
        return null
    }

    fun decline(player: Player) {
        val session = sessions[player] ?: return
        if (session.phase == DuelPhase.Rules ||
            session.phase == DuelPhase.Stake ||
            session.phase == DuelPhase.Confirm
        ) {
            cancel(session, player, DuelEndReason.Declined)
        }
    }

    fun onInterfaceClosed(player: Player, phase: DuelPhase) {
        val session = sessions[player] ?: return
        if (session.phase == phase) {
            cancel(session, player, DuelEndReason.Declined)
        }
    }

    private fun beginCountdown(session: DuelSession) {
        val now = session.first.currentMapClock
        for (p in session.players) {
            val moved = removeBlockedWorn(p, session.rules)
            if (!moved) {
                session.players.forEach { it.mes("The duel could not start.") }
                cancel(session, null, DuelEndReason.Declined)
                return
            }
        }
        session.phase = DuelPhase.Countdown
        session.countdownStartTick = now
        session.firstStakeLog = DuelStakes.encode(session.first.stakeInv)
        session.secondStakeLog = DuelStakes.encode(session.second.stakeInv)
        for (p in session.players) {
            screens.close(p)
            screens.resetRulesVars(p)
            screens.setRulesAccepted(p, false)
            p.disablePrayers()
            p.statRestore("stat.hitpoints")
            session.anchors[session.indexOf(p)] = p.coords
            org.rsmod.api.player.output.MiscOutput.setPlayerOp(p, slot = 1, op = "Fight", priority = true)
            p.mes("Duel with ${session.other(p).displayName}: ${session.rules.describe()}.")
            DuelCountdown.lineAt(0)?.let(p::say)
            p.softTimer(COUNTDOWN_TIMER, 1)
        }
    }

    fun countdownTick(player: Player) {
        val session = sessions[player]
        if (session == null || !session.isActive()) {
            player.clearSoftTimer(COUNTDOWN_TIMER)
            return
        }
        val elapsed = player.currentMapClock - session.countdownStartTick
        DuelCountdown.lineAt(elapsed)?.let(player::say)
        if (DuelCountdown.finished(elapsed)) {
            player.clearSoftTimer(COUNTDOWN_TIMER)
        }
    }

    private fun removeBlockedWorn(player: Player, rules: DuelRules): Boolean {
        for (slot in rules.blockedWornSlots()) {
            val obj = player.worn[slot] ?: continue
            val result = player.invTransfer(player.worn, slot, obj.count, player.inv, strict = true)
            if (!result.success) {
                return false
            }
        }
        return true
    }

    fun forfeit(player: Player) {
        val session = activeSession(player)
        if (session == null) {
            player.mes("You are not in a duel.")
            return
        }
        if (session.rules.has(DuelRule.NoForfeit)) {
            player.mes("You can't forfeit this duel.")
            return
        }
        if (!fightBegun(session, player.currentMapClock)) {
            player.mes("The duel hasn't started yet!")
            return
        }
        finish(session, player, DuelEndReason.Forfeit)
    }

    fun onZeroHitpoints(player: Player) {
        val session = activeSession(player) ?: return
        val index = session.indexOf(player)
        if (session.firstZeroIndex < 0) {
            session.firstZeroIndex = index
        }
        val loser =
            if (DuelOutcome.firstLoses(
                    session.first.hitpoints,
                    session.second.hitpoints,
                    session.firstZeroIndex,
                )
            ) {
                session.first
            } else {
                session.second
            }
        finish(session, loser, DuelEndReason.Death)
    }

    fun onLogout(player: Player) {
        challenges.remove(player)
        val session = sessions[player] ?: return
        if (session.phase == DuelPhase.Fight || session.phase == DuelPhase.Countdown &&
            fightBegun(session, player.currentMapClock)
        ) {
            finish(session, player, DuelEndReason.Logout)
        } else {
            cancel(session, player, DuelEndReason.Declined)
        }
    }

    /** Returns a stake that was left behind by a crash or restart, then delivers pending items. */
    fun onLogin(player: Player) {
        sessions.remove(player)
        screens.resetRulesVars(player)
        val stake = player.stakeInv
        if (stake.isNotEmpty()) {
            val encoded = DuelStakes.encode(stake)
            DuelStakes.deliver(player, stake)
            player.mes("Your duel stake was returned to you.")
            log.write(
                DuelLogEntry(
                    startedAtMillis = System.currentTimeMillis(),
                    endedAtMillis = System.currentTimeMillis(),
                    firstCharacterId = player.characterId,
                    firstName = player.displayName,
                    secondCharacterId = 0,
                    secondName = "",
                    rules = 0,
                    firstStake = encoded,
                    secondStake = "",
                    winnerCharacterId = null,
                    endReason = DuelEndReason.Recovered,
                ),
            )
        }
        if (DuelStakes.settlePending(player) > 0) {
            player.mes("Some of your duel winnings are waiting. Free up inventory space to receive them.")
        }
    }

    private fun cancel(session: DuelSession, by: Player?, reason: DuelEndReason) {
        if (session.phase == DuelPhase.Ended) {
            return
        }
        val wasStaked = session.players.any { it.stakeInv.isNotEmpty() }
        val firstStake = DuelStakes.encode(session.first.stakeInv)
        val secondStake = DuelStakes.encode(session.second.stakeInv)
        session.phase = DuelPhase.Ended
        for (p in session.players) {
            sessions.remove(p)
            DuelStakes.deliver(p, p.stakeInv)
            screens.resetRulesVars(p)
            clearFightOp(p)
            if (p !== by) {
                screens.close(p)
                if (by != null) {
                    p.mes("${by.displayName} declined the duel.")
                }
            }
        }
        if (wasStaked) {
            session.firstStakeLog = firstStake
            session.secondStakeLog = secondStake
            write(session, null, reason)
        }
    }

    /** Ends a started duel; [loser] pays both stakes to the other player. */
    private fun finish(session: DuelSession, loser: Player, reason: DuelEndReason) {
        if (session.phase == DuelPhase.Ended) {
            return
        }
        val winner = session.other(loser)
        session.phase = DuelPhase.Ended
        sessions.remove(winner)
        sessions.remove(loser)
        if (reason == DuelEndReason.Death) {
            deathExempt += loser
            if (winner.hitpoints <= 0) {
                deathExempt += winner
            }
        }
        DuelStakes.deliver(winner, winner.stakeInv, loser.stakeInv)
        PlayerPersistenceHints.notify(loser)
        for (p in session.players) {
            screens.resetRulesVars(p)
            clearFightOp(p)
            p.clearInteraction()
            p.resetFaceEntity()
            if (p.hitpoints > 0) {
                p.statRestoreAll(ALL_STATS)
            }
        }
        winner.mes("You have defeated ${loser.displayName}!")
        loser.mes(
            when (reason) {
                DuelEndReason.Forfeit -> "You forfeited the duel."
                DuelEndReason.Logout -> "You left the duel."
                else -> "You have been defeated by ${winner.displayName}!"
            },
        )
        write(session, winner, reason)
    }

    private fun clearFightOp(player: Player) {
        org.rsmod.api.player.output.MiscOutput.clearPlayerOp(player, 1, "Fight")
    }

    private fun write(session: DuelSession, winner: Player?, reason: DuelEndReason) {
        val first = session.first
        val second = session.second
        log.write(
            DuelLogEntry(
                startedAtMillis = session.startedAtMillis,
                endedAtMillis = System.currentTimeMillis(),
                firstCharacterId = first.characterId,
                firstName = first.displayName,
                secondCharacterId = second.characterId,
                secondName = second.displayName,
                rules = session.rules.bits,
                firstStake = session.firstStakeLog,
                secondStake = session.secondStakeLog,
                winnerCharacterId = winner?.characterId,
                endReason = reason,
            ),
        )
    }

    fun shutdownCheck(): Int = sessions.size

    companion object {
        const val CHALLENGE_TICKS = 50
        private const val COUNTDOWN_TIMER = "timer.duel_countdown"
        private val ALL_STATS =
            listOf(
                "stat.attack",
                "stat.defence",
                "stat.strength",
                "stat.hitpoints",
                "stat.ranged",
                "stat.prayer",
                "stat.magic",
            )
    }
}
