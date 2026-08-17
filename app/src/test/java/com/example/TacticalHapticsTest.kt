package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.tactile.TacticalHapticManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TacticalHapticsTest {

    private lateinit var context: Context
    private lateinit var hapticManager: TacticalHapticManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        hapticManager = TacticalHapticManager(context)
    }

    @Test
    fun testInitializationAndDefaultState() {
        assertNotNull(hapticManager)
        assertTrue(hapticManager.isHapticsEnabled.value)
        assertEquals("SYSTEM READY", hapticManager.lastHapticEvent.value)
    }

    @Test
    fun testScanCompletionTrigger() {
        hapticManager.triggerScanComplete()
        assertEquals("SCAN_COMPLETE_CONFIRM", hapticManager.lastHapticEvent.value)
    }

    @Test
    fun testUploadPhaseTriggers() {
        // Upload Start Trigger
        hapticManager.triggerUploadStart()
        assertEquals("UPLOAD_PHASE_START", hapticManager.lastHapticEvent.value)

        // Chunk Progress Trigger
        hapticManager.triggerUploadChunkProgress(3, 10)
        assertEquals("CHUNK_TX_3/10", hapticManager.lastHapticEvent.value)

        // Upload Complete Trigger
        hapticManager.triggerUploadComplete()
        assertEquals("UPLOAD_SYNC_VERIFIED", hapticManager.lastHapticEvent.value)
    }

    @Test
    fun testCalibrationAndPipelineTriggers() {
        hapticManager.triggerCalibrationComplete()
        assertEquals("CALIBRATION_NOMINAL", hapticManager.lastHapticEvent.value)

        hapticManager.triggerCloudJobComplete()
        assertEquals("CLOUD_GPU_JOB_DONE", hapticManager.lastHapticEvent.value)

        hapticManager.triggerMeshProcessingComplete()
        assertEquals("MESH_PIPELINE_DONE", hapticManager.lastHapticEvent.value)
    }

    @Test
    fun testMuteAndToggle() {
        hapticManager.setHapticsEnabled(false)
        assertEquals(false, hapticManager.isHapticsEnabled.value)

        // When muted, triggers should not update event or crash
        val lastEvent = hapticManager.lastHapticEvent.value
        hapticManager.triggerScanComplete()
        assertEquals(lastEvent, hapticManager.lastHapticEvent.value)

        // Re-enable
        hapticManager.setHapticsEnabled(true)
        assertTrue(hapticManager.isHapticsEnabled.value)
    }
}
