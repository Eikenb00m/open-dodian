package org.rsmod.api.player.hook

import dev.openrune.types.ItemServerType
import jakarta.inject.Inject
import org.rsmod.game.entity.Player
import org.rsmod.game.obj.Obj
import org.rsmod.map.CoordGrid

public enum class GroundItemDropSource {
    Manual,
    Death,
    Overflow,
}

public data class GroundItemDropContext(
    val player: Player,
    val type: ItemServerType,
    val coords: CoordGrid,
    val source: GroundItemDropSource,
    val receiver: Player? = null,
)

public data class GroundItemDropParams(
    val duration: Int,
    val reveal: Int,
    val ownerOnly: Boolean = false,
)

public fun interface PlayerGroundItemDropHook {
    /**
     * @return Adjusted drop parameters when this hook applies, or `null` to use defaults.
     */
    public fun adjustDrop(
        context: GroundItemDropContext,
        duration: Int,
        reveal: Int,
    ): GroundItemDropParams?
}

public fun interface PlayerObjTakeValidateHook {
    /**
     * @return A denial message if the pickup should be blocked, or `null` if allowed.
     */
    public fun validateTake(player: Player, obj: Obj, objType: ItemServerType): String?
}

public interface PlayerObjTakeStoreHook {
    /** Whether [store] would take the whole stack of [count] [type]. */
    public fun canStore(player: Player, type: ItemServerType, count: Int): Boolean

    /** Takes the whole stack, or nothing at all. Returns `true` if it was stored. */
    public fun store(player: Player, type: ItemServerType, count: Int): Boolean
}

public class GroundItemDropResolver
@Inject
constructor(private val hooks: Set<@JvmSuppressWildcards PlayerGroundItemDropHook>) {
    public fun resolve(
        context: GroundItemDropContext,
        duration: Int,
        reveal: Int,
    ): GroundItemDropParams {
        for (hook in hooks) {
            val adjusted = hook.adjustDrop(context, duration, reveal)
            if (adjusted != null) {
                return adjusted
            }
        }
        return GroundItemDropParams(duration, reveal)
    }
}

public class PlayerObjTakeValidator
@Inject
constructor(private val hooks: Set<@JvmSuppressWildcards PlayerObjTakeValidateHook>) {
    public fun validate(player: Player, obj: Obj, objType: ItemServerType): String? {
        for (hook in hooks) {
            val denial = hook.validateTake(player, obj, objType)
            if (denial != null) {
                return denial
            }
        }
        return null
    }
}

public class PlayerObjTakeStorer
@Inject
constructor(private val hooks: Set<@JvmSuppressWildcards PlayerObjTakeStoreHook>) {
    public fun canStore(player: Player, type: ItemServerType, count: Int): Boolean =
        hooks.any { it.canStore(player, type, count) }

    public fun store(player: Player, type: ItemServerType, count: Int): Boolean =
        hooks.any { it.canStore(player, type, count) && it.store(player, type, count) }
}
