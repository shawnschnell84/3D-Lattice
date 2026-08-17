package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scans")
data class ScanEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val scannerModel: String,
    val sensorSerial: String,
    val vertexCount: Int,
    val triangleCount: Int,
    val resolutionMm: Float,
    val isWatertight: Boolean,
    val estimatedVolumeCm3: Float,
    val estimatedSurfaceAreaCm2: Float,
    val holesCount: Int,
    val acquisitionDate: Long,
    val cloudSyncStatus: String, // LOCAL_ONLY, SYNCING, CLOUD_STORED, OUT_OF_SYNC
    val cloudUri: String?,
    val notes: String = "",
    val dimX: Float = 0f,
    val dimY: Float = 0f,
    val dimZ: Float = 0f
)
