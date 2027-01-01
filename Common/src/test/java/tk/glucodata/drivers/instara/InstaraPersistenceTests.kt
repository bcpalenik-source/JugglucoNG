package tk.glucodata.drivers.instara

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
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

    @Test
    fun publicIdFitsNativeRosterName() {
        // sensornamelen in sensoren.hpp is 16 and native compares exactly:
        // a longer id is truncated when the record is created and then never
        // found again, so every mirror write would add a duplicate record.
        val publicId = InstaraPersistence.canonicalSensorId("AB12cd34")
        assertEquals(16, publicId.length)
        // Native hands back the name without its first five characters.
        val short = InstaraPersistence.nativeShortForm(publicId)
        assertEquals(11, short.length)
        assertEquals(publicId.substring(5), short)
        assertTrue(InstaraPersistence.isNativeShortForm(short.lowercase(), publicId))
        assertFalse(InstaraPersistence.isNativeShortForm(short, "INSTA-0000000000"))
        assertEquals("", InstaraPersistence.nativeShortForm("finished"))
    }

    @Test
    fun storedAuthCodeRestoresPublicIdAfterRestart() {
        // Regression: addSensor persisted the public id where the code
        // belongs, getSensorId derived nothing from it, and the saved sensor
        // vanished from persistedSensorIds, so a restart could not reconnect.
        val context = RuntimeEnvironment.getApplication()
        InstaraPersistence.clear(context)
        try {
            InstaraPersistence.setAuthCode(context, "  AB12cd34  ")
            assertEquals(
                InstaraPersistence.canonicalSensorId("AB12cd34"),
                InstaraPersistence.getSensorId(context),
            )
            assertEquals("AB12cd34", InstaraPersistence.getAuthCode(context))
        } finally {
            InstaraPersistence.clear(context)
        }
    }
}
