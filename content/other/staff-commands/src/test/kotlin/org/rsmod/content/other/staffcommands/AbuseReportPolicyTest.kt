package org.rsmod.content.other.staffcommands

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AbuseReportPolicyTest {
    @Test
    fun `names are cleaned of spaces and underscores`() {
        assertEquals("Big Bob", AbuseReportPolicy.cleanName("  Big_Bob "))
        assertEquals("Big Bob", AbuseReportPolicy.cleanName("Big\u00A0\u00A0Bob"))
        assertEquals("Zezima", AbuseReportPolicy.cleanName("Zezima"))
    }

    @Test
    fun `impossible names are rejected`() {
        assertNull(AbuseReportPolicy.cleanName(""))
        assertNull(AbuseReportPolicy.cleanName("   "))
        assertNull(AbuseReportPolicy.cleanName("ThirteenChars1"))
        assertNull(AbuseReportPolicy.cleanName("bob<col=ff0000>"))
        assertNull(AbuseReportPolicy.cleanName("bob'; drop"))
    }

    @Test
    fun `only the rules the interface offers are accepted`() {
        assertTrue(AbuseReportPolicy.isKnownRule(16))
        assertTrue(AbuseReportPolicy.isKnownRule(4))
        assertFalse(AbuseReportPolicy.isKnownRule(0))
        assertFalse(AbuseReportPolicy.isKnownRule(3))
        assertFalse(AbuseReportPolicy.isKnownRule(10))
        assertFalse(AbuseReportPolicy.isKnownRule(-1))
        assertFalse(AbuseReportPolicy.isKnownRule(255))
    }

    @Test
    fun `a reporter has to wait out the cooldown`() {
        val policy = AbuseReportPolicy(cooldownMillis = 10_000L)
        assertEquals(0L, policy.cooldownRemaining(1, 1_000L))
        policy.markReported(1, 1_000L)
        assertEquals(6_000L, policy.cooldownRemaining(1, 5_000L))
        assertEquals(0L, policy.cooldownRemaining(1, 11_000L))
        assertEquals(0L, policy.cooldownRemaining(2, 5_000L))
    }
}
