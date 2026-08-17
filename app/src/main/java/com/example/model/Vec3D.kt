package com.example.model

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val intensity: Float = 1.0f,
    val color: Long = 0xFF00E5FF
) {
    operator fun plus(other: Vec3D) = Vec3D(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3D) = Vec3D(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = Vec3D(x * scalar, y * scalar, z * scalar, intensity, color)
    operator fun div(scalar: Float) = if (scalar != 0f) Vec3D(x / scalar, y / scalar, z / scalar, intensity, color) else this

    fun dot(other: Vec3D): Float = x * other.x + y * other.y + z * other.z

    fun cross(other: Vec3D): Vec3D = Vec3D(
        x = y * other.z - z * other.y,
        y = z * other.x - x * other.z,
        z = x * other.y - y * other.x
    )

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3D {
        val len = length()
        return if (len > 1e-6f) this / len else Vec3D(0f, 0f, 1f)
    }

    fun distanceTo(other: Vec3D): Float = (this - other).length()

    fun rotateX(radians: Float): Vec3D {
        val c = cos(radians)
        val s = sin(radians)
        return Vec3D(x, y * c - z * s, y * s + z * c, intensity, color)
    }

    fun rotateY(radians: Float): Vec3D {
        val c = cos(radians)
        val s = sin(radians)
        return Vec3D(x * c + z * s, y, -x * s + z * c, intensity, color)
    }

    fun rotateZ(radians: Float): Vec3D {
        val c = cos(radians)
        val s = sin(radians)
        return Vec3D(x * c - y * s, x * s + y * c, z, intensity, color)
    }
}

data class Triangle3D(
    val v1: Int,
    val v2: Int,
    val v3: Int,
    val normal: Vec3D = Vec3D(0f, 0f, 1f),
    val area: Float = 0f
)

data class BoundingBox3D(
    val minX: Float = 0f,
    val maxX: Float = 0f,
    val minY: Float = 0f,
    val maxY: Float = 0f,
    val minZ: Float = 0f,
    val maxZ: Float = 0f
) {
    val sizeX: Float get() = maxX - minX
    val sizeY: Float get() = maxY - minY
    val sizeZ: Float get() = maxZ - minZ
    val centerX: Float get() = (minX + maxX) / 2f
    val centerY: Float get() = (minY + maxY) / 2f
    val centerZ: Float get() = (minZ + maxZ) / 2f
    val center: Vec3D get() = Vec3D(centerX, centerY, centerZ)
    val diagonal: Float get() = sqrt(sizeX * sizeX + sizeY * sizeY + sizeZ * sizeZ)
}
