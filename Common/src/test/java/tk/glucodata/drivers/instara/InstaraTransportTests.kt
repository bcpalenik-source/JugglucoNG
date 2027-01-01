package tk.glucodata.drivers.instara

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Source-shape checks, in the spirit of the repository's ConnectModeLeverTests: these two
 * transport rules are otherwise only observable on a real GATT link.
 */
class InstaraTransportTests {

    private val source: String by lazy {
        val relative = "src/main/java/tk/glucodata/drivers/instara/InstaraBleManager.kt"
        val candidates = listOf(
            File("Common", relative),
            File(relative),
            File("../Common", relative),
        )
        candidates.firstOrNull { it.isFile }?.readText()
            ?: error("InstaraBleManager.kt not found in ${candidates.map { it.path }}")
    }

    @Test
    fun connectDoesNotCoalesceOnAKnownDeviceAddress() {
        val body = source.substringAfter("override fun connectDevice")
            .substringBefore("override fun onConnectionStateChange")
        assertFalse(
            "mActiveBluetoothDevice survives disconnect; coalescing on it blocks every reconnect",
            body.contains("mActiveBluetoothDevice != null"),
        )
    }

    @Test
    fun wizardNeverLogsTheSensorAuthenticationCode() {
        val wizard = File("src/mobile/java/tk/glucodata/ui/setup/InstaraSetupWizard.kt").let {
            if (it.isFile) it else File("../Common/src/mobile/java/tk/glucodata/ui/setup/InstaraSetupWizard.kt")
        }
        assertFalse(
            "the SN is a sensor key and must not enter the log ring",
            wizard.readText().contains("setup \$code"),
        )
    }

    @Test
    fun staleDisconnectClearsTheGattReferenceSoResumeCanConnect() {
        val body = source.substringAfter("if (!acceptConnectionAttemptCallback")
            .substringBefore("super.onConnectionStateChange")
        assertTrue(body.contains("mBluetoothGatt = null"))
    }

    @Test
    fun historyCursorIsStoredOnlyAfterBlockingWriteSucceeds() {
        val body = source.substringAfter("override fun history(").substringBefore("private fun mirror(")
        assertTrue(body.contains("storeSensorHistoryBatchBlocking"))
        val stored = body.indexOf("storeSensorHistoryBatchBlocking")
        val cursor = body.indexOf("setLastSequenceId")
        assertTrue("cursor must be saved after the blocking write", cursor > stored)
    }

    @Test
    fun wearHistoryDoesNotDependOnThePhoneOnlyRoomBridge() {
        val body = source.substringAfter("override fun history(").substringBefore("private fun mirror(")
        assertTrue(body.contains("Applic.isWearable"))
        assertTrue(
            "the watch may advance the cursor from the native mirror; the phone may not",
            body.contains("stored || (Applic.isWearable && mirrored > 0)"),
        )
    }

    @Test
    fun authenticationGetsItsOwnDeadlineAfterNotificationsGoLive() {
        // One 30 s deadline armed at connect let slow discovery/subscribe eat the
        // whole budget, disconnecting before handshake + SN authentication finished.
        val descriptor = source.substringAfter("override fun onDescriptorWrite")
            .substringBefore("override fun onCharacteristicWrite")
        assertTrue(
            "auth phase must re-arm the deadline once notifications are live",
            descriptor.contains("armSetupDeadline(AUTH_TIMEOUT_MS)"),
        )
        assertTrue(source.contains("AUTH_TIMEOUT_MS = 60_000L"))
        val connected = source.substringAfter("BluetoothProfile.STATE_CONNECTED ->")
            .substringBefore("BluetoothProfile.STATE_DISCONNECTED ->")
        assertTrue(connected.contains("armSetupDeadline(SETUP_TIMEOUT_MS)"))
    }

    @Test
    fun completedAuthenticationIsNotDisconnectedByTheDeadline() {
        // SnAuth arrives on the binder thread; the session marks itself authorized
        // later on the handler thread. The deadline must honour the received auth.
        val changed = source.substringAfter("override fun onCharacteristicChanged")
            .substringBefore("private fun execute(")
        val received = changed.indexOf("authReceived = true")
        val cleared = changed.indexOf("handler.removeCallbacks(setupDeadlineRunnable)")
        assertTrue("auth flag must be set before the deadline is cleared", received in 0 until cleared)
        val deadline = source.substringAfter("private val setupDeadlineRunnable")
            .substringBefore("private val reconnectRunnable")
        assertTrue(deadline.contains("!authReceived"))
    }

    @Test
    fun stateChangeRejectsRetiredGattBeforeDelegating() {
        assertTrue(source.contains("acceptConnectionAttemptCallback(gatt, newState)"))
    }
}
