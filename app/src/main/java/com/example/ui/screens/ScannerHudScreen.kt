package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.FlirPalette
import com.example.model.PowerProfile
import com.example.model.RenderMode
import com.example.model.ScannerConnectionState
import com.example.model.ViewfinderMode
import com.example.ui.components.MetricDisplayBox
import com.example.ui.components.Tactical3DCanvas
import com.example.ui.components.TacticalBadge
import com.example.ui.components.TacticalButton
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalHeaderTape
import com.example.ui.components.TacticalOutlinedButton
import com.example.ui.components.TacticalSliderRow
import com.example.ui.theme.LatticeAmber
import com.example.ui.theme.LatticeBlack
import com.example.ui.theme.LatticeBorder
import com.example.ui.theme.LatticeCard
import com.example.ui.theme.LatticeCyan
import com.example.ui.theme.LatticeEmerald
import com.example.ui.theme.LatticeRed
import com.example.ui.theme.LatticeSurface
import com.example.ui.theme.LatticeTextMuted
import com.example.ui.theme.LatticeTextPrimary
import com.example.ui.theme.LatticeTextSecondary
import com.example.ui.viewmodel.TacticalViewModel
import java.util.Locale

@Composable
fun ScannerHudScreen(
    viewModel: TacticalViewModel,
    modifier: Modifier = Modifier
) {
    val connState by viewModel.scannerConnection.collectAsStateWithLifecycle()
    val telemetry by viewModel.scannerTelemetry.collectAsStateWithLifecycle()
    val livePoints by viewModel.livePoints.collectAsStateWithLifecycle()
    val laserPower by viewModel.laserPower.collectAsStateWithLifecycle()
    val exposureMs by viewModel.exposureMs.collectAsStateWithLifecycle()
    val resolutionMm by viewModel.resolutionMm.collectAsStateWithLifecycle()
    val scanMode by viewModel.scanMode.collectAsStateWithLifecycle()
    val battery by viewModel.batteryTelemetry.collectAsStateWithLifecycle()
    val viewfinderConfig by viewModel.viewfinderConfig.collectAsStateWithLifecycle()
    val thermalTelemetry by viewModel.thermalTelemetry.collectAsStateWithLifecycle()
    val renderMode by viewModel.renderMode.collectAsStateWithLifecycle()
    val pointsOfInterest by viewModel.pointsOfInterest.collectAsStateWithLifecycle()
    val selectedPoi by viewModel.selectedPoi.collectAsStateWithLifecycle()
    val isCrosshairActive by viewModel.isCrosshairDesignatorActive.collectAsStateWithLifecycle()
    val activePoiCategory by viewModel.activePoiCategory.collectAsStateWithLifecycle()

    var showSaveDialog by remember { mutableStateOf(false) }
    var newScanName by remember { mutableStateOf("TARGET_RECON_${System.currentTimeMillis() % 1000}") }
    var newScanCategory by remember { mutableStateOf("DEFENSE / AIRFRAME") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LatticeBlack)
    ) {
        TacticalHeaderTape(
            title = "EINSTAR SHINING 3D // SENSOR HUD",
            subtitle = "IP: 192.168.10.42 // USB 3.2 GEN 2 // FOV: 43.4° x 32.5°",
            badgeText = connState.label,
            badgeColor = Color(connState.colorHex)
        )

        // Real-Time Tactical Power & Battery Status Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(LatticeSurface)
                .border(1.dp, LatticeBorder)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (battery.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                    contentDescription = "Battery Status",
                    tint = if (battery.packStateOfChargePercent > 25) LatticeEmerald else LatticeRed,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "BATT: ${battery.packStateOfChargePercent}% (${battery.packVoltageV}V)",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (battery.packStateOfChargePercent > 25) LatticeEmerald else LatticeRed
                )
                Text(
                    text = "// PWR: %.1fW".format(Locale.US, battery.activePowerWatts),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = LatticeTextSecondary
                )
                Text(
                    text = "// REMAIN: ${battery.remainingTimeMinutes / 60}h ${battery.remainingTimeMinutes % 60}m",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = LatticeCyan
                )
            }

            // Power Profile Badge
            Box(
                modifier = Modifier
                    .background(LatticeBlack, RoundedCornerShape(2.dp))
                    .border(1.dp, LatticeCyan, RoundedCornerShape(2.dp))
                    .clickable {
                        val next = when (battery.powerProfile) {
                            PowerProfile.MAX_PERFORMANCE -> PowerProfile.BALANCED_C2
                            PowerProfile.BALANCED_C2 -> PowerProfile.ECO_SURVEILLANCE
                            PowerProfile.ECO_SURVEILLANCE -> PowerProfile.STEALTH_STANDBY
                            PowerProfile.STEALTH_STANDBY -> PowerProfile.MAX_PERFORMANCE
                        }
                        viewModel.setPowerProfile(next)
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = battery.powerProfile.code,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = LatticeCyan
                )
            }
        }

        // 3D Viewport in HUD with LiDAR Viewfinder Overlay & Thermal Mapping
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.15f)
                .padding(6.dp)
        ) {
            Tactical3DCanvas(
                mesh = null,
                livePoints = livePoints,
                renderMode = renderMode,
                viewfinderConfig = viewfinderConfig,
                thermalTelemetry = thermalTelemetry,
                pointsOfInterest = pointsOfInterest,
                selectedPoi = selectedPoi,
                isCrosshairActive = isCrosshairActive,
                showBoundingBox = true,
                showAxes = true,
                onPoiSelected = { viewModel.selectPointOfInterest(it) },
                onDesignatePoint = { viewModel.updateCrosshairWorldPos(it) },
                onCrosshairTargetChanged = { viewModel.updateCrosshairWorldPos(it) },
                modifier = Modifier.fillMaxSize()
            )

            // Top-Center Rangefinder Distance Overlay
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .background(LatticeSurface.copy(alpha = 0.88f), RoundedCornerShape(2.dp))
                    .border(1.dp, Color(telemetry.distanceFeedback.colorHex), RoundedCornerShape(2.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "TARGET DISTANCE: %.0f mm".format(Locale.US, telemetry.currentDistanceMm),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(telemetry.distanceFeedback.colorHex)
                )
                Text(
                    text = telemetry.distanceFeedback.hint,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    color = LatticeTextSecondary
                )
            }

            // Top-Left LiDAR Viewfinder & Thermal Mode Selector Pills
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ViewfinderMode.values().forEach { mode ->
                    val isSelected = viewfinderConfig.mode == mode
                    Box(
                        modifier = Modifier
                            .background(
                                if (isSelected) LatticeCyan.copy(alpha = 0.25f) else LatticeSurface.copy(alpha = 0.85f),
                                RoundedCornerShape(2.dp)
                            )
                            .border(1.dp, if (isSelected) LatticeCyan else LatticeBorder, RoundedCornerShape(2.dp))
                            .clickable { viewModel.setViewfinderMode(mode) }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = mode.code,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) LatticeCyan else LatticeTextSecondary
                        )
                    }
                }
            }

            // Floating Viewfinder Target Lock & Zoom Bar on Top-Right
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                horizontalAlignment = Alignment.End
            ) {
                // Target Lock State
                Row(
                    modifier = Modifier
                        .background(LatticeSurface.copy(alpha = 0.9f), RoundedCornerShape(2.dp))
                        .border(1.dp, if (viewfinderConfig.selectedLock.isLocked) LatticeEmerald else LatticeBorder, RoundedCornerShape(2.dp))
                        .clickable { viewModel.toggleTargetLock() }
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (viewfinderConfig.selectedLock.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = "Target Lock",
                        tint = if (viewfinderConfig.selectedLock.isLocked) LatticeEmerald else LatticeTextMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (viewfinderConfig.selectedLock.isLocked) "TRG LOCK" else "ACQUIRE",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (viewfinderConfig.selectedLock.isLocked) LatticeEmerald else LatticeTextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Zoom Toggle Pill
                Row(
                    modifier = Modifier
                        .background(LatticeSurface.copy(alpha = 0.9f), RoundedCornerShape(2.dp))
                        .border(1.dp, LatticeCyan, RoundedCornerShape(2.dp))
                        .clickable {
                            val nextZoom = when (viewfinderConfig.zoomLevel) {
                                1.0f -> 2.0f
                                2.0f -> 4.0f
                                else -> 1.0f
                            }
                            viewModel.setViewfinderZoom(nextZoom)
                        }
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ZoomIn, contentDescription = null, tint = LatticeCyan, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "%.0fX".format(Locale.US, viewfinderConfig.zoomLevel),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = LatticeCyan
                    )
                }
            }

            // Radiometric Spot Temperature & Core Thermometer Display in Lower-Left Viewport
            if (viewfinderConfig.mode == ViewfinderMode.THERMAL_INFRARED || renderMode == RenderMode.THERMAL_FLIR) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .background(LatticeBlack.copy(alpha = 0.85f), RoundedCornerShape(2.dp))
                        .border(1.dp, LatticeRed, RoundedCornerShape(2.dp))
                        .padding(6.dp)
                ) {
                    Text(
                        text = "FLIR SPOT: %.1f°C".format(Locale.US, thermalTelemetry.spotTempC),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = LatticeRed
                    )
                    Text(
                        text = "RANGE: %.1f°C - %.1f°C".format(Locale.US, thermalTelemetry.minTempC, thermalTelemetry.maxTempC),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        color = LatticeTextSecondary
                    )
                    Text(
                        text = "PALETTE: ${thermalTelemetry.palette.code}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        color = LatticeAmber
                    )
                }
            }
        }

        // Tactical Controls & Telemetry Deck
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.95f)
                .background(LatticeSurface)
                .border(1.dp, LatticeBorder)
                .padding(8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Main Scanner Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (connState == ScannerConnectionState.SCANNING) {
                    TacticalButton(
                        text = "PAUSE",
                        icon = Icons.Default.Pause,
                        onClick = { viewModel.pauseScan() },
                        color = LatticeAmber,
                        modifier = Modifier.weight(1f),
                        testTag = "btn_pause_scan"
                    )
                    TacticalButton(
                        text = "FINISH & MESH",
                        icon = Icons.Default.Save,
                        onClick = { showSaveDialog = true },
                        color = LatticeCyan,
                        modifier = Modifier.weight(1.3f),
                        testTag = "btn_stop_mesh_scan"
                    )
                } else {
                    TacticalButton(
                        text = if (connState == ScannerConnectionState.PAUSED) "RESUME" else "START SWEEP SCAN",
                        icon = Icons.Default.PlayArrow,
                        onClick = { viewModel.startScan() },
                        color = LatticeCyan,
                        enabled = connState != ScannerConnectionState.DISCONNECTED,
                        modifier = Modifier.weight(1.3f),
                        testTag = "btn_start_scan"
                    )
                    TacticalOutlinedButton(
                        text = "CALIBRATE",
                        icon = Icons.Default.Adjust,
                        onClick = { viewModel.runScannerCalibration() },
                        modifier = Modifier.weight(0.9f),
                        testTag = "btn_calibrate"
                    )
                    TacticalOutlinedButton(
                        text = "AI RECON",
                        icon = Icons.Default.AutoAwesome,
                        onClick = {
                            viewModel.selectAnalysisType(com.example.ai.IntelAnalysisType.TACTICAL_RECON)
                            viewModel.selectTab(com.example.ui.viewmodel.AppWorkspaceTab.AI_INTEL)
                        },
                        color = LatticeCyan,
                        modifier = Modifier.weight(0.9f),
                        testTag = "btn_scanner_ai_recon"
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Real-time Telemetry Metrics Grid (including Battery, Thermal, and Point Cloud metrics)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MetricDisplayBox(
                    label = "POINT DENSITY",
                    value = "${telemetry.pointDensityPtsCm2}",
                    unit = "pts/cm²",
                    modifier = Modifier.weight(1f)
                )
                MetricDisplayBox(
                    label = "SENSOR TEMP",
                    value = "%.1f".format(Locale.US, telemetry.sensorTempC),
                    unit = "°C",
                    accentColor = if (telemetry.sensorTempC > 42f) LatticeRed else LatticeEmerald,
                    modifier = Modifier.weight(1f)
                )
                MetricDisplayBox(
                    label = "BATTERY PACK",
                    value = "${battery.packStateOfChargePercent}",
                    unit = "%",
                    accentColor = if (battery.packStateOfChargePercent > 20) LatticeEmerald else LatticeAmber,
                    subValue = "%.1fW DRAW".format(Locale.US, battery.activePowerWatts),
                    modifier = Modifier.weight(1f)
                )
                MetricDisplayBox(
                    label = "ACCURACY (1σ)",
                    value = "±%.3f".format(Locale.US, telemetry.spatialUncertaintyMm),
                    unit = "mm",
                    accentColor = LatticeCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Thermal Palettes & LiDAR Viewfinder Gating Deck
            TacticalCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = LatticeBorder
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FLIR THERMAL RADIOMETRIC PALETTES",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = LatticeTextSecondary
                        )
                        TacticalBadge(
                            text = thermalTelemetry.emissivityPreset,
                            color = LatticeAmber
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FlirPalette.values().forEach { palette ->
                            val isSelected = thermalTelemetry.palette == palette && renderMode == RenderMode.THERMAL_FLIR
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isSelected) LatticeRed.copy(alpha = 0.25f) else LatticeBlack,
                                        RoundedCornerShape(2.dp)
                                    )
                                    .border(1.dp, if (isSelected) LatticeRed else LatticeBorder, RoundedCornerShape(2.dp))
                                    .clickable { viewModel.setFlirPalette(palette) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = palette.code,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) LatticeRed else LatticeTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Hardware Scanner Sliders
            TacticalCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = LatticeBorder
            ) {
                Column {
                    Text(
                        text = "HARDWARE SENSOR TUNING",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = LatticeTextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    TacticalSliderRow(
                        label = "STRUCTURED LASER POWER",
                        value = laserPower.toFloat(),
                        onValueChange = { viewModel.scannerController.setLaserPower(it.toInt()) },
                        valueRange = 10f..100f,
                        valueDisplay = "$laserPower%",
                        accentColor = LatticeAmber
                    )

                    TacticalSliderRow(
                        label = "CMOS EXPOSURE SHUTTER",
                        value = exposureMs,
                        onValueChange = { viewModel.scannerController.setExposureMs(it) },
                        valueRange = 1f..40f,
                        valueDisplay = "%.1f ms".format(Locale.US, exposureMs),
                        accentColor = LatticeCyan
                    )

                    TacticalSliderRow(
                        label = "VOXEL SAMPLING PITCH",
                        value = resolutionMm,
                        onValueChange = { viewModel.scannerController.setResolutionMm(it) },
                        valueRange = 0.2f..2.5f,
                        valueDisplay = "%.2f mm".format(Locale.US, resolutionMm),
                        accentColor = LatticeEmerald
                    )
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = {
                Text(
                    text = "SAVE & RECONSTRUCT MESH",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = LatticeCyan
                )
            },
            text = {
                Column {
                    Text(
                        text = "Collected ${livePoints.size} points. Enter designation to trigger real-time Poisson mesh reconstruction.",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = LatticeTextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newScanName,
                        onValueChange = { newScanName = it },
                        label = { Text("SCAN TITLE", fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LatticeCyan,
                            unfocusedBorderColor = LatticeBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = newScanCategory,
                        onValueChange = { newScanCategory = it },
                        label = { Text("CATEGORY / SYSTEM", fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LatticeCyan,
                            unfocusedBorderColor = LatticeBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TacticalButton(
                    text = "GENERATE 3D MESH",
                    onClick = {
                        showSaveDialog = false
                        viewModel.stopAndProcessScan(newScanName, newScanCategory)
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("CANCEL", fontFamily = FontFamily.Monospace, color = LatticeTextMuted)
                }
            },
            containerColor = LatticeSurface,
            shape = RoundedCornerShape(2.dp)
        )
    }
}
