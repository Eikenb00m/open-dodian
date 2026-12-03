package org.rsmod.content.other.dodiankeys

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.death.NpcAttackValidateHook
import org.rsmod.api.death.NpcAttackValidateResult
import org.rsmod.api.enums.DodianEnums.dodian_key_npcs
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.module.PluginModule

class DodianKeysModule : PluginModule() {
    override fun bind() {
        addSetBinding<NpcAttackValidateHook>(KeyedNpcAttackHook::class.java)
    }
}

object KeyedNpcs {
    private val X_RANGE = 2559..2622
    private val Z_RANGE = 9475..9534

    fun inKeyDungeon(coords: CoordGrid): Boolean = coords.x in X_RANGE && coords.z in Z_RANGE

    /** The key [npcId] demands inside the Key dungeon, or `null` if it needs none. */
    fun keyFor(keyByNpc: Map<Int, String>, npcId: Int, at: CoordGrid): String? =
        if (inKeyDungeon(at)) keyByNpc[npcId] else null

    fun verdict(
        keyByNpc: Map<Int, String>,
        npcId: Int,
        at: CoordGrid,
        holds: (String) -> Boolean,
    ): NpcAttackValidateResult {
        val key = keyFor(keyByNpc, npcId, at) ?: return NpcAttackValidateResult.Pass
        if (holds(key)) return NpcAttackValidateResult.Pass
        return NpcAttackValidateResult.Deny("You need ${objName(key).withArticle()} to attack this monster.")
    }

    fun objName(obj: String): String =
        ServerCacheManager.getItem(obj.asRSCM(RSCMType.OBJ))?.name?.lowercase()
            ?: obj.substringAfter('.')

    private fun String.withArticle(): String = if (first() in "aeiou") "an $this" else "a $this"
}

class KeyedNpcAttackHook @Inject constructor() : NpcAttackValidateHook {
    private val keyByNpc: Map<Int, String> by lazy {
        dodian_key_npcs.backing.entries
            .mapNotNull { (npc, key) ->
                key?.let { npc.id to RSCM.getReverseMapping(RSCMType.OBJ, it.id) }
            }
            .toMap()
    }

    override fun validate(player: Player, npc: Npc): NpcAttackValidateResult =
        KeyedNpcs.verdict(keyByNpc, npc.id, npc.coords) { player.holdsKey(it) }
}
