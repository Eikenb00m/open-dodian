package org.rsmod.api.obj.plugin

import com.google.inject.AbstractModule
import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import com.google.inject.multibindings.Multibinder
import dev.openrune.types.ItemServerType
import dev.openrune.util.Wearpos
import jakarta.inject.Inject
import kotlin.reflect.KClass
import net.rsprot.protocol.game.incoming.objs.OpObjV2
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.inv.storage.PlayerItemStorageContext
import org.rsmod.api.inv.storage.PlayerItemStorageHook
import org.rsmod.api.inv.storage.PlayerItemStorageModule
import org.rsmod.api.invtx.InvTransactionsScript
import org.rsmod.api.net.rsprot.handlers.OpObjHandler
import org.rsmod.api.player.hook.PlayerObjTakeStorer
import org.rsmod.api.player.quiver
import org.rsmod.api.player.worn.DizanasQuiver
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.map.collision.add
import org.rsmod.game.obj.Obj
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.routefinder.collision.CollisionFlagMap
import org.rsmod.routefinder.flag.CollisionFlag

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class ObjTakePluginTest {
    @Test
    fun GameTestState.`a close pickup moves exactly the count to the inv`() =
        runTakeTest { deps ->
            val obj = deps.repo.add(stack, GROUND, duration = 100, receiver = player, count = 7)

            deps.opTake(player, obj)
            advance(ticks = 3)

            assertEquals(7, player.count(stack))
            assertEquals(0, deps.onGround(stack))
        }

    @Test
    fun GameTestState.`a far pickup moves exactly the count to the inv`() =
        runTakeTest { deps ->
            val obj = deps.repo.add(stack, GROUND, duration = 100, receiver = player, count = 7)
            deps.blockFloor()
            player.teleport(GROUND.translateX(1))

            deps.opTake(player, obj)
            advance(ticks = 5)

            assertEquals(7, player.count(stack))
            assertEquals(0, deps.onGround(stack))
        }

    @Test
    fun GameTestState.`a pickup with a full inv leaves the obj on the ground`() =
        runTakeTest { deps ->
            val obj = deps.repo.add(stack, GROUND, duration = 100, receiver = player, count = 7)
            player.fillInv(InvObj(filler, 1))

            deps.opTake(player, obj)
            advance(ticks = 3)

            assertEquals(0, player.count(stack))
            assertEquals(7, deps.onGround(stack))
        }

    @Test
    fun GameTestState.`a far pickup keeps the obj when the inv fills during the delay`() =
        runTakeTest { deps ->
            val obj = deps.repo.add(stack, GROUND, duration = 100, receiver = player, count = 7)
            deps.blockFloor()
            player.teleport(GROUND.translateX(1))

            deps.opTake(player, obj)
            advanceUntil({ player.isDelayed })
            player.fillInv(InvObj(filler, 1))
            advance(ticks = 5)

            assertEquals(0, player.count(stack))
            assertEquals(7, deps.onGround(stack))
        }

    @Test
    fun GameTestState.`ammo joins the worn stack with the setting on`() =
        runTakeTest { deps ->
            player.setVarBit(TAKE_AMMO, 1)
            player.worn[Wearpos.Quiver.slot] = InvObj(ARROW, 100)
            player.fillInv(InvObj(filler, 1))
            val obj = deps.repo.add(ARROW, GROUND, duration = 100, receiver = player, count = 7)

            deps.opTake(player, obj)
            advance(ticks = 3)

            assertEquals(107, player.quiver?.count)
            assertEquals(0, player.count(arrow))
            assertEquals(0, deps.onGround(arrow))
        }

    @Test
    fun GameTestState.`ammo goes to the inv with the setting off`() =
        runTakeTest { deps ->
            player.setVarBit(TAKE_AMMO, 0)
            player.worn[Wearpos.Quiver.slot] = InvObj(ARROW, 100)
            val obj = deps.repo.add(ARROW, GROUND, duration = 100, receiver = player, count = 7)

            deps.opTake(player, obj)
            advance(ticks = 3)

            assertEquals(100, player.quiver?.count)
            assertEquals(7, player.count(arrow))
            assertEquals(0, deps.onGround(arrow))
        }

    @Test
    fun GameTestState.`ammo of another type goes to the inv`() =
        runTakeTest { deps ->
            player.setVarBit(TAKE_AMMO, 1)
            player.worn[Wearpos.Quiver.slot] = InvObj(OTHER_ARROW, 100)
            val obj = deps.repo.add(ARROW, GROUND, duration = 100, receiver = player, count = 7)

            deps.opTake(player, obj)
            advance(ticks = 3)

            assertEquals(100, player.quiver?.count)
            assertEquals(7, player.count(arrow))
        }

    @Test
    fun GameTestState.`a worn stack that would overflow leaves the ammo for the inv`() =
        runTakeTest { deps ->
            player.setVarBit(TAKE_AMMO, 1)
            player.worn[Wearpos.Quiver.slot] = InvObj(ARROW, Int.MAX_VALUE - 3)
            val obj = deps.repo.add(ARROW, GROUND, duration = 100, receiver = player, count = 7)

            deps.opTake(player, obj)
            advance(ticks = 3)

            assertEquals(Int.MAX_VALUE - 3, player.quiver?.count)
            assertEquals(7, player.count(arrow))
            assertEquals(0, deps.onGround(arrow))
        }

    @Test
    fun GameTestState.`a second take of the same ammo adds nothing`() =
        runTakeTest { deps ->
            player.setVarBit(TAKE_AMMO, 1)
            player.worn[Wearpos.Quiver.slot] = InvObj(ARROW, 100)
            val obj = deps.repo.add(ARROW, GROUND, duration = 100, receiver = player, count = 7)

            deps.opTake(player, obj)
            deps.opTake(player, obj)
            advance(ticks = 5)

            assertEquals(107, player.quiver?.count)
            assertEquals(0, player.count(arrow))
            assertEquals(0, deps.onGround(arrow))
        }

    @Test
    fun GameTestState.`ammo joins the stack stored in a worn quiver`() =
        runTakeTest { deps ->
            player.setVarBit(TAKE_AMMO, 1)
            player.worn[Wearpos.Back.slot] = InvObj(DizanasQuiver.CHARGED[0])
            DizanasQuiver.setStored(player, arrow.id, 500)
            val obj = deps.repo.add(ARROW, GROUND, duration = 100, receiver = player, count = 7)

            deps.opTake(player, obj)
            advance(ticks = 3)

            assertEquals(507, DizanasQuiver.storedAmount(player))
            assertEquals(0, player.count(arrow))
            assertEquals(0, deps.onGround(arrow))
        }

    @Test
    fun GameTestState.`a stored stack of another type is left alone`() =
        runTakeTest { deps ->
            player.setVarBit(TAKE_AMMO, 1)
            player.worn[Wearpos.Back.slot] = InvObj(DizanasQuiver.CHARGED[0])
            DizanasQuiver.setStored(player, otherArrow.id, 500)
            val obj = deps.repo.add(ARROW, GROUND, duration = 100, receiver = player, count = 7)

            deps.opTake(player, obj)
            advance(ticks = 3)

            assertEquals(500, DizanasQuiver.storedAmount(player))
            assertEquals(7, player.count(arrow))
        }

    @Test
    fun GameTestState.`a pickup with a full inv goes into virtual storage exactly once`() {
        val storage = FakeStorage()
        val module =
            object : AbstractModule() {
                override fun configure() {
                    Multibinder.newSetBinder(binder(), PlayerItemStorageHook::class.java)
                        .addBinding()
                        .toInstance(storage)
                }
            }
        runTakeTest(module, InvTransactionsScript::class) { deps ->
            storage.accepts = stack.gameval
            val obj = deps.repo.add(stack, GROUND, duration = 100, receiver = player, count = 7)
            player.fillInv(InvObj(filler, 1))

            deps.opTake(player, obj)
            advance(ticks = 3)

            assertEquals(7, storage.stored)
            assertEquals(0, player.count(stack))
            assertEquals(0, deps.onGround(stack))
            storage.accepts = null
        }
    }

    private class FakeStorage : PlayerItemStorageHook {
        var accepts: String? = null
        var stored = 0

        override fun shouldProcess(ctx: PlayerItemStorageContext): Boolean =
            ctx.itemInternal == accepts

        override fun contains(ctx: PlayerItemStorageContext): Int = 0

        override fun remove(ctx: PlayerItemStorageContext, amount: Int): Int = 0

        override fun space(ctx: PlayerItemStorageContext): Int = 10 - stored

        override fun add(ctx: PlayerItemStorageContext, amount: Int): Int {
            val added = minOf(amount, 10 - stored)
            stored += added
            return added
        }
    }

    class Deps
    @Inject
    constructor(
        val repo: ObjRepository,
        private val opObj: OpObjHandler,
        private val collision: CollisionFlagMap,
    ) {
        /* An obj on a blocked tile is taken from the adjacent tile after `delay(1)`. */
        fun blockFloor() {
            collision.add(GROUND, CollisionFlag.LOC)
        }

        fun opTake(player: Player, obj: Obj) {
            opObj.handle(player, OpObjV2(obj.type, obj.x, obj.z, false, op = 3, subop = 0))
        }

        fun onGround(type: ItemServerType): Int =
            repo.findAll(GROUND).filter { it.type == type.id }.sumOf { it.count }
    }

    private fun GameTestState.runTakeTest(
        module: AbstractModule = AmmoModule,
        vararg scripts: KClass<out PluginScript> = emptyArray(),
        body: GameTestScope.(Deps) -> Unit,
    ) =
        runInjectedGameTest(Deps::class, module, ObjTakePlugin::class, *scripts) { deps ->
            player.placeAt(GROUND)
            player.clearAllInvs()
            // Owner-only floor objs are only visible to a player with an observer id.
            player.observerUUID = 1L
            body(deps)
        }

    private val GameTestScope.stack
        get() = firstObjType { it.isStackable && it.cost > 0 }

    private val GameTestScope.filler
        get() = firstObjType { !it.isStackable && it.cost > 0 }

    private val arrow
        get() = ServerCacheManager.getItem(ARROW.asRSCM(RSCMType.OBJ))!!

    private val otherArrow
        get() = ServerCacheManager.getItem(OTHER_ARROW.asRSCM(RSCMType.OBJ))!!

    private object AmmoModule : AbstractModule() {
        override fun configure() {
            bind(PlayerObjTakeStorer::class.java)
                .toInstance(PlayerObjTakeStorer(setOf(AmmoTakeHook())))
        }
    }

    private companion object {
        const val ARROW = "obj.bronze_arrow"
        const val OTHER_ARROW = "obj.iron_arrow"
        const val TAKE_AMMO = "varbit.take_ammo_toggle"
        val GROUND = CoordGrid(0, 50, 50, 10, 10)
    }
}
