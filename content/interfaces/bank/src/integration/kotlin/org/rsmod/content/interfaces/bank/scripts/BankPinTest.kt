package org.rsmod.content.interfaces.bank.scripts

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.player.vars.boolVarp
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.content.interfaces.bank.BankPinCheck
import org.rsmod.content.interfaces.bank.BankPinStatus
import org.rsmod.content.interfaces.bank.BankPins
import org.rsmod.content.interfaces.bank.bankPinLockMinutesLeft
import org.rsmod.content.interfaces.bank.bankPinRequired
import org.rsmod.content.interfaces.bank.bankPinStatus
import org.rsmod.content.interfaces.bank.cancelBankPinDeletion
import org.rsmod.content.interfaces.bank.checkBankPin
import org.rsmod.content.interfaces.bank.deleteBankPin
import org.rsmod.content.interfaces.bank.requestBankPinDeletion
import org.rsmod.content.interfaces.bank.setBankPin
import org.rsmod.content.interfaces.bank.tryOpenBank
import org.rsmod.game.entity.Player

private const val PIN = 4821
private const val WRONG_PIN = 1111

private var Player.pinVerified by boolVarp("varp.bank_pin_verified")

@Execution(ExecutionMode.SAME_THREAD)
class BankPinTest {
    @Test
    fun GameTestState.`bank opens straight away when no pin is set`() = runGameTest {
        player.withProtectedAccess { tryOpenBank() }
        advance()
        assertTrue(bankIsOpen())
        assertFalse(keypadIsOpen())
    }

    @Test
    fun GameTestState.`a set pin blocks the bank until it is entered`() = runGameTest {
        lockWithPin()
        player.withProtectedAccess { tryOpenBank() }
        advance()

        assertTrue(keypadIsOpen())
        assertFalse(bankIsOpen())
        assertTrue(player.bankPinRequired())
    }

    @Test
    fun GameTestState.`the correct pin unlocks the bank for the session`() = runGameTest {
        lockWithPin()
        player.withProtectedAccess { tryOpenBank() }
        advance()

        player.resumeCountDialog(PIN)
        advance()

        assertTrue(bankIsOpen())
        assertFalse(keypadIsOpen())
        assertFalse(player.bankPinRequired())

        player.ifClose()
        player.withProtectedAccess { tryOpenBank() }
        advance()
        assertTrue(bankIsOpen())
        assertFalse(keypadIsOpen())
    }

    @Test
    fun GameTestState.`a wrong pin does not open the bank and the keypad asks again`() =
        runGameTest {
            lockWithPin()
            player.withProtectedAccess { tryOpenBank() }
            advance()

            player.resumeCountDialog(WRONG_PIN)
            advance()

            assertFalse(bankIsOpen())
            assertTrue(keypadIsOpen())
            assertTrue(player.bankPinRequired())

            player.resumeCountDialog(PIN)
            advance()
            assertTrue(bankIsOpen())
        }

    @Test
    fun GameTestState.`three wrong pins lock the bank even against the correct pin`() =
        runGameTest {
            lockWithPin()
            player.withProtectedAccess { tryOpenBank() }
            advance()

            repeat(BankPins.MAX_ATTEMPTS) {
                player.resumeCountDialog(WRONG_PIN)
                advance()
            }

            assertFalse(bankIsOpen())
            assertFalse(keypadIsOpen())
            assertTrue(player.bankPinLockMinutesLeft() > 0)

            player.withProtectedAccess { tryOpenBank() }
            advance()
            assertFalse(bankIsOpen())
            assertFalse(keypadIsOpen())
            assertTrue(player.bankPinRequired())
        }

    @Test
    fun GameTestState.`exit on the keypad leaves the bank closed`() = runGameTest {
        lockWithPin()
        player.withProtectedAccess { tryOpenBank() }
        advance()

        player.resumeCountDialog(BankPins.CANCEL_CODE)
        advance()

        assertFalse(bankIsOpen())
        assertFalse(keypadIsOpen())
        assertTrue(player.bankPinRequired())
    }

    @Test
    fun GameTestState.`i dont know it starts a deletion request and keeps the bank closed`() =
        runGameTest {
            lockWithPin()
            player.withProtectedAccess { tryOpenBank() }
            advance()

            player.resumeCountDialog(BankPins.FORGOTTEN_CODE)
            advance()

            assertFalse(bankIsOpen())
            assertFalse(keypadIsOpen())
            assertEquals(BankPinStatus.DeletionPending, player.bankPinStatus())
            assertTrue(player.bankPinRequired())
        }

    @Test
    fun GameTestState.`pin check accepts only the stored pin and counts attempts`() =
        runGameTest {
            player.setBankPin(PIN)
            val now = 1_000_000L

            assertEquals(BankPinCheck.Wrong(2), player.checkBankPin(WRONG_PIN, now))
            assertEquals(BankPinCheck.Wrong(1), player.checkBankPin(0, now))
            assertEquals(BankPinCheck.Correct, player.checkBankPin(PIN, now))
            assertEquals(BankPinCheck.Wrong(2), player.checkBankPin(WRONG_PIN, now))
        }

    @Test
    fun GameTestState.`pin zero is a valid pin and out of range entries never match`() =
        runGameTest {
            player.setBankPin(0)
            val now = 1_000_000L

            assertEquals(BankPinCheck.Wrong(2), player.checkBankPin(BankPins.CANCEL_CODE, now))
            assertEquals(BankPinCheck.Wrong(1), player.checkBankPin(-1, now))
            assertEquals(BankPinCheck.Correct, player.checkBankPin(0, now))
        }

    @Test
    fun GameTestState.`lockout expires after the lockout period`() = runGameTest {
        player.setBankPin(PIN)
        val now = 1_000_000L

        repeat(BankPins.MAX_ATTEMPTS - 1) { player.checkBankPin(WRONG_PIN, now) }
        val locked = player.checkBankPin(WRONG_PIN, now)
        assertEquals(BankPinCheck.Locked(BankPins.LOCKOUT_MINUTES.toInt()), locked)
        assertEquals(BankPinCheck.Locked(BankPins.LOCKOUT_MINUTES.toInt()), player.checkBankPin(PIN, now))

        val later = now + BankPins.LOCKOUT_MINUTES
        assertEquals(BankPinCheck.Correct, player.checkBankPin(PIN, later))
    }

    @Test
    fun GameTestState.`pending deletion completes after the recovery delay`() = runGameTest {
        player.setBankPin(PIN)
        val now = 1_000_000L

        player.requestBankPinDeletion(now)
        val delay = BankPins.delayMinutes(longDelay = false)
        assertEquals(BankPinStatus.DeletionPending, player.bankPinStatus(now + delay - 1))
        assertEquals(BankPinStatus.None, player.bankPinStatus(now + delay))
    }

    @Test
    fun GameTestState.`entering the correct pin or cancelling stops a pending deletion`() =
        runGameTest {
            player.setBankPin(PIN)
            val now = 1_000_000L

            player.requestBankPinDeletion(now)
            player.cancelBankPinDeletion()
            assertEquals(BankPinStatus.Active, player.bankPinStatus(now))

            player.requestBankPinDeletion(now)
            assertEquals(BankPinCheck.Correct, player.checkBankPin(PIN, now))
            assertEquals(BankPinStatus.Active, player.bankPinStatus(now))
        }

    @Test
    fun GameTestState.`deleting the pin removes the requirement`() = runGameTest {
        lockWithPin()
        assertTrue(player.bankPinRequired())

        player.deleteBankPin()

        assertFalse(player.bankPinRequired())
        assertEquals(BankPinStatus.None, player.bankPinStatus())
    }

    private fun GameTestScope.lockWithPin() {
        player.setBankPin(PIN)
        player.pinVerified = false
    }

    private fun GameTestScope.bankIsOpen(): Boolean = "interface.bankmain" in player.ui

    private fun GameTestScope.keypadIsOpen(): Boolean = "interface.bankpin_keypad" in player.ui
}
