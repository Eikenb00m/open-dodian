package org.rsmod.content.other.yell

internal object YellText {
    private val COLOUR_CODE = Regex("(?<=^|\\s)([bropgyd]):")

    private val COLOURS =
        mapOf(
            'b' to "292BA3",
            'r' to "FF0000",
            'p' to "FF00FF",
            'o' to "FF8000",
            'g' to "0B610B",
            'y' to "FFFF00",
            'd' to "000000",
        )

    fun format(text: String): String =
        COLOUR_CODE.replace(escapeTags(text)) { match ->
            "<col=${COLOURS.getValue(match.groupValues[1].single())}>"
        }

    fun escapeTags(text: String): String =
        buildString {
            for (char in text) {
                when (char) {
                    '<' -> append("<lt>")
                    '>' -> append("<gt>")
                    else -> append(char)
                }
            }
        }
}
