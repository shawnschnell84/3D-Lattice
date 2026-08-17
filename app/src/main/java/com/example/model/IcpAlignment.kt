package com.example.model

import java.util.Locale

/**
 * ICP Convergence Pass Telemetry
 */
data class IcpIterationStep(
    val iteration: Int,
    val rmseMm: Float,
    val deltaRmseMm: Float,
    val matchedPointsCount: Int,
    val rejectedOutliersCount: Int
)

/**
 * 3D Rigid Transformation Matrix (4x4)
 */
data class Matrix4x4(
    val m: FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f
    )
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as Matrix4x4
        return m.contentEquals(other.m)
    }

    override fun hashCode(): Int = m.contentHashCode()

    fun transform(v: Vec3D): Vec3D {
        val x = m[0] * v.x + m[1] * v.y + m[2] * v.z + m[3]
        val y = m[4] * v.x + m[5] * v.y + m[6] * v.z + m[7]
        val z = m[8] * v.x + m[9] * v.y + m[10] * v.z + m[11]
        val w = m[12] * v.x + m[13] * v.y + m[14] * v.z + m[15]
        return if (w != 0f && w != 1f) Vec3D(x / w, y / w, z / w) else Vec3D(x, y, z)
    }

    companion object {
        fun identity() = Matrix4x4()
    }
}

/**
 * ICP Multi-Scan Registration Session State
 */
data class IcpRegistrationState(
    val isRunning: Boolean = false,
    val sourceScanId: String = "",
    val targetScanId: String = "",
    val sourceScanName: String = "",
    val targetScanName: String = "",
    val currentIteration: Int = 0,
    val maxIterations: Int = 30,
    val convergenceToleranceMm: Float = 0.005f,
    val initialRmseMm: Float = 0f,
    val currentRmseMm: Float = 0f,
    val finalRmseMm: Float = 0f,
    val isConverged: Boolean = false,
    val transformationMatrix: Matrix4x4 = Matrix4x4.identity(),
    val iterationHistory: List<IcpIterationStep> = emptyList(),
    val mergedResultMesh: Mesh3D? = null,
    val statusMessage: String = "STANDBY // SELECT DUAL SCANS FOR ICP ALIGNMENT"
) {
    val progressPercent: Int
        get() = if (maxIterations > 0) ((currentIteration.toFloat() / maxIterations) * 100).toInt().coerceIn(0, 100) else 0

    val formattedRmse: String
        get() = String.format(Locale.US, "RMSE: %.4f mm", currentRmseMm)
}
