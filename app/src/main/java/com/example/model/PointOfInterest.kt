package com.example.model

import java.util.Locale

enum class PoiCategory(val label: String, val code: String, val colorHex: Long) {
    STRUCTURAL_ANOMALY("STRUCTURAL ANOMALY", "POI-ANOMALY", 0xFFFF3B30),
    DIMENSIONAL_REFERENCE("DIMENSIONAL PIN", "POI-DIM-REF", 0xFF00F0FF),
    THERMAL_HOTSPOT("THERMAL HOTSPOT", "POI-THERMAL", 0xFFFF9500),
    SURFACE_DEFECT("SURFACE VOID / HOLE", "POI-DEFECT", 0xFFFFCC00),
    TACTICAL_TARGET("TACTICAL TARGET", "POI-TARGET", 0xFF00FF66),
    GD_T_FEATURE("GD&T DATUM FEATURE", "POI-DATUM", 0xFF00E5FF)
}

data class PointOfInterest3D(
    val id: String = "POI-${System.currentTimeMillis() % 10000}",
    val label: String,
    val coordinates: Vec3D,
    val category: PoiCategory = PoiCategory.STRUCTURAL_ANOMALY,
    val timestamp: String,
    val notes: String = "",
    val estimatedNormal: Vec3D = Vec3D(0f, 0f, 1f),
    val localCurvature: Float = 0.042f,
    val localTempC: Float = 36.8f,
    val nearestFacetIndex: Int = -1,
    val isAnalyzedByGemini: Boolean = false,
    val geminiAnalysisSummary: String? = null
) {
    val formattedCoordinates: String
        get() = String.format(Locale.US, "X:%.1f Y:%.1f Z:%.1f", coordinates.x, coordinates.y, coordinates.z)
}
