package org.rsmod.api.account

import com.fasterxml.jackson.databind.ObjectMapper
import dev.or2.sql.OpenRuneSql
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.time.LocalDateTime
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.rsmod.api.account.character.main.CharacterAccountApplier
import org.rsmod.api.account.character.main.CharacterAccountRepository
import org.rsmod.api.account.saver.AccountSavingService
import org.rsmod.api.account.saver.StaleSaveException
import org.rsmod.api.account.saver.request.AccountSaveRequest
import org.rsmod.api.account.saver.request.AccountSaveResponse
import org.rsmod.api.db.DatabaseConnection
import org.rsmod.api.db.jdbc.GameDatabase
import org.rsmod.api.db.jdbc.SaveSchemas
import org.rsmod.api.server.config.ServerConfig
import org.rsmod.game.entity.Player
import org.rsmod.game.world.WorldType

class SaveVersionTest {
    private val repository = CharacterAccountRepository(ObjectMapper(), mockk<CharacterAccountApplier>())
    private val setPresence = OpenRuneSql.text("game/character/character_progress_save_versioned_set_presence.sql")
    private val clearPresence = OpenRuneSql.text("game/character/character_progress_save_versioned_clear_presence.sql")

    private fun data(clearPresence: Boolean = false) =
        CharacterAccountRepository.SaveData(
            displayName = "Player",
            members = false,
            x = 3200,
            z = 3200,
            level = 0,
            lastLogin = LocalDateTime.of(2026, 12, 17, 12, 0),
            runEnergy = 10000,
            xpRatePercent = 100,
            clearPresence = clearPresence,
            varps = emptyMap(),
            attrsJson = emptyMap(),
        )

    private inner class FakeDb(private val progressRows: Int) {
        val progressParams = mutableListOf<Map<Int, Any?>>()
        val connection = mockk<DatabaseConnection> {
            every { prepareStatement(any()) } answers { statement(firstArg()) }
        }

        private fun statement(sql: String): PreparedStatement {
            val params = mutableMapOf<Int, Any?>()
            val progress = sql == setPresence || sql == clearPresence
            return mockk(relaxed = true) {
                every { setInt(any(), any()) } answers { params[firstArg()] = secondArg<Int>() }
                every { setLong(any(), any()) } answers { params[firstArg()] = secondArg<Long>() }
                every { setString(any(), any()) } answers { params[firstArg()] = secondArg<String?>() }
                every { executeUpdate() } answers {
                    if (progress) {
                        progressParams += params.toMap()
                        progressRows
                    } else {
                        1
                    }
                }
                every { executeQuery() } returns mockk<ResultSet>(relaxed = true) { every { next() } returns false }
            }
        }
    }

    private fun mainSchemas() = SaveSchemas().apply { use(null) }

    private fun player(version: Long) = Player().apply {
        accountId = 1
        characterId = 2
        worldType = WorldType.MAIN
        saveVersion = version
    }

    private fun service(db: FakeDb, attempts: MutableList<Int>): AccountSavingService {
        val database = mockk<GameDatabase>()
        coEvery { database.withSchemaTransaction<Any?>(any(), any()) } coAnswers {
            attempts += 1
            secondArg<(DatabaseConnection) -> Any?>()(db.connection)
        }
        return AccountSavingService(database, repository, mockk<ServerConfig> { every { world } returns 1 }, mainSchemas())
    }

    @Test
    fun `online saves stamp the last online save and the final save clears it`() {
        assertTrue(Regex("last_online_save_at\\s*=\\s*CURRENT_TIMESTAMP").containsMatchIn(setPresence))
        assertTrue(Regex("last_online_save_at\\s*=\\s*NULL").containsMatchIn(clearPresence))
    }

    @Test
    fun `save writes with the expected version and returns the next one`() {
        val db = FakeDb(progressRows = 1)
        assertEquals(4L, repository.save(db.connection, data(), 2, 1, expectedVersion = 3))
        assertTrue(db.progressParams.single().containsValue(3L))
    }

    @Test
    fun `final save also checks the version`() {
        val db = FakeDb(progressRows = 0)
        assertThrows<StaleSaveException> { repository.save(db.connection, data(clearPresence = true), 2, 1, expectedVersion = 3) }
    }

    @Test
    fun `save that matches no row is stale`() {
        val db = FakeDb(progressRows = 0)
        assertThrows<StaleSaveException> { repository.save(db.connection, data(), 2, 1, expectedVersion = 3) }
    }

    @Test
    fun `stale save is not retried and reports StaleSave`() = runBlocking {
        val player = player(version = 5)
        val responses = mutableListOf<AccountSaveResponse>()
        val attempts = mutableListOf<Int>()
        val service = service(FakeDb(progressRows = 0), attempts)
        service.queue(AccountSaveRequest(1, 2, player, WorldType.MAIN, data(), emptyList(), { responses += it }))
        service.run()
        assertEquals(1, attempts.size)
        assertTrue(responses.single() is AccountSaveResponse.StaleSave)
        assertEquals(5L, player.saveVersion)
    }

    @Test
    fun `save for another world type is unversioned and keeps the main version`() = runBlocking {
        val player = player(version = 5)
        val responses = mutableListOf<AccountSaveResponse>()
        val db = FakeDb(progressRows = 0)
        val service = service(db, mutableListOf())
        service.queue(AccountSaveRequest(1, 2, player, WorldType.GRIDMASTER, data(), emptyList(), { responses += it }))
        service.run()
        assertTrue(responses.single() is AccountSaveResponse.Success)
        assertTrue(db.progressParams.isEmpty())
        assertEquals(5L, player.saveVersion)
    }

    @Test
    fun `late save of the previous world type does not overwrite the loaded version`() = runBlocking {
        val player = player(version = 5)
        val db = FakeDb(progressRows = 1)
        val service = service(db, mutableListOf())
        service.queue(AccountSaveRequest(1, 2, player, WorldType.MAIN, data(), emptyList(), {}))
        player.worldType = WorldType.GRIDMASTER
        player.saveVersion = null
        service.run()
        assertEquals(null, player.saveVersion)
    }

    @Test
    fun `successful save advances the player's version`() = runBlocking {
        val player = player(version = 5)
        val responses = mutableListOf<AccountSaveResponse>()
        val db = FakeDb(progressRows = 1)
        val service = service(db, mutableListOf())
        service.queue(AccountSaveRequest(1, 2, player, WorldType.MAIN, data(), emptyList(), { responses += it }))
        service.run()
        assertTrue(responses.single() is AccountSaveResponse.Success)
        assertEquals(6L, player.saveVersion)
        assertTrue(db.progressParams.single().containsValue(5L))
    }
}
