package org.rsmod.content.other.staffcommands

/** Checks on the name and rule an abuse report carries, and how often one player may report. */
internal class AbuseReportPolicy(private val cooldownMillis: Long = COOLDOWN_MILLIS) {
    private val lastReport = HashMap<Int, Long>()

    fun cooldownRemaining(reporterId: Int, nowMillis: Long): Long {
        val last = lastReport[reporterId] ?: return 0L
        return (last + cooldownMillis - nowMillis).coerceAtLeast(0L)
    }

    fun markReported(reporterId: Int, nowMillis: Long) {
        lastReport[reporterId] = nowMillis
    }

    companion object {
        const val COOLDOWN_MILLIS = 10_000L

        private const val MAX_NAME_LENGTH = 12
        private const val NO_BREAK_SPACE = '\u00A0'
        private val NAME_CHARS = Regex("[A-Za-z0-9 -]+")

        private val RULE_IDS = setOf(4, 5, 6, 7, 8, 9, 11, 12, 13, 15, 16, 17, 18, 19, 20, 21, 22)

        fun isKnownRule(ruleId: Int): Boolean = ruleId in RULE_IDS

        /** The display name the client sent, or `null` when it can't be a player name. */
        fun cleanName(raw: String): String? {
            val name =
                raw.replace(NO_BREAK_SPACE, ' ').replace('_', ' ').trim().replace(Regex(" +"), " ")
            if (name.isEmpty() || name.length > MAX_NAME_LENGTH || !NAME_CHARS.matches(name)) {
                return null
            }
            return name
        }
    }
}
