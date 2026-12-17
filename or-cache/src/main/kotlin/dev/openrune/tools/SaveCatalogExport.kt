package dev.openrune.tools

import com.fasterxml.jackson.databind.ObjectMapper
import dev.openrune.codec.osrs.InventoryDecoder
import dev.openrune.codec.osrs.ItemDecoder
import dev.openrune.codec.osrs.StatTypeDecoder
import dev.openrune.filesystem.Cache
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.InvScope
import dev.openrune.types.InventoryServerType
import dev.openrune.types.ItemServerType
import dev.openrune.types.StatType
import java.io.File

/**
 * Writes the catalog Central's admin panel checks save edits against: every named obj with its
 * stackability, every saved inventory with its size, and every stat.
 */
public object SaveCatalogExport {
    private const val BANK = "inv.bank"

    public fun export(serverCache: Cache, revision: Int, output: File) {
        val items = HashMap<Int, ItemServerType>().also { ItemDecoder(revision).load(serverCache, it) }
        val inventories = HashMap<Int, InventoryServerType>().also { InventoryDecoder().load(serverCache, it) }
        val statTypes = HashMap<Int, StatType>().also { StatTypeDecoder().load(serverCache, it) }
        val objs =
            items.entries.sortedBy { it.key }.mapNotNull { (id, type) ->
                val symbol = reverse(RSCMType.OBJ, id) ?: return@mapNotNull null
                linkedMapOf(
                    "name" to symbol,
                    "label" to label(items, type, symbol),
                    "stackable" to type.isStackable,
                )
            }
        val invs =
            inventories.entries.sortedBy { it.key }.mapNotNull { (id, type) ->
                if (type.scope != InvScope.Perm) return@mapNotNull null
                val name = reverse(RSCMType.INV, id) ?: return@mapNotNull null
                linkedMapOf("name" to name, "size" to type.size, "stackAll" to (name == BANK))
            }
        val stats =
            statTypes.entries.sortedBy { it.key }.map { (id, type) ->
                linkedMapOf(
                    "id" to id,
                    "name" to statName(type.displayName.ifBlank { reverse(RSCMType.STAT, id) ?: "stat_$id" }),
                )
            }
        output.parentFile?.mkdirs()
        ObjectMapper().writeValue(output, linkedMapOf("objs" to objs, "invs" to invs, "stats" to stats))
        println("Wrote ${objs.size} objs, ${invs.size} invs, ${stats.size} stats to ${output.absolutePath}")
    }

    private fun label(items: Map<Int, ItemServerType>, type: ItemServerType, symbol: String): String {
        val linked = items[type.certlink]
        if (type.certtemplate > 0 && linked != null) return "${linked.name} (noted)"
        return type.name.takeUnless { it.isBlank() || it == "null" } ?: symbol.removePrefix("obj.")
    }

    private fun statName(raw: String): String =
        raw.removePrefix("stat.").replace('_', ' ').replaceFirstChar(Char::uppercaseChar)

    private fun reverse(type: RSCMType, id: Int): String? =
        runCatching { RSCM.getReverseMapping(type, id) }.getOrNull()
}
