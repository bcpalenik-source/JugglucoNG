package tk.glucodata.drivers.instara

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstaraPersistenceTests {

    @Test
    fun validSnIsExactlyEightAsciiAlphanumericCharacters() {
        assertTrue(InstaraPersistence.isValidSn("AB12cd34"))
        assertFalse(InstaraPersistence.isValidSn("AB12cd3"))
        assertFalse(InstaraPersistence.isValidSn("AB12cd345"))
        assertFalse(InstaraPersistence.isValidSn("AB12cd3\u044F"))
        // The public id is a digest: the authentication code itself must not
        // appear in the id shared code logs and exports.
        val publicId = InstaraPersistence.canonicalSensorId("  AB12cd34  ")
        assertTrue(InstaraPersistence.isPublicSensorId(publicId))
        assertTrue(InstaraPersistence.isPublicSensorId(publicId.lowercase()))
        assertFalse(publicId.contains("AB12", ignoreCase = true))
        assertEquals(publicId, InstaraPersistence.canonicalSensorId("ab12CD34"))
        assertEquals("", InstaraPersistence.canonicalSensorId("short"))
    }
}
