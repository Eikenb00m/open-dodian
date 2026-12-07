package org.rsmod.content.other.dodianrules

import jakarta.inject.Inject
import org.rsmod.api.death.PlayerDeathContext
import org.rsmod.api.death.PlayerDeathHandling
import org.rsmod.api.death.PlayerDeathHook
import org.rsmod.api.death.UntradeableHandling
import org.rsmod.api.server.config.DEATH_MODE_OSRS
import org.rsmod.api.server.config.ServerConfig

public class DodianDeathHook @Inject constructor(config: ServerConfig) : PlayerDeathHook {
    private val enabled = !config.gameplay.deathMode.equals(DEATH_MODE_OSRS, ignoreCase = true)

    override val priority: Int
        get() = PRIORITY

    override fun handleDeath(context: PlayerDeathContext): PlayerDeathHandling? {
        if (!enabled || context.inWilderness || context.isUIM) return null
        return PlayerDeathHandling(
            keepCount = 0,
            dropReceiver = null,
            dropDuration = 0,
            revealDelay = 0,
            supplyPile = false,
            untradeableHandling = UntradeableHandling.KEEP,
            keepEverything = true,
        )
    }

    private companion object {
        private const val PRIORITY = 100
    }
}
