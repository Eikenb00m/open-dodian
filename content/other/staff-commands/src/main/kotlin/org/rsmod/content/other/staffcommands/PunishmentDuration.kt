package org.rsmod.content.other.staffcommands

import java.time.Duration

/** Parses the optional duration of `::mute` and `::ban`: `30m`, `2h`, `7d`, `1w`, `1d12h`, `perm`. */
internal object PunishmentDuration {
    val PERMANENT: Duration = Duration.ofDays(36_500)

    private val PERMANENT_WORDS = setOf("perm", "permanent", "forever")
    private val PART = Regex("(\\d+)([smhdw])")

    /** A bare number counts as minutes. Returns `null` when [text] is not a usable duration. */
    fun parse(text: String): Duration? =
        try {
            parseUnchecked(text)
        } catch (_: ArithmeticException) {
            null
        }

    private fun parseUnchecked(text: String): Duration? {
        val word = text.trim().lowercase()
        if (word in PERMANENT_WORDS) {
            return PERMANENT
        }
        word.toLongOrNull()?.let { minutes ->
            return if (minutes > 0) cap(Duration.ofMinutes(minutes)) else null
        }
        if (word.isEmpty()) {
            return null
        }
        var total = Duration.ZERO
        var consumed = 0
        for (part in PART.findAll(word)) {
            if (part.range.first != consumed) {
                return null
            }
            consumed = part.range.last + 1
            val amount = part.groupValues[1].toLongOrNull() ?: return null
            total = total.plus(unit(part.groupValues[2].single(), amount) ?: return null)
        }
        if (consumed != word.length || total.isZero) {
            return null
        }
        return cap(total)
    }

    private fun unit(letter: Char, amount: Long): Duration? =
        when (letter) {
            's' -> Duration.ofSeconds(amount)
            'm' -> Duration.ofMinutes(amount)
            'h' -> Duration.ofHours(amount)
            'd' -> Duration.ofDays(amount)
            'w' -> Duration.ofDays(Math.multiplyExact(amount, 7L))
            else -> null
        }

    private fun cap(duration: Duration): Duration =
        if (duration > PERMANENT) PERMANENT else duration

    fun isPermanent(duration: Duration): Boolean = duration >= PERMANENT

    fun describe(duration: Duration): String {
        if (isPermanent(duration)) {
            return "permanently"
        }
        val days = duration.toDays()
        val hours = duration.toHours() % 24
        val minutes = duration.toMinutes() % 60
        val seconds = duration.seconds % 60
        val parts = buildList {
            if (days > 0) add("${days}d")
            if (hours > 0) add("${hours}h")
            if (minutes > 0) add("${minutes}m")
            if (seconds > 0 && days == 0L && hours == 0L) add("${seconds}s")
        }
        return "for " + parts.joinToString(" ")
    }
}
