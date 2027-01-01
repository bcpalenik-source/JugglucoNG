package tk.glucodata.drivers.instara

import android.content.Context
import tk.glucodata.Applic
import tk.glucodata.SuperGattCallback
import tk.glucodata.drivers.ManagedSensorIdentityAdapter
import tk.glucodata.drivers.ManagedSensorUiFamily

object InstaraIdentityAdapter : ManagedSensorIdentityAdapter {

    override val uiFamily: ManagedSensorUiFamily = ManagedSensorUiFamily.INSTARA

    private fun owned(sensorId: String?): Boolean {
        val normalized = sensorId?.trim().takeIf { !it.isNullOrEmpty() } ?: return false
        val stored = Applic.app?.let { InstaraPersistence.getSensorId(it) }.orEmpty()
        // Native also hands back the shortened roster name; unclaimed, it
        // would be built into a generic callback of its own.
        return stored.equals(normalized, ignoreCase = true) ||
            InstaraPersistence.isNativeShortForm(normalized, stored)
    }

    override fun matchesCallbackId(callbackId: String?, sensorId: String): Boolean =
        callbackId?.trim()?.equals(sensorId.trim(), ignoreCase = true) == true ||
            InstaraPersistence.isNativeShortForm(callbackId, sensorId) ||
            InstaraPersistence.isNativeShortForm(sensorId, callbackId)

    override fun resolveCanonicalSensorId(sensorId: String?): String? =
        sensorId?.trim()?.let { id ->
            when {
                InstaraPersistence.isPublicSensorId(id) -> id.uppercase()
                // Only the stored sensor's own shortened native name resolves;
                // the bare shape alone is not evidence of an Instara sensor.
                owned(id) -> Applic.app?.let { InstaraPersistence.getSensorId(it) }
                    ?.takeIf { it.isNotBlank() }
                // A bare 8-character string is not evidence of an Instara sensor:
                // other sensors' ids can have that shape, and claiming one would
                // rename it to a digest nothing else recognises. Only the stored
                // sensor's own code canonicalizes, for records saved before the
                // public id existed.
                isStoredCode(id) -> InstaraPersistence.canonicalSensorId(id)
                else -> null
            }
        }

    private fun isStoredCode(id: String): Boolean {
        if (!InstaraPersistence.isValidSn(id)) return false
        val stored = Applic.app?.let { InstaraPersistence.getAuthCode(it) }.orEmpty()
        return stored.isNotBlank() && stored.equals(id, ignoreCase = true)
    }

    override fun hasPersistedManagedRecord(sensorId: String?): Boolean = owned(sensorId)

    override fun persistedSensorIds(context: Context): List<String> =
        InstaraPersistence.getSensorId(context).let { if (it.isBlank()) emptyList() else listOf(it) }

    override fun resolveCallbackDataptr(sensorId: String?): Long? = if (owned(sensorId)) 0L else null

    override fun createManagedCallback(
        context: Context,
        sensorId: String,
        dataptr: Long,
    ): SuperGattCallback? {
        if (!owned(sensorId)) return null
        // The callback always carries the full public id, even when it was
        // asked for by the shortened native name.
        val publicId = InstaraPersistence.getSensorId(context)
        if (publicId.isBlank()) return null
        return InstaraBleManager(publicId, 0L, InstaraPersistence.getAuthCode(context)).also {
            it.mActiveDeviceAddress = InstaraPersistence.getLastBtAddress(context)
                .takeIf { address -> address.isNotBlank() }
        }
    }

    override fun removePersistedSensor(context: Context, sensorId: String?) {
        val stored = InstaraPersistence.getSensorId(context)
        if (stored.isNotBlank() &&
            (stored.equals(sensorId?.trim(), ignoreCase = true) ||
                InstaraPersistence.isNativeShortForm(sensorId, stored))
        ) {
            InstaraPersistence.clear(context)
        }
    }

    override fun isExternallyManagedBleSensor(sensorId: String?): Boolean = owned(sensorId)

    override fun usesNativeDirectStreamShell(sensorId: String?): Boolean = owned(sensorId)

    override fun hasNativeSensorBacking(sensorId: String?): Boolean? = if (owned(sensorId)) false else null

    override fun shouldUseNativeHistorySync(sensorId: String?): Boolean? = if (owned(sensorId)) false else null
}
