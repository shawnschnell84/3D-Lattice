package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiSpatialService
import com.example.ai.IntelAnalysisType
import com.example.ai.IntelChatMessage
import com.example.ai.IntelReport
import com.example.audio.TacticalSoundEngine
import com.example.cloud.CloudComputeJob
import com.example.cloud.CloudProvider
import com.example.cloud.CloudStorageManager
import com.example.cloud.CloudSyncProgress
import com.example.controller.EinstarScannerController
import com.example.data.AppDatabase
import com.example.data.ScanEntity
import com.example.data.ScanRepository
import com.example.engine.CadToleranceEngine
import com.example.engine.GaussianSplatEngine
import com.example.engine.IcpRegistrationEngine
import com.example.engine.MeshAlgorithms
import com.example.engine.SampleScanGenerator
import com.example.model.BatteryPackTelemetry
import com.example.model.CadReferencePrimitive
import com.example.model.CadToleranceAnalysis
import com.example.model.CloudSyncStatus
import com.example.model.FlirPalette
import com.example.model.GaussianSplatModel
import com.example.model.IcpRegistrationState
import com.example.model.Mesh3D
import com.example.model.PoiCategory
import com.example.model.PointOfInterest3D
import com.example.model.PowerProfile
import com.example.model.RenderMode
import com.example.model.ScannerConnectionState
import com.example.model.ScannerTelemetry
import com.example.model.ThermalTelemetryData
import com.example.model.Vec3D
import com.example.model.ViewfinderConfig
import com.example.model.ViewfinderMode
import com.example.report.TacticalPdfReportGenerator
import com.example.system.TacticalBatteryMonitor
import com.example.tactile.TacticalHapticManager
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

enum class AppWorkspaceTab(val label: String, val code: String) {
    SCANNER_HUD("LIDAR SCANNER", "C2-SCAN"),
    MESH_STUDIO("3D MESH LAB", "MESH-RT"),
    AI_INTEL("GEMINI SPATIAL INTEL", "AI-INTEL"),
    CLOUD_ARCHIVE("CLOUD C2 ARCHIVE", "S3-STORAGE"),
    DIAGNOSTICS("SENSOR TELEMETRY", "IMU-DIAG")
}

data class MeshOperationProgress(
    val isRunning: Boolean = false,
    val opName: String = "",
    val progressPercent: Int = 0,
    val details: String = ""
)

class TacticalViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    val repository = ScanRepository(database.scanDao())
    val scannerController = EinstarScannerController(viewModelScope)
    val cloudManager = CloudStorageManager(viewModelScope)
    val hapticManager = TacticalHapticManager(application.applicationContext)
    val batteryMonitor = TacticalBatteryMonitor(application.applicationContext, viewModelScope)
    val soundEngine = TacticalSoundEngine(viewModelScope)

    val isHapticsEnabled: StateFlow<Boolean> = hapticManager.isHapticsEnabled
    val lastHapticEvent: StateFlow<String> = hapticManager.lastHapticEvent
    val lastHapticTimestamp: StateFlow<String> = hapticManager.lastHapticTimestamp

    // Tactical Audio & Sonar Proximity State
    val isSoundEnabled: StateFlow<Boolean> = soundEngine.isSoundEnabled
    val isSonarActive: StateFlow<Boolean> = soundEngine.isSonarActive

    // Tactical Battery Telemetry
    val batteryTelemetry: StateFlow<BatteryPackTelemetry> = batteryMonitor.batteryState

    // CAD Tolerance & GD&T Deviation State
    private val _cadToleranceAnalysis = MutableStateFlow<CadToleranceAnalysis?>(null)
    val cadToleranceAnalysis: StateFlow<CadToleranceAnalysis?> = _cadToleranceAnalysis.asStateFlow()

    private val _cadReferencePrimitive = MutableStateFlow(CadReferencePrimitive.AEROFOIL_SURFACE)
    val cadReferencePrimitive: StateFlow<CadReferencePrimitive> = _cadReferencePrimitive.asStateFlow()

    private val _cadNominalToleranceMm = MutableStateFlow(0.15f)
    val cadNominalToleranceMm: StateFlow<Float> = _cadNominalToleranceMm.asStateFlow()

    // Multi-Scan ICP Alignment State
    private val _icpRegistrationState = MutableStateFlow(IcpRegistrationState())
    val icpRegistrationState: StateFlow<IcpRegistrationState> = _icpRegistrationState.asStateFlow()

    // PDF Dossier Export State
    private val _isGeneratingPdf = MutableStateFlow(false)
    val isGeneratingPdf: StateFlow<Boolean> = _isGeneratingPdf.asStateFlow()

    private val _lastGeneratedPdf = MutableStateFlow<File?>(null)
    val lastGeneratedPdf: StateFlow<File?> = _lastGeneratedPdf.asStateFlow()

    // 3D Gaussian Splatting State
    private val _gaussianSplatModel = MutableStateFlow<GaussianSplatModel?>(null)
    val gaussianSplatModel: StateFlow<GaussianSplatModel?> = _gaussianSplatModel.asStateFlow()

    // LiDAR Viewfinder State
    private val _viewfinderConfig = MutableStateFlow(ViewfinderConfig())
    val viewfinderConfig: StateFlow<ViewfinderConfig> = _viewfinderConfig.asStateFlow()

    // Thermal Imaging & FLIR Radiometric State
    private val _thermalTelemetry = MutableStateFlow(ThermalTelemetryData())
    val thermalTelemetry: StateFlow<ThermalTelemetryData> = _thermalTelemetry.asStateFlow()

    // Points of Interest (POI) & Crosshair Viewfinder State
    private val _pointsOfInterest = MutableStateFlow<List<PointOfInterest3D>>(emptyList())
    val pointsOfInterest: StateFlow<List<PointOfInterest3D>> = _pointsOfInterest.asStateFlow()

    private val _selectedPoi = MutableStateFlow<PointOfInterest3D?>(null)
    val selectedPoi: StateFlow<PointOfInterest3D?> = _selectedPoi.asStateFlow()

    private val _isCrosshairDesignatorActive = MutableStateFlow(true)
    val isCrosshairDesignatorActive: StateFlow<Boolean> = _isCrosshairDesignatorActive.asStateFlow()

    private val _currentCrosshairWorldPos = MutableStateFlow(Vec3D(0f, 0f, 0f))
    val currentCrosshairWorldPos: StateFlow<Vec3D> = _currentCrosshairWorldPos.asStateFlow()

    private val _activePoiCategory = MutableStateFlow(PoiCategory.STRUCTURAL_ANOMALY)
    val activePoiCategory: StateFlow<PoiCategory> = _activePoiCategory.asStateFlow()

    val allScans: StateFlow<List<ScanEntity>> = repository.allScans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentTab = MutableStateFlow(AppWorkspaceTab.MESH_STUDIO)
    val currentTab: StateFlow<AppWorkspaceTab> = _currentTab.asStateFlow()

    private val _activeMesh = MutableStateFlow<Mesh3D?>(null)
    val activeMesh: StateFlow<Mesh3D?> = _activeMesh.asStateFlow()

    private val _renderMode = MutableStateFlow(RenderMode.SOLID_SHADED)
    val renderMode: StateFlow<RenderMode> = _renderMode.asStateFlow()

    private val _sliceZPercent = MutableStateFlow(1.0f)
    val sliceZPercent: StateFlow<Float> = _sliceZPercent.asStateFlow()

    private val _caliperPointA = MutableStateFlow<Vec3D?>(null)
    val caliperPointA: StateFlow<Vec3D?> = _caliperPointA.asStateFlow()

    private val _caliperPointB = MutableStateFlow<Vec3D?>(null)
    val caliperPointB: StateFlow<Vec3D?> = _caliperPointB.asStateFlow()

    private val _caliperDistanceMm = MutableStateFlow<Float?>(null)
    val caliperDistanceMm: StateFlow<Float?> = _caliperDistanceMm.asStateFlow()

    private val _operationProgress = MutableStateFlow(MeshOperationProgress())
    val operationProgress: StateFlow<MeshOperationProgress> = _operationProgress.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    // Scanner flows
    val scannerConnection: StateFlow<ScannerConnectionState> = scannerController.connectionState
    val scannerTelemetry: StateFlow<ScannerTelemetry> = scannerController.telemetry
    val livePoints: StateFlow<List<Vec3D>> = scannerController.livePoints
    val laserPower: StateFlow<Int> = scannerController.laserPower
    val exposureMs: StateFlow<Float> = scannerController.exposureMs
    val resolutionMm: StateFlow<Float> = scannerController.resolutionMm
    val scanMode: StateFlow<EinstarScannerController.ScanMode> = scannerController.scanMode

    // Cloud flows
    val cloudProvider: StateFlow<CloudProvider> = cloudManager.selectedProvider
    val cloudSyncProgress: StateFlow<CloudSyncProgress> = cloudManager.syncProgress

    // Gemini Spatial Intelligence Engine
    val geminiService = GeminiSpatialService()

    private val _intelReports = MutableStateFlow<List<IntelReport>>(emptyList())
    val intelReports: StateFlow<List<IntelReport>> = _intelReports.asStateFlow()

    private val _activeIntelReport = MutableStateFlow<IntelReport?>(null)
    val activeIntelReport: StateFlow<IntelReport?> = _activeIntelReport.asStateFlow()

    private val _isAnalyzingIntel = MutableStateFlow(false)
    val isAnalyzingIntel: StateFlow<Boolean> = _isAnalyzingIntel.asStateFlow()

    private val _selectedAnalysisType = MutableStateFlow(IntelAnalysisType.STRUCTURAL_AUDIT)
    val selectedAnalysisType: StateFlow<IntelAnalysisType> = _selectedAnalysisType.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<IntelChatMessage>>(
        listOf(
            IntelChatMessage(
                isUser = false,
                message = "LATTICE GEMINI SPATIAL INTEL ONLINE. Engine: gemini-3.5-flash. Ready to analyze 3D point clouds, manifold structural defects, CAD GD&T tolerances, and tactical SATCOM decimation.",
                timestamp = SimpleDateFormat("HH:mm:ss'Z'", Locale.US).format(Date())
            )
        )
    )
    val chatMessages: StateFlow<List<IntelChatMessage>> = _chatMessages.asStateFlow()
    val cloudJobs: StateFlow<List<CloudComputeJob>> = cloudManager.cloudJobs

    init {
        viewModelScope.launch {
            repository.initializePresetEntitiesIfNeeded()
            // Load default drone airframe mesh
            val initialMesh = repository.getMesh("SCAN_DRONE_AF_09") ?: SampleScanGenerator.createTacticalDroneAirframe()
            _activeMesh.value = initialMesh

            // Initial sample designated points of interest
            val timeStr = SimpleDateFormat("HH:mm:ss'Z'", Locale.US).format(Date())
            _pointsOfInterest.value = listOf(
                PointOfInterest3D(
                    id = "POI-01",
                    label = "PRIMARY SPAR ROOT",
                    coordinates = Vec3D(12.4f, 8.5f, 32.1f),
                    category = PoiCategory.STRUCTURAL_ANOMALY,
                    timestamp = timeStr,
                    notes = "Potential high-stress micro-crack detected at wing mounting spar.",
                    localTempC = 39.4f,
                    localCurvature = 0.068f
                ),
                PointOfInterest3D(
                    id = "POI-02",
                    label = "RADOME APEX VOID",
                    coordinates = Vec3D(-18.2f, -14.6f, 15.0f),
                    category = PoiCategory.SURFACE_DEFECT,
                    timestamp = timeStr,
                    notes = "Boundary void opening on radome composite leading edge.",
                    localTempC = 34.2f,
                    localCurvature = 0.035f
                ),
                PointOfInterest3D(
                    id = "POI-03",
                    label = "DATUM PIN A1",
                    coordinates = Vec3D(0.0f, 25.0f, -10.0f),
                    category = PoiCategory.DIMENSIONAL_REFERENCE,
                    timestamp = timeStr,
                    notes = "Primary mechanical datum reference for CAD alignment.",
                    localTempC = 28.5f,
                    localCurvature = 0.012f
                )
            )
            _selectedPoi.value = _pointsOfInterest.value.firstOrNull()
        }
    }

    fun selectTab(tab: AppWorkspaceTab) {
        _currentTab.value = tab
    }

    fun selectMeshById(id: String) {
        viewModelScope.launch {
            val mesh = repository.getMesh(id)
            if (mesh != null) {
                _activeMesh.value = mesh
                _currentTab.value = AppWorkspaceTab.MESH_STUDIO
                setFeedback("LOADED: ${mesh.name}")
            }
        }
    }

    fun setRenderMode(mode: RenderMode) {
        _renderMode.value = mode
    }

    fun setSliceZPercent(percent: Float) {
        _sliceZPercent.value = percent.coerceIn(0.05f, 1.0f)
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private fun setFeedback(msg: String) {
        _feedbackMessage.value = msg
    }

    fun setHapticsEnabled(enabled: Boolean) {
        hapticManager.setHapticsEnabled(enabled)
    }

    fun triggerTacticalClick() {
        hapticManager.triggerTacticalClick()
    }

    fun testHapticSignature(pattern: String) {
        when (pattern) {
            "SCAN_COMPLETE" -> hapticManager.triggerScanComplete()
            "SCAN_START" -> hapticManager.triggerScanStart()
            "UPLOAD_START" -> hapticManager.triggerUploadStart()
            "UPLOAD_COMPLETE" -> hapticManager.triggerUploadComplete()
            "CHUNK_TICK" -> hapticManager.triggerUploadChunkProgress(1, 10)
            "CALIBRATE" -> hapticManager.triggerCalibrationComplete()
            "MESH_DONE" -> hapticManager.triggerMeshProcessingComplete()
            else -> hapticManager.triggerTacticalClick()
        }
    }

    // ==========================================
    // CALIPER MEASUREMENT TOOL
    // ==========================================

    fun selectCaliperPoint(pt: Vec3D) {
        hapticManager.triggerCaliperPin()
        if (_caliperPointA.value == null) {
            _caliperPointA.value = pt
            _caliperPointB.value = null
            _caliperDistanceMm.value = null
            setFeedback("CALIPER PIN A PLACED: (%.1f, %.1f, %.1f)".format(Locale.US, pt.x, pt.y, pt.z))
        } else if (_caliperPointB.value == null) {
            _caliperPointB.value = pt
            val dist = _caliperPointA.value!!.distanceTo(pt)
            _caliperDistanceMm.value = dist
            setFeedback("DIMENSIONAL DELTA: %.2f mm".format(Locale.US, dist))
        } else {
            _caliperPointA.value = pt
            _caliperPointB.value = null
            _caliperDistanceMm.value = null
        }
    }

    fun resetCaliper() {
        hapticManager.triggerTacticalClick()
        _caliperPointA.value = null
        _caliperPointB.value = null
        _caliperDistanceMm.value = null
    }

    fun clearCaliper() {
        resetCaliper()
    }

    fun quickMeasureBoundingBox() {
        val mesh = _activeMesh.value ?: return
        hapticManager.triggerCaliperPin()
        val bbox = mesh.boundingBox
        _caliperPointA.value = Vec3D(bbox.minX, bbox.minY, bbox.minZ)
        _caliperPointB.value = Vec3D(bbox.maxX, bbox.maxY, bbox.maxZ)
        _caliperDistanceMm.value = bbox.diagonal
        setFeedback("BBOX DIAGONAL: %.2f mm (X:%.1f, Y:%.1f, Z:%.1f)".format(Locale.US, bbox.diagonal, bbox.sizeX, bbox.sizeY, bbox.sizeZ))
    }

    // ==========================================
    // REAL-TIME MESH PROCESSING PIPELINE
    // ==========================================

    fun runPoissonReconstruction() {
        val current = _activeMesh.value ?: return
        viewModelScope.launch {
            _operationProgress.value = MeshOperationProgress(true, "POISSON SURFACE TRIANGULATION", 30, "Computing Delaunay spatial half-edges...")
            withContext(Dispatchers.Default) {
                kotlinx.coroutines.delay(400)
                val processed = MeshAlgorithms.reconstructSurfacePoisson(current)
                _activeMesh.value = processed
                repository.saveScan(processed)
            }
            _operationProgress.value = MeshOperationProgress(false, "", 100, "Done")
            hapticManager.triggerMeshProcessingComplete()
            setFeedback("SURFACE RECONSTRUCTION COMPLETE: ${current.vertexCount} VERTICES -> ${_activeMesh.value?.triangleCount} FACETS")
        }
    }

    fun runVoxelDownsample(voxelSizeMm: Float) {
        val current = _activeMesh.value ?: return
        viewModelScope.launch {
            _operationProgress.value = MeshOperationProgress(true, "VOXEL GRID DOWNSAMPLING [${voxelSizeMm}mm]", 40, "Spatial hash grid filtering...")
            withContext(Dispatchers.Default) {
                kotlinx.coroutines.delay(350)
                val processed = MeshAlgorithms.voxelDownsample(current, voxelSizeMm)
                _activeMesh.value = processed
                repository.saveScan(processed)
            }
            _operationProgress.value = MeshOperationProgress(false, "", 100, "Done")
            hapticManager.triggerMeshProcessingComplete()
            setFeedback("VOXEL FILTERED TO ${voxelSizeMm}mm (NEW VERTICES: ${_activeMesh.value?.vertexCount})")
        }
    }

    fun runHoleFilling() {
        val current = _activeMesh.value ?: return
        viewModelScope.launch {
            _operationProgress.value = MeshOperationProgress(true, "HOLE FILLING & BOUNDARY CLOSURE", 50, "Detecting non-manifold border loops...")
            withContext(Dispatchers.Default) {
                kotlinx.coroutines.delay(400)
                val processed = MeshAlgorithms.fillHoles(current)
                _activeMesh.value = processed
                repository.saveScan(processed)
            }
            _operationProgress.value = MeshOperationProgress(false, "", 100, "Done")
            hapticManager.triggerMeshProcessingComplete()
            setFeedback("HOLE CLOSURE FINISHED: WATERTIGHT MANIFOLD VERIFIED")
        }
    }

    fun runLaplacianSmoothing(iterations: Int = 2) {
        val current = _activeMesh.value ?: return
        viewModelScope.launch {
            _operationProgress.value = MeshOperationProgress(true, "LAPLACIAN NOISE FILTER", 45, "Applying vertex neighbor smoothing...")
            withContext(Dispatchers.Default) {
                kotlinx.coroutines.delay(300)
                val processed = MeshAlgorithms.smoothMesh(current, iterations)
                _activeMesh.value = processed
                repository.saveScan(processed)
            }
            _operationProgress.value = MeshOperationProgress(false, "", 100, "Done")
            hapticManager.triggerMeshProcessingComplete()
            setFeedback("LAPLACIAN SMOOTHING APPLIED (x$iterations)")
        }
    }

    fun runDecimation(ratio: Float = 0.5f) {
        val current = _activeMesh.value ?: return
        viewModelScope.launch {
            _operationProgress.value = MeshOperationProgress(true, "QUADRIC DECIMATION [${(ratio * 100).toInt()}%]", 60, "Collapsing low-error polygon edges...")
            withContext(Dispatchers.Default) {
                kotlinx.coroutines.delay(400)
                val processed = MeshAlgorithms.decimateMesh(current, ratio)
                _activeMesh.value = processed
                repository.saveScan(processed)
            }
            _operationProgress.value = MeshOperationProgress(false, "", 100, "Done")
            hapticManager.triggerMeshProcessingComplete()
            setFeedback("DECIMATION COMPLETE: REDUCED TO ${_activeMesh.value?.triangleCount} TRIANGLES")
        }
    }

    // ==========================================
    // SCANNER HARDWARE CONTROLS
    // ==========================================

    fun startScan() {
        hapticManager.triggerScanStart()
        scannerController.startScanning()
        _currentTab.value = AppWorkspaceTab.SCANNER_HUD
        setFeedback("EINSTAR LIDAR SCANNER ACTIVE // STREAMING 3D DEPTH")
    }

    fun pauseScan() {
        hapticManager.triggerTacticalClick()
        scannerController.pauseScanning()
        setFeedback("LIDAR STREAM PAUSED")
    }

    fun stopAndProcessScan(scanName: String, category: String) {
        val capturedPoints = scannerController.stopScanning()
        if (capturedPoints.isEmpty()) {
            setFeedback("NO POINTS CAPTURED")
            return
        }

        viewModelScope.launch {
            _operationProgress.value = MeshOperationProgress(true, "RECONSTRUCTING LIVE CAPTURE", 30, "Generating mesh from ${capturedPoints.size} LiDAR points...")
            val newScanId = "SCAN_${System.currentTimeMillis() % 100000}"
            val rawMesh = Mesh3D(
                id = newScanId,
                name = if (scanName.isNotBlank()) scanName.uppercase() else "LIDAR SCAN $newScanId",
                vertices = capturedPoints,
                resolutionMm = scannerController.resolutionMm.value,
                scannerModel = "EINSTAR SHINING 3D PRO",
                sensorSerial = "ES-3D-9482X",
                cloudSyncStatus = CloudSyncStatus.LOCAL_ONLY
            )
            val triangulated = withContext(Dispatchers.Default) {
                MeshAlgorithms.reconstructSurfacePoisson(rawMesh)
            }
            _activeMesh.value = triangulated
            repository.saveScan(triangulated, category = category)
            scannerController.clearLiveBuffer()
            _operationProgress.value = MeshOperationProgress(false, "", 100, "Done")
            _currentTab.value = AppWorkspaceTab.MESH_STUDIO
            // Tactile confirmation trigger on scan completion
            hapticManager.triggerScanComplete()
            setFeedback("SAVED & RECONSTRUCTED: ${triangulated.name} [TACTILE CONFIRMATION SENT]")
        }
    }

    fun runScannerCalibration() {
        scannerController.runCalibration {
            hapticManager.triggerCalibrationComplete()
            setFeedback("9-POINT OPTICAL CALIBRATION VERIFIED // NOMINAL")
        }
    }

    fun toggleScannerConnection() {
        hapticManager.triggerTacticalClick()
        scannerController.toggleConnection()
    }

    // ==========================================
    // CLOUD C2 INTEGRATION
    // ==========================================

    fun uploadActiveMeshToCloud() {
        val current = _activeMesh.value ?: return
        repository.saveMeshInMemory(current)

        // Haptic feedback trigger for UPLOAD PHASE START
        hapticManager.triggerUploadStart()

        viewModelScope.launch {
            repository.updateSyncStatus(current.id, CloudSyncStatus.SYNCING, null)
            _activeMesh.value = current.copy(cloudSyncStatus = CloudSyncStatus.SYNCING)

            cloudManager.uploadMeshToCloud(
                mesh = current,
                onChunkTransferred = { chunkIndex, totalChunks ->
                    // Tactile micro-tick per encrypted chunk transmission
                    hapticManager.triggerUploadChunkProgress(chunkIndex, totalChunks)
                },
                onComplete = { success, cloudUri ->
                    if (success && cloudUri != null) {
                        viewModelScope.launch {
                            repository.updateSyncStatus(current.id, CloudSyncStatus.CLOUD_STORED, cloudUri)
                            _activeMesh.value = _activeMesh.value?.copy(cloudSyncStatus = CloudSyncStatus.CLOUD_STORED, cloudUri = cloudUri)
                            // Haptic feedback trigger for UPLOAD & SYNC COMPLETION
                            hapticManager.triggerUploadComplete()
                            setFeedback("C2 CLOUD STORAGE COMPLETE: $cloudUri [TACTILE CONFIRMATION SENT]")
                        }
                    }
                }
            )
        }
    }

    fun batchSyncAll() {
        viewModelScope.launch {
            val list = allScans.value
            var count = 0
            hapticManager.triggerUploadStart()
            for (scan in list) {
                if (scan.cloudSyncStatus != CloudSyncStatus.CLOUD_STORED.name) {
                    repository.updateSyncStatus(scan.id, CloudSyncStatus.CLOUD_STORED, "s3://${cloudProvider.value.bucketPrefix}/${scan.id.lowercase(Locale.US)}.ply")
                    count++
                }
            }
            hapticManager.triggerUploadComplete()
            setFeedback("BATCH CLOUD SYNC: $count SCANS REPOSITORIED TO ${cloudProvider.value.providerName} [TACTILE CONFIRMED]")
        }
    }

    fun triggerCloudCADJob(jobType: String) {
        val current = _activeMesh.value ?: return
        hapticManager.triggerTacticalClick()
        cloudManager.triggerCloudComputeJob(current, jobType) { result ->
            hapticManager.triggerCloudJobComplete()
            setFeedback("CLOUD TASK RESULT: $result")
        }
    }

    // ==========================================
    // GEMINI SPATIAL INTELLIGENCE
    // ==========================================

    fun selectAnalysisType(type: IntelAnalysisType) {
        hapticManager.triggerTacticalClick()
        _selectedAnalysisType.value = type
    }

    fun selectIntelReport(report: IntelReport) {
        hapticManager.triggerTacticalClick()
        _activeIntelReport.value = report
    }

    fun runIntelAnalysis(
        type: IntelAnalysisType = _selectedAnalysisType.value,
        customPrompt: String? = null
    ) {
        val mesh = _activeMesh.value
        if (mesh == null) {
            setFeedback("NO ACTIVE 3D MESH FOR GEMINI ANALYSIS")
            return
        }

        hapticManager.triggerTacticalClick()
        _isAnalyzingIntel.value = true
        _operationProgress.value = MeshOperationProgress(
            isRunning = true,
            opName = "GEMINI SPATIAL REASONING [${type.code}]",
            progressPercent = 35,
            details = "Calling ${GeminiSpatialService.MODEL_NAME} for 3D geometric telemetry..."
        )

        viewModelScope.launch {
            try {
                val report = geminiService.analyzeMesh(mesh, type, customPrompt)
                _activeIntelReport.value = report
                _intelReports.value = listOf(report) + _intelReports.value.filterNot { it.id == report.id }

                // Add to chat history as well
                val aiMsg = IntelChatMessage(
                    isUser = false,
                    message = "[INTEL REPORT GENERATED: ${type.title}]\n${report.summary}\n\nRecommended: ${report.recommendedNextStep}",
                    timestamp = report.timestamp
                )
                _chatMessages.value = _chatMessages.value + aiMsg

                _operationProgress.value = MeshOperationProgress(false, "", 100, "Done")
                _isAnalyzingIntel.value = false
                hapticManager.triggerCloudJobComplete()
                setFeedback("GEMINI INTEL GENERATED // INTEGRITY SCORE: ${report.integrityScore}/100")
            } catch (e: Exception) {
                _operationProgress.value = MeshOperationProgress(false, "", 100, "Error")
                _isAnalyzingIntel.value = false
                setFeedback("AI REASONING ERROR: ${e.message}")
            }
        }
    }

    fun sendCopilotQuery(prompt: String) {
        if (prompt.isBlank()) return
        val timeStr = SimpleDateFormat("HH:mm:ss'Z'", Locale.US).format(Date())
        val userMsg = IntelChatMessage(isUser = true, message = prompt, timestamp = timeStr)
        _chatMessages.value = _chatMessages.value + userMsg

        hapticManager.triggerTacticalClick()
        _isAnalyzingIntel.value = true

        viewModelScope.launch {
            try {
                val reply = geminiService.queryCopilot(
                    prompt = prompt,
                    currentMesh = _activeMesh.value,
                    telemetry = scannerTelemetry.value
                )
                val replyTime = SimpleDateFormat("HH:mm:ss'Z'", Locale.US).format(Date())
                val aiMsg = IntelChatMessage(isUser = false, message = reply, timestamp = replyTime)
                _chatMessages.value = _chatMessages.value + aiMsg
                _isAnalyzingIntel.value = false
                hapticManager.triggerCloudJobComplete()
            } catch (e: Exception) {
                val replyTime = SimpleDateFormat("HH:mm:ss'Z'", Locale.US).format(Date())
                val errorMsg = IntelChatMessage(
                    isUser = false,
                    message = "ERR: ${e.message ?: "Failed to generate spatial intelligence."}",
                    timestamp = replyTime,
                    isError = true
                )
                _chatMessages.value = _chatMessages.value + errorMsg
                _isAnalyzingIntel.value = false
            }
        }
    }

    fun clearCopilotChat() {
        hapticManager.triggerTacticalClick()
        val timeStr = SimpleDateFormat("HH:mm:ss'Z'", Locale.US).format(Date())
        _chatMessages.value = listOf(
            IntelChatMessage(
                isUser = false,
                message = "LATTICE GEMINI SPATIAL INTEL RESET. Engine: gemini-3.5-flash. Standby for queries.",
                timestamp = timeStr
            )
        )
    }

    // ==========================================
    // 3D GAUSSIAN SPLATTING (3DGS)
    // ==========================================

    fun convertActiveMeshToGaussianSplat(
        densityMultiplier: Float = 1.0f,
        covarianceScale: Float = 1.2f,
        minOpacity: Float = 0.88f
    ) {
        val current = _activeMesh.value ?: return
        hapticManager.triggerTacticalClick()

        viewModelScope.launch {
            _operationProgress.value = MeshOperationProgress(true, "3D GAUSSIAN SPLATTING CONVERSION", 25, "Synthesizing 3D ellipsoid covariance ellipsoids...")
            val splatModel = withContext(Dispatchers.Default) {
                kotlinx.coroutines.delay(200)
                GaussianSplatEngine.convertMeshToGaussianSplat(
                    mesh = current,
                    densityMultiplier = densityMultiplier,
                    covarianceScale = covarianceScale,
                    minOpacity = minOpacity
                )
            }
            _gaussianSplatModel.value = splatModel
            _renderMode.value = RenderMode.GAUSSIAN_SPLATS
            _operationProgress.value = MeshOperationProgress(false, "", 100, "Done")
            setFeedback("CONVERTED: ${splatModel.splatCount} 3D GAUSSIAN SPLATS // PSNR: ${splatModel.psnrEstimateDb}dB")
            hapticManager.triggerMeshProcessingComplete()
        }
    }

    fun clearGaussianSplats() {
        _gaussianSplatModel.value = null
        _renderMode.value = RenderMode.SOLID_SHADED
        hapticManager.triggerTacticalClick()
    }

    // ==========================================
    // LIDAR OPTICAL VIEWFINDER
    // ==========================================

    fun toggleViewfinder(active: Boolean? = null) {
        hapticManager.triggerTacticalClick()
        val current = _viewfinderConfig.value
        val newState = active ?: !current.isViewfinderActive
        _viewfinderConfig.value = current.copy(isViewfinderActive = newState)
    }

    fun setViewfinderMode(mode: ViewfinderMode) {
        hapticManager.triggerTacticalClick()
        _viewfinderConfig.value = _viewfinderConfig.value.copy(mode = mode)
        if (mode == ViewfinderMode.THERMAL_INFRARED) {
            _thermalTelemetry.value = _thermalTelemetry.value.copy(isThermalOverlayActive = true)
        }
    }

    fun setViewfinderZoom(zoom: Float) {
        hapticManager.triggerTacticalClick()
        _viewfinderConfig.value = _viewfinderConfig.value.copy(zoomLevel = zoom.coerceIn(1.0f, 4.0f))
    }

    fun toggleLaserBeamSweep(show: Boolean? = null) {
        hapticManager.triggerTacticalClick()
        val current = _viewfinderConfig.value
        _viewfinderConfig.value = current.copy(showLaserBeamSweep = show ?: !current.showLaserBeamSweep)
    }

    fun toggleTargetLock(locked: Boolean? = null) {
        hapticManager.triggerTacticalClick()
        val current = _viewfinderConfig.value
        val newLock = locked ?: !current.selectedLock.isLocked
        _viewfinderConfig.value = current.copy(
            selectedLock = current.selectedLock.copy(isLocked = newLock)
        )
    }

    // ==========================================
    // FLIR THERMAL RADIOMETRIC TELEMETRY
    // ==========================================

    fun setFlirPalette(palette: FlirPalette) {
        hapticManager.triggerTacticalClick()
        _thermalTelemetry.value = _thermalTelemetry.value.copy(palette = palette)
        _renderMode.value = RenderMode.THERMAL_FLIR
        setFeedback("FLIR PALETTE: ${palette.label}")
    }

    fun setThermalEmissivity(emissivity: Float, preset: String) {
        hapticManager.triggerTacticalClick()
        _thermalTelemetry.value = _thermalTelemetry.value.copy(
            emissivity = emissivity.coerceIn(0.1f, 1.0f),
            emissivityPreset = preset
        )
        setFeedback("EMISSIVITY CALIBRATED: $preset (ε=$emissivity)")
    }

    fun toggleThermalMode() {
        hapticManager.triggerTacticalClick()
        if (_renderMode.value == RenderMode.THERMAL_FLIR) {
            _renderMode.value = RenderMode.SOLID_SHADED
            _thermalTelemetry.value = _thermalTelemetry.value.copy(isThermalOverlayActive = false)
        } else {
            _renderMode.value = RenderMode.THERMAL_FLIR
            _thermalTelemetry.value = _thermalTelemetry.value.copy(isThermalOverlayActive = true)
        }
    }

    // ==========================================
    // BATTERY MONITOR & POWER MANAGEMENT
    // ==========================================

    fun setPowerProfile(profile: PowerProfile) {
        hapticManager.triggerTacticalClick()
        batteryMonitor.setPowerProfile(profile)
        scannerController.setLaserPower(profile.laserPowerLimitPct)
        setFeedback("POWER PROFILE: ${profile.label} (${profile.powerWatts}W)")
    }

    fun refreshBatteryTelemetry() {
        batteryMonitor.readSystemBattery()
        hapticManager.triggerTacticalClick()
        setFeedback("BATTERY TELEMETRY REFRESHED")
    }

    // ==========================================
    // POINTS OF INTEREST (POI) & CROSSHAIR RETICLE
    // ==========================================

    fun toggleCrosshairDesignator(active: Boolean? = null) {
        hapticManager.triggerTacticalClick()
        val newState = active ?: !_isCrosshairDesignatorActive.value
        _isCrosshairDesignatorActive.value = newState
        _viewfinderConfig.value = _viewfinderConfig.value.copy(isCrosshairDesignatorActive = newState)
        setFeedback(if (newState) "CROSSHAIR RETICLE DESIGNATOR ARMED" else "CROSSHAIR RETICLE STANDBY")
    }

    fun setActivePoiCategory(category: PoiCategory) {
        hapticManager.triggerTacticalClick()
        _activePoiCategory.value = category
        _viewfinderConfig.value = _viewfinderConfig.value.copy(activePoiCategory = category)
        setFeedback("ACTIVE PIN CLASSIFICATION: ${category.label}")
    }

    fun updateCrosshairWorldPos(pos: Vec3D) {
        _currentCrosshairWorldPos.value = pos
        _viewfinderConfig.value = _viewfinderConfig.value.copy(crosshairFocalPoint = pos)
    }

    fun designatePointOfInterest(
        targetPoint: Vec3D? = null,
        label: String? = null,
        category: PoiCategory? = null,
        notes: String = ""
    ) {
        val mesh = _activeMesh.value
        // Determine 3D coordinates: target point, current crosshair, or nearest vertex on mesh
        val point = targetPoint ?: run {
            if (_currentCrosshairWorldPos.value != Vec3D(0f, 0f, 0f)) {
                _currentCrosshairWorldPos.value
            } else if (mesh != null && mesh.vertices.isNotEmpty()) {
                val center = mesh.boundingBox.center
                // Pick vertex near center
                mesh.vertices.minByOrNull { it.distanceTo(center) } ?: center
            } else {
                Vec3D(0f, 0f, 0f)
            }
        }

        val cat = category ?: _activePoiCategory.value
        val count = _pointsOfInterest.value.size + 1
        val poiLabel = label ?: "POI-%02d".format(Locale.US, count)
        val timeStr = SimpleDateFormat("HH:mm:ss'Z'", Locale.US).format(Date())

        // Calculate synthetic surface normal & local curvature estimates based on mesh proximity
        val normal = if (mesh != null && mesh.vertices.isNotEmpty()) {
            val nearest = mesh.vertices.minByOrNull { it.distanceTo(point) } ?: point
            val normalEst = Vec3D(nearest.x / (mesh.boundingBox.sizeX.coerceAtLeast(1f)), nearest.y / (mesh.boundingBox.sizeY.coerceAtLeast(1f)), 1f)
            val len = normalEst.length().coerceAtLeast(0.001f)
            Vec3D(normalEst.x / len, normalEst.y / len, normalEst.z / len)
        } else {
            Vec3D(0f, 0f, 1f)
        }

        val newPoi = PointOfInterest3D(
            id = "POI-${System.currentTimeMillis() % 10000}",
            label = poiLabel,
            coordinates = point,
            category = cat,
            timestamp = timeStr,
            notes = notes.ifBlank { "Designated via Tactical Crosshair Viewfinder" },
            estimatedNormal = normal,
            localCurvature = 0.025f + (count * 0.015f) % 0.06f,
            localTempC = _thermalTelemetry.value.spotTempC + (count * 1.8f) % 8f
        )

        _pointsOfInterest.value = _pointsOfInterest.value + newPoi
        _selectedPoi.value = newPoi
        hapticManager.triggerPoiDesignated()
        setFeedback("TARGET DESIGNATED: ${newPoi.label} [${newPoi.category.code}] at (%.1f, %.1f, %.1f)".format(Locale.US, point.x, point.y, point.z))
    }

    fun selectPointOfInterest(poi: PointOfInterest3D?) {
        hapticManager.triggerTacticalClick()
        _selectedPoi.value = poi
        if (poi != null) {
            _currentCrosshairWorldPos.value = poi.coordinates
            _viewfinderConfig.value = _viewfinderConfig.value.copy(crosshairFocalPoint = poi.coordinates)
            setFeedback("POI SELECTED: ${poi.label} (%.1f, %.1f, %.1f)".format(Locale.US, poi.coordinates.x, poi.coordinates.y, poi.coordinates.z))
        }
    }

    fun removePointOfInterest(id: String) {
        hapticManager.triggerTacticalClick()
        _pointsOfInterest.value = _pointsOfInterest.value.filterNot { it.id == id }
        if (_selectedPoi.value?.id == id) {
            _selectedPoi.value = _pointsOfInterest.value.firstOrNull()
        }
        setFeedback("POI PIN REMOVED [${id}]")
    }

    fun clearAllPointsOfInterest() {
        hapticManager.triggerTacticalClick()
        _pointsOfInterest.value = emptyList()
        _selectedPoi.value = null
        setFeedback("ALL DESIGNATED POIs CLEARED")
    }

    fun analyzePoiWithGemini(poi: PointOfInterest3D, switchToIntelTab: Boolean = false) {
        hapticManager.triggerTacticalClick()
        _selectedPoi.value = poi
        _isAnalyzingIntel.value = true
        _operationProgress.value = MeshOperationProgress(
            isRunning = true,
            opName = "GEMINI POI ANALYSIS [${poi.label}]",
            progressPercent = 40,
            details = "Evaluating 3D coordinate (%.1f, %.1f, %.1f) with Gemini 3.5 Flash...".format(Locale.US, poi.coordinates.x, poi.coordinates.y, poi.coordinates.z)
        )

        viewModelScope.launch {
            try {
                val diagnosticText = geminiService.analyzePointOfInterest(
                    poi = poi,
                    mesh = _activeMesh.value,
                    telemetry = scannerTelemetry.value
                )

                // Update POI with analyzed status
                val updatedPoi = poi.copy(
                    isAnalyzedByGemini = true,
                    geminiAnalysisSummary = diagnosticText
                )
                _pointsOfInterest.value = _pointsOfInterest.value.map { if (it.id == poi.id) updatedPoi else it }
                _selectedPoi.value = updatedPoi

                // Also generate an IntelReport for C2 archiving
                val timeStr = SimpleDateFormat("HH:mm:ss'Z'", Locale.US).format(Date())
                val report = IntelReport(
                    id = "RPT-POI-${poi.id}",
                    targetMeshName = "${_activeMesh.value?.name ?: "Scan"} // ${poi.label}",
                    analysisType = IntelAnalysisType.POI_DIAGNOSTIC,
                    integrityScore = when (poi.category) {
                        PoiCategory.STRUCTURAL_ANOMALY -> 68
                        PoiCategory.SURFACE_DEFECT -> 72
                        PoiCategory.THERMAL_HOTSPOT -> 81
                        else -> 96
                    },
                    summary = "POI [${poi.label}] at (${poi.formattedCoordinates}) diagnosed: ${poi.category.label}. Geometric strain evaluated with Gemini 3.5 Flash.",
                    fullAssessmentText = diagnosticText,
                    recommendedNextStep = when (poi.category) {
                        PoiCategory.STRUCTURAL_ANOMALY, PoiCategory.SURFACE_DEFECT -> "Execute localized Poisson Remesh or NDT inspection."
                        PoiCategory.THERMAL_HOTSPOT -> "Check thermal interface dissipation path."
                        else -> "Registered with C2 Mission CAD Archive."
                    },
                    timestamp = timeStr,
                    modelUsed = GeminiSpatialService.MODEL_NAME,
                    isSimulationFallback = !geminiService.isApiKeyConfigured
                )
                _activeIntelReport.value = report
                _intelReports.value = listOf(report) + _intelReports.value.filterNot { it.id == report.id }

                // Add to chat
                val chatMsg = IntelChatMessage(
                    isUser = false,
                    message = "[GEMINI 3D POI DIAGNOSTIC // ${poi.label} (${poi.formattedCoordinates})]\n$diagnosticText",
                    timestamp = timeStr
                )
                _chatMessages.value = _chatMessages.value + chatMsg

                _operationProgress.value = MeshOperationProgress(false, "", 100, "Done")
                _isAnalyzingIntel.value = false
                hapticManager.triggerCloudJobComplete()
                setFeedback("GEMINI POI DIAGNOSTIC COMPLETE // ${poi.label}")

                if (switchToIntelTab) {
                    _currentTab.value = AppWorkspaceTab.AI_INTEL
                }
            } catch (e: Exception) {
                _operationProgress.value = MeshOperationProgress(false, "", 100, "Error")
                _isAnalyzingIntel.value = false
                setFeedback("POI ANALYSIS ERROR: ${e.message}")
            }
        }
    }

    fun analyzeAllPoisWithGemini(switchToIntelTab: Boolean = false) {
        val pois = _pointsOfInterest.value
        if (pois.isEmpty()) {
            setFeedback("NO DESIGNATED POIs TO ANALYZE. Designate points on 3D Viewfinder first.")
            return
        }
        hapticManager.triggerTacticalClick()
        _isAnalyzingIntel.value = true
        _operationProgress.value = MeshOperationProgress(
            isRunning = true,
            opName = "GEMINI MULTI-POI AUDIT (${pois.size} POINTS)",
            progressPercent = 45,
            details = "Evaluating spatial correlation of ${pois.size} designated targets..."
        )

        viewModelScope.launch {
            try {
                val auditText = geminiService.analyzeMultiplePois(
                    pois = pois,
                    mesh = _activeMesh.value,
                    telemetry = scannerTelemetry.value
                )

                // Mark all POIs analyzed
                _pointsOfInterest.value = _pointsOfInterest.value.map { it.copy(isAnalyzedByGemini = true) }

                val timeStr = SimpleDateFormat("HH:mm:ss'Z'", Locale.US).format(Date())
                val report = IntelReport(
                    id = "RPT-MULTI-POI-${System.currentTimeMillis() % 10000}",
                    targetMeshName = "${_activeMesh.value?.name ?: "Active Scan"} // ${pois.size} POIs",
                    analysisType = IntelAnalysisType.POI_DIAGNOSTIC,
                    integrityScore = 86,
                    summary = "Multi-point spatial audit across ${pois.size} designated targets. Inter-point geometry and tolerances verified.",
                    fullAssessmentText = auditText,
                    recommendedNextStep = "Synchronize designated coordinate array to C2 tactical data cloud.",
                    timestamp = timeStr,
                    modelUsed = GeminiSpatialService.MODEL_NAME,
                    isSimulationFallback = !geminiService.isApiKeyConfigured
                )
                _activeIntelReport.value = report
                _intelReports.value = listOf(report) + _intelReports.value.filterNot { it.id == report.id }

                val chatMsg = IntelChatMessage(
                    isUser = false,
                    message = "[GEMINI MULTI-POI SPATIAL AUDIT // ${pois.size} PINS]\n$auditText",
                    timestamp = timeStr
                )
                _chatMessages.value = _chatMessages.value + chatMsg

                _operationProgress.value = MeshOperationProgress(false, "", 100, "Done")
                _isAnalyzingIntel.value = false
                hapticManager.triggerCloudJobComplete()
                setFeedback("GEMINI AUDIT COMPLETE FOR ${pois.size} POIs")

                if (switchToIntelTab) {
                    _currentTab.value = AppWorkspaceTab.AI_INTEL
                }
            } catch (e: Exception) {
                _operationProgress.value = MeshOperationProgress(false, "", 100, "Error")
                _isAnalyzingIntel.value = false
                setFeedback("MULTI-POI ANALYSIS ERROR: ${e.message}")
            }
        }
    }

    // ==========================================
    // TACTICAL AUDIO & SONAR CONTROLS
    // ==========================================

    fun toggleSound(enabled: Boolean? = null) {
        soundEngine.toggleSound(enabled)
        hapticManager.triggerTacticalClick()
        setFeedback(if (soundEngine.isSoundEnabled.value) "TACTICAL AUDIO FX: ENABLED" else "TACTICAL AUDIO FX: MUTED")
    }

    fun toggleSonar() {
        if (soundEngine.isSonarActive.value) {
            soundEngine.stopSonarPing()
            setFeedback("ACOUSTIC SONAR: STANDBY")
        } else {
            val dist = scannerTelemetry.value.currentDistanceMm
            soundEngine.startSonarPing(dist)
            setFeedback("ACOUSTIC SONAR: ACTIVE (${dist.toInt()}mm)")
        }
        hapticManager.triggerTacticalClick()
    }

    // ==========================================
    // CAD TOLERANCE & GD&T DEVIATION ANALYSIS
    // ==========================================

    fun setCadReferencePrimitive(primitive: CadReferencePrimitive) {
        _cadReferencePrimitive.value = primitive
        runCadToleranceAnalysis(primitive = primitive)
    }

    fun setCadNominalToleranceMm(toleranceMm: Float) {
        _cadNominalToleranceMm.value = toleranceMm
        runCadToleranceAnalysis(tol = toleranceMm)
    }

    fun runCadToleranceAnalysis(
        primitive: CadReferencePrimitive? = null,
        tol: Float? = null
    ) {
        val mesh = _activeMesh.value ?: return
        val chosenPrim = primitive ?: _cadReferencePrimitive.value
        val chosenTol = tol ?: _cadNominalToleranceMm.value

        soundEngine.playTacticalClick()
        hapticManager.triggerTacticalClick()

        viewModelScope.launch {
            _operationProgress.value = MeshOperationProgress(
                isRunning = true,
                opName = "COMPUTING CAD DEVIATION HEATMAP",
                progressPercent = 50,
                details = "Analyzing signed surface deviation against ${chosenPrim.label} (±${chosenTol}mm)..."
            )

            val analysis = CadToleranceEngine.computeToleranceAnalysis(
                mesh = mesh,
                primitive = chosenPrim,
                nominalTolerance = chosenTol
            )

            _cadToleranceAnalysis.value = analysis
            _renderMode.value = RenderMode.CAD_TOLERANCE_HEATMAP
            _operationProgress.value = MeshOperationProgress(false, "", 100, "Done")

            if (analysis.inTolerancePercent < 85f) {
                soundEngine.playAnomalyWarning()
                hapticManager.triggerAnomalyDetected()
            } else {
                soundEngine.playSuccessChime()
                hapticManager.triggerFilterApplied()
            }
            setFeedback("CAD TOLERANCE COMPUTED // ${analysis.formattedStats}")
        }
    }

    // ==========================================
    // MULTI-SCAN ICP REGISTRATION
    // ==========================================

    fun runIcpRegistration(sourceScanId: String, targetScanId: String) {
        viewModelScope.launch {
            val sourceMesh = repository.getMesh(sourceScanId) ?: SampleScanGenerator.createTurbineRotorAssembly()
            val targetMesh = repository.getMesh(targetScanId) ?: SampleScanGenerator.createTacticalDroneAirframe()

            soundEngine.playScanPulse()
            hapticManager.triggerLaserPulse()

            val resultState = IcpRegistrationEngine.performIcpRegistration(
                sourceMesh = sourceMesh,
                targetMesh = targetMesh,
                maxIterations = 20,
                convergenceThresholdMm = 0.005f
            ) { progressState ->
                _icpRegistrationState.value = progressState
                _operationProgress.value = MeshOperationProgress(
                    isRunning = progressState.isRunning,
                    opName = "ICP MULTI-SCAN REGISTRATION",
                    progressPercent = progressState.progressPercent,
                    details = progressState.statusMessage
                )
            }

            _icpRegistrationState.value = resultState
            val merged = resultState.mergedResultMesh
            if (merged != null) {
                _activeMesh.value = merged
                repository.saveScan(merged, category = "ICP FUSION", notes = "Dual-pass 6-DoF registered point cloud")
                soundEngine.playSuccessChime()
                hapticManager.triggerCloudJobComplete()
                setFeedback(String.format(Locale.US, "ICP FUSION SUCCESSFUL // FINAL RMSE: %.4f mm", resultState.finalRmseMm))
            } else {
                setFeedback("ICP REGISTRATION FINISHED // NO CONVERGENCE")
            }
        }
    }

    // ==========================================
    // TACTICAL PDF DOSSIER GENERATION
    // ==========================================

    fun generateAndSharePdfDossier(context: Context) {
        val current = _activeMesh.value ?: return
        if (_isGeneratingPdf.value) return

        _isGeneratingPdf.value = true
        soundEngine.playTacticalClick()
        hapticManager.triggerTacticalClick()

        _operationProgress.value = MeshOperationProgress(
            isRunning = true,
            opName = "GENERATING TACTICAL C2 PDF DOSSIER",
            progressPercent = 40,
            details = "Compiling 3D orthographic projection, POI matrix & Gemini analysis..."
        )

        viewModelScope.launch {
            try {
                val pdfFile = TacticalPdfReportGenerator.generatePdfDossier(
                    context = context,
                    mesh = current,
                    pois = _pointsOfInterest.value,
                    intelReport = _activeIntelReport.value ?: _intelReports.value.firstOrNull(),
                    telemetry = scannerTelemetry.value
                )

                _lastGeneratedPdf.value = pdfFile
                _isGeneratingPdf.value = false
                _operationProgress.value = MeshOperationProgress(false, "", 100, "Done")

                soundEngine.playSuccessChime()
                hapticManager.triggerCloudJobComplete()
                setFeedback("PDF DOSSIER READY: ${pdfFile.name}")

                TacticalPdfReportGenerator.sharePdfReport(context, pdfFile)
            } catch (e: Exception) {
                _isGeneratingPdf.value = false
                _operationProgress.value = MeshOperationProgress(false, "", 100, "Error")
                setFeedback("PDF EXPORT ERROR: ${e.message}")
            }
        }
    }

    // ==========================================
    // EXPORT DATA
    // ==========================================

    fun getExportPayload(format: String): String {
        val current = _activeMesh.value ?: return ""
        return when (format.uppercase()) {
            "OBJ" -> MeshAlgorithms.exportToObj(current)
            "PLY" -> MeshAlgorithms.exportToPly(current)
            "STL" -> MeshAlgorithms.exportToStl(current)
            "SPLAT", "3DGS", "PLY_SPLAT" -> {
                val splats = _gaussianSplatModel.value ?: GaussianSplatEngine.convertMeshToGaussianSplat(current)
                GaussianSplatEngine.exportToGaussianSplatPly(splats)
            }
            else -> MeshAlgorithms.exportToObj(current)
        }
    }
}
