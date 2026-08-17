package com.example.model

enum class RenderMode(val label: String, val code: String) {
    POINT_CLOUD("POINT CLOUD", "PC-LIDAR"),
    WIREFRAME("TACTICAL WIREFRAME", "WF-LATTICE"),
    SOLID_SHADED("SOLID SHADED", "MESH-SHADED"),
    GAUSSIAN_SPLATS("3D GAUSSIAN SPLATS", "3DGS-SPLATS"),
    THERMAL_FLIR("FLIR THERMAL RADIOMETRIC", "THERM-FLIR"),
    CAD_TOLERANCE_HEATMAP("CAD TOLERANCE HEATMAP", "GD&T-DEV"),
    HEATMAP_DEPTH("ELEVATION HEATMAP", "HEAT-Z"),
    CURVATURE_MAP("CURVATURE GRADIENT", "TOLERANCE"),
    XRAY_SLICE("CROSS-SECTION X-RAY", "XRAY-SLICE"),
    AR_PASSTHROUGH_HUD("AR OPTICAL HUD PASS-THRU", "AR-HUD")
}

data class Mesh3D(
    val id: String,
    val name: String,
    val vertices: List<Vec3D>,
    val triangles: List<Triangle3D> = emptyList(),
    val vertexNormals: List<Vec3D> = emptyList(),
    val boundingBox: BoundingBox3D = calculateBoundingBox(vertices),
    val resolutionMm: Float = 0.5f,
    val isWatertight: Boolean = false,
    val estimatedVolumeCm3: Float = 0f,
    val estimatedSurfaceAreaCm2: Float = 0f,
    val holesCount: Int = 0,
    val acquisitionDate: Long = System.currentTimeMillis(),
    val scannerModel: String = "EINSTAR SHINING 3D PRO",
    val sensorSerial: String = "ES-3D-9482X",
    val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.LOCAL_ONLY,
    val cloudUri: String? = null
) {
    val vertexCount: Int get() = vertices.size
    val triangleCount: Int get() = triangles.size

    companion object {
        fun calculateBoundingBox(vertices: List<Vec3D>): BoundingBox3D {
            if (vertices.isEmpty()) return BoundingBox3D()
            var minX = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            var minZ = Float.MAX_VALUE
            var maxZ = -Float.MAX_VALUE

            for (v in vertices) {
                if (v.x < minX) minX = v.x
                if (v.x > maxX) maxX = v.x
                if (v.y < minY) minY = v.y
                if (v.y > maxY) maxY = v.y
                if (v.z < minZ) minZ = v.z
                if (v.z > maxZ) maxZ = v.z
            }

            return BoundingBox3D(minX, maxX, minY, maxY, minZ, maxZ)
        }
    }
}

enum class CloudSyncStatus(val label: String, val colorHex: Long) {
    LOCAL_ONLY("LOCAL (UNSYNCED)", 0xFF94A3B8),
    SYNCING("UPLOADING C2...", 0xFFFFB300),
    CLOUD_STORED("ENCRYPTED C2 CLOUD", 0xFF00E676),
    OUT_OF_SYNC("MODIFIED (NEEDS PUSH)", 0xFFFF3D00)
}

enum class ScannerConnectionState(val label: String, val colorHex: Long) {
    DISCONNECTED("OFFLINE", 0xFF64748B),
    SEARCHING("DISCOVERING SENSOR...", 0xFFFFB300),
    CONNECTED("LIDAR ONLINE // NOMINAL", 0xFF00E5FF),
    CALIBRATING("9-PT CALIBRATING", 0xFFFFB300),
    SCANNING("ACTIVE 3D STREAM", 0xFF00E676),
    PAUSED("STREAM PAUSED", 0xFFFFB300),
    OVERHEATED("THERMAL ALERT", 0xFFFF3D00)
}

enum class ScanDistanceFeedback(val label: String, val colorHex: Long, val hint: String) {
    TOO_CLOSE("TOO CLOSE (<250mm)", 0xFFFF3D00, "MOVE SCANNER BACK"),
    OPTIMAL("OPTIMAL RANGE (350-500mm)", 0xFF00E676, "PERFECT TRACKING LOCK"),
    TOO_FAR("TOO FAR (>650mm)", 0xFFFFB300, "MOVE SCANNER CLOSER"),
    TRACKING_LOST("TRACKING LOST", 0xFFFF3D00, "RE-ALIGN ON TARGET FEATURES")
}

data class ScannerTelemetry(
    val currentDistanceMm: Float = 420f,
    val distanceFeedback: ScanDistanceFeedback = ScanDistanceFeedback.OPTIMAL,
    val laserPowerPercent: Int = 85,
    val exposureTimeMs: Float = 12.5f,
    val frameRateFps: Float = 24.2f,
    val pointDensityPtsCm2: Int = 1840,
    val sensorTempC: Float = 38.4f,
    val imuPitchDeg: Float = -4.2f,
    val imuRollDeg: Float = 1.8f,
    val imuYawDeg: Float = 89.1f,
    val spatialUncertaintyMm: Float = 0.038f,
    val markerCountTracked: Int = 12,
    val pointsAccumulated: Int = 14280,
    val batteryPercent: Int = 94,
    val connectionType: String = "USB 3.2 Gen 2 / Gigabit IP"
)
