package com.infer.adguardhome

import com.infer.adguardhome.core.updater.VersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun `normalizes v prefix and prerelease suffixes`() {
        assertEquals("1.0.5", VersionComparator.normalize("v1.0.5"))
        assertEquals("2.1.0", VersionComparator.normalize("V2.1.0-beta1"))
    }

    @Test
    fun `compares semantic versions accurately`() {
        assertTrue(VersionComparator.isNewer("v1.0.5", "1.0.4"))
        assertTrue(VersionComparator.isNewer("1.1.0", "1.0.9"))
        assertTrue(VersionComparator.isNewer("2.0.0", "1.9.9"))
        assertFalse(VersionComparator.isNewer("v1.0.4", "1.0.4"))
        assertFalse(VersionComparator.isNewer("1.0.3", "1.0.4"))
        assertFalse(VersionComparator.isNewer("0.9.9", "1.0.0"))
    }
}
