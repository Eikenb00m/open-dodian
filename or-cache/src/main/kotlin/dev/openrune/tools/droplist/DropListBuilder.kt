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

/** [stackIcons] holds, by the amount it starts at, each icon that replaces [iconItem]. */
internal data class ItemInfo(
    val iconItem: Int,
    val name: String,
    val stackIcons: Map<Int, Int> = emptyMap(),
)

internal data class NpcInfo(val name: String, val level: Int?)

internal data class DropLine(
    val item: Int?,
    val name: String,
    val count: String,
    val rarity: Rarity,
)

internal data class Monster(
    val key: String,
    val npc: String,
    val name: String,
    val level: Int?,
    val drops: List<DropLine>,
)

private const val TOLERANCE = 1e-12

private val NUMBER = Regex("[0-9]+")

private val BRIMSTONE_KEYS = setOf("brimstone_key_roll", "brimstone_key_roll_konar_bonus")

private val TABLE_KEYS =
    setOf(
        "id",
        "npcs",
        "guaranteed",
        "pre_roll",
        "pre_roll_separate_rolls",
        "main",
        "tertiary",
        "notes",
    )

private val MAIN_KEYS = setOf("total", "name", "entries", "separate_rolls")

private val SEPARATE_ROLL_KEYS = setOf("numerator", "denominator", "boosted", "entries")

private val ITEM_KEYS =
    setOf(
        "obj",
        "clue",
        "count",
        "count_min",
        "count_max",
        "should_drop_looting_bag",
        "should_drop_brimstone_key",
        "quest",
        "quest_mode",
        "broadcast",
    )

private val WEIGHTED_ENTRY_KEYS = ITEM_KEYS + setOf("weight", "boosted", "shared", "nothing")

private val CHANCE_ENTRY_KEYS =
    ITEM_KEYS +
        setOf(
            "numerator",
            "denominator",
            "boosted",
            "require_ring_of_wealth",
            "exclude_ring_of_wealth",
            "require_wilderness",
        )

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
    val chance: Double?,
)

internal class DropListBuilder(
    private val item: (String) -> ItemInfo,
    private val npc: (String) -> NpcInfo,
) {
    private val mapper = ObjectMapper(TomlFactory())

    fun monster(key: String, toml: String): Monster {
        val table = mapper.readTree(toml)
        checkFields(table)
        val symbols = table.path("npcs").map { it.asText() }
        check(symbols.isNotEmpty()) { "Drop table '$key' names no npc." }
        val npcs = symbols.map(npc)
        return Monster(
            key = key,
            npc = symbols.first(),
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

    private fun checkFields(table: JsonNode) {
        checkKeys(table, TABLE_KEYS, "the table")
        table.path("guaranteed").forEach { checkKeys(it, ITEM_KEYS, "guaranteed") }
        for (section in listOf("pre_roll", "tertiary")) {
            table.path(section).forEach { checkKeys(it, CHANCE_ENTRY_KEYS, section) }
        }
        checkSeparateRolls(table.path("pre_roll_separate_rolls"), "pre_roll_separate_rolls")

        val main = table.path("main")
        checkKeys(main, MAIN_KEYS, "main")
        main.path("entries").forEach { checkKeys(it, WEIGHTED_ENTRY_KEYS, "main.entries") }
        checkSeparateRolls(main.path("separate_rolls"), "main.separate_rolls")
        checkRingPairs(table.path("pre_roll") + table.path("tertiary"))
    }

    /** Ring of wealth drops come in pairs, and the list shows the one without the ring. */
    private fun checkRingPairs(entries: List<JsonNode>) {
        val (withRing, others) =
            entries.partition { it.path("require_ring_of_wealth").asBoolean() }
        val withoutRing =
            others
                .filter { it.path("exclude_ring_of_wealth").asBoolean() }
                .map { it.get("obj") to it.get("clue") }
        for (entry in withRing) {
            check((entry.get("obj") to entry.get("clue")) in withoutRing) {
                "This drop needs a ring of wealth and has no version without one: $entry"
            }
        }
    }

    private fun checkSeparateRolls(rolls: JsonNode, section: String) {
        for (roll in rolls) {
            checkKeys(roll, SEPARATE_ROLL_KEYS, section)
            roll.path("entries").forEach {
                checkKeys(it, WEIGHTED_ENTRY_KEYS, "$section.entries")
            }
        }
    }

    /** The Brimstone flags pass anywhere: the server hoists them from below any header. */
    private fun checkKeys(node: JsonNode, known: Set<String>, where: String) {
        for (field in node.fieldNames()) {
            check(field in known || field in BRIMSTONE_KEYS) { "Unknown field '$field' in $where." }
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
    }

    private fun MutableList<Roll>.addWeighted(entry: JsonNode, total: Int, rollChance: Double) {
        val weight = weightOf(entry)
        if (weight > 0) {
            addRoll(entry, rollChance * weight / total)
        }
    }

    private fun MutableList<Roll>.addRoll(entry: JsonNode, chance: Double?) {
        val needsRing = entry.path("require_ring_of_wealth").asBoolean()
        if (needsRing || entry.path("nothing").asBoolean()) {
            return
        }
        check(!entry.has("quest")) { "Quest drops have no list text yet: $entry" }
        val shared = entry.path("shared")
        if (!shared.isMissingNode) {
            check(shared.asText() == "rareDrop") { "Unknown shared table '${shared.asText()}'." }
            add(Roll(null, "Rare drop table", "1", chance))
            return
        }

        val tier = entry.path("clue")
        if (!tier.isMissingNode) {
            val box = checkNotNull(CLUE_BOXES[tier.asText()]) { "Unknown clue '${tier.asText()}'." }
            val name = "Clue scroll (${tier.asText()})"
            add(Roll(item(box).iconItem, name, countOf(entry), chance))
            return
        }

        val obj = checkNotNull(entry.get("obj")) { "Drop entry names no item: $entry" }
        val info = item(obj.asText())
        val count = countOf(entry)
        add(Roll(iconOf(info, count), info.name, count, chance))
    }

    /** The highest amount the drop can give decides. */
    private fun iconOf(info: ItemInfo, count: String): Int {
        val highest = NUMBER.findAll(count).maxOf { it.value.toInt() }
        val reached = info.stackIcons.keys.filter { it <= highest }.maxOrNull()
        return info.stackIcons[reached] ?: info.iconItem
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
            .groupBy { listOf(it.item, it.name, it.count) }
            .values
            .map { same ->
                val first = same.first()
                val rarity =
                    if (same.any { it.chance == null }) {
                        Rarity.Always
                    } else {
                        rarityOf(same.sumOf { it.chance ?: 0.0 })
                    }
                DropLine(first.item, first.name, first.count, rarity)
            }
            .sortedWith(
                compareBy<DropLine> { it.rarity }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                    .thenBy { it.count.takeWhile(Char::isDigit).toIntOrNull() }
                    .thenBy { it.count }
                    .thenBy { it.item }
            )
}
