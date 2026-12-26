package org.rsmod.content.other.welcomenews

import com.github.michaelbull.logging.InlineLogger
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.db.DatabaseConnection
import org.rsmod.api.db.gateway.GameDbManager
import org.rsmod.api.db.gateway.model.GameDbResult
import org.rsmod.api.db.gateway.model.isOk

/**
 * News posts live in the `dodian` schema, managed in the Central admin panel
 * (Ub3rOn-Central-Server, migration `V34__dodian_news_polls.sql`). This keeps a game-thread copy
 * of the latest published post, refreshed every minute and when a welcome screen opens and the
 * copy is older than [STALE_MILLIS].
 */
@Singleton
internal class NewsRepository @Inject constructor(private val db: GameDbManager) {
    private val logger = InlineLogger()

    var latest: NewsPost? = null
        private set

    private var lastRefreshMillis = 0L
    private var refreshing = false
    private var loggedFailure = false

    fun refreshIfStale() {
        if (System.currentTimeMillis() - lastRefreshMillis >= STALE_MILLIS) {
            refresh()
        }
    }

    fun refresh() {
        if (refreshing) {
            return
        }
        refreshing = true
        db.request(
            request = { connection -> GameDbResult.Ok(loadLatest(connection)) },
            response = { result ->
                refreshing = false
                lastRefreshMillis = System.currentTimeMillis()
                if (result.isOk()) {
                    latest = result.value
                    loggedFailure = false
                } else if (!loggedFailure) {
                    loggedFailure = true
                    logger.warn { "Could not load news (is Central V34 applied?): $result" }
                }
            },
        )
    }

    private fun loadLatest(connection: DatabaseConnection): NewsPost? =
        connection.prepareStatement(SELECT_LATEST).use { statement ->
            statement.executeQuery().use { rs ->
                if (!rs.next()) {
                    return@use null
                }
                NewsPost(
                    id = rs.getInt("id"),
                    title = rs.getString("title"),
                    body = rs.getString("body"),
                    publishedAt = rs.getTimestamp("published_at").toLocalDateTime(),
                )
            }
        }

    private companion object {
        const val STALE_MILLIS = 60_000L
        const val SELECT_LATEST =
            "SELECT id, title, body, published_at FROM dodian.news " +
                "WHERE status = 'published' AND published_at <= now() " +
                "ORDER BY published_at DESC, id DESC LIMIT 1"
    }
}
