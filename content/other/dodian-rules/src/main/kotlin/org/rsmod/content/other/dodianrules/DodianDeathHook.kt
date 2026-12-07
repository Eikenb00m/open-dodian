package org.rsmod.content.other.dodianrules

import jakarta.inject.Inject
import org.rsmod.api.death.PlayerDeathContext
import org.rsmod.api.death.PlayerDeathHandling
import org.rsmod.api.death.PlayerDeathHook
import org.rsmod.api.death.UntradeableHandling
import org.rsmod.api.server.config.ServerConfig

public class DodianDeathHook @Inject constructor(config: ServerConfig) : PlayerDeathHook {
    private val keepOutsideWilderness = config.gameplay.death.keepItemsOutsideWilderness
    private val keepInWilderness = config.gameplay.death.keepItemsInWilderness

    override val priority: Int
        get() = PRIORITY

    override fun handleDeath(context: PlayerDeathContext): PlayerDeathHandling? {
        val keep = if (context.inWilderness) keepInWilderness else keepOutsideWilderness
        if (!keep || context.isUIM) return null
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
