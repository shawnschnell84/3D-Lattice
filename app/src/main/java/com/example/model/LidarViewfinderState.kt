package com.example.model

enum class ViewfinderMode(val label: String, val code: String, val description: String) {
    TACTICAL_OPTICAL("OPTICAL HUD // MIL-SPEC", "OPT-01", "Dual-axis milliradian reticle with dynamic beam divergence"),
    LASER_RANGEFINDER("RANGEFINDER BEAM GATING", "RNG-02", "Concentric pulse gating with signal return strength (RSSI)"),
    SPATIAL_TARGET_LOCK("MULTI-TARGET ACQUISITION", "TRK-03", "Auto-tracking spatial bounding boxes with geometric classification"),
    THERMAL_INFRARED("FLIR THERMAL OVERLAY", "THM-04", "Radiometric thermal sensor blend with spot temperature crosshair")
}

data class ViewfinderTargetLock(
    val targetId: String = "TRG-01-PRIMARY",
    val classification: String = "AEROSTRUCTURE / COMPOSITE",
    val distanceMm: Float = 420f,
    val confidenceScore: Float = 0.994f,
    val azimuthDeg: Float = 1.2f,
    val elevationDeg: Float = -3.4f,
    val isLocked: Boolean = true,
    val pointDensityPtsCm2: Int = 1840,
    val surfaceNormalStability: Float = 0.98f
)

data class ViewfinderConfig(
    val isViewfinderActive: Boolean = true,
    val isExpandedMode: Boolean = false,
    val mode: ViewfinderMode = ViewfinderMode.TACTICAL_OPTICAL,
    val zoomLevel: Float = 1.0f, // 1.0x, 2.0x, 4.0x
    val showLaserBeamSweep: Boolean = true,
    val showRangeIsoclines: Boolean = true,
    val showTargetLockBox: Boolean = true,
    val showMilGrid: Boolean = true,
    val beamPulseIntensity: Float = 0.85f,
    val isCrosshairDesignatorActive: Boolean = true,
    val showPoiMarkers: Boolean = true,
    val crosshairFocalPoint: Vec3D = Vec3D(0f, 0f, 0f),
    val activePoiCategory: PoiCategory = PoiCategory.STRUCTURAL_ANOMALY,
    val selectedLock: ViewfinderTargetLock = ViewfinderTargetLock()
)
