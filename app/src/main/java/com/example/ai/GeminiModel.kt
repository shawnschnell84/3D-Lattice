package com.example.ai

import com.example.model.Mesh3D

enum class IntelAnalysisType(val title: String, val code: String, val description: String) {
    STRUCTURAL_AUDIT(
        title = "STRUCTURAL INTEGRITY & DEFECT AUDIT",
        code = "STRUCT-AUDIT",
        description = "Analyzes mesh volume, surface area, boundary holes, and watertight status for structural anomalies and load bearing."
    ),
    SATCOM_OPTIMIZATION(
        title = "SATCOM TRANSMISSION & DECIMATION ADVISORY",
        code = "SATCOM-DECIMATE",
        description = "Recommends tactical decimation factor, compression targets, and bandwidth conservation for low-throughput C2 datalinks."
    ),
    CAD_TOLERANCES(
        title = "DIMENSIONAL TOLERANCING & GD&T SPEC",
        code = "GDT-TOLERANCE",
        description = "Evaluates spatial bounding box dimensions, aspect ratios, and precision tolerances against aerospace/tactical specs."
    ),
    REVERSE_ENGINEERING(
        title = "REVERSE ENGINEERING & SURFACE BLUEPRINT",
        code = "REV-ENG-CAD",
        description = "Generates CAD feature breakdown, draft angle considerations, and CNC/additive fabrication guidelines."
    ),
    MANIFOLD_REPAIR(
        title = "POISSON RECONSTRUCTION & VOID REPAIR",
        code = "POISSON-REPAIR",
        description = "Calculates optimal octree depth, Laplacian smoothing passes, and hole filling strategy for 3D watertightness."
    ),
    TACTICAL_RECON(
        title = "TACTICAL RECON & ASSET CLASSIFICATION",
        code = "RECON-TARGET",
        description = "Performs geometric feature matching and operational classification of scanned tactical object or terrain."
    ),
    POI_DIAGNOSTIC(
        title = "CROSSHAIR POINT OF INTEREST (POI) DIAGNOSTIC",
        code = "POI-DIAG",
        description = "Performs localized spatial defect, thermal signature, GD&T dimensional deviation, and structural stress diagnosis at designated 3D crosshair coordinates."
    )
}

data class IntelReport(
    val id: String = System.currentTimeMillis().toString(),
    val targetMeshName: String,
    val analysisType: IntelAnalysisType,
    val integrityScore: Int, // 0-100
    val summary: String,
    val fullAssessmentText: String,
    val recommendedNextStep: String,
    val timestamp: String,
    val modelUsed: String = "gemini-3.5-flash",
    val isSimulationFallback: Boolean = false
)

data class IntelChatMessage(
    val id: String = System.currentTimeMillis().toString(),
    val isUser: Boolean,
    val message: String,
    val timestamp: String,
    val isError: Boolean = false
)
