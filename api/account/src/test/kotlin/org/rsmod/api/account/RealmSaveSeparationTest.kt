package org.rsmod.api.account

import com.fasterxml.jackson.databind.ObjectMapper
import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import io.mockk.every
import io.mockk.mockk
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import jakarta.inject.Provider
import java.sql.DriverManager
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.api.account.character.CharacterDataStage
import org.rsmod.api.account.character.inv.CharacterInventoryApplier
import org.rsmod.api.account.character.inv.CharacterInventoryPipeline
import org.rsmod.api.account.character.main.CharacterAccountApplier
import org.rsmod.api.account.character.main.CharacterAccountRepository
import org.rsmod.api.account.character.stats.CharacterStatApplier
import org.rsmod.api.account.character.stats.CharacterStatPipeline
import org.rsmod.api.db.DatabaseConfig
import org.rsmod.api.db.jdbc.GameConnection
import org.rsmod.api.db.jdbc.GameDatabase
import org.rsmod.api.db.jdbc.SaveSchemas
import org.rsmod.api.server.config.ServerConfig
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.world.WorldType

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class RealmSaveSeparationTest {
    private val repository =
        CharacterAccountRepository(ObjectMapper(), mockk<CharacterAccountApplier>())
    private val inventories = CharacterInventoryPipeline(CharacterInventoryApplier())
    private val stats = CharacterStatPipeline(CharacterStatApplier())
    private val pipelines: List<CharacterDataStage.Pipeline> = listOf(inventories, stats)
    private lateinit var postgres: EmbeddedPostgres

    @BeforeAll
    fun startDatabase() {
        postgres = EmbeddedPostgres.start()
    }

    @AfterAll
    fun stopDatabase() {
        postgres.close()
    }

    @Test
    fun `the same character keeps independent saves in two realms`() = runBlocking {
        val url = postgres.getJdbcUrl("postgres", "postgres")
        dev.or2.central.db.FlywayMigrator.migrate(url, "postgres", "postgres")
        execute(
            url,
            "ALTER TABLE realms ADD COLUMN save_prefix TEXT NULL",
            "INSERT INTO realms (realm_id, name) VALUES (9001, 'Test main')",
            "INSERT INTO realms (realm_id, name, save_prefix) VALUES (9002, 'Speed', 'realm2')",
            "INSERT INTO worlds (world_id, host, activity, realm_id) " +
                "VALUES (9001, 'a', 'a', 9001), (9002, 'b', 'b', 9002)",
        )
        val (mainDb, mainSchemas) = connect(url, worldId = 9001)
        val (speedDb, speedSchemas) = connect(url, worldId = 9002)
        assertEquals("main", mainSchemas[WorldType.MAIN])
        assertEquals("realm2_main", speedSchemas[WorldType.MAIN])
        val mainSchema = mainSchemas[WorldType.MAIN]
        val speedSchema = speedSchemas[WorldType.MAIN]

        val characterId =
            mainDb.withSchemaTransaction(mainSchema) { connection ->
                val accountId = repository.insertOrSelectAccountId(connection, "runner", "hash")
                checkNotNull(repository.insertAndSelectCharacterId(connection, checkNotNull(accountId)))
            }

        save(mainDb, mainSchema, characterId, 9001, x = 3000, xp = 500, sword = true)
        save(speedDb, speedSchema, characterId, 9002, x = 2600, xp = 90, sword = false)

        val main = load(mainDb, mainSchema)
        val speed = load(speedDb, speedSchema)
        assertEquals(3000, main.x)
        assertEquals(2600, speed.x)
        assertEquals(listOf(500), main.xp)
        assertEquals(listOf(90), speed.xp)
        assertEquals(listOf("obj.bronze_sword"), main.items)
        assertEquals(emptyList<String>(), speed.items)

        save(speedDb, speedSchema, characterId, 9002, x = 2700, xp = 120, sword = true)
        assertEquals(main, load(mainDb, mainSchema))

        mainDb.withSchemaTransaction(mainSchema) { connection ->
            repository.setOnlineSession(connection, characterId, 9001)
        }
        speedDb.withSchemaTransaction(speedSchema) { connection ->
            assertTrue(repository.isActiveSessionOnOtherWorld(connection, characterId, 9002, 60))
        }

        mainDb.close()
        speedDb.close()
    }

    private fun connect(url: String, worldId: Int): Pair<GameDatabase, SaveSchemas> {
        val config = Provider { DatabaseConfig(url, "postgres", "postgres", false) }
        val serverConfig = mockk<ServerConfig> {
            every { world } returns worldId
            every { worldTypes } returns listOf("main")
        }
        val schemas = SaveSchemas()
        val database = GameDatabase(config, { serverConfig }, schemas)
        database.connect(GameConnection(config))
        return database to schemas
    }

    private fun execute(url: String, vararg statements: String) {
        DriverManager.getConnection(url, "postgres", "postgres").use { connection ->
            connection.createStatement().use { statement -> statements.forEach(statement::execute) }
        }
    }

    private suspend fun save(
        database: GameDatabase,
        schema: String,
        characterId: Int,
        worldId: Int,
        x: Int,
        xp: Int,
        sword: Boolean,
    ) {
        val player = Player()
        val worn =
            Inventory(
                checkNotNull(ServerCacheManager.getInventory("inv.worn".asRSCM())),
                arrayOfNulls(14),
            )
        if (sword) {
            val swordId = "obj.bronze_sword".asRSCM()
            worn[0] = InvObj(checkNotNull(ServerCacheManager.getItem(swordId)), 1)
        }
        player.invMap["inv.worn"] = worn
        player.statMap.setFineXP("stat.attack", xp)
        val data =
            CharacterAccountRepository.SaveData(
                displayName = "Runner",
                members = false,
                x = x,
                z = 3200,
                level = 0,
                lastLogin = java.time.LocalDateTime.now(),
                runEnergy = 10000,
                xpRatePercent = 100,
                clearPresence = true,
                varps = emptyMap(),
                attrsJson = emptyMap(),
            )
        val segments = pipelines.map { it.capture(player) }
        database.withSchemaTransaction(schema) { connection ->
            repository.ensureProgressRow(connection, characterId)
            val version = checkNotNull(repository.selectSaveVersion(connection, characterId))
            repository.save(connection, data, characterId, worldId, expectedVersion = version)
            segments.forEach { it.save(connection, characterId) }
        }
    }

    private data class Loaded(val x: Int, val xp: List<Int>, val items: List<String>)

    private suspend fun load(database: GameDatabase, schema: String): Loaded =
        database.withSchemaTransaction(schema) { connection ->
            val metadata =
                checkNotNull(repository.selectAndCreateMetadataList(connection, "runner", true))
            val characterId = metadata.characterId
            val xp =
                query(
                    connection,
                    "SELECT fine_xp FROM stats WHERE character_id = ? AND stat_id = " +
                        "${"stat.attack".asRSCM()}",
                    characterId,
                ) {
                    it.getInt(1)
                }
            val items =
                query(
                    connection,
                    "SELECT obj FROM inventory_objs WHERE character_id = ?",
                    characterId,
                ) {
                    it.getString(1)
                }
            Loaded(metadata.accountData.characterData.coordX, xp, items)
        }

    private fun <T> query(
        connection: org.rsmod.api.db.DatabaseConnection,
        sql: String,
        characterId: Int,
        row: (java.sql.ResultSet) -> T,
    ): List<T> =
        connection.prepareStatement(sql).use { ps ->
            ps.setInt(1, characterId)
            ps.executeQuery().use { rs -> buildList { while (rs.next()) add(row(rs)) } }
        }
}
