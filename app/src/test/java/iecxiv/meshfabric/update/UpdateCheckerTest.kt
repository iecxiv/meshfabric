package iecxiv.meshfabric.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun versionCodeMatchesBuildScheme() {
        assertEquals(10501, UpdateChecker.versionCodeOf("1.5.1"))
        assertEquals(10501, UpdateChecker.versionCodeOf("v1.5.1"))
        assertEquals(20000, UpdateChecker.versionCodeOf("2.0.0"))
    }

    @Test
    fun invalidTagsAreRejected() {
        assertNull(UpdateChecker.versionCodeOf("nightly"))
        assertNull(UpdateChecker.versionCodeOf(""))
    }
}
