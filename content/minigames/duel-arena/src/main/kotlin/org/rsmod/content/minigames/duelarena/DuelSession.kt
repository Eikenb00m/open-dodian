package org.rsmod.content.minigames.duelarena

import org.rsmod.game.entity.Player
import org.rsmod.map.CoordGrid

enum class DuelPhase {
    Rules,
    Stake,
    Confirm,
    Countdown,
    Fight,
    Ended,
}

class DuelSession(val first: Player, val second: Player) {
    var phase: DuelPhase = DuelPhase.Rules
    var rules: DuelRules = DuelRules.NONE
    val accepted: BooleanArray = BooleanArray(2)
    val removedStake: BooleanArray = BooleanArray(2)
    val startedAtMillis: Long = System.currentTimeMillis()
    var countdownStartTick: Int = 0
    var firstZeroIndex: Int = -1
    var firstStakeLog: String = ""
    var secondStakeLog: String = ""
    val anchors: Array<CoordGrid?> = arrayOfNulls(2)

    val players: List<Player>
        get() = listOf(first, second)

    fun indexOf(player: Player): Int = if (player === first) 0 else 1

    fun other(player: Player): Player = if (player === first) second else first

    fun isActive(): Boolean = phase == DuelPhase.Countdown || phase == DuelPhase.Fight

    fun clearAccepts() {
        accepted[0] = false
        accepted[1] = false
    }

    fun bothAccepted(): Boolean = accepted[0] && accepted[1]
}
