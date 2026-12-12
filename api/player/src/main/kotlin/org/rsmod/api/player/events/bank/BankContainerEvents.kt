package org.rsmod.api.player.events.bank

import org.rsmod.events.UnboundEvent
import org.rsmod.game.entity.Player

/**
 * Moves virtual storage contents (coal bag, plank sack, ...) into the player's bank.
 *
 * Implementations must only remove from their own storage what [deposit] reports as moved.
 */
public fun interface BankDepositSink {
    /** Banks up to [count] of the obj with symbol [obj]; returns how many actually arrived. */
    public fun deposit(obj: String, count: Int): Int
}

/** Published when the player presses "Empty containers" in the bank. */
public class BankEmptyContainers(public val player: Player, public val sink: BankDepositSink) :
    UnboundEvent
