package org.rsmod.api.account

import com.fasterxml.jackson.databind.ObjectMapper
import io.mockk.every
import io.mockk.mockk
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import jakarta.inject.Provider
import java.sql.DriverManager
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.account.character.main.CharacterAccountApplier
import org.rsmod.api.account.character.main.CharacterAccountRepository
import org.rsmod.api.account.loader.AccountLoaderService
import org.rsmod.api.account.loader.request.AccountLoadResponse
import org.rsmod.api.db.DatabaseConfig
import org.rsmod.api.db.jdbc.GameConnection
import org.rsmod.api.db.jdbc.GameDatabase
import org.rsmod.api.db.jdbc.SaveSchemas
import org.rsmod.api.server.config.ServerConfig

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Execution(ExecutionMode.SAME_THREAD)
class RegisteredAccountLoadTest {
    private lateinit var postgres: EmbeddedPostgres
    private lateinit var url: String
    private lateinit var database: GameDatabase
    private lateinit var service: AccountLoaderService
    private lateinit var manager: AccountManager

    @BeforeAll
    fun startDatabase() {
        postgres = EmbeddedPostgres.start()
        url = postgres.getJdbcUrl("postgres", "postgres")
        dev.or2.central.db.FlywayMigrator.migrate(url, "postgres", "postgres")
        execute(
            "ALTER TABLE realms ADD COLUMN IF NOT EXISTS save_prefix TEXT NULL",
            "INSERT INTO realms (realm_id, name) VALUES (9001, 'Test')",
            "INSERT INTO worlds (world_id, host, activity, realm_id) VALUES (9001, 'a', 'a', 9001)",
        )
        val config = Provider { DatabaseConfig(url, "postgres", "postgres", false) }
        val serverConfig =
            mockk<ServerConfig> {
                every { world } returns 9001
                every { worldTypes } returns listOf("main")
                every { loginTimingLogs } returns false
            }
        val schemas = SaveSchemas()
        database = GameDatabase(config, { serverConfig }, schemas)
        runBlocking { database.connect(GameConnection(config)) }
        val repository = CharacterAccountRepository(ObjectMapper(), mockk<CharacterAccountApplier>())
        service = AccountLoaderService(database, repository, emptySet(), serverConfig, schemas)
        manager = AccountManager(service, mockk(), repository, emptySet())
    }

    @AfterAll
    fun stopDatabase() {
        runBlocking { database.close() }
        postgres.close()
    }

    @Test
    fun `a forum account without a character gets one at its first login`() {
        execute("INSERT INTO accounts (account_name, password_hash) VALUES ('Forumguy', 'hash')")

        val first = assertInstanceOf(AccountLoadResponse.Ok.NewAccount::class.java, load("forumguy"))
        assertEquals("Forumguy", first.account.characterData.displayName)

        val second = assertInstanceOf(AccountLoadResponse.Ok.LoadAccount::class.java, load("forumguy"))
        assertEquals(
            first.account.characterData.characterId,
            second.account.characterData.characterId,
        )
    }

    @Test
    fun `two logins in the same batch create a single character`() {
        execute("INSERT INTO accounts (account_name, password_hash) VALUES ('Twice', 'hash')")

        val responses = loadAll("twice", "twice")

        val ids =
            responses.map {
                assertInstanceOf(AccountLoadResponse.Ok::class.java, it)
                    .account
                    .characterData
                    .characterId
            }
        assertEquals(1, ids.toSet().size)
        assertEquals(1, count("SELECT COUNT(*) FROM account_characters WHERE display_name = 'Twice'"))
    }

    @Test
    fun `an unknown name is refused and leaves no account behind`() {
        assertEquals(AccountLoadResponse.Err.AccountNotFound, load("nobody"))
        assertEquals(0, count("SELECT COUNT(*) FROM accounts WHERE account_name = 'nobody'"))
    }

    private fun load(name: String): AccountLoadResponse = loadAll(name).single()

    private fun loadAll(vararg names: String): List<AccountLoadResponse> {
        val responses = mutableListOf<AccountLoadResponse>()
        for (name in names) {
            manager.load(mockk(), name) { synchronized(responses) { responses += it } }
        }
        runBlocking { service.run() }
        return responses
    }

    private fun execute(vararg statements: String) {
        DriverManager.getConnection(url, "postgres", "postgres").use { connection ->
            connection.createStatement().use { statement -> statements.forEach(statement::execute) }
        }
    }

    private fun count(sql: String): Int =
        DriverManager.getConnection(url, "postgres", "postgres").use { connection ->
            connection.createStatement().use { statement ->
                statement.executeQuery(sql).use { rows ->
                    rows.next()
                    rows.getInt(1)
                }
            }
        }
}
