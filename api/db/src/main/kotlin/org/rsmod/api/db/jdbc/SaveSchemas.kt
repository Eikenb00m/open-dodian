package org.rsmod.api.db.jdbc

import com.github.michaelbull.logging.InlineLogger
import jakarta.inject.Singleton
import java.sql.Connection
import org.rsmod.game.world.WorldType

private val SAVE_PREFIX_PATTERN = Regex("^[a-z][a-z0-9_]{0,30}$")

/** Central applies the same rule; a realm without a prefix keeps the plain world-type schemas. */
public fun saveSchemaName(savePrefix: String?, worldType: WorldType): String {
    if (savePrefix == null) {
        return worldType.key
    }
    require(SAVE_PREFIX_PATTERN.matches(savePrefix)) { "Not a valid save prefix: '$savePrefix'" }
    return "${savePrefix}_${worldType.key}"
}

/**
 * The save schemas of this world's realm. Resolved once while the database connects, so moving a
 * world to another realm takes effect after a restart.
 */
@Singleton
public class SaveSchemas {
    private val logger = InlineLogger()

    @Volatile private var resolved = false
    private var savePrefix: String? = null

    public operator fun get(worldType: WorldType): String {
        check(resolved) { "The realm's save prefix has not been resolved yet." }
        return saveSchemaName(savePrefix, worldType)
    }

    public fun use(savePrefix: String?) {
        this.savePrefix = savePrefix
        resolved = true
    }

    internal fun load(connection: Connection, worldId: Int) {
        val hasColumn = connection.hasColumn("public", "realms", "save_prefix")
        if (!hasColumn) {
            logger.warn {
                "Column realms.save_prefix does not exist (Central is not up to date); " +
                    "every realm shares the same saves."
            }
        }
        val column = if (hasColumn) "r.save_prefix" else "NULL"
        val sql =
            "SELECT $column FROM public.worlds w " +
                "JOIN public.realms r ON r.realm_id = w.realm_id WHERE w.world_id = ?"
        val prefix =
            connection.prepareStatement(sql).use { ps ->
                ps.setInt(1, worldId)
                ps.executeQuery().use { rs ->
                    check(rs.next()) { "World not found in database: world_id=$worldId" }
                    rs.getString(1)
                }
            }
        use(prefix)
    }
}

internal fun Connection.hasColumn(schema: String, table: String, column: String): Boolean {
    val sql =
        "SELECT 1 FROM information_schema.columns " +
            "WHERE table_schema = ? AND table_name = ? AND column_name = ?"
    return prepareStatement(sql).use { ps ->
        ps.setString(1, schema)
        ps.setString(2, table)
        ps.setString(3, column)
        ps.executeQuery().use { it.next() }
    }
}
