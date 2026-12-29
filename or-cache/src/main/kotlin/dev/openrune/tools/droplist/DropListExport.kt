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
private const val COINS = "obj.coins"
private val MONSTER_KEY = Regex("[a-z0-9_]+")

/** Writes the folder the drop list container serves: `drops.json` and the item and monster PNGs. */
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
        val npcs = monsters.associate { it.key to it.npc }.toSortedMap()
        val renderer = ModelRenderer(liveCache, revision)
        val icons = drawIcons(ItemIconRenderer(liveCache, revision, renderer), items)
        val pictures = drawMonsters(MonsterRenderer(liveCache, revision, renderer), npcs)

        val mapper = ObjectMapper()
        val json = monsters.map(::toJson)
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(mapper.writeValueAsBytes(json))
        icons.values.forEach(digest::update)
        pictures.values.forEach(digest::update)
        val hash = digest.digest().joinToString("") { "%02x".format(it) }

        val list = linkedMapOf("version" to hash.take(VERSION_LENGTH), "monsters" to json)
        clear(output)
        writePictures(File(output, "icons"), icons)
        writePictures(File(output, "monsters"), pictures)
        File(output, LIST_FILE).writeBytes(mapper.writeValueAsBytes(list))
        println("Wrote ${monsters.size} monsters and ${items.size} icons to ${output.absolutePath}")
    }

    private fun writePictures(folder: File, pictures: Map<*, ByteArray>) {
        folder.mkdirs()
        for ((name, png) in pictures) {
            File(folder, "$name.png").writeBytes(png)
        }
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
        val unusable = files.filterNot { MONSTER_KEY.matches(it.nameWithoutExtension) }
        check(unusable.isEmpty()) { "Drop table names may only hold a-z, 0-9 and _: $unusable" }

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
        return ItemInfo(
            iconItem = iconItem,
            name = if (noted) "${plain.name} (noted)" else plain.name,
            stackIcons = if (symbol == COINS) stackIconsOf(plain) else emptyMap(),
        )
    }

    /** The cache fills the unused places at the end with zeroes. */
    private fun stackIconsOf(type: ItemServerType): Map<Int, Int> {
        val icons =
            type.countCo.orEmpty().zip(type.countObj.orEmpty()).toMap().filterKeys { it > 0 }
        check(icons.isNotEmpty()) { "${type.name} has no stack icons." }
        return icons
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
                    )
                },
        )
}

private fun drawIcons(renderer: ItemIconRenderer, items: Set<Int>): Map<Int, ByteArray> =
    drawAll("icons of items", items.associateWith { it }.toSortedMap(), renderer::draw)

private fun drawMonsters(
    renderer: MonsterRenderer,
    npcs: Map<String, String>,
): Map<String, ByteArray> = drawAll("pictures of monsters", npcs, renderer::draw)

/** The PNG of every subject, or one failure that names all that cannot be drawn. */
private fun <K, V> drawAll(
    what: String,
    subjects: Map<K, V>,
    draw: (V) -> BufferedImage,
): Map<K, ByteArray> {
    val pictures = LinkedHashMap<K, ByteArray>()
    val failures = LinkedHashMap<K, Exception>()
    for ((name, subject) in subjects) {
        try {
            val picture = draw(subject)
            check(!isBlank(picture)) { "The picture is fully transparent." }
            val png = ByteArrayOutputStream()
            check(ImageIO.write(picture, "png", png)) { "No PNG writer." }
            pictures[name] = png.toByteArray()
        } catch (e: Exception) {
            failures[name] = e
        }
    }
    if (failures.isNotEmpty()) {
        val reasons = failures.entries.joinToString { "${it.key} (${it.value.message})" }
        val error =
            IllegalStateException("Could not draw the $what: $reasons", failures.values.first())
        failures.values.drop(1).forEach(error::addSuppressed)
        throw error
    }
    return pictures
}

private fun isBlank(picture: BufferedImage): Boolean {
    val pixels = picture.getRGB(0, 0, picture.width, picture.height, null, 0, picture.width)
    return pixels.all { it ushr 24 == 0 }
}
