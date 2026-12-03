package org.rsmod.content.other.playercommands

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Adds `player1` and `player2` to [base] for up to two names. Underscores in a name become spaces,
 * as in-game names cannot contain them and players type them in place of spaces.
 */
internal fun highscoresUrl(base: String, names: List<String>): String {
    val parameters =
        names
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(2)
            .mapIndexed { index, name ->
                val decoded = name.replace('_', ' ')
                "player${index + 1}=" + URLEncoder.encode(decoded, StandardCharsets.UTF_8)
            }
    if (parameters.isEmpty()) {
        return base
    }
    val separator = if (base.contains('?')) '&' else '?'
    return base + separator + parameters.joinToString("&")
}
