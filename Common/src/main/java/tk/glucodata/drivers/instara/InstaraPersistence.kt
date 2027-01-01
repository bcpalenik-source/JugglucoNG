package tk.glucodata.drivers.instara

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest

object InstaraPersistence {

    /** Excluded from settings export and import (SettingsExporter.DEVICE_LOCAL_PREFERENCES). */
    const val PREFS_NAME = "tk.glucodata_instara_prefs"
    private const val KEY_SN = "instara_sn"
    private const val KEY_BT_ADDRESS = "instara_bt_address"
    private const val KEY_SENSOR_START_MS = "instara_sensor_start_ms"
    private const val KEY_LAST_SEQUENCE_ID_PREFIX = "instara_last_sequence_id_"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isValidSn(sn: String?): Boolean {
        val trimmed = sn?.trim().orEmpty()
        return trimmed.length == 8 && trimmed.all { it in '0'..'9' || it in 'a'..'z' || it in 'A'..'Z' }
    }

    /**
     * Public sensor id. The 8-character code is the authentication key the sensor
     * checks, so it must never become the SerialNumber shared code logs and
     * exports; only this one-way digest leaves the driver.
     *
     * Sixteen characters exactly: the native roster name holds 16
     * (sensornamelen in sensoren.hpp) and compares exactly, so a longer id is
     * truncated on creation and never found again, duplicating the record on
     * every mirror write.
     */
    fun canonicalSensorId(sn: String?): String {
        val code = sn?.trim().orEmpty()
        if (!isValidSn(code)) return ""
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(code.uppercase().toByteArray(Charsets.US_ASCII))
        return "INSTA-" + digest.take(5).joinToString("") { "%02X".format(it) }
    }

    fun isPublicSensorId(sensorId: String?): Boolean =
        // Ids are compared case-insensitively everywhere else, and records can
        // carry a lowercased copy; canonical form is uppercase.
        sensorId?.trim()?.matches(Regex("INSTA-[0-9A-F]{10}", RegexOption.IGNORE_CASE)) == true

    /**
     * The shortened name native hands back for this id: shortsensorname_chars
     * drops the first five characters of a non-"X-" name, leaving 11.
     */
    fun nativeShortForm(sensorId: String?): String {
        val id = sensorId?.trim().orEmpty()
        return if (isPublicSensorId(id)) id.substring(5).uppercase() else ""
    }

    fun isNativeShortForm(candidate: String?, sensorId: String?): Boolean {
        val short = nativeShortForm(sensorId)
        return short.isNotEmpty() && candidate?.trim()?.equals(short, ignoreCase = true) == true
    }

    /** Public id of the stored sensor, or "" when none is stored. */
    fun getSensorId(context: Context): String = canonicalSensorId(getAuthCode(context))

    /**
     * The private authentication code, in driver-only preferences. This is
     * what must be persisted for a restart to reconnect: storing the public
     * id here instead leaves getSensorId unable to derive anything from it.
     * It must never be logged, exported or used as the SerialNumber.
     */
    fun getAuthCode(context: Context): String = prefs(context).getString(KEY_SN, "") ?: ""

    fun setAuthCode(context: Context, sn: String) {
        prefs(context).edit().putString(KEY_SN, sn.trim()).apply()
    }

    fun getLastBtAddress(context: Context): String = prefs(context).getString(KEY_BT_ADDRESS, "") ?: ""

    fun setLastBtAddress(context: Context, address: String) {
        prefs(context).edit().putString(KEY_BT_ADDRESS, address).apply()
    }

    fun getSensorStartMs(context: Context): Long = prefs(context).getLong(KEY_SENSOR_START_MS, 0L)

    fun setSensorStartMs(context: Context, startMs: Long) {
        prefs(context).edit().putLong(KEY_SENSOR_START_MS, startMs).apply()
    }

    /** Cursor is per sensor id: replacing a sensor can never inherit another sensor's history. */
    private fun sequenceKey(sensorId: String): String =
        KEY_LAST_SEQUENCE_ID_PREFIX + sensorId.trim().lowercase()

    fun getLastSequenceId(context: Context, sensorId: String): Int =
        prefs(context).getInt(sequenceKey(sensorId), 0)

    fun setLastSequenceId(context: Context, sensorId: String, sequenceId: Int) {
        // commit(), not apply(): the batch is already stored, and losing this write on process
        // death would replay committed records from an older position.
        prefs(context).edit().putInt(sequenceKey(sensorId), sequenceId).commit()
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
