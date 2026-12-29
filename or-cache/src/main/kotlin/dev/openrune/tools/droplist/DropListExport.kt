package dev.openrune.tools.droplist

import com.fasterxml.jackson.databind.ObjectMapper
import dev.openrune.codec.osrs.ItemDecoder
import dev.openrune.codec.osrs.NpcDecoder
import dev.openrune.filesystem.Cache
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import dev.openrune.types.NpcServerType
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import javax.imageio.ImageIO

private const val VERSION_LENGTH = 12
private const val LIST_FILE = "drops.json"

/** Writes the folder the drop list container serves: `drops.json` and one PNG per item. */
public object DropListExport {
    public fun export(
        liveCache: Cache,
        serverCache: Cache,
        revision: Int,
        tables: File,
        output: File,
    ) {
        val monsters = monsters(serverCache, revision, tables)
        val items = monsters.flatMap { it.drops }.mapNotNull { it.item }.toSortedSet()
        val icons = drawIcons(liveCache, revision, items)

        val mapper = ObjectMapper()
        val json = monsters.map(::toJson)
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(mapper.writeValueAsBytes(json))
        icons.values.forEach(digest::update)
        val hash = digest.digest().joinToString("") { "%02x".format(it) }

        val list = linkedMapOf("version" to hash.take(VERSION_LENGTH), "monsters" to json)
        clear(output)
        val iconFolder = File(output, "icons").apply { mkdirs() }
        for ((id, png) in icons) {
            File(iconFolder, "$id.png").writeBytes(png)
        }
        File(output, LIST_FILE).writeBytes(mapper.writeValueAsBytes(list))
        println("Wrote ${monsters.size} monsters and ${items.size} icons to ${output.absolutePath}")
    }

    private fun monsters(serverCache: Cache, revision: Int, tables: File): List<Monster> {
        val items = HashMap<Int, ItemServerType>()
        ItemDecoder(revision).load(serverCache, items)
        val npcs = HashMap<Int, NpcServerType>()
        NpcDecoder(revision).load(serverCache, npcs)
        val builder =
            DropListBuilder(
                item = { itemInfo(items, it) },
                npc = { npcInfo(npcs, it) },
            )

        val files = tables.walk().filter { it.extension == "toml" }.sortedBy { it.path }.toList()
        check(files.isNotEmpty()) { "No drop tables in ${tables.absolutePath}" }
        val repeated = files.groupBy { it.nameWithoutExtension }.filterValues { it.size > 1 }
        check(repeated.isEmpty()) { "Drop tables share a file name: ${repeated.values}" }

        val monsters =
            files.map { file ->
                try {
                    builder.monster(file.nameWithoutExtension, file.readText())
                } catch (e: Exception) {
                    throw IllegalStateException("${file.name}: ${e.message}", e)
                }
            }
        return builder.sort(monsters)
    }

    private fun itemInfo(items: Map<Int, ItemServerType>, symbol: String): ItemInfo {
        val id = symbol.asRSCM(RSCMType.OBJ)
        val type = checkNotNull(items[id]) { "$symbol is not in the cache." }
        val noted = type.certtemplate > 0
        val iconItem = if (noted) type.certlink else id
        val plain = checkNotNull(items[iconItem]) { "$symbol is a note of a missing item." }
        check(isName(plain.name)) { "$symbol has no name." }
        return ItemInfo(iconItem, if (noted) "${plain.name} (noted)" else plain.name)
    }

    private fun npcInfo(npcs: Map<Int, NpcServerType>, symbol: String): NpcInfo {
        val type =
            checkNotNull(npcs[symbol.asRSCM(RSCMType.NPC)]) { "$symbol is not in the cache." }
        check(isName(type.name)) { "$symbol has no name." }
        return NpcInfo(type.name, type.combatLevel.takeIf { it > 0 })
    }

    private fun isName(name: String): Boolean = name.isNotBlank() && name != "null"

    /** Only an earlier export may be removed, so a mistyped path cannot wipe another folder. */
    private fun clear(output: File) {
        val children = output.listFiles().orEmpty()
        val list = File(output, LIST_FILE)
        check(!output.isFile && (children.isEmpty() || list.isFile)) {
            "${output.absolutePath} holds no $LIST_FILE, so it is not an earlier drop list. " +
                "Delete it by hand or choose another folder."
        }
        if (list.exists()) {
            check(list.delete()) { "Could not delete ${list.absolutePath}" }
        }
        for (child in children) {
            check(!child.exists() || child.deleteRecursively()) {
                "Could not delete ${child.absolutePath}"
            }
        }
        output.mkdirs()
    }

    private fun toJson(monster: Monster): Map<String, Any?> =
        linkedMapOf(
            "key" to monster.key,
            "name" to monster.name,
            "level" to monster.level,
            "drops" to
                monster.drops.map { drop ->
                    linkedMapOf(
                        "item" to drop.item,
                        "name" to drop.name,
                        "count" to drop.count,
                        "rarity" to drop.rarity.key,
                        "condition" to drop.condition,
                    )
                },
        )
}

/** The PNG of every item, or one failure that names all the items that cannot be drawn. */
internal fun drawIcons(liveCache: Cache, revision: Int, items: Set<Int>): Map<Int, ByteArray> {
    val renderer = ItemIconRenderer(liveCache, revision)
    val icons = LinkedHashMap<Int, ByteArray>()
    val failures = LinkedHashMap<Int, Exception>()
    for (id in items.sorted()) {
        try {
            val icon = renderer.draw(id)
            check(!isBlank(icon)) { "The icon is fully transparent." }
            val png = ByteArrayOutputStream()
            check(ImageIO.write(icon, "png", png)) { "No PNG writer." }
            icons[id] = png.toByteArray()
        } catch (e: Exception) {
            failures[id] = e
        }
    }
    if (failures.isNotEmpty()) {
        val reasons = failures.entries.joinToString { "${it.key} (${it.value.message})" }
        val error =
            IllegalStateException(
                "Could not draw the icons of items: $reasons",
                failures.values.first(),
            )
        failures.values.drop(1).forEach(error::addSuppressed)
        throw error
    }
    return icons
}

private fun isBlank(icon: BufferedImage): Boolean =
    icon.getRGB(0, 0, icon.width, icon.height, null, 0, icon.width).all { it ushr 24 == 0 }
