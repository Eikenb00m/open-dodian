package org.rsmod.content.other.staffcommands

import dev.or2.central.account.Rights
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.rsmod.api.cheat.CheatHandlerBuilder
import org.rsmod.game.entity.Player
import org.rsmod.game.staff.AccountRank

class RankChecksTest {
    private fun player(rights: Rights = Rights.NONE, dev: Boolean = false) =
        Player().apply {
            modLevel = rights
            this.dev = dev
        }

    @Test
    fun `a normal player has no staff access`() {
        val p = player()
        assertFalse(p.hasRights(Rights.MOD))
        assertFalse(p.hasRights(Rights.ADMINISTRATOR))
        assertFalse(p.dev)
    }

    @Test
    fun `mod passes mod checks but not admin checks`() {
        val p = player(Rights.MOD)
        assertTrue(p.hasRights(Rights.MOD))
        assertFalse(p.hasRights(Rights.ADMINISTRATOR))
    }

    @Test
    fun `admin passes mod and admin checks but is not dev`() {
        val p = player(Rights.ADMINISTRATOR)
        assertTrue(p.hasRights(Rights.MOD))
        assertTrue(p.hasRights(Rights.ADMINISTRATOR))
        assertFalse(CheatHandlerBuilder.isAllowed(p, null, requiresDev = true))
    }

    @Test
    fun `dev passes every rights check even without a modLevel`() {
        val p = player(Rights.NONE, dev = true)
        assertTrue(p.hasRights(Rights.MOD))
        assertTrue(p.hasRights(Rights.ADMINISTRATOR))
        assertTrue(CheatHandlerBuilder.isAllowed(p, null, requiresDev = true))
    }

    @Test
    fun `commands without a requirement are open to everyone`() {
        assertTrue(CheatHandlerBuilder.isAllowed(player(), null, requiresDev = false))
    }

    @Test
    fun `a rights requirement blocks lower ranks`() {
        assertFalse(CheatHandlerBuilder.isAllowed(player(), Rights.MOD, false))
        assertFalse(CheatHandlerBuilder.isAllowed(player(Rights.MOD), Rights.ADMINISTRATOR, false))
        assertTrue(CheatHandlerBuilder.isAllowed(player(Rights.MOD), Rights.MOD, false))
    }

    @Test
    fun `only commands above the normal player are audited`() {
        assertFalse(CheatHandlerBuilder.isStaffCommand(null, false))
        assertFalse(CheatHandlerBuilder.isStaffCommand(Rights.NONE, false))
        assertTrue(CheatHandlerBuilder.isStaffCommand(Rights.MOD, false))
        assertTrue(CheatHandlerBuilder.isStaffCommand(Rights.ADMINISTRATOR, false))
        assertTrue(CheatHandlerBuilder.isStaffCommand(null, true))
    }

    @Test
    fun `staff only act on players of a lower rank unless they are dev`() {
        val mod = player(Rights.MOD)
        val otherMod = player(Rights.MOD)
        val admin = player(Rights.ADMINISTRATOR)
        val dev = player(Rights.ADMINISTRATOR, dev = true)
        assertTrue(mod.outranks(player()))
        assertFalse(mod.outranks(otherMod))
        assertFalse(mod.outranks(admin))
        assertTrue(admin.outranks(mod))
        assertFalse(admin.outranks(dev))
        assertTrue(dev.outranks(admin))
    }

    @Test
    fun `rank names parse and map to the rights column`() {
        assertEquals(AccountRank.DEV, AccountRank.parse("DEV"))
        assertEquals(AccountRank.MOD, AccountRank.parse(" mod "))
        assertEquals(null, AccountRank.parse("owner"))
        assertEquals("", AccountRank.NORMAL.rightsColumn)
        assertEquals("MOD", AccountRank.MOD.rightsColumn)
        assertEquals("ADMINISTRATOR", AccountRank.ADMIN.rightsColumn)
        assertEquals("ADMINISTRATOR,DEV", AccountRank.DEV.rightsColumn)
    }

    @Test
    fun `the rights column round trips and the library still reads dev as admin`() {
        for (rank in AccountRank.entries) {
            assertEquals(rank, AccountRank.fromRightsColumn(rank.rightsColumn))
            assertEquals(rank.rights, Rights.fromRightsColumn(rank.rightsColumn))
        }
        assertFalse(AccountRank.hasDevToken(null))
        assertFalse(AccountRank.hasDevToken("ADMINISTRATOR"))
        assertTrue(AccountRank.hasDevToken("administrator, dev"))
    }

    @Test
    fun `muting is based on the stored expiry`() {
        val p = player()
        assertFalse(p.isMuted(nowMillis = 1_000))
        p.mutedUntilMillis = 5_000
        assertTrue(p.isMuted(nowMillis = 1_000))
        assertFalse(p.isMuted(nowMillis = 5_000))
        assertFalse(p.isMuted(nowMillis = 9_000))
    }
}
