package tk.glucodata

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tk.glucodata.drivers.ManagedSensorIdentityRegistry
import tk.glucodata.drivers.ManagedSensorUiFamily
import tk.glucodata.drivers.instara.InstaraIdentityAdapter
import tk.glucodata.drivers.instara.InstaraPersistence

class InstaraWiringTests {

    @Test
    fun familyCodeIsNineAndRoundTrips() {
        assertEquals(10, ManagedSensorUiFamily.INSTARA.nativeCode)
        assertEquals(ManagedSensorUiFamily.INSTARA, ManagedSensorUiFamily.fromNativeCode(10))
    }

    @Test
    fun kindAndSourceMappings() {
        assertEquals(
            SensorSourceResolver.SENSOR_KIND_INSTARA,
            SensorSourceResolver.kindForManagedFamily(ManagedSensorUiFamily.INSTARA),
        )
        assertEquals(
            "Instara",
            SensorSourceResolver.xdripSourceInfoForKind(SensorSourceResolver.SENSOR_KIND_INSTARA, false),
        )
    }

    @Test
    fun vendorAndTypeNameMappings() {
        assertEquals(SensorVendor.INSTARA, SensorVendor.fromManagedFamily(ManagedSensorUiFamily.INSTARA))
        assertEquals(SensorTypeName.INSTARA_G1, SensorTypeName.fromManagedFamily(ManagedSensorUiFamily.INSTARA))
    }

    @Test
    fun adapterDoesNotClaimBareEightCharacterIds() {
        // Any 8-character alphanumeric id matches the Instara code shape; only
        // the public INSTA- id (or the stored sensor's own code) is ours.
        assertNull(InstaraIdentityAdapter.resolveCanonicalSensorId("finished"))
        val publicId = InstaraPersistence.canonicalSensorId("AB12cd34")
        assertEquals(publicId, InstaraIdentityAdapter.resolveCanonicalSensorId(publicId.lowercase()))
        // The shortened native name alone, with no stored sensor behind it,
        // is not claimed either.
        assertNull(
            InstaraIdentityAdapter.resolveCanonicalSensorId(
                InstaraPersistence.nativeShortForm(publicId),
            ),
        )
    }

    @Test
    fun identityRegistryIncludesInstaraAdapter() {
        assertTrue(ManagedSensorIdentityRegistry.all.any { it.uiFamily == ManagedSensorUiFamily.INSTARA })
    }
}
