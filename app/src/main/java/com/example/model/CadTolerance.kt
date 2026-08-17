package com.example.model

import java.util.Locale

/**
 * Geometric Reference Primitive Type used for CAD Deviation Analysis
 */
enum class CadReferencePrimitive(val label: String, val code: String) {
    NOMINAL_CYLINDER("NOMINAL CYLINDER / BORE", "CYL-REF"),
    AEROFOIL_SURFACE("AEROFOIL PROFILE / LEADING EDGE", "AERO-REF"),
    PLANAR_DATUM("PLANAR DATUM A/B/C", "PLANE-REF"),
    CONVEX_HULL_CAD("CAD SOLID ENVELOPE (ASME Y14.5)", "SOLID-REF")
}

/**
 * CAD Tolerance & GD&T Deviation Data computed per-vertex
 */
data class CadToleranceAnalysis(
    val referencePrimitive: CadReferencePrimitive = CadReferencePrimitive.AEROFOIL_SURFACE,
    val nominalDimensionMm: Float = 48.0f,
    val upperToleranceMm: Float = 0.15f,
    val lowerToleranceMm: Float = -0.15f,
    val maxDeviationMm: Float = 0.38f,
    val minDeviationMm: Float = -0.22f,
    val meanDeviationMm: Float = 0.024f,
    val standardDeviationMm: Float = 0.048f,
    val inTolerancePercent: Float = 92.4f,
    val outOfToleranceCount: Int = 142,
    val vertexDeviations: List<Float> = emptyList(), // Deviation in mm per vertex
    val cpIndex: Float = 1.42f, // Process Capability Index
    val cpkIndex: Float = 1.28f,
    val isAnalysisComplete: Boolean = true
) {
    val formattedStats: String
        get() = String.format(
            Locale.US,
            "IN-TOL: %.1f%% // CPK: %.2f // DEV: [%.3f, +%.3f] mm",
            inTolerancePercent, cpkIndex, minDeviationMm, maxDeviationMm
        )
}
