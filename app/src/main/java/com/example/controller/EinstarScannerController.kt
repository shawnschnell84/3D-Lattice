package com.example.controller

import com.example.model.Mesh3D
import com.example.model.ScanDistanceFeedback
import com.example.model.ScannerConnectionState
import com.example.model.ScannerTelemetry
import com.example.model.Vec3D
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class EinstarScannerController(private val scope: CoroutineScope) {

    private val _connectionState = MutableStateFlow(ScannerConnectionState.CONNECTED)
    val connectionState: StateFlow<ScannerConnectionState> = _connectionState.asStateFlow()

    private val _telemetry = MutableStateFlow(ScannerTelemetry())
    val telemetry: StateFlow<ScannerTelemetry> = _telemetry.asStateFlow()

    private val _livePoints = MutableStateFlow<List<Vec3D>>(emptyList())
    val livePoints: StateFlow<List<Vec3D>> = _livePoints.asStateFlow()

    private var scanJob: Job? = null
    private var telemetryJob: Job? = null

    // Scanner parameter controls
    private val _laserPower = MutableStateFlow(85)
    val laserPower: StateFlow<Int> = _laserPower.asStateFlow()

    private val _exposureMs = MutableStateFlow(12.5f)
    val exposureMs: StateFlow<Float> = _exposureMs.asStateFlow()

    private val _resolutionMm = MutableStateFlow(0.5f)
    val resolutionMm: StateFlow<Float> = _resolutionMm.asStateFlow()

    private val _scanMode = MutableStateFlow(ScanMode.FEATURE_TRACKING)
    val scanMode: StateFlow<ScanMode> = _scanMode.asStateFlow()

    enum class ScanMode(val label: String, val desc: String) {
        FEATURE_TRACKING("FEATURE ALIGNMENT", "Track target geometries and natural texture"),
        MARKER_TRACKING("REFLECTIVE MARKERS", "High precision 6mm circular optical targets"),
        HYBRID_INFRARED("HYBRID IR + DEPTH", "Enhanced face & organic surface capture"),
        RAPID_SURFACE("HIGH-SPEED SWEEP", "Broad terrain and vehicle airframes")
    }

    init {
        startTelemetryLoop()
    }

    private fun startTelemetryLoop() {
        telemetryJob?.cancel()
        telemetryJob = scope.launch(Dispatchers.Default) {
            var tick = 0
            while (isActive) {
                delay(250)
                tick++
                if (_connectionState.value == ScannerConnectionState.SCANNING) {
                    val dist = 380f + 60f * sin(tick * 0.1f) + Random.nextFloat() * 15f
                    val feedback = when {
                        dist < 280f -> ScanDistanceFeedback.TOO_CLOSE
                        dist > 600f -> ScanDistanceFeedback.TOO_FAR
                        else -> ScanDistanceFeedback.OPTIMAL
                    }
                    _telemetry.update {
                        it.copy(
                            currentDistanceMm = dist,
                            distanceFeedback = feedback,
                            frameRateFps = 23.8f + Random.nextFloat() * 1.5f,
                            pointDensityPtsCm2 = 1800 + (Random.nextFloat() * 200).toInt(),
                            sensorTempC = 38.0f + sin(tick * 0.05f) * 2.0f,
                            imuPitchDeg = sin(tick * 0.08f) * 12f,
                            imuRollDeg = cos(tick * 0.06f) * 8f,
                            imuYawDeg = (it.imuYawDeg + 0.8f) % 360f,
                            pointsAccumulated = _livePoints.value.size,
                            spatialUncertaintyMm = 0.035f + Random.nextFloat() * 0.008f
                        )
                    }
                } else if (_connectionState.value == ScannerConnectionState.CONNECTED) {
                    _telemetry.update {
                        it.copy(
                            currentDistanceMm = 420f + Random.nextFloat() * 10f,
                            distanceFeedback = ScanDistanceFeedback.OPTIMAL,
                            frameRateFps = 0f,
                            sensorTempC = 36.5f + Random.nextFloat() * 0.5f,
                            imuPitchDeg = sin(tick * 0.03f) * 3f,
                            imuRollDeg = cos(tick * 0.03f) * 2f
                        )
                    }
                }
            }
        }
    }

    fun startScanning() {
        if (_connectionState.value != ScannerConnectionState.CONNECTED &&
            _connectionState.value != ScannerConnectionState.PAUSED
        ) return

        _connectionState.value = ScannerConnectionState.SCANNING
        scanJob?.cancel()

        scanJob = scope.launch(Dispatchers.Default) {
            var sweepAngle = 0f
            val accumulated = _livePoints.value.toMutableList()

            while (isActive) {
                delay(80)
                sweepAngle += 0.12f
                // Generate a fresh patch of realistic structured-light LiDAR points
                val patchPoints = generateScanPatch(sweepAngle, _resolutionMm.value)
                accumulated.addAll(patchPoints)

                // Cap buffer to avoid memory overflow during live stream
                if (accumulated.size > 8000) {
                    accumulated.subList(0, 1000).clear()
                }

                _livePoints.value = accumulated.toList()
            }
        }
    }

    fun pauseScanning() {
        scanJob?.cancel()
        _connectionState.value = ScannerConnectionState.PAUSED
    }

    fun stopScanning(): List<Vec3D> {
        scanJob?.cancel()
        _connectionState.value = ScannerConnectionState.CONNECTED
        val result = _livePoints.value
        return result
    }

    fun clearLiveBuffer() {
        _livePoints.value = emptyList()
    }

    fun setLaserPower(power: Int) {
        _laserPower.value = power.coerceIn(10, 100)
    }

    fun setExposureMs(ms: Float) {
        _exposureMs.value = ms.coerceIn(1f, 50f)
    }

    fun setResolutionMm(res: Float) {
        _resolutionMm.value = res.coerceIn(0.1f, 3.0f)
    }

    fun setScanMode(mode: ScanMode) {
        _scanMode.value = mode
    }

    fun runCalibration(onComplete: (Boolean) -> Unit) {
        _connectionState.value = ScannerConnectionState.CALIBRATING
        scope.launch {
            delay(2200) // Simulate 9-point checkerboard calibration cycle
            _connectionState.value = ScannerConnectionState.CONNECTED
            _telemetry.update {
                it.copy(spatialUncertaintyMm = 0.028f)
            }
            onComplete(true)
        }
    }

    fun toggleConnection() {
        if (_connectionState.value == ScannerConnectionState.DISCONNECTED) {
            _connectionState.value = ScannerConnectionState.SEARCHING
            scope.launch {
                delay(1200)
                _connectionState.value = ScannerConnectionState.CONNECTED
            }
        } else {
            stopScanning()
            _connectionState.value = ScannerConnectionState.DISCONNECTED
        }
    }

    private fun generateScanPatch(angle: Float, resMm: Float): List<Vec3D> {
        val points = mutableListOf<Vec3D>()
        val patchRadius = 45f
        val pointsPerPatch = (18 / (resMm + 0.2f)).toInt().coerceIn(8, 32)

        for (i in 0 until pointsPerPatch) {
            val r = Random.nextFloat() * patchRadius
            val theta = angle + (Random.nextFloat() - 0.5f) * 0.8f
            val x = r * cos(theta)
            val y = r * sin(theta) * 0.8f
            val z = 25f * sin(r * 0.1f + angle) + (Random.nextFloat() - 0.5f) * 2f
            val intensity = 0.7f + 0.3f * Random.nextFloat()
            val color = when {
                z > 15f -> 0xFFFFB300
                z > 0f -> 0xFF00E5FF
                else -> 0xFF0097A7
            }
            points.add(Vec3D(x, y, z, intensity, color))
        }
        return points
    }
}
