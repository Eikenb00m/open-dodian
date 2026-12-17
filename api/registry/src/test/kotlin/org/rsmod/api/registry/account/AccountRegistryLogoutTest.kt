package org.rsmod.api.registry.account

import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.rsmod.api.account.AccountManager
import org.rsmod.api.account.saver.request.AccountSaveCallback
import org.rsmod.api.account.saver.request.AccountSaveResponse
import org.rsmod.api.registry.player.PlayerRegistry
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.player.SessionStateEvent

class AccountRegistryLogoutTest {
    private val callbacks = mutableListOf<AccountSaveCallback>()
    private val accountManager = mockk<AccountManager> {
        every { save(any(), any()) } answers { callbacks += secondArg<AccountSaveCallback>() }
    }
    private val eventBus = EventBus()
    private val saved = mutableListOf<Player>()
    private val registry = AccountRegistry(eventBus, mockk<PlayerRegistry>(relaxed = true), accountManager)

    init {
        eventBus.subscribeUnbound(SessionStateEvent.LogoutSaved::class.java) { saved += player }
    }

    @Test
    fun `logout saved fires once, after the final save callback`() {
        val player = Player()
        registry.queueLogout(player)
        registry.handleLogouts()
        assertEquals(emptyList<Player>(), saved)

        callbacks.single()(AccountSaveResponse.Success(player))
        assertEquals(emptyList<Player>(), saved)

        registry.handleLogouts()
        registry.handleLogouts()
        assertEquals(listOf(player), saved)
    }

    @Test
    fun `logout saved also fires after a refused save`() {
        val player = Player()
        registry.queueLogout(player)
        callbacks.single()(AccountSaveResponse.StaleSave(player))
        registry.handleLogouts()
        assertEquals(listOf(player), saved)
    }
}
