package org.rsmod.content.interfaces.bank

import dev.openrune.definition.type.widget.IfEvent
import org.rsmod.api.player.protect.ProtectedAccess

private const val KEYPAD = "interface.bankpin_keypad"
private const val KEYPAD_TITLE = "component.bankpin_keypad:title"
private const val KEYPAD_INSTRUCTION = "component.bankpin_keypad:instruction"
private const val KEYPAD_FORGOTTEN = "component.bankpin_keypad:forgotten_container"

private const val SETTINGS = "interface.bankpin_settings"
private const val SETTINGS_ROOT = "component.bankpin_settings:settings"
private const val SETTINGS_STATUS = "component.bankpin_settings:statusoutput"
private const val SETTINGS_DELAY = "component.bankpin_settings:delayoutput"
private const val SETTINGS_LOGOUT = "component.bankpin_settings:logoutoutput"
private const val SETTINGS_MESSAGE = "component.bankpin_settings:message"
private const val BUTTONS_NO_PIN = "component.bankpin_settings:buttons_nopin"
private const val BUTTONS_HAS_PIN = "component.bankpin_settings:buttons_haspin"
private const val BUTTONS_PENDING = "component.bankpin_settings:buttons_pendingpin"
private const val BUTTON_SET = "component.bankpin_settings:set"
private const val BUTTON_CHANGE = "component.bankpin_settings:change"
private const val BUTTON_DELETE = "component.bankpin_settings:delete"
private const val BUTTON_DELAY_NO_PIN = "component.bankpin_settings:delay0"
private const val BUTTON_DELAY_HAS_PIN = "component.bankpin_settings:delay1"
private const val BUTTON_LOGOUT = "component.bankpin_settings:logouthandler"
private const val BUTTON_CANCEL = "component.bankpin_settings:cancel"
private const val WARNING = "component.bankpin_settings:warning"
private const val WARNING_QUESTION = "component.bankpin_settings:warningquestion"
private const val WARNING_YES = "component.bankpin_settings:warning_yes"
private const val WARNING_NO = "component.bankpin_settings:warning_no"

private const val KEYPAD_HEADING = "Bank of Gielinor"
private const val ENTER_PIN = "Please enter your PIN using the buttons below."
private const val CHOOSE_PIN = "Please choose a new PIN."
private const val CONFIRM_PIN = "Please enter your new PIN again to confirm."

private sealed interface PinEntry {
    data class Digits(val value: Int) : PinEntry

    data object Cancelled : PinEntry

    data object Forgotten : PinEntry
}

/**
 * Makes sure the player has entered their bank PIN this session. Returns `true` with the keypad
 * still open when the PIN was entered (or none is set), `false` with all modals closed otherwise.
 * [force] asks again even when already verified, for changing or deleting the PIN.
 */
suspend fun ProtectedAccess.verifyBankPin(force: Boolean = false): Boolean {
    if (!force && !player.bankPinRequired()) {
        return true
    }
    if (player.bankPinStatus() == BankPinStatus.None) {
        return true
    }
    while (true) {
        val locked = player.bankPinLockMinutesLeft()
        if (locked > 0) {
            mes(lockedMessage(locked))
            ifClose()
            return false
        }
        when (val entry = promptPin(ENTER_PIN, allowForgotten = true)) {
            PinEntry.Cancelled -> {
                ifClose()
                return false
            }
            PinEntry.Forgotten -> {
                reportForgottenPin()
                ifClose()
                return false
            }
            is PinEntry.Digits ->
                when (val result = player.checkBankPin(entry.value)) {
                    BankPinCheck.Correct -> return true
                    is BankPinCheck.Wrong -> mes(wrongMessage(result.attemptsLeft))
                    is BankPinCheck.Locked -> {
                        mes(lockedMessage(result.minutesLeft))
                        ifClose()
                        return false
                    }
                }
        }
    }
}

suspend fun ProtectedAccess.openBankPinSettings() {
    var message = ""
    while (true) {
        showSettings(message)
        val click = pauseButton()
        val status = player.bankPinStatus()
        message =
            when {
                click.isComponentType(BUTTON_SET) && status == BankPinStatus.None -> setNewPin()
                click.isComponentType(BUTTON_CHANGE) && status == BankPinStatus.Active ->
                    changePin()
                click.isComponentType(BUTTON_DELETE) && status == BankPinStatus.Active ->
                    deletePin()
                click.isComponentType(BUTTON_DELAY_NO_PIN) && status == BankPinStatus.None ->
                    toggleDelay()
                click.isComponentType(BUTTON_DELAY_HAS_PIN) && status == BankPinStatus.Active ->
                    toggleDelayWithPin()
                click.isComponentType(BUTTON_CANCEL) && status == BankPinStatus.DeletionPending ->
                    cancelPending()
                else -> return
            }
    }
}

private suspend fun ProtectedAccess.promptPin(
    instruction: String,
    allowForgotten: Boolean,
): PinEntry {
    ifOpenMainModal(KEYPAD)
    ifSetText(KEYPAD_TITLE, KEYPAD_HEADING)
    ifSetText(KEYPAD_INSTRUCTION, instruction)
    ifSetHide(KEYPAD_FORGOTTEN, !allowForgotten)
    val code = awaitCount()
    return when (code) {
        BankPins.FORGOTTEN_CODE -> PinEntry.Forgotten
        in 0..BankPins.MAX_PIN -> PinEntry.Digits(code)
        else -> PinEntry.Cancelled
    }
}

private fun ProtectedAccess.reportForgottenPin() {
    val status = player.bankPinStatus()
    if (status == BankPinStatus.Active) {
        player.requestBankPinDeletion()
        mes(
            "Your PIN will be deleted in ${player.bankPinDelayDays} days. " +
                "Until then you cannot use your bank."
        )
    } else if (status == BankPinStatus.DeletionPending) {
        mes("Your PIN is already being deleted: ${formatDuration(player.bankPinPendingMinutes)}.")
    }
}

private fun ProtectedAccess.showSettings(message: String) {
    ifOpenMainModal(SETTINGS)
    val status = player.bankPinStatus()
    ifSetHide(SETTINGS_ROOT, false)
    ifSetHide(WARNING, true)
    ifSetHide(BUTTON_LOGOUT, true)
    ifSetHide(BUTTONS_NO_PIN, status != BankPinStatus.None)
    ifSetHide(BUTTONS_HAS_PIN, status != BankPinStatus.Active)
    ifSetHide(BUTTONS_PENDING, status != BankPinStatus.DeletionPending)
    ifSetText(
        SETTINGS_STATUS,
        when (status) {
            BankPinStatus.None -> "You do not have a PIN."
            BankPinStatus.Active -> "You have a PIN."
            BankPinStatus.DeletionPending -> "Deletion pending."
        },
    )
    ifSetText(SETTINGS_DELAY, "${player.bankPinDelayDays} days")
    ifSetText(SETTINGS_LOGOUT, "Ask for PIN")
    val shown =
        if (status == BankPinStatus.DeletionPending && message.isEmpty()) {
            "PIN deleted in ${formatDuration(player.bankPinPendingMinutes)}."
        } else {
            message
        }
    ifSetText(SETTINGS_MESSAGE, shown)
    for (button in
        listOf(
            BUTTON_SET,
            BUTTON_CHANGE,
            BUTTON_DELETE,
            BUTTON_DELAY_NO_PIN,
            BUTTON_DELAY_HAS_PIN,
            BUTTON_CANCEL,
        )) {
        ifSetEvents(button, -1..-1, IfEvent.PauseButton)
    }
}

private suspend fun ProtectedAccess.chooseNewPin(): Int? {
    val first = promptPin(CHOOSE_PIN, allowForgotten = false) as? PinEntry.Digits ?: return null
    val second = promptPin(CONFIRM_PIN, allowForgotten = false) as? PinEntry.Digits ?: return null
    if (first.value != second.value) {
        mes("The two PINs did not match. Your PIN was not changed.")
        return null
    }
    return first.value
}

private suspend fun ProtectedAccess.setNewPin(): String {
    val pin = chooseNewPin() ?: return ""
    player.setBankPin(pin)
    return "Your PIN has been set."
}

private suspend fun ProtectedAccess.changePin(): String {
    if (!verifyBankPin(force = true)) {
        return ""
    }
    val pin = chooseNewPin() ?: return ""
    player.setBankPin(pin)
    return "Your PIN has been changed."
}

private suspend fun ProtectedAccess.deletePin(): String {
    if (!confirmDeletion()) {
        return ""
    }
    if (!verifyBankPin(force = true)) {
        return ""
    }
    player.deleteBankPin()
    return "Your PIN has been deleted."
}

private suspend fun ProtectedAccess.confirmDeletion(): Boolean {
    ifSetHide(WARNING, false)
    ifSetText(WARNING_QUESTION, "Do you really want to delete your PIN?")
    ifSetText(WARNING_YES, "Yes, delete my PIN.")
    ifSetText(WARNING_NO, "No, keep my PIN.")
    ifSetEvents(WARNING_YES, -1..-1, IfEvent.PauseButton)
    ifSetEvents(WARNING_NO, -1..-1, IfEvent.PauseButton)
    return pauseButton().isComponentType(WARNING_YES)
}

private fun ProtectedAccess.toggleDelay(): String {
    player.toggleBankPinDelay()
    return "Recovery delay: ${player.bankPinDelayDays} days."
}

private suspend fun ProtectedAccess.toggleDelayWithPin(): String {
    if (!verifyBankPin(force = true)) {
        return ""
    }
    return toggleDelay()
}

private fun ProtectedAccess.cancelPending(): String {
    player.cancelBankPinDeletion()
    return "The pending deletion was cancelled."
}

private fun wrongMessage(attemptsLeft: Int): String =
    "That PIN is incorrect. You have $attemptsLeft attempt${if (attemptsLeft == 1) "" else "s"} left."

private fun lockedMessage(minutesLeft: Int): String =
    "You entered the wrong PIN too many times. Try again in $minutesLeft " +
        "minute${if (minutesLeft == 1) "" else "s"}."

private fun formatDuration(minutes: Int): String {
    val days = minutes / (24 * 60)
    val hours = minutes % (24 * 60) / 60
    return when {
        days > 0 -> "$days day${if (days == 1) "" else "s"}, $hours hour${if (hours == 1) "" else "s"}"
        hours > 0 -> "$hours hour${if (hours == 1) "" else "s"}"
        else -> "less than an hour"
    }
}
