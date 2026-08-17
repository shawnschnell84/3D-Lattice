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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.ScatterPlot
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.CadReferencePrimitive
import com.example.model.CadToleranceAnalysis
import com.example.model.CloudSyncStatus
import com.example.model.FlirPalette
import com.example.model.IcpRegistrationState
import com.example.model.PoiCategory
import com.example.model.PointOfInterest3D
import com.example.model.RenderMode
import com.example.model.Vec3D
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
import com.example.ui.theme.LatticeBorderBright
import com.example.ui.theme.LatticeCard
import com.example.ui.theme.LatticeCyan
import com.example.ui.theme.LatticeEmerald
import com.example.ui.theme.LatticeRed
import com.example.ui.theme.LatticeSurface
import com.example.ui.theme.LatticeTextMuted
import com.example.ui.theme.LatticeTextPrimary
import com.example.ui.theme.LatticeTextSecondary
import com.example.ui.viewmodel.AppWorkspaceTab
import com.example.ui.viewmodel.TacticalViewModel
import java.util.Locale

@Composable
fun MeshStudioScreen(
    viewModel: TacticalViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeMesh by viewModel.activeMesh.collectAsStateWithLifecycle()
    val renderMode by viewModel.renderMode.collectAsStateWithLifecycle()
    val sliceZPercent by viewModel.sliceZPercent.collectAsStateWithLifecycle()
    val caliperDist by viewModel.caliperDistanceMm.collectAsStateWithLifecycle()
    val caliperPointA by viewModel.caliperPointA.collectAsStateWithLifecycle()
    val caliperPointB by viewModel.caliperPointB.collectAsStateWithLifecycle()
    val gaussianSplatModel by viewModel.gaussianSplatModel.collectAsStateWithLifecycle()
    val thermalTelemetry by viewModel.thermalTelemetry.collectAsStateWithLifecycle()
    val pointsOfInterest by viewModel.pointsOfInterest.collectAsStateWithLifecycle()
    val selectedPoi by viewModel.selectedPoi.collectAsStateWithLifecycle()
    val isCrosshairActive by viewModel.isCrosshairDesignatorActive.collectAsStateWithLifecycle()
    val activePoiCategory by viewModel.activePoiCategory.collectAsStateWithLifecycle()
    val viewfinderConfig by viewModel.viewfinderConfig.collectAsStateWithLifecycle()
    val crosshairWorldPos by viewModel.currentCrosshairWorldPos.collectAsStateWithLifecycle()

    // CAD Tolerance & GD&T State
    val cadToleranceAnalysis by viewModel.cadToleranceAnalysis.collectAsStateWithLifecycle()
    val cadPrimitive by viewModel.cadReferencePrimitive.collectAsStateWithLifecycle()
    val cadToleranceMm by viewModel.cadNominalToleranceMm.collectAsStateWithLifecycle()

    // Multi-Scan ICP & Sensor State
    val icpState by viewModel.icpRegistrationState.collectAsStateWithLifecycle()
    val allScans by viewModel.allScans.collectAsStateWithLifecycle()
    val isSoundEnabled by viewModel.isSoundEnabled.collectAsStateWithLifecycle()
    val isSonarActive by viewModel.isSonarActive.collectAsStateWithLifecycle()
    val isGeneratingPdf by viewModel.isGeneratingPdf.collectAsStateWithLifecycle()

    var selectedIcpSourceId by remember { mutableStateOf("") }
    var selectedIcpTargetId by remember { mutableStateOf("") }

    var showExportDialog by remember { mutableStateOf(false) }
    var selectedExportFormat by remember { mutableStateOf("OBJ") }
    var exportResultText by remember { mutableStateOf("") }

    var splatDensity by remember { mutableFloatStateOf(1.0f) }
    var splatCovariance by remember { mutableFloatStateOf(1.2f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LatticeBlack)
    ) {
        TacticalHeaderTape(
            title = if (renderMode == RenderMode.GAUSSIAN_SPLATS && gaussianSplatModel != null)
                "${gaussianSplatModel?.name}"
            else activeMesh?.name ?: "NO MODEL SELECTED",
            subtitle = if (renderMode == RenderMode.GAUSSIAN_SPLATS && gaussianSplatModel != null)
                "SPLATS: ${gaussianSplatModel?.splatCount} // PSNR: ${gaussianSplatModel?.psnrEstimateDb} dB // SIZE: ${gaussianSplatModel?.fileSizeBytes?.div(1024)} KB"
            else
                "PTS: ${activeMesh?.vertexCount ?: 0} // FACETS: ${activeMesh?.triangleCount ?: 0} // RES: ${activeMesh?.resolutionMm ?: 0f}mm // POIs: ${pointsOfInterest.size}",
            badgeText = if (renderMode == RenderMode.GAUSSIAN_SPLATS) "3DGS RADIANCE" else activeMesh?.cloudSyncStatus?.label ?: "LOCAL",
            badgeColor = when {
                renderMode == RenderMode.GAUSSIAN_SPLATS -> LatticeEmerald
                activeMesh?.cloudSyncStatus == CloudSyncStatus.CLOUD_STORED -> LatticeEmerald
                activeMesh?.cloudSyncStatus == CloudSyncStatus.SYNCING -> LatticeAmber
                else -> LatticeCyan
            }
        )

        // 3D Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.15f)
                .padding(6.dp)
        ) {
            Tactical3DCanvas(
                mesh = activeMesh,
                gaussianSplatModel = gaussianSplatModel,
                renderMode = renderMode,
                thermalTelemetry = thermalTelemetry,
                cadToleranceAnalysis = cadToleranceAnalysis,
                sliceZPercent = sliceZPercent,
                caliperPointA = caliperPointA,
                caliperPointB = caliperPointB,
                pointsOfInterest = pointsOfInterest,
                selectedPoi = selectedPoi,
                isCrosshairActive = isCrosshairActive,
                viewfinderConfig = viewfinderConfig,
                showBoundingBox = true,
                showAxes = true,
                onPointSelected = { viewModel.selectCaliperPoint(it) },
                onPoiSelected = { viewModel.selectPointOfInterest(it) },
                onDesignatePoint = { viewModel.updateCrosshairWorldPos(it) },
                onCrosshairTargetChanged = { viewModel.updateCrosshairWorldPos(it) },
                modifier = Modifier.fillMaxSize()
            )

            // Top-left Render Mode Selector Pills & Crosshair Viewfinder Toggle
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RenderMode.values().forEach { mode ->
                        val isSelected = mode == renderMode
                        Box(
                            modifier = Modifier
                                .background(
                                    if (isSelected) LatticeCyan.copy(alpha = 0.25f) else LatticeSurface.copy(alpha = 0.85f),
                                    RoundedCornerShape(2.dp)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) LatticeCyan else LatticeBorder,
                                    RoundedCornerShape(2.dp)
                                )
                                .clickable { viewModel.setRenderMode(mode) }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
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

                    // Crosshair Reticle Viewfinder Toggle Button
                    Box(
                        modifier = Modifier
                            .testTag("btn_toggle_crosshair_viewfinder")
                            .background(
                                if (isCrosshairActive) LatticeCyan.copy(alpha = 0.3f) else LatticeSurface.copy(alpha = 0.85f),
                                RoundedCornerShape(2.dp)
                            )
                            .border(
                                1.dp,
                                if (isCrosshairActive) LatticeCyan else LatticeBorder,
                                RoundedCornerShape(2.dp)
                            )
                            .clickable { viewModel.toggleCrosshairDesignator() }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CenterFocusStrong,
                                contentDescription = "Crosshair Reticle",
                                tint = if (isCrosshairActive) LatticeCyan else LatticeTextMuted,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (isCrosshairActive) "CROSSHAIR: ARMED" else "CROSSHAIR: OFF",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCrosshairActive) LatticeCyan else LatticeTextMuted
                            )
                        }
                    }
                }

                // If Thermal FLIR mode is active, show FLIR palette sub-bar
                if (renderMode == RenderMode.THERMAL_FLIR) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        FlirPalette.values().forEach { palette ->
                            val isSel = thermalTelemetry.palette == palette
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isSel) LatticeRed.copy(alpha = 0.35f) else LatticeBlack.copy(alpha = 0.85f),
                                        RoundedCornerShape(2.dp)
                                    )
                                    .border(1.dp, if (isSel) LatticeRed else LatticeBorder, RoundedCornerShape(2.dp))
                                    .clickable { viewModel.setFlirPalette(palette) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = palette.code,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) LatticeRed else LatticeTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Top-Right Floating Actions: Caliper & Crosshair Designation Pin
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Caliper Measurement Floating Overlay
                if (caliperDist != null) {
                    Row(
                        modifier = Modifier
                            .background(LatticeSurface.copy(alpha = 0.9f), RoundedCornerShape(2.dp))
                            .border(1.dp, LatticeAmber, RoundedCornerShape(2.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Straighten,
                            contentDescription = null,
                            tint = LatticeAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "CALIPER: %.2f mm".format(Locale.US, caliperDist),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LatticeAmber
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "[CLEAR]",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = LatticeTextMuted,
                            modifier = Modifier.clickable { viewModel.clearCaliper() }
                        )
                    }
                }

                // Crosshair Designation Button on Viewport
                if (isCrosshairActive) {
                    Row(
                        modifier = Modifier
                            .testTag("btn_pin_crosshair_target")
                            .background(LatticeCyan.copy(alpha = 0.9f), RoundedCornerShape(2.dp))
                            .border(1.dp, LatticeCyan, RoundedCornerShape(2.dp))
                            .clickable {
                                viewModel.designatePointOfInterest(
                                    category = activePoiCategory,
                                    label = null
                                )
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = "Designate Crosshair Target",
                            tint = LatticeBlack,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "DESIGNATE POINT",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = LatticeBlack
                        )
                    }
                }

                // Audio FX & Sonar Proximity Ping Quick Controls
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .testTag("btn_toggle_sonar_ping")
                            .background(
                                if (isSonarActive) LatticeEmerald.copy(alpha = 0.35f) else LatticeSurface.copy(alpha = 0.85f),
                                RoundedCornerShape(2.dp)
                            )
                            .border(1.dp, if (isSonarActive) LatticeEmerald else LatticeBorder, RoundedCornerShape(2.dp))
                            .clickable { viewModel.toggleSonar() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Hearing,
                                contentDescription = "Acoustic Sonar Ping",
                                tint = if (isSonarActive) LatticeEmerald else LatticeTextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (isSonarActive) "SONAR: ON" else "SONAR",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSonarActive) LatticeEmerald else LatticeTextMuted
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .testTag("btn_toggle_audio_sfx")
                            .background(
                                if (isSoundEnabled) LatticeCyan.copy(alpha = 0.25f) else LatticeSurface.copy(alpha = 0.85f),
                                RoundedCornerShape(2.dp)
                            )
                            .border(1.dp, if (isSoundEnabled) LatticeCyan else LatticeBorder, RoundedCornerShape(2.dp))
                            .clickable { viewModel.toggleSound() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (isSoundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "Audio SFX",
                            tint = if (isSoundEnabled) LatticeCyan else LatticeTextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            // Bottom-Left Floating Selected POI Quick Diagnostic Card
            if (selectedPoi != null) {
                val poi = selectedPoi!!
                val poiColor = Color(poi.category.colorHex)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .background(LatticeSurface.copy(alpha = 0.92f), RoundedCornerShape(2.dp))
                        .border(1.dp, poiColor, RoundedCornerShape(2.dp))
                        .padding(8.dp)
                ) {
                    Column(modifier = Modifier.width(220.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "POI LOCKED: ${poi.id.take(8)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = LatticeTextPrimary
                            )
                            TacticalBadge(
                                text = poi.category.code,
                                color = poiColor
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "XYZ: (%.1f, %.1f, %.1f) mm".format(Locale.US, poi.coordinates.x, poi.coordinates.y, poi.coordinates.z),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = LatticeTextSecondary
                        )
                        Text(
                            text = "LOCAL TEMP: %.1f°C".format(Locale.US, poi.localTempC),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = LatticeRed
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TacticalButton(
                                text = "GEMINI ANALYZE",
                                icon = Icons.Default.AutoAwesome,
                                onClick = {
                                    viewModel.analyzePoiWithGemini(poi)
                                    viewModel.selectTab(AppWorkspaceTab.AI_INTEL)
                                },
                                color = LatticeCyan,
                                modifier = Modifier.weight(1.3f),
                                testTag = "btn_analyze_poi_gemini_popup"
                            )
                            TacticalOutlinedButton(
                                text = "DELETE",
                                icon = Icons.Default.Delete,
                                onClick = { viewModel.removePointOfInterest(poi.id) },
                                color = LatticeRed,
                                modifier = Modifier.weight(0.9f),
                                testTag = "btn_delete_poi_popup"
                            )
                        }
                    }
                }
            }
        }

        // Tactical Processing & Reconstruction Controls Deck
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.95f)
                .background(LatticeSurface)
                .border(1.dp, LatticeBorder)
                .padding(8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. DESIGNATED 3D POINTS OF INTEREST (POI) & GEMINI SPATIAL REASONING DECK
            TacticalCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (pointsOfInterest.isNotEmpty()) LatticeCyan else LatticeBorder
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CenterFocusStrong,
                                contentDescription = null,
                                tint = LatticeCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "DESIGNATED POINTS OF INTEREST (POI) // GEMINI 3.5 FLASH",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = LatticeCyan
                            )
                        }
                        TacticalBadge(
                            text = "${pointsOfInterest.size} PINS ARMED",
                            color = if (pointsOfInterest.isNotEmpty()) LatticeCyan else LatticeTextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // POI Classification Category Filter / Selector
                    Text(
                        text = "ACTIVE PIN CLASSIFICATION TYPE:",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = LatticeTextMuted
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PoiCategory.values().forEach { cat ->
                            val isSel = activePoiCategory == cat
                            val catColor = Color(cat.colorHex)
                            Box(
                                modifier = Modifier
                                    .testTag("btn_poi_category_${cat.code.lowercase(Locale.US)}")
                                    .background(
                                        if (isSel) catColor.copy(alpha = 0.25f) else LatticeBlack,
                                        RoundedCornerShape(2.dp)
                                    )
                                    .border(1.dp, if (isSel) catColor else LatticeBorder, RoundedCornerShape(2.dp))
                                    .clickable { viewModel.setActivePoiCategory(cat) }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = cat.code,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) catColor else LatticeTextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Action buttons: Designate point at crosshair & Analyze all with Gemini
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TacticalButton(
                            text = if (isCrosshairActive) "DESIGNATE RETICLE POINT" else "ACTIVATE RETICLE PIN",
                            icon = Icons.Default.GpsFixed,
                            onClick = {
                                if (!isCrosshairActive) viewModel.toggleCrosshairDesignator()
                                else viewModel.designatePointOfInterest(category = activePoiCategory)
                            },
                            color = LatticeCyan,
                            modifier = Modifier.weight(1.3f),
                            testTag = "btn_designate_crosshair_deck"
                        )

                        if (pointsOfInterest.isNotEmpty()) {
                            TacticalButton(
                                text = "GEMINI AUDIT ALL (${pointsOfInterest.size})",
                                icon = Icons.Default.AutoAwesome,
                                onClick = {
                                    viewModel.analyzeAllPoisWithGemini()
                                    viewModel.selectTab(AppWorkspaceTab.AI_INTEL)
                                },
                                color = LatticeEmerald,
                                modifier = Modifier.weight(1.3f),
                                testTag = "btn_gemini_audit_all_pois"
                            )
                            TacticalOutlinedButton(
                                text = "CLEAR",
                                icon = Icons.Default.Delete,
                                onClick = { viewModel.clearAllPointsOfInterest() },
                                color = LatticeRed,
                                modifier = Modifier.weight(0.7f),
                                testTag = "btn_clear_all_pois"
                            )
                        }
                    }

                    // Render list of active POIs if present
                    if (pointsOfInterest.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            pointsOfInterest.forEach { poi ->
                                val isSelected = poi.id == selectedPoi?.id
                                val poiColor = Color(poi.category.colorHex)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSelected) LatticeCyan.copy(alpha = 0.15f) else LatticeBlack, RoundedCornerShape(2.dp))
                                        .border(1.dp, if (isSelected) LatticeCyan else LatticeBorder, RoundedCornerShape(2.dp))
                                        .clickable { viewModel.selectPointOfInterest(poi) }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(poiColor, RoundedCornerShape(2.dp))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = poi.label,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = LatticeTextPrimary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "(%.0f, %.0f, %.0f)".format(Locale.US, poi.coordinates.x, poi.coordinates.y, poi.coordinates.z),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 8.sp,
                                            color = LatticeTextSecondary
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "[GEMINI AUDIT]",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = LatticeCyan,
                                            modifier = Modifier
                                                .testTag("btn_audit_poi_${poi.id.take(6)}")
                                                .clickable {
                                                    viewModel.analyzePoiWithGemini(poi)
                                                    viewModel.selectTab(AppWorkspaceTab.AI_INTEL)
                                                }
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Remove POI",
                                            tint = LatticeTextMuted,
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clickable { viewModel.removePointOfInterest(poi.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            // 3D GAUSSIAN SPLATTING CONVERSION DECK
            TacticalCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (renderMode == RenderMode.GAUSSIAN_SPLATS) LatticeEmerald else LatticeBorder
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.BlurOn,
                                contentDescription = null,
                                tint = LatticeEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "3D GAUSSIAN SPLATTING CONVERSION (3DGS)",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = LatticeEmerald
                            )
                        }
                        if (gaussianSplatModel != null) {
                            TacticalBadge(
                                text = "${gaussianSplatModel?.splatCount} SPLATS",
                                color = LatticeEmerald
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TacticalSliderRow(
                            label = "COVARIANCE SCALE",
                            value = splatCovariance,
                            onValueChange = { splatCovariance = it },
                            valueRange = 0.5f..2.5f,
                            valueDisplay = "%.1fx".format(Locale.US, splatCovariance),
                            accentColor = LatticeEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        TacticalSliderRow(
                            label = "DENSITY FILL",
                            value = splatDensity,
                            onValueChange = { splatDensity = it },
                            valueRange = 1.0f..3.0f,
                            valueDisplay = "%.1fx".format(Locale.US, splatDensity),
                            accentColor = LatticeCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TacticalButton(
                            text = if (gaussianSplatModel != null) "RE-GENERATE GAUSSIAN SPLATS" else "CONVERT TO 3D GAUSSIAN SPLAT",
                            icon = Icons.Default.BlurOn,
                            onClick = {
                                viewModel.convertActiveMeshToGaussianSplat(
                                    densityMultiplier = splatDensity,
                                    covarianceScale = splatCovariance
                                )
                            },
                            color = LatticeEmerald,
                            modifier = Modifier.weight(1.3f),
                            testTag = "btn_convert_gaussian_splat"
                        )
                        if (gaussianSplatModel != null) {
                            TacticalOutlinedButton(
                                text = "CLEAR SPLAT",
                                onClick = { viewModel.clearGaussianSplats() },
                                color = LatticeAmber,
                                modifier = Modifier.weight(0.7f),
                                testTag = "btn_clear_splats"
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "REAL-TIME MESH RECONSTRUCTION PIPELINE",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = LatticeTextMuted
            )
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TacticalOutlinedButton(
                    text = "POISSON SURFACE",
                    icon = Icons.Default.AutoFixHigh,
                    onClick = { viewModel.runPoissonReconstruction() },
                    modifier = Modifier.weight(1f),
                    testTag = "btn_poisson"
                )
                TacticalOutlinedButton(
                    text = "VOXEL DOWNSAMPLE",
                    icon = Icons.Default.GridOn,
                    onClick = { viewModel.runVoxelDownsample(1.0f) },
                    modifier = Modifier.weight(1f),
                    testTag = "btn_voxel"
                )
                TacticalOutlinedButton(
                    text = "FILL HOLES",
                    icon = Icons.Default.CropSquare,
                    onClick = { viewModel.runHoleFilling() },
                    modifier = Modifier.weight(1f),
                    testTag = "btn_fill_holes"
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TacticalOutlinedButton(
                    text = "LAPLACIAN SMOOTH",
                    icon = Icons.Default.Tune,
                    onClick = { viewModel.runLaplacianSmoothing(2) },
                    modifier = Modifier.weight(1f),
                    testTag = "btn_smooth"
                )
                TacticalOutlinedButton(
                    text = "DECIMATE 50%",
                    icon = Icons.Default.Transform,
                    onClick = { viewModel.runDecimation(0.5f) },
                    modifier = Modifier.weight(1f),
                    testTag = "btn_decimate"
                )
                TacticalOutlinedButton(
                    text = "CALIPER BBOX",
                    icon = Icons.Default.Straighten,
                    onClick = { viewModel.quickMeasureBoundingBox() },
                    color = LatticeAmber,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_measure_bbox"
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Cross-Section Slicing Slider
            TacticalSliderRow(
                label = "CROSS-SECTION X-RAY SLICING PLANE (Z-DEPTH)",
                value = sliceZPercent,
                onValueChange = { viewModel.setSliceZPercent(it) },
                valueRange = 0.05f..1.0f,
                valueDisplay = "${(sliceZPercent * 100).toInt()}%",
                accentColor = LatticeAmber
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Dimensional Statistics
            activeMesh?.let { m ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MetricDisplayBox(
                        label = "DIM (X x Y x Z)",
                        value = "%.0f x %.0f x %.0f".format(Locale.US, m.boundingBox.sizeX, m.boundingBox.sizeY, m.boundingBox.sizeZ),
                        unit = "mm",
                        modifier = Modifier.weight(1.3f)
                    )
                    MetricDisplayBox(
                        label = "VOLUME",
                        value = "%.1f".format(Locale.US, m.estimatedVolumeCm3),
                        unit = "cm³",
                        accentColor = LatticeEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    MetricDisplayBox(
                        label = "WATERTIGHT",
                        value = if (m.isWatertight) "MANIFOLD" else "OPEN GAPS",
                        accentColor = if (m.isWatertight) LatticeEmerald else LatticeAmber,
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Gemini Spatial Intelligence Quick Trigger
            TacticalButton(
                text = "GEMINI SPATIAL INTEL AUDIT [AI-REASONING]",
                icon = Icons.Default.AutoAwesome,
                onClick = {
                    viewModel.runIntelAnalysis(com.example.ai.IntelAnalysisType.STRUCTURAL_AUDIT)
                    viewModel.selectTab(AppWorkspaceTab.AI_INTEL)
                },
                color = LatticeCyan,
                modifier = Modifier.fillMaxWidth(),
                testTag = "btn_mesh_gemini_intel"
            )

            Spacer(modifier = Modifier.height(6.dp))

            // ----------------------------------------------------
            // CAD TOLERANCE & GD&T DEVIATION HEATMAP DECK
            // ----------------------------------------------------
            TacticalCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (renderMode == RenderMode.CAD_TOLERANCE_HEATMAP) LatticeAmber else LatticeBorder
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Assessment,
                                contentDescription = null,
                                tint = LatticeAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "CAD TOLERANCE & GD&T HEATMAP OVERLAY",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = LatticeAmber
                            )
                        }
                        TacticalBadge(
                            text = if (cadToleranceAnalysis != null) "±${cadToleranceMm}mm NOMINAL" else "CALIBRATING",
                            color = if (cadToleranceAnalysis != null) LatticeAmber else LatticeTextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "REFERENCE NOMINAL CAD PRIMITIVE:",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = LatticeTextMuted
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CadReferencePrimitive.values().forEach { prim ->
                            val isSel = cadPrimitive == prim
                            Box(
                                modifier = Modifier
                                    .testTag("btn_cad_primitive_${prim.name.lowercase(Locale.US)}")
                                    .background(
                                        if (isSel) LatticeAmber.copy(alpha = 0.25f) else LatticeBlack,
                                        RoundedCornerShape(2.dp)
                                    )
                                    .border(1.dp, if (isSel) LatticeAmber else LatticeBorder, RoundedCornerShape(2.dp))
                                    .clickable { viewModel.setCadReferencePrimitive(prim) }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = prim.label,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) LatticeAmber else LatticeTextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Tolerance Slider
                    TacticalSliderRow(
                        label = "GD&T BILATERAL TOLERANCE BAND (± mm)",
                        value = cadToleranceMm,
                        onValueChange = { viewModel.setCadNominalToleranceMm(it) },
                        valueRange = 0.05f..0.50f,
                        valueDisplay = "±%.2f mm".format(Locale.US, cadToleranceMm),
                        accentColor = LatticeAmber
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    TacticalButton(
                        text = "COMPUTE CAD DEVIATION HEATMAP",
                        icon = Icons.Default.Assessment,
                        onClick = { viewModel.runCadToleranceAnalysis() },
                        color = LatticeAmber,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "btn_compute_cad_heatmap"
                    )

                    // GD&T Statistics if computed
                    if (cadToleranceAnalysis != null) {
                        val analysis = cadToleranceAnalysis!!
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MetricDisplayBox(
                                label = "IN-TOLERANCE",
                                value = "%.1f%%".format(Locale.US, analysis.inTolerancePercent),
                                accentColor = if (analysis.inTolerancePercent >= 90f) LatticeEmerald else LatticeRed,
                                modifier = Modifier.weight(1f)
                            )
                            MetricDisplayBox(
                                label = "PROCESS Cp",
                                value = "%.2f".format(Locale.US, analysis.cpIndex),
                                accentColor = if (analysis.cpIndex >= 1.33f) LatticeEmerald else LatticeAmber,
                                modifier = Modifier.weight(1f)
                            )
                            MetricDisplayBox(
                                label = "DEV RANGE",
                                value = "+%.2f / %.2f".format(Locale.US, analysis.maxDeviationMm, analysis.minDeviationMm),
                                unit = "mm",
                                modifier = Modifier.weight(1.3f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ----------------------------------------------------
            // MULTI-SCAN ICP REGISTRATION DECK
            // ----------------------------------------------------
            TacticalCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (icpState.isRunning) LatticeCyan else LatticeBorder
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MergeType,
                                contentDescription = null,
                                tint = LatticeCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "MULTI-SCAN ALIGNMENT & ICP 6-DOF FUSION",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = LatticeCyan
                            )
                        }
                        TacticalBadge(
                            text = if (icpState.isRunning) "FUSING..." else if (icpState.isConverged) "RMSE %.3f mm".format(Locale.US, icpState.finalRmseMm) else "READY",
                            color = if (icpState.isConverged) LatticeEmerald else LatticeCyan
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "SELECT SCAN CLOUD PAIR TO FUSE:",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = LatticeTextMuted
                    )
                    Spacer(modifier = Modifier.height(3.dp))

                    if (allScans.size >= 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Source scan pill selector
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(LatticeBlack, RoundedCornerShape(2.dp))
                                    .border(1.dp, LatticeBorder, RoundedCornerShape(2.dp))
                                    .padding(6.dp)
                            ) {
                                Column {
                                    Text("SRC: ${allScans[0].name.take(12)}", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = LatticeCyan)
                                    Text("ID: ${allScans[0].id.take(8)}", fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = LatticeTextMuted)
                                }
                            }

                            // Target scan pill selector
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(LatticeBlack, RoundedCornerShape(2.dp))
                                    .border(1.dp, LatticeBorder, RoundedCornerShape(2.dp))
                                    .padding(6.dp)
                            ) {
                                Column {
                                    Text("REF: ${allScans[1].name.take(12)}", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = LatticeEmerald)
                                    Text("ID: ${allScans[1].id.take(8)}", fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = LatticeTextMuted)
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "PRE-LOADED TACTICAL TURBINE & ROTOR SCANS READY FOR ICP FUSION",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = LatticeTextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    TacticalButton(
                        text = if (icpState.isRunning) "EXECUTING ICP ITERATIONS..." else "EXECUTE 6-DOF ICP FUSION",
                        icon = Icons.Default.MergeType,
                        onClick = {
                            val srcId = allScans.getOrNull(0)?.id ?: "SAMPLE_SRC"
                            val tgtId = allScans.getOrNull(1)?.id ?: "SAMPLE_TGT"
                            viewModel.runIcpRegistration(srcId, tgtId)
                        },
                        color = LatticeCyan,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "btn_run_icp_alignment"
                    )

                    if (icpState.isConverged) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "CONVERGED IN ${icpState.currentIteration} ITERATIONS // FINAL RMSE: %.4f mm".format(Locale.US, icpState.finalRmseMm),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = LatticeEmerald
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Action Buttons (PDF Dossier / Upload to Cloud C2 / Export)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TacticalButton(
                    text = if (isGeneratingPdf) "GENERATING..." else "EXPORT C2 PDF DOSSIER",
                    icon = Icons.Default.PictureAsPdf,
                    onClick = { viewModel.generateAndSharePdfDossier(context) },
                    color = LatticeAmber,
                    modifier = Modifier.weight(1.3f),
                    testTag = "btn_export_pdf_dossier"
                )
                TacticalButton(
                    text = "SYNC C2",
                    icon = Icons.Default.CloudUpload,
                    onClick = { viewModel.uploadActiveMeshToCloud() },
                    color = LatticeCyan,
                    modifier = Modifier.weight(0.9f),
                    testTag = "btn_sync_cloud"
                )
                TacticalOutlinedButton(
                    text = "EXPORT 3D",
                    icon = Icons.Default.FileDownload,
                    onClick = {
                        exportResultText = viewModel.getExportPayload(selectedExportFormat)
                        showExportDialog = true
                    },
                    modifier = Modifier.weight(0.9f),
                    testTag = "btn_export_3d"
                )
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = {
                Text(
                    text = "EXPORT 3D SPATIAL DATA STREAM",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = LatticeCyan
                )
            },
            text = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("OBJ", "PLY", "STL", "3DGS").forEach { fmt ->
                            val isSel = selectedExportFormat == fmt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(if (isSel) LatticeCyan else LatticeCard, RoundedCornerShape(2.dp))
                                    .border(1.dp, LatticeBorder)
                                    .clickable {
                                        selectedExportFormat = fmt
                                        exportResultText = viewModel.getExportPayload(fmt)
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = fmt,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = if (isSel) LatticeBlack else LatticeTextPrimary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (selectedExportFormat == "3DGS")
                            "FORMAT: 3D GAUSSIAN SPLAT PLY (COVARIANCE + SH DC + OPACITY)"
                        else
                            "FORMAT: $selectedExportFormat (STANDARD 3D PRINT & CAD COMPLIANT)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = LatticeTextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .background(LatticeBlack)
                            .border(1.dp, LatticeBorder)
                            .padding(8.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = exportResultText.take(1500),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = LatticeCyan
                        )
                    }
                }
            },
            confirmButton = {
                TacticalButton(
                    text = "DOWNLOAD PACKAGE",
                    onClick = { showExportDialog = false }
                )
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("CLOSE", fontFamily = FontFamily.Monospace, color = LatticeTextMuted)
                }
            },
            containerColor = LatticeSurface,
            shape = RoundedCornerShape(2.dp)
        )
    }
}
