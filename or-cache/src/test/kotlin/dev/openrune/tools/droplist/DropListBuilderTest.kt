package dev.openrune.tools.droplist

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val ITEMS =
    mapOf(
        "obj.coins" to ItemInfo(995, "Coins"),
        "obj.tokens" to ItemInfo(10, "Tokens", mapOf(2 to 11, 100 to 12)),
        "obj.shark" to ItemInfo(385, "Shark"),
        "obj.cert_shark" to ItemInfo(385, "Shark (noted)"),
        "obj.apple" to ItemInfo(1955, "Apple"),
        "obj.zamorak" to ItemInfo(1, "Zamorak staff"),
        "obj.bones" to ItemInfo(526, "bones"),
        "obj.league_clue_box_elite" to ItemInfo(19361, "Clue box (elite)"),
    )

private val NPCS =
    mapOf(
        "npc.guard_low" to NpcInfo("Guard", 21),
        "npc.guard_high" to NpcInfo("Guard", 40),
        "npc.queen_crawling" to NpcInfo("Queen", 0),
        "npc.queen_flying" to NpcInfo("Queen", 333),
        "npc.queen_drone" to NpcInfo("Drone", 100),
    )

class DropListBuilderTest {
    private val builder = DropListBuilder(ITEMS::getValue, NPCS::getValue)

    private fun drops(body: String): List<DropLine> =
        builder.monster("guard", "id = \"Guard\"\nnpcs = [\"npc.guard_low\"]\n$body").drops

    private fun line(name: String, rarity: Rarity, count: String = "1"): DropLine {
        val item = ITEMS.values.first { it.name == name }
        return DropLine(item.iconItem, item.name, count, rarity)
    }

    @Test
    fun `rarity limits are inclusive`() {
        assertEquals(Rarity.Common, rarityOf(1.0 / 25))
        assertEquals(Rarity.Uncommon, rarityOf(1.0 / 26))
        assertEquals(Rarity.Uncommon, rarityOf(1.0 / 100))
        assertEquals(Rarity.Rare, rarityOf(1.0 / 101))
        assertEquals(Rarity.Rare, rarityOf(1.0 / 1000))
        assertEquals(Rarity.VeryRare, rarityOf(1.0 / 1001))
    }

    @Test
    fun `summed chances do not slip under a limit`() {
        val entry = "[[main.entries]]\nweight = 1\nobj = \"obj.coins\"\n"
        val drops = drops("[main]\ntotal = 425\n" + entry.repeat(17))

        assertEquals(listOf(line("Coins", Rarity.Common)), drops)
    }

    @Test
    fun `the total of the main table sets the chance`() {
        val drops = drops("[main]\ntotal = 2000\n[[main.entries]]\nweight = 1\nobj = \"obj.coins\"")

        assertEquals(listOf(line("Coins", Rarity.VeryRare)), drops)
    }

    @Test
    fun `equal lines merge and add their chances`() {
        val drops =
            drops(
                """
                [main]
                total = 1000
                [[main.entries]]
                weight = 30
                obj = "obj.coins"
                count = 1
                [[main.entries]]
                weight = 30
                obj = "obj.coins"
                count = 1
                """
                    .trimIndent()
            )

        assertEquals(listOf(line("Coins", Rarity.Common)), drops)
    }

    @Test
    fun `a guaranteed line swallows the same line with a chance`() {
        val drops =
            drops(
                """
                [[guaranteed]]
                obj = "obj.coins"
                [[tertiary]]
                numerator = 1
                denominator = 500
                obj = "obj.coins"
                """
                    .trimIndent()
            )

        assertEquals(listOf(line("Coins", Rarity.Always)), drops)
    }

    @Test
    fun `different counts stay apart`() {
        val drops =
            drops(
                """
                [[tertiary]]
                numerator = 1
                denominator = 10
                obj = "obj.coins"
                count = 1
                [[tertiary]]
                numerator = 1
                denominator = 10
                obj = "obj.coins"
                count = 5
                """
                    .trimIndent()
            )

        assertEquals(
            listOf(line("Coins", Rarity.Common), line("Coins", Rarity.Common, count = "5")),
            drops,
        )
    }

    @Test
    fun `a noted and a plain item with one icon stay apart`() {
        val drops =
            drops(
                """
                [[guaranteed]]
                obj = "obj.shark"
                [[guaranteed]]
                obj = "obj.cert_shark"
                """
                    .trimIndent()
            )

        assertEquals(
            listOf(line("Shark", Rarity.Always), line("Shark (noted)", Rarity.Always)),
            drops,
        )
    }

    @Test
    fun `a separate roll multiplies both chances`() {
        val drops =
            drops(
                """
                [[main.separate_rolls]]
                numerator = 1
                denominator = 9
                [[main.separate_rolls.entries]]
                weight = 1
                obj = "obj.shark"
                [[main.separate_rolls.entries]]
                weight = 9
                obj = "obj.coins"
                [[pre_roll_separate_rolls]]
                numerator = 1
                denominator = 600
                [[pre_roll_separate_rolls.entries]]
                weight = 1
                obj = "obj.apple"
                [[pre_roll_separate_rolls.entries]]
                weight = 1
                nothing = true
                [[pre_roll]]
                numerator = 1
                denominator = 2000
                obj = "obj.bones"
                """
                    .trimIndent()
            )

        assertEquals(
            listOf(
                line("Coins", Rarity.Common),
                line("Shark", Rarity.Uncommon),
                line("Apple", Rarity.VeryRare),
                line("bones", Rarity.VeryRare),
            ),
            drops,
        )
    }

    @Test
    fun `nothing and zero weight give no line`() {
        val drops =
            drops(
                """
                [main]
                [[main.entries]]
                weight = 3
                nothing = true
                [[main.entries]]
                weight = 0
                obj = "obj.shark"
                [[main.entries]]
                weight = 1
                obj = "obj.coins"
                """
                    .trimIndent()
            )

        assertEquals(listOf(line("Coins", Rarity.Common)), drops)
    }

    @Test
    fun `drops sort by rarity, name and count`() {
        val drops =
            drops(
                """
                [main]
                total = 100
                [[main.entries]]
                weight = 50
                obj = "obj.zamorak"
                [[main.entries]]
                weight = 5
                obj = "obj.bones"
                count = 10
                [[main.entries]]
                weight = 5
                obj = "obj.bones"
                count = 2
                [[main.entries]]
                weight = 5
                obj = "obj.apple"
                [[tertiary]]
                numerator = 1
                denominator = 200
                obj = "obj.apple"
                count = 3
                [[guaranteed]]
                obj = "obj.shark"
                """
                    .trimIndent()
            )

        assertEquals(
            listOf(
                line("Shark", Rarity.Always),
                line("Apple", Rarity.Common),
                line("bones", Rarity.Common, count = "2"),
                line("bones", Rarity.Common, count = "10"),
                line("Zamorak staff", Rarity.Common),
                line("Apple", Rarity.Rare, count = "3"),
            ),
            drops,
        )
    }

    @Test
    fun `counts are written as a range or a choice`() {
        val drops =
            drops(
                """
                [[guaranteed]]
                obj = "obj.apple"
                count = "400..800"
                [[guaranteed]]
                obj = "obj.bones"
                count_min = 400
                count_max = 800
                [[guaranteed]]
                obj = "obj.coins"
                count = "1;2;3"
                [[guaranteed]]
                obj = "obj.shark"
                """
                    .trimIndent()
            )

        assertEquals(
            listOf(
                line("Apple", Rarity.Always, count = "400-800"),
                line("bones", Rarity.Always, count = "400-800"),
                line("Coins", Rarity.Always, count = "1, 2 or 3"),
                line("Shark", Rarity.Always),
            ),
            drops,
        )
    }

    @Test
    fun `the highest amount picks the stack icon`() {
        fun icon(count: String) =
            drops("[[guaranteed]]\nobj = \"obj.tokens\"\ncount = \"$count\"").single().item

        assertEquals(10, icon("1"))
        assertEquals(11, icon("99"))
        assertEquals(12, icon("100"))
        assertEquals(12, icon("50..150"))
    }

    @Test
    fun `a ring of wealth pair shows only the drop without the ring`() {
        val drops =
            drops(
                """
                [[tertiary]]
                numerator = 1
                denominator = 10
                obj = "obj.shark"
                require_ring_of_wealth = true
                [[tertiary]]
                numerator = 1
                denominator = 200
                obj = "obj.shark"
                exclude_ring_of_wealth = true
                """
                    .trimIndent()
            )

        assertEquals(listOf(line("Shark", Rarity.Rare)), drops)
    }

    @Test
    fun `a ring of wealth drop without its pair fails`() {
        val entry = "[[tertiary]]\nnumerator = 1\ndenominator = 10\n"
        val shark = entry + "obj = \"obj.shark\"\nrequire_ring_of_wealth = true\n"
        val apple = entry + "obj = \"obj.apple\"\nexclude_ring_of_wealth = true\n"

        assertThrows(IllegalStateException::class.java) { drops(shark + apple) }
    }

    @Test
    fun `a brimstone key roll gives no line`() {
        val drops =
            drops(
                """
                [main]
                [[main.entries]]
                weight = 1
                obj = "obj.coins"
                brimstone_key_roll = true
                brimstone_key_roll_konar_bonus = true
                """
                    .trimIndent()
            )

        assertEquals(listOf(line("Coins", Rarity.Common)), drops)
    }

    @Test
    fun `a clue shows the box of its tier`() {
        val drops =
            drops(
                """
                [[tertiary]]
                numerator = 1
                denominator = 95
                clue = "elite"
                should_drop_brimstone_key = true
                should_drop_looting_bag = true
                require_wilderness = true
                """
                    .trimIndent()
            )

        assertEquals(
            listOf(DropLine(19361, "Clue scroll (elite)", "1", Rarity.Uncommon)),
            drops,
        )
    }

    @Test
    fun `the rare drop table has no icon`() {
        val drops = drops("[main]\n[[main.entries]]\nweight = 1\nshared = \"rareDrop\"")

        assertEquals(
            listOf(DropLine(null, "Rare drop table", "1", Rarity.Common)),
            drops,
        )
    }

    @Test
    fun `a rate that cannot be read fails`() {
        val coins = "obj = \"obj.coins\""
        val broken =
            listOf(
                "[[tertiary]]\ndenominator = 5\n$coins",
                "[[tertiary]]\nnumerator = 1\ndenominator = 0\n$coins",
                "[main]\n[[main.entries]]\n$coins",
                "[main]\ntotal = 0\n[[main.entries]]\nweight = 1\n$coins",
                "[main]\n[[main.entries]]\nweight = 0\n$coins",
            )

        for (body in broken) {
            assertThrows(IllegalStateException::class.java, { drops(body) }, body)
        }
    }

    @Test
    fun `an unknown shared table fails`() {
        assertThrows(IllegalStateException::class.java) {
            drops("[main]\n[[main.entries]]\nweight = 1\nshared = \"gemDrop\"")
        }
    }

    @Test
    fun `a quest drop fails`() {
        assertThrows(IllegalStateException::class.java) {
            drops("[[guaranteed]]\nobj = \"obj.coins\"\nquest = \"dbrow.quest\"")
        }
    }

    @Test
    fun `a monster takes every distinct name and the first level above zero`() {
        val monster =
            builder.monster(
                "queen",
                """
                id = "Queen"
                npcs = ["npc.queen_crawling", "npc.queen_flying", "npc.queen_drone"]
                """
                    .trimIndent(),
            )

        val expected = Monster("queen", "npc.queen_crawling", "Queen / Drone", 333, emptyList())
        assertEquals(expected, monster)
    }

    @Test
    fun `monsters with one name stay apart`() {
        val high = builder.monster("a_guard", "id = \"a\"\nnpcs = [\"npc.guard_high\"]")
        val low = builder.monster("b_guard", "id = \"b\"\nnpcs = [\"npc.guard_low\"]")

        assertEquals(listOf(low, high), builder.sort(listOf(high, low)))
    }

    @Test
    fun `monsters with one name and level are numbered`() {
        val second = builder.monster("b_guard", "id = \"b\"\nnpcs = [\"npc.guard_low\"]")
        val first = builder.monster("a_guard", "id = \"a\"\nnpcs = [\"npc.guard_low\"]")
        val other = builder.monster("c_guard", "id = \"c\"\nnpcs = [\"npc.guard_high\"]")

        assertEquals(
            listOf(
                first.copy(name = "Guard (variant 1)"),
                second.copy(name = "Guard (variant 2)"),
                other,
            ),
            builder.sort(listOf(other, second, first)),
        )
    }
}
