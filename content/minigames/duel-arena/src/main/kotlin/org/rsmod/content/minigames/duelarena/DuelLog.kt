package org.rsmod.content.minigames.duelarena

import com.github.michaelbull.logging.InlineLogger
import jakarta.inject.Inject
import jakarta.inject.Singleton
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.rsmod.api.db.gateway.GameDbManager
import org.rsmod.api.db.gateway.model.GameDbResult
import org.rsmod.api.db.gateway.model.isOk

enum class DuelEndReason(val code: String) {
    Death("death"),
    Forfeit("forfeit"),
    Logout("logout"),
    Declined("declined"),
    Recovered("recovered"),
}

data class DuelLogEntry(
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val firstCharacterId: Int,
    val firstName: String,
    val secondCharacterId: Int,
    val secondName: String,
    val rules: Int,
    val firstStake: String,
    val secondStake: String,
    val winnerCharacterId: Int?,
    val endReason: DuelEndReason,
)

fun interface DuelLogSink {
    fun write(entry: DuelLogEntry)
}

/**
 * One row per duel in `duel_log`, created on first use like `staff_command_log`. Stakes are stored
 * as `objId:count` pairs, the rules as the same bitmask the interface uses.
 */
@Singleton
class DuelDatabase @Inject constructor(private val db: GameDbManager) : DuelLogSink {
    private val logger = InlineLogger()

    @Volatile private var tableReady = false

    override fun write(entry: DuelLogEntry) {
        try {
            db.request(
                request = { connection ->
                    if (!tableReady) {
                        connection.prepareStatement(CREATE_TABLE).use { it.executeUpdate() }
                        connection.prepareStatement(CREATE_INDEX).use { it.executeUpdate() }
                        tableReady = true
                    }
                    connection.prepareStatement(INSERT).use { statement ->
                        statement.setObject(1, utc(entry.startedAtMillis))
                        statement.setObject(2, utc(entry.endedAtMillis))
                        statement.setInt(3, entry.firstCharacterId)
                        statement.setString(4, entry.firstName)
                        statement.setInt(5, entry.secondCharacterId)
                        statement.setString(6, entry.secondName)
                        statement.setInt(7, entry.rules)
                        statement.setString(8, entry.firstStake)
                        statement.setString(9, entry.secondStake)
                        val winner = entry.winnerCharacterId
                        if (winner == null) {
                            statement.setNull(10, java.sql.Types.INTEGER)
                        } else {
                            statement.setInt(10, winner)
                        }
                        statement.setString(11, entry.endReason.code)
                        statement.executeUpdate()
                    }
                    GameDbResult.Ok(Unit)
                },
                response = { result ->
                    if (!result.isOk()) {
                        logger.warn { "Could not store duel log entry: $entry ($result)" }
                    }
                },
            )
        } catch (e: Exception) {
            logger.warn(e) { "Could not queue duel log entry: $entry" }
        }
    }

    private fun utc(millis: Long): LocalDateTime =
        LocalDateTime.ofEpochSecond(
            Math.floorDiv(millis, 1000L),
            (Math.floorMod(millis, 1000L) * 1_000_000L).toInt(),
            ZoneOffset.UTC,
        )

    private companion object {
        const val CREATE_TABLE =
            "CREATE TABLE IF NOT EXISTS duel_log (" +
                "id BIGSERIAL PRIMARY KEY, " +
                "started_at TIMESTAMP NOT NULL, " +
                "ended_at TIMESTAMP NOT NULL, " +
                "first_character_id INTEGER NOT NULL, " +
                "first_name TEXT NOT NULL, " +
                "second_character_id INTEGER NOT NULL, " +
                "second_name TEXT NOT NULL, " +
                "rules INTEGER NOT NULL, " +
                "first_stake TEXT NOT NULL, " +
                "second_stake TEXT NOT NULL, " +
                "winner_character_id INTEGER NULL, " +
                "end_reason TEXT NOT NULL)"

        const val CREATE_INDEX =
            "CREATE INDEX IF NOT EXISTS idx_duel_log_ended ON duel_log (ended_at DESC)"

        const val INSERT =
            "INSERT INTO duel_log (started_at, ended_at, first_character_id, first_name, " +
                "second_character_id, second_name, rules, first_stake, second_stake, " +
                "winner_character_id, end_reason) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
    }
}
