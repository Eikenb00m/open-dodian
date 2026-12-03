package org.rsmod.content.skills.fletching

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import java.nio.file.Files
import java.nio.file.Path
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.annotations.InternalApi
import org.rsmod.api.inv.storage.PlayerItemStorage
import org.rsmod.api.invtx.InvTransactionsScript
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.protect.ProtectedAccessContextFactory
import org.rsmod.api.table.Tuple2
import org.rsmod.content.skills.Material
import org.rsmod.coroutine.GameCoroutine
import org.rsmod.events.EventBus
import org.rsmod.game.cheat.CheatCommandMap
import org.rsmod.game.client.Client
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.InvVirtualStorageHolder
import org.rsmod.game.inv.Inventory
import org.rsmod.game.queue.EngineQueueCache
import org.rsmod.plugin.scripts.ScriptContext

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class FletchingProductionTest {
    @Test
    fun `knife on logs removes the log, adds the shafts and awards xp`() {
        val f = Fixture()
        f.give(LOGS)
        f.give(KNIFE)
        f.run(SHAFTS_FROM_LOGS, amount = 1)
        assertEquals(0, f.count(LOGS))
        assertEquals(15, f.count(ARROW_SHAFT))
        assertEquals(1, f.count(KNIFE))
        assertEquals(50, f.xp())
    }

    @Test
    fun `make x converts exactly the requested amount and nothing else`() {
        val f = Fixture()
        repeat(5) { f.give(LOGS) }
        f.give(KNIFE)
        f.run(SHAFTS_FROM_LOGS, amount = 3)
        assertEquals(2, f.count(LOGS))
        assertEquals(45, f.count(ARROW_SHAFT))
        assertEquals(150, f.xp())
    }

    @Test
    fun `stringing consumes one bow and one string and awards the bow xp`() {
        val f = Fixture()
        f.give(UNSTRUNG_OAK_SHORTBOW)
        f.give(BOW_STRING)
        f.run(STRING_OAK_SHORTBOW, amount = 1)
        assertEquals(0, f.count(UNSTRUNG_OAK_SHORTBOW))
        assertEquals(0, f.count(BOW_STRING))
        assertEquals(1, f.count(OAK_SHORTBOW))
        assertEquals(165, f.xp())
    }

    @Test
    fun `a full inventory stops the action and loses no item`() {
        val f = Fixture()
        f.fillWithSpades(freeSlots = 0, reserved = 2)
        f.give(ARROW_SHAFT, 100)
        f.give(FEATHER, 100)
        f.run(HEADLESS, amount = 3)
        assertEquals(100, f.count(ARROW_SHAFT))
        assertEquals(100, f.count(FEATHER))
        assertEquals(0, f.count(HEADLESS_ARROW))
        assertEquals(0, f.xp())
    }

    @Test
    fun `a full inventory midway keeps the made items and the untouched rest`() {
        val f = Fixture()
        f.fillWithSpades(freeSlots = 0, reserved = 2)
        f.give(ARROW_SHAFT, 15)
        f.give(FEATHER, 30)
        f.run(HEADLESS, amount = 2)
        assertEquals(15, f.count(FEATHER))
        assertEquals(0, f.count(ARROW_SHAFT))
        assertEquals(15, f.count(HEADLESS_ARROW))
        assertEquals(150, f.xp())
    }

    @Test
    fun `headless arrow stack at int max is never overflowed or duplicated`() {
        val f = Fixture()
        f.give(HEADLESS_ARROW, Int.MAX_VALUE - 5)
        f.give(ARROW_SHAFT, 15)
        f.give(FEATHER, 15)
        f.run(HEADLESS, amount = 1)
        assertEquals(Int.MAX_VALUE - 5, f.count(HEADLESS_ARROW))
        assertEquals(15, f.count(ARROW_SHAFT))
        assertEquals(15, f.count(FEATHER))
        assertEquals(0, f.xp())
    }

    @Test
    fun `finished arrow stack at int max rolls the materials back`() {
        val f = Fixture()
        f.give(BRONZE_ARROW, Int.MAX_VALUE - 1)
        f.give(BRONZE_ARROWHEADS, 15)
        f.give(HEADLESS_ARROW, 15)
        f.run(BRONZE_ARROWS, amount = 1)
        assertEquals(Int.MAX_VALUE - 1, f.count(BRONZE_ARROW))
        assertEquals(15, f.count(BRONZE_ARROWHEADS))
        assertEquals(15, f.count(HEADLESS_ARROW))
        assertEquals(0, f.xp())
    }

    @Test
    fun `arrows and darts conserve every item across a stacked make x`() {
        val f = Fixture()
        f.give(BRONZE_ARROWHEADS, 45)
        f.give(HEADLESS_ARROW, 45)
        f.run(BRONZE_ARROWS, amount = 3)
        assertEquals(0, f.count(BRONZE_ARROWHEADS))
        assertEquals(0, f.count(HEADLESS_ARROW))
        assertEquals(45, f.count(BRONZE_ARROW))
        assertEquals(585, f.xp())

        val g = Fixture()
        g.give(BRONZE_DART_TIP, 25)
        g.give(FEATHER, 25)
        g.run(BRONZE_DARTS, amount = 2)
        assertEquals(5, g.count(BRONZE_DART_TIP))
        assertEquals(5, g.count(FEATHER))
        assertEquals(20, g.count(BRONZE_DART))
        assertEquals(360, g.xp())
    }

    @Test
    fun `a source item that vanishes mid run produces nothing more`() {
        val f = Fixture()
        repeat(3) { f.give(LOGS) }
        f.give(KNIFE)
        f.run(SHAFTS_FROM_LOGS, amount = 3, afterFirstTick = { f.clear(LOGS) })
        assertEquals(0, f.count(LOGS))
        assertEquals(15, f.count(ARROW_SHAFT))
        assertEquals(50, f.xp())
    }

    @Test
    fun `a missing tool or material creates nothing and takes nothing`() {
        val f = Fixture()
        f.give(LOGS)
        assertEquals(1, f.count(LOGS))
        assertEquals(0, f.count(ARROW_SHAFT))

        val g = Fixture()
        g.give(KNIFE)
        assertEquals(0, g.count(ARROW_SHAFT))
        assertEquals(1, g.count(KNIFE))
        assertEquals(0, g.xp())
    }

    @Test
    fun `recipe helpers report the producible amount from the scarcest material`() {
        val f = Fixture()
        f.give(ARROW_SHAFT, 31)
        f.give(FEATHER, 45)
        assertEquals(2, HEADLESS.maxProducible(f.player.inv))
        assertTrue(HEADLESS.hasMaterials(f.player.inv))
        f.clear(FEATHER)
        assertEquals(0, HEADLESS.maxProducible(f.player.inv))
    }

    @Test
    fun `any feather type stands in for the plain feather`() {
        val f = Fixture()
        f.give(ARROW_SHAFT, 15)
        f.give("obj.hunting_jungle_feather", 15)
        val resolved = HEADLESS.withHeldFeather(f.player.inv)
        assertTrue(resolved.inputs.any { it.internal == "obj.hunting_jungle_feather" })
        assertEquals(1, resolved.maxProducible(f.player.inv))
    }

    private class Fixture {
        val player =
            Player().apply {
                client = SilentClient()
                val stat = "stat.fletching"
                statMap.setXP(stat, 1_000_000)
                statMap.setBaseLevel(stat, 99)
                statMap.setCurrentLevel(stat, 99)
                inv =
                    Inventory(
                        checkNotNull(ServerCacheManager.getInventory("inv.inv".asRSCM())),
                        arrayOfNulls(28),
                    )
                worn =
                    Inventory(
                        checkNotNull(ServerCacheManager.getInventory("inv.worn".asRSCM())),
                        arrayOfNulls(14),
                    )
            }
        private val events = EventBus()
        private val coroutine = GameCoroutine("fletching-production-test")
        private val context =
            ProtectedAccessContextFactory.empty().copy(getEventBus = { events })
        private val initialXp = player.statMap.getFineXP("stat.fletching")

        fun xp() = player.statMap.getFineXP("stat.fletching") - initialXp

        fun count(obj: String) = player.inv.physicalCount(obj)

        fun give(obj: String, amount: Int = 1) {
            val slot = player.inv.indices.first { player.inv[it] == null }
            player.inv[slot] = InvObj(obj, amount)
        }

        fun clear(obj: String) {
            for (slot in player.inv.indices) {
                if (player.inv[slot]?.id == obj.asRSCM(RSCMType.OBJ)) player.inv[slot] = null
            }
        }

        fun fillWithSpades(freeSlots: Int, reserved: Int) {
            val last = player.inv.size - freeSlots - reserved
            for (slot in 0 until last) player.inv[slot] = InvObj(SPADE)
        }

        /**
         * Drives the recipe the way the queue does: one tick per item, following the task that the
         * previous tick queued. [afterFirstTick] runs between the first and second tick.
         */
        fun run(
            recipe: FletchingRecipe,
            amount: Int,
            afterFirstTick: () -> Unit = {},
        ) {
            var task: FletchingTask? = FletchingTask(recipe, amount, 0)
            var ticks = 0
            while (task != null && ticks < 100) {
                val current = task
                access { processFletchTick(current) }
                if (ticks == 0) afterFirstTick()
                ticks++
                task = nextQueued()
            }
        }

        private fun nextQueued(): FletchingTask? {
            val iterator = player.weakQueueList.iterator() ?: return null
            if (!iterator.hasNext()) return null
            val queued = iterator.next()
            iterator.remove()
            return queued.args as? FletchingTask
        }

        private fun access(action: suspend ProtectedAccess.() -> Unit) {
            player.activeCoroutine = coroutine
            val access = ProtectedAccess(player, coroutine, context)
            var outcome: Result<Unit>? = null
            val body: suspend () -> Unit = { access.action() }
            body.startCoroutine(
                object : Continuation<Unit> {
                    override val context = EmptyCoroutineContext

                    override fun resumeWith(result: Result<Unit>) {
                        outcome = result
                    }
                }
            )
            checkNotNull(outcome).getOrThrow()
        }
    }

    private class SilentClient : Client<Any, Any> {
        override fun write(message: Any) {}

        override fun close() {}

        override fun read(player: Player) {}

        override fun flush() {}

        override fun flushHighPriority() {}

        override fun unregister(service: Any, player: Player) {}
    }

    companion object {
        private const val SPADE = "obj.spade"
        private const val KNIFE = "obj.knife"
        private const val LOGS = "obj.logs"
        private const val ARROW_SHAFT = "obj.arrow_shaft"
        private const val FEATHER = "obj.feather"
        private const val HEADLESS_ARROW = "obj.headless_arrow"
        private const val BOW_STRING = "obj.bow_string"
        private const val UNSTRUNG_OAK_SHORTBOW = "obj.unstrung_oak_shortbow"
        private const val OAK_SHORTBOW = "obj.oak_shortbow"
        private const val BRONZE_ARROWHEADS = "obj.bronze_arrowheads"
        private const val BRONZE_ARROW = "obj.bronze_arrow"
        private const val BRONZE_DART_TIP = "obj.bronze_dart_tip"
        private const val BRONZE_DART = "obj.bronze_dart"

        private fun item(name: String) = Material(name).obj

        private fun fletchingReq(level: Int) =
            listOf(
                Tuple2(
                    checkNotNull(ServerCacheManager.getStats("stat.fletching".asRSCM(RSCMType.STAT))),
                    level,
                )
            )

        private fun recipe(
            inputs: List<Pair<String, Int>>,
            output: String,
            outputAmount: Int,
            level: Int,
            xp: Double,
            ticks: Int,
            tool: String? = null,
        ) =
            FletchingRecipe(
                inputs = inputs.map { Material(it.first, it.second) },
                output = item(output),
                outputAmount = outputAmount,
                statReq = fletchingReq(level),
                xp = xp,
                ticks = ticks,
                category = "Test",
                tool = tool,
            )

        private val SHAFTS_FROM_LOGS by lazy {
            recipe(listOf(LOGS to 1), ARROW_SHAFT, 15, 1, 5.0, 2, tool = KNIFE)
        }
        private val STRING_OAK_SHORTBOW by lazy {
            recipe(
                listOf(BOW_STRING to 1, UNSTRUNG_OAK_SHORTBOW to 1),
                OAK_SHORTBOW,
                1,
                20,
                16.5,
                2,
            )
        }
        private val HEADLESS by lazy {
            recipe(listOf(ARROW_SHAFT to 15, FEATHER to 15), HEADLESS_ARROW, 15, 1, 15.0, 2)
        }
        private val BRONZE_ARROWS by lazy {
            recipe(
                listOf(BRONZE_ARROWHEADS to 15, HEADLESS_ARROW to 15),
                BRONZE_ARROW,
                15,
                1,
                19.5,
                2,
            )
        }
        private val BRONZE_DARTS by lazy {
            recipe(listOf(BRONZE_DART_TIP to 10, FEATHER to 10), BRONZE_DART, 10, 10, 18.0, 0)
        }

        private val RESTORED = mutableListOf<() -> Unit>()

        @OptIn(InternalApi::class)
        @JvmStatic
        @BeforeAll
        fun cache() {
            val root =
                generateSequence(Path.of("").toAbsolutePath()) { it.parent }
                    .first { Files.isRegularFile(it.resolve("game.yml")) }
            val revision =
                Files.readAllLines(root.resolve("game.yml"))
                    .first { it.startsWith("revision:") }
                    .substringAfter(':')
                    .trim()
                    .substringBefore('.')
                    .toInt()
            ServerCacheManager.init(revision).close()
            for ((owner, name) in
                listOf(
                    "org.rsmod.api.invtx.InvTransactionsScriptKt" to "cachedInventoryTransactions",
                    "org.rsmod.api.invtx.VirtualInvTransactionsKt" to "cachedPlayerItemStorage",
                )) {
                val field = Class.forName(owner).getDeclaredField(name).apply { isAccessible = true }
                val old = field.get(null)
                RESTORED += { field.set(null, old) }
            }
            val oldStorage = InvVirtualStorageHolder.instance
            RESTORED += { InvVirtualStorageHolder.instance = oldStorage }
            with(InvTransactionsScript(PlayerItemStorage(emptySet()))) {
                ScriptContext(EventBus(), CheatCommandMap(), EngineQueueCache()).startup()
            }
        }

        @JvmStatic
        @AfterAll
        fun restore() {
            RESTORED.asReversed().forEach { it() }
            RESTORED.clear()
        }
    }
}
