package org.rsmod.content.other.welcomenews

internal object NewsExcerpt {
    private const val ELLIPSIS = "..."
    private val WHITESPACE = Regex("\\s+")

    /**
     * Turns a portal news text into a single paragraph of client text of at most [maxChars]
     * characters, cutting at the last word break when there is one in the second half. `<` and `>`
     * are escaped so the text cannot inject formatting tags.
     */
    fun of(text: String, maxChars: Int): String {
        val flat = text.trim().replace(WHITESPACE, " ")
        val shortened = if (flat.length <= maxChars) flat else cut(flat, maxChars)
        return buildString {
            for (char in shortened) {
                when (char) {
                    '<' -> append("<lt>")
                    '>' -> append("<gt>")
                    else -> append(char)
                }
            }
        }
    }

    private fun cut(text: String, maxChars: Int): String {
        val head = text.substring(0, maxChars)
        val wordBreak = head.lastIndexOf(' ')
        val end = if (wordBreak >= maxChars / 2) wordBreak else maxChars
        return head.substring(0, end).trimEnd() + ELLIPSIS
    }
}
