package com.aoooa.adb

import com.aoooa.adb.util.SemanticVersion
import com.aoooa.adb.util.UpdatePolicy
import org.junit.Assert.*
import org.junit.Test

class SemanticVersionTest {
    @Test fun specOrder() {
        val ids = listOf("alpha", "alpha.1", "alpha.beta", "beta", "beta.2", "beta.10", "rc.1")
        val versions = ids.map { "2.10.0-$it" } + "2.10.0"
        for ((a, b) in versions.zipWithNext()) {
            assertTrue(UpdatePolicy.compareVersions(a, b) < 0)
            assertTrue(UpdatePolicy.compareVersions(b, a) > 0)
        }
    }
    @Test fun metadataAndLegacy() {
        assertEquals(0, UpdatePolicy.compareVersions(" v2.10.0+001 ", "V2.10.0+other"))
        assertEquals(0, UpdatePolicy.compareVersions("2.8", "2.8.0"))
        assertTrue(UpdatePolicy.compareVersions("2.999999999999999.0", "2.10.0") > 0)
    }
    @Test fun invalidNeverTriggers() {
        for (v in listOf("", "v", "vV2.9.9", "1.2.3.4", "01.0.0", "1.0.0-01", "1.0.0-a..b", "1.2.3+", "1.0.0+aa+b")) {
            assertNull(SemanticVersion.parse(v))
            assertFalse(UpdatePolicy.shouldTriggerUpdate(v, "1.0.0", "a", "b"))
        }
    }
    @Test fun releaseReplacesCandidateButNotViceVersa() {
        assertTrue(UpdatePolicy.shouldTriggerUpdate("v2.10.0", "2.10.0-rc.1", null, null))
        assertFalse(UpdatePolicy.shouldTriggerUpdate("2.10.0-beta.2", "2.10.0", "a", "b"))
        assertTrue(UpdatePolicy.shouldTriggerUpdate("2.10.0+2", "2.10.0+1", "a", "b"))
    }
}
