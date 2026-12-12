package org.rsmod.content.interfaces.bank

import org.rsmod.api.player.vars.boolVarp
import org.rsmod.api.player.vars.intVarp
import org.rsmod.game.entity.Player

enum class BankPinStatus {
    None,
    Active,
    DeletionPending,
}

sealed interface BankPinCheck {
    data object Correct : BankPinCheck

    data class Wrong(val attemptsLeft: Int) : BankPinCheck

    data class Locked(val minutesLeft: Int) : BankPinCheck
}

object BankPins {
    const val DIGITS = 4
    const val MAX_PIN = 9999
    const val CANCEL_CODE = 12345
    const val FORGOTTEN_CODE = 54321
    const val MAX_ATTEMPTS = 3
    const val LOCKOUT_MINUTES = 5L
    const val SHORT_DELAY_DAYS = 3
    const val LONG_DELAY_DAYS = 7
    private const val MINUTES_PER_DAY = 24L * 60L

    fun nowMinutes(): Long = System.currentTimeMillis() / 60_000L

    fun delayMinutes(longDelay: Boolean): Long =
        (if (longDelay) LONG_DELAY_DAYS else SHORT_DELAY_DAYS) * MINUTES_PER_DAY
}

private var Player.storedBankPin by intVarp("varp.bank_pin")
private var Player.bankPinPendingUntil by intVarp("varp.bank_pin_pending_until")
private var Player.bankPinFailedAttempts by intVarp("varp.bank_pin_failed_attempts")
private var Player.bankPinLockedUntil by intVarp("varp.bank_pin_locked_until")
private var Player.bankPinVerified by boolVarp("varp.bank_pin_verified")
private var Player.bankPinLongDelay by boolVarp("varp.bank_pin_long_delay")

val Player.bankPinDelayDays: Int
    get() = if (bankPinLongDelay) BankPins.LONG_DELAY_DAYS else BankPins.SHORT_DELAY_DAYS

fun Player.bankPinStatus(now: Long = BankPins.nowMinutes()): BankPinStatus {
    settleBankPinDeletion(now)
    return when {
        storedBankPin == 0 -> BankPinStatus.None
        bankPinPendingUntil != 0 -> BankPinStatus.DeletionPending
        else -> BankPinStatus.Active
    }
}

val Player.bankPinPendingMinutes: Int
    get() = maxOf(0L, bankPinPendingUntil - BankPins.nowMinutes()).toInt()

fun Player.bankPinRequired(now: Long = BankPins.nowMinutes()): Boolean =
    bankPinStatus(now) != BankPinStatus.None && !bankPinVerified

fun Player.bankPinLockMinutesLeft(now: Long = BankPins.nowMinutes()): Int {
    val remaining = bankPinLockedUntil - now
    return if (remaining > 0) remaining.toInt() else 0
}

fun Player.checkBankPin(entry: Int, now: Long = BankPins.nowMinutes()): BankPinCheck {
    val lockLeft = bankPinLockMinutesLeft(now)
    if (lockLeft > 0) {
        return BankPinCheck.Locked(lockLeft)
    }
    if (entry in 0..BankPins.MAX_PIN && entry + 1 == storedBankPin) {
        bankPinFailedAttempts = 0
        bankPinPendingUntil = 0
        bankPinVerified = true
        return BankPinCheck.Correct
    }
    val failed = bankPinFailedAttempts + 1
    if (failed >= BankPins.MAX_ATTEMPTS) {
        bankPinFailedAttempts = 0
        bankPinLockedUntil = (now + BankPins.LOCKOUT_MINUTES).toInt()
        return BankPinCheck.Locked(BankPins.LOCKOUT_MINUTES.toInt())
    }
    bankPinFailedAttempts = failed
    return BankPinCheck.Wrong(BankPins.MAX_ATTEMPTS - failed)
}

fun Player.setBankPin(pin: Int) {
    require(pin in 0..BankPins.MAX_PIN) { "Bank pin out of range: $pin" }
    storedBankPin = pin + 1
    bankPinPendingUntil = 0
    bankPinFailedAttempts = 0
    bankPinVerified = true
}

fun Player.deleteBankPin() {
    storedBankPin = 0
    bankPinPendingUntil = 0
    bankPinFailedAttempts = 0
    bankPinVerified = false
}

fun Player.requestBankPinDeletion(now: Long = BankPins.nowMinutes()) {
    if (storedBankPin == 0 || bankPinPendingUntil != 0) {
        return
    }
    bankPinPendingUntil = (now + BankPins.delayMinutes(bankPinLongDelay)).toInt()
}

fun Player.cancelBankPinDeletion() {
    bankPinPendingUntil = 0
}

fun Player.toggleBankPinDelay() {
    bankPinLongDelay = !bankPinLongDelay
}

private fun Player.settleBankPinDeletion(now: Long) {
    val until = bankPinPendingUntil
    if (until != 0 && now >= until) {
        deleteBankPin()
    }
}
