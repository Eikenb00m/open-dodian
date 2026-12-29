package dev.openrune.tools.droplist

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.dataformat.toml.TomlFactory

internal enum class Rarity(val key: String) {
    Always("always"),
    Common("common"),
    Uncommon("uncommon"),
    Rare("rare"),
    VeryRare("very_rare"),
}

internal data class ItemInfo(val iconItem: Int, val name: String)

internal data class NpcInfo(val name: String, val level: Int?)

internal data class DropLine(
    val item: Int?,
    val name: String,
    val count: String,
    val rarity: Rarity,
    val condition: String?,
)

internal data class Monster(
    val key: String,
    val name: String,
    val level: Int?,
    val drops: List<DropLine>,
)

private const val TOLERANCE = 1e-12

private const val KONAR_ONLY = "Only on a Konar task"

private val CLUE_BOXES =
    mapOf(
        "beginner" to "obj.league_clue_box_beginner",
        "easy" to "obj.league_clue_box_easy",
        "medium" to "obj.league_clue_box_medium",
        "hard" to "obj.league_clue_box_hard",
        "elite" to "obj.league_clue_box_elite",
        "master" to "obj.league_clue_box_master",
    )

internal fun rarityOf(chance: Double): Rarity =
    when {
        chance >= 1.0 / 25 - TOLERANCE -> Rarity.Common
        chance >= 1.0 / 100 - TOLERANCE -> Rarity.Uncommon
        chance >= 1.0 / 1000 - TOLERANCE -> Rarity.Rare
        else -> Rarity.VeryRare
    }

/** A null chance marks a guaranteed drop. */
private data class Roll(
    val item: Int?,
    val name: String,
    val count: String,
    val condition: String?,
    val chance: Double?,
)

internal class DropListBuilder(
    private val item: (String) -> ItemInfo,
    private val npc: (String) -> NpcInfo,
) {
    private val mapper = ObjectMapper(TomlFactory())

    fun monster(key: String, toml: String): Monster {
        val table = mapper.readTree(toml)
        val npcs = table.path("npcs").map { npc(it.asText()) }
        check(npcs.isNotEmpty()) { "Drop table '$key' names no npc." }
        return Monster(
            key = key,
            name = npcs.map { it.name }.distinct().joinToString(" / "),
            level = npcs.firstNotNullOfOrNull { info -> info.level?.takeIf { it > 0 } },
            drops = merge(rolls(table)),
        )
    }

    /** Monsters a visitor could not tell apart, by name and level, get a variant number. */
    fun sort(monsters: List<Monster>): List<Monster> =
        monsters
            .sortedWith(
                compareBy<Monster, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
                    .thenBy { it.level }
                    .thenBy { it.key }
            )
            .groupBy { it.name.lowercase() to it.level }
            .values
            .flatMap { same ->
                if (same.size == 1) {
                    same
                } else {
                    same.mapIndexed { index, monster ->
                        monster.copy(name = "${monster.name} (variant ${index + 1})")
                    }
                }
            }

    private fun rolls(table: JsonNode): List<Roll> = buildList {
        for (entry in table.path("guaranteed")) {
            addRoll(entry, chance = null)
        }
        for (entry in table.path("pre_roll") + table.path("tertiary")) {
            addRoll(entry, chanceOf(entry))
        }

        val main = table.path("main")
        val entries = main.path("entries")
        val total = totalOf(main, entries)
        for (entry in entries) {
            addWeighted(entry, total, rollChance = 1.0)
        }

        for (roll in main.path("separate_rolls") + table.path("pre_roll_separate_rolls")) {
            val rollEntries = roll.path("entries")
            val weight = totalOf(roll, rollEntries)
            for (entry in rollEntries) {
                addWeighted(entry, weight, chanceOf(roll))
            }
        }

        if (hasBrimstoneKeyRoll(table)) {
            val key = item("obj.konar_key")
            add(Roll(key.iconItem, key.name, "1", KONAR_ONLY, chance = 1.0 / 100))
        }
    }

    private fun MutableList<Roll>.addWeighted(entry: JsonNode, total: Int, rollChance: Double) {
        val weight = weightOf(entry)
        if (weight > 0) {
            addRoll(entry, rollChance * weight / total)
        }
    }

    private fun MutableList<Roll>.addRoll(entry: JsonNode, chance: Double?) {
        if (entry.path("nothing").asBoolean()) {
            return
        }
        check(!entry.has("quest")) { "Quest drops have no list text yet: $entry" }
        val condition = conditionOf(entry)
        val shared = entry.path("shared")
        if (!shared.isMissingNode) {
            check(shared.asText() == "rareDrop") { "Unknown shared table '${shared.asText()}'." }
            add(Roll(null, "Rare drop table", "1", condition, chance))
            return
        }

        val tier = entry.path("clue")
        if (!tier.isMissingNode) {
            val box = checkNotNull(CLUE_BOXES[tier.asText()]) { "Unknown clue '${tier.asText()}'." }
            val name = "Clue scroll (${tier.asText()})"
            add(Roll(item(box).iconItem, name, countOf(entry), condition, chance))
            return
        }

        val obj = checkNotNull(entry.get("obj")) { "Drop entry names no item: $entry" }
        val info = item(obj.asText())
        add(Roll(info.iconItem, info.name, countOf(entry), condition, chance))
    }

    private fun chanceOf(entry: JsonNode): Double =
        positive(entry, "numerator") / positive(entry, "denominator")

    private fun positive(node: JsonNode, field: String): Double {
        val value = node.path(field).asDouble()
        check(value > 0) { "Missing or non-positive '$field': $node" }
        return value
    }

    private fun weightOf(entry: JsonNode): Int {
        val weight = entry.path("weight")
        check(weight.isNumber && weight.asInt() >= 0) { "Missing or negative 'weight': $entry" }
        return weight.asInt()
    }

    private fun totalOf(table: JsonNode, entries: JsonNode): Int {
        val total =
            if (table.has("total")) {
                positive(table, "total").toInt()
            } else {
                entries.sumOf { weightOf(it) }
            }
        check(entries.isEmpty || total > 0) { "Weights add up to nothing: $entries" }
        return total
    }

    private fun conditionOf(entry: JsonNode): String? {
        val conditions =
            listOfNotNull(
                "Only with a ring of wealth".takeIf { entry.flag("require_ring_of_wealth") },
                "Only without a ring of wealth".takeIf { entry.flag("exclude_ring_of_wealth") },
                "Only in the Wilderness".takeIf {
                    entry.flag("require_wilderness") || entry.flag("should_drop_looting_bag")
                },
                KONAR_ONLY.takeIf { entry.flag("should_drop_brimstone_key") },
            )
        return conditions.joinToString().ifEmpty { null }
    }

    private fun JsonNode.flag(name: String): Boolean = path(name).asBoolean()

    /** The flag may sit below a `[[main.entries]]` header, which nests it inside that entry. */
    private fun hasBrimstoneKeyRoll(node: JsonNode): Boolean =
        node.flag("brimstone_key_roll") || node.any { hasBrimstoneKeyRoll(it) }

    private fun countOf(entry: JsonNode): String {
        val min = entry.get("count_min")
        if (min != null) {
            val max = entry.get("count_max") ?: return min.asText()
            return "${min.asText()}-${max.asText()}"
        }
        val raw = entry.get("count")?.asText() ?: return "1"
        if (';' in raw) {
            val choices = raw.split(';').map { it.trim() }
            if (choices.size == 1) {
                return choices.single()
            }
            return "${choices.dropLast(1).joinToString()} or ${choices.last()}"
        }
        return raw.split("..").joinToString("-") { it.trim() }
    }

    private fun merge(rolls: List<Roll>): List<DropLine> =
        rolls
            .groupBy { listOf(it.item, it.name, it.count, it.condition) }
            .values
            .map { same ->
                val first = same.first()
                val rarity =
                    if (same.any { it.chance == null }) {
                        Rarity.Always
                    } else {
                        rarityOf(same.sumOf { it.chance ?: 0.0 })
                    }
                DropLine(first.item, first.name, first.count, rarity, first.condition)
            }
            .sortedWith(
                compareBy<DropLine> { it.rarity }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                    .thenBy { it.count.takeWhile(Char::isDigit).toIntOrNull() }
                    .thenBy { it.count }
                    .thenBy { it.condition }
                    .thenBy { it.item }
            )
}
