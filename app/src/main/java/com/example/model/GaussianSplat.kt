package com.example.model

/**
 * 3D Gaussian Splat Representation
 * Represents a single oriented 3D Gaussian ellipsoid with covariance, position, opacity and spherical harmonics.
 */
data class Quaternion4D(
    val w: Float = 1f,
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f
)

data class GaussianSplat3D(
    val position: Vec3D,
    val scale: Vec3D, // Semi-axes (sx, sy, sz) in mm
    val rotation: Quaternion4D = Quaternion4D(),
    val opacity: Float = 0.92f, // 0.0 to 1.0 (after sigmoid)
    val color: Long = 0xFF00E5FF, // ARGB packed color
    val normal: Vec3D = Vec3D(0f, 0f, 1f),
    val shDcR: Float = 0.5f,
    val shDcG: Float = 0.8f,
    val shDcB: Float = 0.9f
)

data class GaussianSplatModel(
    val id: String,
    val name: String,
    val splats: List<GaussianSplat3D>,
    val boundingBox: BoundingBox3D = calculateBoundingBox(splats),
    val sourceMeshId: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val shOrder: Int = 1,
    val covarianceScale: Float = 1.0f,
    val psnrEstimateDb: Float = 34.8f,
    val fileSizeBytes: Long = splats.size * 64L // ~64 bytes per splat in binary PLY format
) {
    val splatCount: Int get() = splats.size

    companion object {
        fun calculateBoundingBox(splats: List<GaussianSplat3D>): BoundingBox3D {
            if (splats.isEmpty()) return BoundingBox3D()
            var minX = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            var minZ = Float.MAX_VALUE
            var maxZ = -Float.MAX_VALUE

            for (s in splats) {
                val p = s.position
                if (p.x < minX) minX = p.x
                if (p.x > maxX) maxX = p.x
                if (p.y < minY) minY = p.y
                if (p.y > maxY) maxY = p.y
                if (p.z < minZ) minZ = p.z
                if (p.z > maxZ) maxZ = p.z
            }
            return BoundingBox3D(minX, maxX, minY, maxY, minZ, maxZ)
        }
    }
}
