package com.example.data

import com.example.engine.SampleScanGenerator
import com.example.model.CloudSyncStatus
import com.example.model.Mesh3D
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ScanRepository(private val scanDao: ScanDao) {

    val allScans: Flow<List<ScanEntity>> = scanDao.getAllScans()

    // In-memory runtime cache for heavy 3D geometry
    private val meshCache = mutableMapOf<String, Mesh3D>()

    init {
        // Pre-populate runtime mesh cache with sample presets
        val presets = listOf(
            SampleScanGenerator.createTacticalDroneAirframe(),
            SampleScanGenerator.createTurbineRotorAssembly(),
            SampleScanGenerator.createBallisticHelmet(),
            SampleScanGenerator.createDefenseBreechblock(),
            SampleScanGenerator.createTacticalTerrainTile()
        )
        for (m in presets) {
            meshCache[m.id] = m
        }
    }

    suspend fun initializePresetEntitiesIfNeeded() = withContext(Dispatchers.IO) {
        val initialEntities = listOf(
            SampleScanGenerator.createTacticalDroneAirframe().toEntity("DEFENSE / UAS", "Composite carbon frame, 4-rotor mount configuration"),
            SampleScanGenerator.createTurbineRotorAssembly().toEntity("PROPULSION", "High-temp titanium alloy, 12 airfoil stages"),
            SampleScanGenerator.createBallisticHelmet().toEntity("INFANTRY GEAR", "Level IIIA ballistic shell with Wilcox NVG shroud"),
            SampleScanGenerator.createDefenseBreechblock().toEntity("ARMAMENT", "155mm stepped sliding breechblock assembly"),
            SampleScanGenerator.createTacticalTerrainTile().toEntity("GEOSPATIAL", "Topographical LiDAR sweep of Sector 7 defensive line")
        )
        scanDao.insertAll(initialEntities)
    }

    fun getMesh(id: String): Mesh3D? {
        return meshCache[id]
    }

    fun saveMeshInMemory(mesh: Mesh3D) {
        meshCache[mesh.id] = mesh
    }

    suspend fun saveScan(mesh: Mesh3D, category: String = "LIDAR SCAN", notes: String = "") = withContext(Dispatchers.IO) {
        meshCache[mesh.id] = mesh
        val entity = mesh.toEntity(category, notes)
        scanDao.insertScan(entity)
    }

    suspend fun updateSyncStatus(id: String, status: CloudSyncStatus, uri: String?) = withContext(Dispatchers.IO) {
        meshCache[id]?.let {
            meshCache[id] = it.copy(cloudSyncStatus = status, cloudUri = uri)
        }
        scanDao.updateSyncStatus(id, status.name, uri)
    }

    suspend fun deleteScan(id: String) = withContext(Dispatchers.IO) {
        meshCache.remove(id)
        scanDao.deleteScanById(id)
    }

    private fun Mesh3D.toEntity(category: String, notes: String): ScanEntity {
        return ScanEntity(
            id = this.id,
            name = this.name,
            category = category,
            scannerModel = this.scannerModel,
            sensorSerial = this.sensorSerial,
            vertexCount = this.vertexCount,
            triangleCount = this.triangleCount,
            resolutionMm = this.resolutionMm,
            isWatertight = this.isWatertight,
            estimatedVolumeCm3 = this.estimatedVolumeCm3,
            estimatedSurfaceAreaCm2 = this.estimatedSurfaceAreaCm2,
            holesCount = this.holesCount,
            acquisitionDate = this.acquisitionDate,
            cloudSyncStatus = this.cloudSyncStatus.name,
            cloudUri = this.cloudUri,
            notes = notes,
            dimX = this.boundingBox.sizeX,
            dimY = this.boundingBox.sizeY,
            dimZ = this.boundingBox.sizeZ
        )
    }
}
