package org.rsmod.content.other.dodianrules

import com.google.inject.AbstractModule
import com.google.inject.Provides
import com.google.inject.multibindings.Multibinder
import dev.or2.central.account.Rights
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.area.checker.AreaChecker
import org.rsmod.api.death.PlayerDeath
import org.rsmod.api.death.PlayerDeathCleanupHook
import org.rsmod.api.death.PlayerDeathDrops
import org.rsmod.api.death.PlayerDeathHandlingResolver
import org.rsmod.api.death.PlayerDeathHook
import org.rsmod.api.death.PlayerDeathOverrideHook
import org.rsmod.api.death.PlayerDeathPlacementHook
import org.rsmod.api.death.PlayerDeathPreDropHook
import org.rsmod.api.death.PlayerDeathStorageHook
import org.rsmod.api.death.PlayerGraveHook
import org.rsmod.api.death.PlayerRespawnHook
import org.rsmod.api.death.PlayerRespawnPoint
import org.rsmod.api.death.plugin.PlayerDeathScript
import org.rsmod.api.death.plugin.StandardPvmDeathHook
import org.rsmod.api.mechanics.burn.Burn
import org.rsmod.api.player.queueDeath
import org.rsmod.api.server.config.DeathYaml
import org.rsmod.api.server.config.GameplayConfig
import org.rsmod.api.server.config.ServerConfig
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.MapClock
import org.rsmod.game.inv.InvObj
import org.rsmod.map.CoordGrid

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class DodianDeathHookTest {
    @Test
    fun GameTestState.`dodian mode keeps every carried and worn item outside the wilderness`() =
        runDeathTest(DeathYaml()) {
            fillCarried()
            val inv = player.inv.objs.toList()
            val worn = player.worn.objs.toList()

            die()

            assertEquals(inv, player.inv.objs.toList())
            assertEquals(worn, player.worn.objs.toList())
        }

    @Test
    fun GameTestState.`dodian mode keeps a full inventory and worn items without losing a slot`() =
        runDeathTest(DeathYaml()) {
            fillCarried(invSlots = player.inv.size)
            val total = carriedCount()
            assertEquals(player.inv.size + WORN_SLOTS, total)

            die()

            assertEquals(total, carriedCount())
        }

    @Test
    fun GameTestState.`dodian mode keeps a stack at the int limit`() =
        runDeathTest(DeathYaml()) {
            player.inv[0] = InvObj("obj.coins", Int.MAX_VALUE)

            die()

            assertEquals(InvObj("obj.coins", Int.MAX_VALUE), player.inv[0])
        }

    @Test
    fun GameTestState.`default settings keep nothing special in the wilderness`() =
        runDeathTest(DeathYaml()) {
            fillCarried()
            player.setVarBit("varbit.inside_wilderness", 1)

            die()

            assertEquals(OSRS_KEEP_COUNT, carriedCount())
        }

    @Test
    fun GameTestState.`keeping outside the wilderness off applies the osrs rules there`() =
        runDeathTest(DeathYaml(keepItemsOutsideWilderness = false)) {
            fillCarried()

            die()

            assertEquals(OSRS_KEEP_COUNT, carriedCount())
        }

    @Test
    fun GameTestState.`keeping outside the wilderness off still keeps items in the wilderness`() =
        runDeathTest(
            DeathYaml(keepItemsOutsideWilderness = false, keepItemsInWilderness = true)
        ) {
            fillCarried()
            val total = carriedCount()
            player.setVarBit("varbit.inside_wilderness", 1)

            die()

            assertEquals(total, carriedCount())
        }

    @Test
    fun GameTestState.`keeping in the wilderness keeps every item there`() =
        runDeathTest(DeathYaml(keepItemsInWilderness = true)) {
            fillCarried()
            val inv = player.inv.objs.toList()
            val worn = player.worn.objs.toList()
            player.setVarBit("varbit.inside_wilderness", 1)

            die()

            assertEquals(inv, player.inv.objs.toList())
            assertEquals(worn, player.worn.objs.toList())
        }

    @Test
    fun GameTestState.`keeping in the wilderness leaves the outside rule alone`() =
        runDeathTest(DeathYaml(keepItemsInWilderness = true)) {
            fillCarried()
            val total = carriedCount()

            die()

            assertEquals(total, carriedCount())
        }

    @Test
    fun GameTestState.`an administrator keeps every item in the wilderness by default`() =
        runDeathTest(DeathYaml()) {
            fillCarried()
            val total = carriedCount()
            player.modLevel = Rights.ADMINISTRATOR
            player.setVarBit("varbit.inside_wilderness", 1)

            die()

            assertEquals(total, carriedCount())
        }

    @Test
    fun GameTestState.`an administrator follows the wilderness rules with the setting off`() =
        runDeathTest(DeathYaml(adminsKeepItems = false)) {
            fillCarried()
            player.modLevel = Rights.ADMINISTRATOR
            player.setVarBit("varbit.inside_wilderness", 1)

            die()

            assertEquals(OSRS_KEEP_COUNT, carriedCount())
        }

    private fun GameTestScope.die() {
        player.queueDeath()
        advance(ticks = 12)
    }

    private fun GameTestScope.carriedCount(): Int =
        player.inv.objs.count { it != null } + player.worn.objs.count { it != null }

    private fun GameTestScope.fillCarried(invSlots: Int = 5) {
        val gear = firstObjType { !it.isStackable && it.tradeable && it.cost in 100 until 1000 }
        for (slot in 0 until invSlots) {
            player.inv[slot] = InvObj(gear, 1)
        }
        val worn = firstObjType { !it.isStackable && it.tradeable && it.cost in 1000 until 5000 }
        for (slot in 0 until WORN_SLOTS) {
            player.worn[slot] = InvObj(worn, 1)
        }
    }

    private fun GameTestState.runDeathTest(death: DeathYaml, body: GameTestScope.() -> Unit) =
        runInjectedGameTest(GameTestScope::class, DeathHooks(death), PlayerDeathScript::class) {
            player.placeAt(CoordGrid(0, 50, 50, 30, 30))
            player.clearAllInvs()
            player.observerUUID = 1L
            body()
        }

    private class DeathHooks(private val death: DeathYaml) : AbstractModule() {
        private val config =
            ServerConfig(
                name = "test",
                gamePort = 0,
                revision = 0,
                environment = "test",
                world = 1,
                gameplay = GameplayConfig(death = death),
            )

        // The injected ServerConfig comes from the developer's own game.yml.
        @Provides
        @Singleton
        fun playerDeath(
            mapClock: MapClock,
            drops: PlayerDeathDrops,
            handlingResolver: PlayerDeathHandlingResolver,
            respawnPoint: PlayerRespawnPoint,
            areaChecker: AreaChecker,
            burn: Burn,
        ): PlayerDeath =
            PlayerDeath(
                mapClock = mapClock,
                drops = drops,
                handlingResolver = handlingResolver,
                preDropHooks = emptySet(),
                cleanupHooks = emptySet(),
                storageHooks = emptySet(),
                respawnPoint = respawnPoint,
                deathOverrideHooks = emptySet(),
                areaChecker = areaChecker,
                burn = burn,
                config = config,
            )

        override fun configure() {
            val hooks = Multibinder.newSetBinder(binder(), PlayerDeathHook::class.java)
            hooks.addBinding().toInstance(DodianDeathHook(config))
            hooks.addBinding().to(StandardPvmDeathHook::class.java)
            Multibinder.newSetBinder(binder(), PlayerGraveHook::class.java)
            Multibinder.newSetBinder(binder(), PlayerDeathCleanupHook::class.java)
            Multibinder.newSetBinder(binder(), PlayerDeathPlacementHook::class.java)
            Multibinder.newSetBinder(binder(), PlayerDeathPreDropHook::class.java)
            Multibinder.newSetBinder(binder(), PlayerDeathOverrideHook::class.java)
            Multibinder.newSetBinder(binder(), PlayerRespawnHook::class.java)
            Multibinder.newSetBinder(binder(), PlayerDeathStorageHook::class.java)
        }
    }

    private companion object {
        const val WORN_SLOTS = 3
        const val OSRS_KEEP_COUNT = 3
    }
}
