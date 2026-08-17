package com.example

import com.example.ai.GeminiSpatialService
import com.example.ai.IntelAnalysisType
import com.example.engine.SampleScanGenerator
import com.example.model.ScannerTelemetry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GeminiSpatialIntelTest {

    private lateinit var service: GeminiSpatialService

    @Before
    fun setUp() {
        service = GeminiSpatialService()
    }

    @Test
    fun testModelNameAndConstants() {
        assertEquals("gemini-3.5-flash", GeminiSpatialService.MODEL_NAME)
    }

    @Test
    fun testStructuralAuditAnalysis() = runBlocking {
        val mesh = SampleScanGenerator.createTurbineRotorAssembly()
        val report = service.analyzeMesh(mesh, IntelAnalysisType.STRUCTURAL_AUDIT)

        assertNotNull(report)
        assertEquals(mesh.name, report.targetMeshName)
        assertEquals(IntelAnalysisType.STRUCTURAL_AUDIT, report.analysisType)
        assertTrue("Integrity score should be between 0 and 100", report.integrityScore in 0..100)
        assertTrue(report.summary.isNotBlank())
        assertTrue(report.fullAssessmentText.contains("LATTICE GEMINI SPATIAL REASONING REPORT"))
        assertTrue(report.fullAssessmentText.contains("GEOMETRIC INTEGRITY ANALYSIS"))
        assertEquals("gemini-3.5-flash", report.modelUsed)
    }

    @Test
    fun testSatcomOptimizationAnalysis() = runBlocking {
        val mesh = SampleScanGenerator.createTacticalDroneAirframe()
        val report = service.analyzeMesh(mesh, IntelAnalysisType.SATCOM_OPTIMIZATION)

        assertNotNull(report)
        assertEquals(IntelAnalysisType.SATCOM_OPTIMIZATION, report.analysisType)
        assertTrue(report.fullAssessmentText.contains("SATCOM TRANSMISSION PROFILE"))
        assertTrue(report.recommendedNextStep.isNotBlank())
    }

    @Test
    fun testGdtToleranceAnalysis() = runBlocking {
        val mesh = SampleScanGenerator.createDefenseBreechblock()
        val report = service.analyzeMesh(mesh, IntelAnalysisType.CAD_TOLERANCES)

        assertNotNull(report)
        assertEquals(IntelAnalysisType.CAD_TOLERANCES, report.analysisType)
        assertTrue(report.summary.contains("bounding", ignoreCase = true) || report.summary.contains("tolerance", ignoreCase = true) || report.summary.contains("GD&T", ignoreCase = true))
    }

    @Test
    fun testCopilotQueryHandling() = runBlocking {
        val mesh = SampleScanGenerator.createTurbineRotorAssembly()
        val telemetry = ScannerTelemetry()

        val reply1 = service.queryCopilot("What is the optimal Poisson octree depth?", mesh, telemetry)
        assertTrue(reply1.contains("Poisson", ignoreCase = true) || reply1.contains("Depth", ignoreCase = true))

        val reply2 = service.queryCopilot("How to optimize SATCOM decimation?", mesh, telemetry)
        assertTrue(reply2.contains("decimat", ignoreCase = true) || reply2.contains("bandwidth", ignoreCase = true) || reply2.contains("SATCOM", ignoreCase = true))

        val reply3 = service.queryCopilot("Is this mesh watertight for 3D printing?", mesh, telemetry)
        assertTrue(reply3.contains("watertight", ignoreCase = true) || reply3.contains("manifold", ignoreCase = true))
    }
}
