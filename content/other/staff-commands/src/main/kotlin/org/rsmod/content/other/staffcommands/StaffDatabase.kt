package org.rsmod.content.other.staffcommands

import com.github.michaelbull.logging.InlineLogger
import jakarta.inject.Inject
import jakarta.inject.Singleton
import java.sql.PreparedStatement
import java.sql.Types
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.rsmod.api.cheat.StaffCommandRecord
import org.rsmod.api.db.DatabaseConnection
import org.rsmod.api.db.gateway.GameDbManager
import org.rsmod.api.db.gateway.model.GameDbResult
import org.rsmod.api.db.gateway.model.isOk
import org.rsmod.api.db.util.setNullableString
import org.rsmod.game.staff.AccountRank

/**
 * Staff command log and the account updates behind `::mute`, `::ban` and `::rank`. Timestamps in
 * the account tables are stored as UTC, which is also what Central's mute trigger assumes.
 */
data class AbuseReportRecord(
    val reporterCharacterId: Int,
    val reporterName: String,
    val targetName: String,
    val ruleId: Int,
    val muteRequested: Boolean,
    val muteApplied: Boolean,
    val worldId: Int,
    val atMillis: Long,
)

@Singleton
class StaffDatabase @Inject constructor(private val db: GameDbManager) {
    private val logger = InlineLogger()

    @Volatile private var logTableReady = false

    @Volatile private var reportTableReady = false

    fun log(record: StaffCommandRecord) {
        db.request(
            request = { connection ->
                if (!logTableReady) {
                    connection.prepareStatement(CREATE_LOG_TABLE).use { it.executeUpdate() }
                    connection.prepareStatement(CREATE_LOG_INDEX).use { it.executeUpdate() }
                    logTableReady = true
                }
                connection.prepareStatement(INSERT_LOG).use { statement ->
                    statement.setObject(1, utcFromMillis(record.atMillis))
                    statement.setInt(2, record.staffCharacterId)
                    statement.setString(3, record.staffName)
                    statement.setString(4, record.command)
                    statement.setNullableString(5, record.target)
                    statement.executeUpdate()
                }
                GameDbResult.Ok(Unit)
            },
            response = { result ->
                if (!result.isOk()) {
                    logger.warn { "Could not store staff command log entry: $record ($result)" }
                }
            },
        )
    }

    fun logReport(report: AbuseReportRecord) {
        db.request(
            request = { connection ->
                if (!reportTableReady) {
                    connection.prepareStatement(CREATE_REPORT_TABLE).use { it.executeUpdate() }
                    reportTableReady = true
                }
                connection.prepareStatement(INSERT_REPORT).use { statement ->
                    statement.setObject(1, utcFromMillis(report.atMillis))
                    statement.setInt(2, report.reporterCharacterId)
                    statement.setString(3, report.reporterName)
                    statement.setString(4, report.targetName)
                    statement.setInt(5, report.ruleId)
                    statement.setBoolean(6, report.muteRequested)
                    statement.setBoolean(7, report.muteApplied)
                    statement.setInt(8, report.worldId)
                    statement.executeUpdate()
                }
                GameDbResult.Ok(Unit)
            },
            response = { result ->
                if (!result.isOk()) {
                    logger.warn { "Could not store abuse report: $report ($result)" }
                }
            },
        )
    }

    /** [until] is `null` to lift the mute. Calls [done] with whether the character exists. */
    fun setMute(name: String, until: LocalDateTime?, done: (Boolean?) -> Unit) =
        request("mute", done) { connection ->
            connection.prepareStatement(UPDATE_MUTE).use { statement ->
                statement.setTimestampOrNull(1, until)
                statement.setString(2, name)
                statement.executeQuery().use { it.next() }
            }
        }

    fun setBan(
        name: String,
        until: LocalDateTime?,
        permanent: Boolean,
        issuedBy: String,
        done: (Boolean?) -> Unit,
    ) =
        request("ban", done) { connection ->
            val accountId =
                connection.prepareStatement(UPDATE_BAN).use { statement ->
                    statement.setTimestampOrNull(1, until)
                    statement.setString(2, name)
                    statement.executeQuery().use { if (it.next()) it.getInt("account_id") else null }
                } ?: return@request false
            if (until == null) {
                connection.prepareStatement(LIFT_PUNISHMENTS).use { statement ->
                    statement.setInt(1, accountId)
                    statement.executeUpdate()
                }
            } else {
                connection.prepareStatement(INSERT_BAN_PUNISHMENT).use { statement ->
                    statement.setInt(1, accountId)
                    statement.setString(2, if (permanent) "ban" else "temp_ban")
                    statement.setTimestampOrNull(3, if (permanent) null else until)
                    statement.setString(4, "Banned in game with ::ban")
                    statement.setString(5, issuedBy)
                    statement.executeUpdate()
                }
            }
            true
        }

    fun setRank(name: String, rank: AccountRank, done: (Boolean?) -> Unit) =
        request("rank", done) { connection ->
            connection.prepareStatement(UPDATE_RANK).use { statement ->
                statement.setString(1, rank.rightsColumn)
                statement.setString(2, name)
                statement.executeQuery().use { it.next() }
            }
        }

    private fun request(
        what: String,
        done: (Boolean?) -> Unit,
        block: (DatabaseConnection) -> Boolean,
    ) {
        db.request(
            request = { connection -> GameDbResult.Ok(block(connection)) },
            response = { result ->
                if (result.isOk()) {
                    done(result.value)
                } else {
                    logger.warn { "Staff $what update failed: $result" }
                    done(null)
                }
            },
        )
    }

    private fun PreparedStatement.setTimestampOrNull(index: Int, value: LocalDateTime?) {
        if (value == null) setNull(index, Types.TIMESTAMP) else setObject(index, value)
    }

    companion object {
        fun utcNow(): LocalDateTime = LocalDateTime.now(ZoneOffset.UTC)

        private fun utcFromMillis(millis: Long): LocalDateTime =
            LocalDateTime.ofEpochSecond(
                Math.floorDiv(millis, 1000L),
                (Math.floorMod(millis, 1000L) * 1_000_000L).toInt(),
                ZoneOffset.UTC,
            )

        private const val CREATE_LOG_TABLE =
            "CREATE TABLE IF NOT EXISTS staff_command_log (" +
                "id BIGSERIAL PRIMARY KEY, " +
                "occurred_at TIMESTAMP NOT NULL, " +
                "staff_character_id INTEGER NOT NULL, " +
                "staff_name TEXT NOT NULL, " +
                "command TEXT NOT NULL, " +
                "target TEXT NULL)"

        private const val CREATE_LOG_INDEX =
            "CREATE INDEX IF NOT EXISTS idx_staff_command_log_staff " +
                "ON staff_command_log (staff_character_id, occurred_at DESC)"

        private const val INSERT_LOG =
            "INSERT INTO staff_command_log " +
                "(occurred_at, staff_character_id, staff_name, command, target) " +
                "VALUES (?, ?, ?, ?, ?)"

        private const val CREATE_REPORT_TABLE =
            "CREATE TABLE IF NOT EXISTS abuse_reports (" +
                "id BIGSERIAL PRIMARY KEY, " +
                "reported_at TIMESTAMP NOT NULL, " +
                "reporter_character_id INTEGER NOT NULL, " +
                "reporter_name TEXT NOT NULL, " +
                "target_name TEXT NOT NULL, " +
                "rule_id INTEGER NOT NULL, " +
                "mute_requested BOOLEAN NOT NULL, " +
                "mute_applied BOOLEAN NOT NULL, " +
                "world_id INTEGER NOT NULL)"

        private const val INSERT_REPORT =
            "INSERT INTO abuse_reports (reported_at, reporter_character_id, reporter_name, " +
                "target_name, rule_id, mute_requested, mute_applied, world_id) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)"

        private const val UPDATE_MUTE =
            "UPDATE account_characters SET muted_until = ? " +
                "WHERE lower(display_name) = lower(?) RETURNING id"

        private const val UPDATE_BAN =
            "UPDATE account_characters SET banned_until = ? " +
                "WHERE lower(display_name) = lower(?) RETURNING id, account_id"

        private const val INSERT_BAN_PUNISHMENT =
            "INSERT INTO punishments (scope, account_id, kind, expires_at, reason, issued_by) " +
                "VALUES ('account', ?, ?, ?, ?, ?)"

        private const val LIFT_PUNISHMENTS =
            "UPDATE punishments SET status = 'inactive' WHERE status = 'active' " +
                "AND scope = 'account' AND account_id = ? AND kind IN ('ban', 'temp_ban')"

        private const val UPDATE_RANK =
            "UPDATE accounts SET rights = ?, updated_at = CURRENT_TIMESTAMP WHERE id = " +
                "(SELECT account_id FROM account_characters WHERE lower(display_name) = lower(?)) " +
                "RETURNING id"
    }
}
