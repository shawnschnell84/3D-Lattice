package com.example.engine

import com.example.model.CadReferencePrimitive
import com.example.model.CadToleranceAnalysis
import com.example.model.Mesh3D
import com.example.model.Vec3D
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * CAD Tolerance & GD&T Deviation Analysis Engine
 * Calculates per-vertex signed dimensional deviations against nominal CAD primitives or datum surfaces.
 */
object CadToleranceEngine {

    fun computeToleranceAnalysis(
        mesh: Mesh3D,
        primitive: CadReferencePrimitive = CadReferencePrimitive.AEROFOIL_SURFACE,
        nominalTolerance: Float = 0.15f
    ): CadToleranceAnalysis {
        if (mesh.vertices.isEmpty()) {
            return CadToleranceAnalysis(
                referencePrimitive = primitive,
                upperToleranceMm = nominalTolerance,
                lowerToleranceMm = -nominalTolerance,
                isAnalysisComplete = false
            )
        }

        val bbox = mesh.boundingBox
        val center = bbox.center
        val deviations = mutableListOf<Float>()

        val nominalDim = when (primitive) {
            CadReferencePrimitive.NOMINAL_CYLINDER -> bbox.sizeX * 0.45f
            CadReferencePrimitive.AEROFOIL_SURFACE -> bbox.sizeZ * 0.5f
            CadReferencePrimitive.PLANAR_DATUM -> 0f
            CadReferencePrimitive.CONVEX_HULL_CAD -> bbox.diagonal * 0.5f
        }

        for (v in mesh.vertices) {
            val dev = when (primitive) {
                CadReferencePrimitive.NOMINAL_CYLINDER -> {
                    val radius = sqrt((v.x - center.x).pow(2) + (v.y - center.y).pow(2))
                    radius - nominalDim
                }
                CadReferencePrimitive.AEROFOIL_SURFACE -> {
                    // Parabolic leading-edge airfoil camber deviation
                    val normX = (v.x - bbox.minX) / bbox.sizeX.coerceAtLeast(1f)
                    val idealZ = center.z + (4f * normX * (1f - normX) * (bbox.sizeZ * 0.4f))
                    v.z - idealZ
                }
                CadReferencePrimitive.PLANAR_DATUM -> {
                    // Planar deviation along Y datum
                    v.y - bbox.minY
                }
                CadReferencePrimitive.CONVEX_HULL_CAD -> {
                    val dist = v.distanceTo(center)
                    dist - nominalDim
                }
            }
            deviations.add(dev)
        }

        var minDev = Float.MAX_VALUE
        var maxDev = -Float.MAX_VALUE
        var sum = 0f
        var inTolCount = 0

        for (d in deviations) {
            minDev = min(minDev, d)
            maxDev = max(maxDev, d)
            sum += d
            if (d >= -nominalTolerance && d <= nominalTolerance) {
                inTolCount++
            }
        }

        val meanDev = sum / deviations.size.coerceAtLeast(1)
        var sumSqDiff = 0f
        for (d in deviations) {
            sumSqDiff += (d - meanDev).pow(2)
        }
        val stdDev = sqrt(sumSqDiff / deviations.size.coerceAtLeast(1)).coerceAtLeast(0.001f)

        val inTolPercent = (inTolCount.toFloat() / deviations.size.coerceAtLeast(1)) * 100f
        val outOfTolCount = deviations.size - inTolCount

        // Statistical Process Capability
        val usl = nominalTolerance
        val lsl = -nominalTolerance
        val cp = (usl - lsl) / (6f * stdDev)
        val cpu = (usl - meanDev) / (3f * stdDev)
        val cpl = (meanDev - lsl) / (3f * stdDev)
        val cpk = min(cpu, cpl).coerceAtLeast(0f)

        return CadToleranceAnalysis(
            referencePrimitive = primitive,
            nominalDimensionMm = nominalDim,
            upperToleranceMm = nominalTolerance,
            lowerToleranceMm = -nominalTolerance,
            maxDeviationMm = maxDev,
            minDeviationMm = minDev,
            meanDeviationMm = meanDev,
            standardDeviationMm = stdDev,
            inTolerancePercent = inTolPercent,
            outOfToleranceCount = outOfTolCount,
            vertexDeviations = deviations,
            cpIndex = cp,
            cpkIndex = cpk,
            isAnalysisComplete = true
        )
    }

    /**
     * Map signed deviation (in mm) to Jetpack Compose Color hex
     * Green = within tolerance (±tol)
     * Amber/Yellow = marginal (tol to 1.8*tol)
     * Red = positive excess material (> 1.8*tol)
     * Blue/Cyan = negative material void (< -1.8*tol)
     */
    fun getDeviationColor(deviation: Float, tolerance: Float): Long {
        val absDev = abs(deviation)
        val tol = tolerance.coerceAtLeast(0.01f)
        val ratio = absDev / tol

        return when {
            ratio <= 0.6f -> 0xFF00E676 // Nominal Green
            ratio <= 1.0f -> 0xFF76FF03 // In-Tolerance Lime Green
            ratio <= 1.5f -> 0xFFFFD600 // Marginal Yellow
            deviation > 0 -> 0xFFFF3D00 // High Material Excess (Red)
            else -> 0xFF00E5FF // Undersized Void (Cyan/Blue)
        }
    }
}
