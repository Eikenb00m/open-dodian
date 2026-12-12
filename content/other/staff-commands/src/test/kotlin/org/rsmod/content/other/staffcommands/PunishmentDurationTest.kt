package org.rsmod.content.other.staffcommands

import java.time.Duration
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PunishmentDurationTest {
    @Test
    fun `single units parse`() {
        assertEquals(Duration.ofSeconds(45), PunishmentDuration.parse("45s"))
        assertEquals(Duration.ofMinutes(30), PunishmentDuration.parse("30m"))
        assertEquals(Duration.ofHours(2), PunishmentDuration.parse("2h"))
        assertEquals(Duration.ofDays(7), PunishmentDuration.parse("7d"))
        assertEquals(Duration.ofDays(14), PunishmentDuration.parse("2w"))
    }

    @Test
    fun `units can be combined and are case insensitive`() {
        assertEquals(Duration.ofHours(36), PunishmentDuration.parse("1d12h"))
        assertEquals(Duration.ofMinutes(90), PunishmentDuration.parse("1H30M"))
    }

    @Test
    fun `a bare number counts as minutes`() {
        assertEquals(Duration.ofMinutes(15), PunishmentDuration.parse("15"))
    }

    @Test
    fun `permanent keywords give the permanent duration`() {
        for (word in listOf("perm", "permanent", "forever", "PERM")) {
            val duration = PunishmentDuration.parse(word)
            assertEquals(PunishmentDuration.PERMANENT, duration)
            assertTrue(PunishmentDuration.isPermanent(duration!!))
        }
    }

    @Test
    fun `huge durations are capped at permanent`() {
        assertEquals(PunishmentDuration.PERMANENT, PunishmentDuration.parse("999999d"))
    }

    @Test
    fun `zero negative and malformed input is rejected`() {
        for (text in listOf("", "0", "0m", "-5", "m", "5x", "1d 2h", "abc", "1d2", "h1")) {
            assertNull(PunishmentDuration.parse(text), "'$text' should be invalid")
        }
    }

    @Test
    fun `overflowing amounts are rejected instead of throwing`() {
        assertNull(PunishmentDuration.parse("9223372036854775807w"))
        assertNull(PunishmentDuration.parse("9223372036854775807"))
    }

    @Test
    fun `short durations are not permanent`() {
        assertFalse(PunishmentDuration.isPermanent(Duration.ofDays(365)))
    }

    @Test
    fun `durations are described for staff`() {
        assertEquals("permanently", PunishmentDuration.describe(PunishmentDuration.PERMANENT))
        assertEquals("for 1d 12h", PunishmentDuration.describe(Duration.ofHours(36)))
        assertEquals("for 30m", PunishmentDuration.describe(Duration.ofMinutes(30)))
    }
}
