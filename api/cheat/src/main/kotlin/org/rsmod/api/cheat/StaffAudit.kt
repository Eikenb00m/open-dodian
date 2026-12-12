package org.rsmod.api.cheat

import com.github.michaelbull.logging.InlineLogger

public data class StaffCommandRecord(
    public val staffCharacterId: Int,
    public val staffName: String,
    public val command: String,
    public val target: String?,
    public val atMillis: Long,
)

/** Every staff command is reported here; a plugin installs [sink] to persist the records. */
public object StaffAudit {
    private val logger = InlineLogger()

    @Volatile public var sink: ((StaffCommandRecord) -> Unit)? = null

    public fun record(record: StaffCommandRecord) {
        logger.info {
            "STAFF COMMAND | ${record.staffName} (${record.staffCharacterId}) | " +
                "cmd=\"${record.command}\" | target=${record.target ?: "-"}"
        }
        sink?.invoke(record)
    }
}
