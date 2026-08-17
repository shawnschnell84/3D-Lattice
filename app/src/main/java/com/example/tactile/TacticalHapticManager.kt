package com.example.tactile

import android.content.Context
import android.os.Build
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * TacticalHapticManager provides high-precision tactile feedback signatures
 * designed specifically for tactical LiDAR scanning and C2 data synchronization phases.
 */
class TacticalHapticManager(private val context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val _isHapticsEnabled = MutableStateFlow(true)
    val isHapticsEnabled: StateFlow<Boolean> = _isHapticsEnabled.asStateFlow()

    private val _lastHapticEvent = MutableStateFlow<String>("SYSTEM READY")
    val lastHapticEvent: StateFlow<String> = _lastHapticEvent.asStateFlow()

    private val _lastHapticTimestamp = MutableStateFlow<String>("--:--:--")
    val lastHapticTimestamp: StateFlow<String> = _lastHapticTimestamp.asStateFlow()

    val hasVibrator: Boolean
        get() = vibrator?.hasVibrator() == true

    fun setHapticsEnabled(enabled: Boolean) {
        _isHapticsEnabled.value = enabled
        if (enabled) {
            triggerTacticalClick()
        }
    }

    private fun recordEvent(name: String) {
        _lastHapticEvent.value = name
        _lastHapticTimestamp.value = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
    }

    /**
     * Tactile feedback triggered on SCAN COMPLETION.
     * Provides an authoritative, high-density double pulse confirming point cloud capture and buffer lock.
     */
    fun triggerScanComplete() {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("SCAN_COMPLETE_CONFIRM")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = longArrayOf(0, 45, 60, 85)
            val amplitudes = intArrayOf(0, 200, 0, 255)
            try {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } catch (e: Exception) {
                vibrateFallback(120)
            }
        } else {
            vibrateFallback(120)
        }
    }

    /**
     * Tactile feedback triggered on SCAN START / RESUME.
     * Tactical priming click to acknowledge hardware sensor trigger.
     */
    fun triggerScanStart() {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("SCAN_SENSOR_START")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } catch (e: Exception) {
                vibrateFallback(25)
            }
        } else {
            vibrateFallback(25)
        }
    }

    /**
     * Tactile feedback triggered when DATA UPLOAD PHASE BEGINS.
     * Distinct ignition pulse indicating secure handshake and TLS channel initialization.
     */
    fun triggerUploadStart() {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("UPLOAD_PHASE_START")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = longArrayOf(0, 35, 45, 35)
            val amplitudes = intArrayOf(0, 160, 0, 180)
            try {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } catch (e: Exception) {
                vibrateFallback(50)
            }
        } else {
            vibrateFallback(50)
        }
    }

    /**
     * Tactile feedback triggered DURING UPLOAD PROGRESS.
     * Ultra-short micro-tick per encrypted chunk transmitted across the data link.
     */
    fun triggerUploadChunkProgress(chunkIndex: Int, totalChunks: Int) {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("CHUNK_TX_$chunkIndex/$totalChunks")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } catch (e: Exception) {
                vibrateFallback(12)
            }
        } else {
            vibrateFallback(12)
        }
    }

    /**
     * Tactile feedback triggered on DATA UPLOAD & CLOUD SYNC COMPLETION.
     * Unequivocal triple-stage tactile confirmation confirming payload transfer,
     * SHA-256 checksum verification, and repository persistence.
     */
    fun triggerUploadComplete() {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("UPLOAD_SYNC_VERIFIED")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = longArrayOf(0, 45, 55, 45, 55, 110)
            val amplitudes = intArrayOf(0, 200, 0, 220, 0, 255)
            try {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } catch (e: Exception) {
                vibrateFallback(180)
            }
        } else {
            vibrateFallback(180)
        }
    }

    /**
     * Tactile feedback triggered on SENSOR 9-POINT CALIBRATION COMPLETION.
     */
    fun triggerCalibrationComplete() {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("CALIBRATION_NOMINAL")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = longArrayOf(0, 30, 40, 30, 40, 60)
            val amplitudes = intArrayOf(0, 150, 0, 190, 0, 240)
            try {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } catch (e: Exception) {
                vibrateFallback(100)
            }
        } else {
            vibrateFallback(100)
        }
    }

    /**
     * Tactile feedback triggered when CLOUD COMPUTE JOB / GPU PIPELINE FINISHES.
     */
    fun triggerCloudJobComplete() {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("CLOUD_GPU_JOB_DONE")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
            } catch (e: Exception) {
                vibrateFallback(70)
            }
        } else {
            vibrateFallback(70)
        }
    }

    /**
     * Tactile feedback triggered when MESH PROCESSING PIPELINE (Poisson/Decimate) FINISHES.
     */
    fun triggerMeshProcessingComplete() {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("MESH_PIPELINE_DONE")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = longArrayOf(0, 40, 50, 40)
            val amplitudes = intArrayOf(0, 170, 0, 210)
            try {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } catch (e: Exception) {
                vibrateFallback(60)
            }
        } else {
            vibrateFallback(60)
        }
    }

    /**
     * Tactile feedback for standard tactical UI interactions / button clicks.
     */
    fun triggerTacticalClick() {
        if (!_isHapticsEnabled.value || vibrator == null) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } catch (e: Exception) {
                vibrateFallback(20)
            }
        } else {
            vibrateFallback(20)
        }
    }

    /**
     * Tactile feedback for designating a 3D Point of Interest (POI) via Crosshair Viewfinder.
     * Provides a distinct, precise lock-on double vibration pattern.
     */
    fun triggerPoiDesignated() {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("POI_DESIGNATED")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = longArrayOf(0, 30, 40, 50)
            val amplitudes = intArrayOf(0, 180, 0, 240)
            try {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } catch (e: Exception) {
                vibrateFallback(50)
            }
        } else {
            vibrateFallback(50)
        }
    }

    /**
     * Tactile feedback for spatial caliper pin placement.
     */
    fun triggerCaliperPin() {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("CALIPER_PIN_PLACED")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } catch (e: Exception) {
                vibrateFallback(15)
            }
        } else {
            vibrateFallback(15)
        }
    }

    /**
     * Tactile feedback for CAD deviation anomaly detection / GD&T breach.
     */
    fun triggerAnomalyDetected() {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("ANOMALY_DEVIATION_ALERT")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = longArrayOf(0, 50, 40, 50, 40, 100)
            val amplitudes = intArrayOf(0, 220, 0, 240, 0, 255)
            try {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } catch (e: Exception) {
                vibrateFallback(150)
            }
        } else {
            vibrateFallback(150)
        }
    }

    /**
     * Tactile feedback for filter applied or registration convergence.
     */
    fun triggerFilterApplied() {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("FILTER_CONVERGED")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } catch (e: Exception) {
                vibrateFallback(25)
            }
        } else {
            vibrateFallback(25)
        }
    }

    /**
     * Tactile feedback for active LiDAR laser pulse emitter.
     */
    fun triggerLaserPulse() {
        if (!_isHapticsEnabled.value || vibrator == null) return
        recordEvent("LASER_PULSE_TX")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } catch (e: Exception) {
                vibrateFallback(10)
            }
        } else {
            vibrateFallback(10)
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrateFallback(milliseconds: Long) {
        try {
            vibrator?.vibrate(milliseconds)
        } catch (_: Exception) {
            // Ignore in environments without physical vibrator hardware
        }
    }
}
