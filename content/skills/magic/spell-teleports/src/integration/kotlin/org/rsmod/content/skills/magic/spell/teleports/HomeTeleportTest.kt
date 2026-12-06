package org.rsmod.content.skills.magic.spell.teleports

import com.google.inject.AbstractModule
import com.google.inject.Singleton
import com.google.inject.multibindings.Multibinder
import dev.openrune.ServerCacheManager
import dev.openrune.types.util.UncheckedType
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.combat.commons.magic.SpellQuestRequirement
import org.rsmod.api.spells.MagicSpellModule
import org.rsmod.api.spells.runes.combo.ComboRuneRepository
import org.rsmod.api.spells.runes.combo.ComboRuneScript
import org.rsmod.api.spells.runes.compact.CompactRuneRepository
import org.rsmod.api.spells.runes.compact.CompactRuneScript
import org.rsmod.api.spells.runes.fake.FakeRuneRepository
import org.rsmod.api.spells.runes.fake.FakeRuneScript
import org.rsmod.api.spells.runes.staves.StaffSubstituteRepository
import org.rsmod.api.spells.runes.staves.StaffSubstituteScript
import org.rsmod.api.spells.runes.subs.RuneSubstituteRepository
import org.rsmod.api.spells.runes.subs.RuneSubstituteScript
import org.rsmod.api.spells.runes.unlimited.UnlimitedRuneRepository
import org.rsmod.api.spells.runes.unlimited.UnlimitedRuneScript
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.map.CoordGrid

@OptIn(UncheckedType::class)
@Execution(ExecutionMode.SAME_THREAD)
class HomeTeleportTest {
    @Test
    fun GameTestState.`home teleport lands at home like any other teleport`() =
        runHomeTest {
            prepare()
            castHome()
            advance(ticks = LANDED_TICKS)

            assertTrue(player.coords.chebyshevDistance(HOME) <= 1, "${player.coords}")
        }

    @Test
    fun GameTestState.`home teleport has no cooldown`() =
        runHomeTest {
            prepare()
            castHome()
            advance(ticks = LANDED_TICKS)
            player.teleport(START)
            advance(ticks = LANDED_TICKS)

            castHome()
            advance(ticks = LANDED_TICKS)

            assertTrue(player.coords.chebyshevDistance(HOME) <= 1, "${player.coords}")
        }

    private fun GameTestState.runHomeTest(body: GameTestScope.() -> Unit) =
        runInjectedGameTest(
            SpellTeleportScript::class,
            HomeTeleportTestModule(),
            SpellTeleportScript::class,
            ComboRuneScript::class,
            CompactRuneScript::class,
            FakeRuneScript::class,
            StaffSubstituteScript::class,
            RuneSubstituteScript::class,
            UnlimitedRuneScript::class,
        ) {
            body()
        }

    private fun GameTestScope.prepare() {
        allocZoneCollision(START)
        for (dx in -1..1) for (dz in -1..1) allocZoneCollision(HOME.translate(dx, dz))
        player.teleport(START)
        player.ifOpenOverlay("interface.magic_spellbook", "component.toplevel_osrs_stretch:side6")
        advance(ticks = 10)
    }

    private fun GameTestScope.castHome() {
        player.ifButton(
            ServerCacheManager.fromComponent("component.magic_spellbook:teleport_home_standard")
        )
    }

    private class HomeTeleportTestModule : AbstractModule() {
        override fun configure() {
            install(MagicSpellModule())
            Multibinder.newSetBinder(binder(), SpellQuestRequirement::class.java)
            for (repository in RUNE_REPOSITORIES) {
                bind(repository).`in`(Singleton::class.java)
            }
        }
    }

    private companion object {
        val START = CoordGrid(0, 50, 50, 10, 10)
        val HOME = CoordGrid(3221, 3218, 0)
        const val LANDED_TICKS = 8
        val RUNE_REPOSITORIES =
            listOf(
                ComboRuneRepository::class.java,
                CompactRuneRepository::class.java,
                FakeRuneRepository::class.java,
                RuneSubstituteRepository::class.java,
                StaffSubstituteRepository::class.java,
                UnlimitedRuneRepository::class.java,
            )
    }
}
