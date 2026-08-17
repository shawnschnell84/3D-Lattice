package com.example

import com.example.engine.GaussianSplatEngine
import com.example.engine.SampleScanGenerator
import com.example.model.BatteryPackTelemetry
import com.example.model.FlirPalette
import com.example.model.PowerProfile
import com.example.model.ThermalTelemetryData
import com.example.model.ViewfinderConfig
import com.example.model.ViewfinderMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TacticalFeaturesTest {

    @Test
    fun testGaussianSplatConversion() {
        val droneMesh = SampleScanGenerator.createTacticalDroneAirframe()
        assertTrue("Drone mesh must have vertices", droneMesh.vertexCount > 0)

        val splatModel = GaussianSplatEngine.convertMeshToGaussianSplat(
            mesh = droneMesh,
            densityMultiplier = 1.0f,
            covarianceScale = 1.2f,
            minOpacity = 0.88f
        )

        assertNotNull(splatModel)
        assertTrue("Splat model must contain splats", splatModel.splatCount > 0)
        assertTrue("PSNR estimate should be high quality", splatModel.psnrEstimateDb >= 25f)
        assertEquals(splatModel.splatCount, splatModel.splats.size)

        val plyExport = GaussianSplatEngine.exportToGaussianSplatPly(splatModel)
        assertTrue("PLY export must contain header", plyExport.startsWith("ply\nformat ascii 1.0"))
        assertTrue("PLY export must declare elements", plyExport.contains("element vertex ${splatModel.splatCount}"))
    }

    @Test
    fun testBatteryTelemetryBalancing() {
        val telemetry = BatteryPackTelemetry(
            packStateOfChargePercent = 94,
            packVoltageV = 14.82f,
            dischargeCurrentAmps = 1.84f,
            activePowerWatts = 27.2f
        )

        assertEquals(94, telemetry.packStateOfChargePercent)
        assertEquals(14.82f, telemetry.packVoltageV, 0.01f)
        assertEquals(4, telemetry.cellVoltages.size)
        assertTrue("All cells in nominal test should be balanced", telemetry.cellVoltages.all { it.isBalanced })
        assertEquals(PowerProfile.BALANCED_C2, telemetry.powerProfile)
    }

    @Test
    fun testThermalAndLidarViewfinderState() {
        val thermal = ThermalTelemetryData(
            palette = FlirPalette.IRONBOW,
            spotTempC = 36.8f,
            minTempC = 19.4f,
            maxTempC = 68.2f
        )

        assertEquals(FlirPalette.IRONBOW, thermal.palette)
        assertTrue("Max temp should be higher than min temp", thermal.maxTempC > thermal.minTempC)

        val viewfinder = ViewfinderConfig(
            mode = ViewfinderMode.TACTICAL_OPTICAL,
            zoomLevel = 2.0f,
            isViewfinderActive = true
        )

        assertTrue(viewfinder.isViewfinderActive)
        assertEquals(2.0f, viewfinder.zoomLevel, 0.01f)
        assertTrue(viewfinder.selectedLock.isLocked)
    }
}
