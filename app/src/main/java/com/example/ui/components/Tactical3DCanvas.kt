package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CadToleranceAnalysis
import com.example.model.FlirPalette
import com.example.model.GaussianSplat3D
import com.example.model.GaussianSplatModel
import com.example.model.Mesh3D
import com.example.model.PoiCategory
import com.example.model.PointOfInterest3D
import com.example.model.RenderMode
import com.example.model.ThermalTelemetryData
import com.example.model.Triangle3D
import com.example.model.Vec3D
import com.example.model.ViewfinderConfig
import com.example.model.ViewfinderMode
import com.example.engine.CadToleranceEngine
import com.example.ui.theme.LatticeAmber
import com.example.ui.theme.LatticeBlack
import com.example.ui.theme.LatticeBorder
import com.example.ui.theme.LatticeBorderBright
import com.example.ui.theme.LatticeCard
import com.example.ui.theme.LatticeCrosshair
import com.example.ui.theme.LatticeCyan
import com.example.ui.theme.LatticeCyanDim
import com.example.ui.theme.LatticeEmerald
import com.example.ui.theme.LatticeGridLine
import com.example.ui.theme.LatticeRed
import com.example.ui.theme.LatticeSurface
import com.example.ui.theme.LatticeTextMuted
import com.example.ui.theme.LatticeTextSecondary
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun Tactical3DCanvas(
    mesh: Mesh3D?,
    livePoints: List<Vec3D> = emptyList(),
    gaussianSplatModel: GaussianSplatModel? = null,
    renderMode: RenderMode = RenderMode.SOLID_SHADED,
    viewfinderConfig: ViewfinderConfig? = null,
    thermalTelemetry: ThermalTelemetryData? = null,
    pointsOfInterest: List<PointOfInterest3D> = emptyList(),
    selectedPoi: PointOfInterest3D? = null,
    cadToleranceAnalysis: CadToleranceAnalysis? = null,
    isCrosshairActive: Boolean = true,
    sliceZPercent: Float = 1.0f,
    showBoundingBox: Boolean = true,
    showAxes: Boolean = true,
    caliperPointA: Vec3D? = null,
    caliperPointB: Vec3D? = null,
    onPointSelected: (Vec3D) -> Unit = {},
    onPoiSelected: (PointOfInterest3D) -> Unit = {},
    onDesignatePoint: (Vec3D) -> Unit = {},
    onCrosshairTargetChanged: (Vec3D) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var rotX by remember { mutableFloatStateOf(0.4f) }
    var rotY by remember { mutableFloatStateOf(0.6f) }
    var scale by remember { mutableFloatStateOf(1.0f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    // Screen-projected POIs for tap hit testing
    var projectedPoisCache by remember { mutableStateOf<List<Pair<PointOfInterest3D, Offset>>>(emptyList()) }
    var projectedVerticesCache by remember { mutableStateOf<List<ProjectedPoint>>(emptyList()) }

    Box(
        modifier = modifier
            .background(if (renderMode == RenderMode.AR_PASSTHROUGH_HUD) Color.Transparent else LatticeBlack)
            .border(1.dp, LatticeBorder, RoundedCornerShape(2.dp))
            .testTag("tactical_3d_viewport")
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(0.2f, 6.0f)
                    panX += pan.x
                    panY += pan.y
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    rotY += dragAmount.x * 0.008f
                    rotX -= dragAmount.y * 0.008f
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    // 1. Check if user tapped on an existing POI marker
                    val tappedPoi = projectedPoisCache.minByOrNull { (_, screenPos) ->
                        (screenPos - tapOffset).getDistance()
                    }
                    if (tappedPoi != null && (tappedPoi.second - tapOffset).getDistance() < 36.dp.toPx()) {
                        onPoiSelected(tappedPoi.first)
                        onPointSelected(tappedPoi.first.coordinates)
                        return@detectTapGestures
                    }

                    // 2. Check if tapped on a mesh vertex
                    val tappedVertex = projectedVerticesCache.minByOrNull { p ->
                        (p.screenPos - tapOffset).getDistance()
                    }
                    if (tappedVertex != null && (tappedVertex.screenPos - tapOffset).getDistance() < 40.dp.toPx()) {
                        onPointSelected(tappedVertex.worldPos)
                        onCrosshairTargetChanged(tappedVertex.worldPos)
                        onDesignatePoint(tappedVertex.worldPos)
                    }
                }
            }
    ) {
        // AR Live Video Pass-Through Background
        if (renderMode == RenderMode.AR_PASSTHROUGH_HUD) {
            CameraPassThroughView(modifier = Modifier.fillMaxSize())
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val center = Offset(width / 2f + panX, height / 2f + panY)

            // 1. Draw Tactical Background Grid & Coordinate Crosshairs (skip in AR mode for clean feed)
            if (renderMode != RenderMode.AR_PASSTHROUGH_HUD) {
                drawTacticalGrid(width, height)
            }

            // Gather all vertices (from Gaussian splat, active mesh, or live point stream)
            val isLiveStream = livePoints.isNotEmpty() && (mesh == null || mesh.vertices.isEmpty())
            val rawVertices = when {
                renderMode == RenderMode.GAUSSIAN_SPLATS && gaussianSplatModel != null && gaussianSplatModel.splats.isNotEmpty() ->
                    gaussianSplatModel.splats.map { it.position }
                isLiveStream -> livePoints
                else -> mesh?.vertices ?: emptyList()
            }
            val rawTriangles = if (isLiveStream) emptyList() else (mesh?.triangles ?: emptyList())

            if (rawVertices.isEmpty()) {
                drawReticle(center, width, height, statusText = "NO LIDAR SIGNAL // TARGET ACQUISITION STANDBY")
                if (viewfinderConfig?.isViewfinderActive == true) {
                    drawLidarViewfinderOverlay(viewfinderConfig, center, width, height, thermalTelemetry, isLocked = false)
                }
                return@Canvas
            }

            // Calculate bounding box & auto-fit normalization scale
            val bbox = mesh?.boundingBox ?: Mesh3D.calculateBoundingBox(rawVertices)
            val maxDim = max(10f, bbox.diagonal)
            val baseScale = (min(width, height) * 0.45f / maxDim) * scale

            // Filter for X-Ray slice plane if enabled
            val sliceMaxZ = bbox.minZ + bbox.sizeZ * sliceZPercent

            // Project Vertices to 2D Screen Space
            val projectedVertices = ArrayList<ProjectedPoint>(rawVertices.size)
            val cameraLight = Vec3D(0.4f, 0.6f, 0.8f).normalized()

            for (i in rawVertices.indices) {
                val v = rawVertices[i]
                if (renderMode == RenderMode.XRAY_SLICE && v.z > sliceMaxZ) {
                    continue
                }

                // Center around bounding box center
                val centered = Vec3D(
                    x = v.x - bbox.centerX,
                    y = v.y - bbox.centerY,
                    z = v.z - bbox.centerZ,
                    intensity = v.intensity,
                    color = v.color
                )

                // 3D Rotations
                val rotated = centered.rotateX(rotX).rotateY(rotY)

                // Perspective projection calculation
                val cameraDistance = maxDim * 2.8f
                val depth = cameraDistance - rotated.z
                val factor = if (depth > 1f) (cameraDistance / depth) * baseScale else baseScale

                val screenX = center.x + rotated.x * factor
                val screenY = center.y - rotated.y * factor // Flip Y for screen coordinates

                projectedVertices.add(
                    ProjectedPoint(
                        originalIndex = i,
                        screenPos = Offset(screenX, screenY),
                        depth = rotated.z,
                        intensity = v.intensity,
                        origZ = v.z,
                        color = v.color,
                        worldPos = v
                    )
                )
            }

            projectedVerticesCache = projectedVertices

            // Find closest vertex to crosshair center to update target coordinates
            val closestToCrosshair = projectedVertices.minByOrNull { p ->
                (p.screenPos - center).getDistance()
            }
            val crosshairTargetWorld = closestToCrosshair?.worldPos ?: bbox.center

            // 2. Render Based on Selected Mode
            when (renderMode) {
                RenderMode.POINT_CLOUD -> {
                    drawPointCloud(projectedVertices, bbox)
                }

                RenderMode.WIREFRAME -> {
                    drawWireframe(projectedVertices, rawTriangles, bbox)
                }

                RenderMode.SOLID_SHADED -> {
                    drawSolidShaded(projectedVertices, rawTriangles, rawVertices, mesh?.vertexNormals ?: emptyList(), rotX, rotY, cameraLight, bbox)
                }

                RenderMode.GAUSSIAN_SPLATS -> {
                    drawGaussianSplats(
                        points = projectedVertices,
                        splatModel = gaussianSplatModel,
                        bbox = bbox,
                        rotX = rotX,
                        rotY = rotY,
                        baseScale = baseScale
                    )
                }

                RenderMode.THERMAL_FLIR -> {
                    drawThermalFlir(
                        points = projectedVertices,
                        triangles = rawTriangles,
                        thermal = thermalTelemetry ?: ThermalTelemetryData(),
                        bbox = bbox
                    )
                }

                RenderMode.HEATMAP_DEPTH -> {
                    drawHeatmap(projectedVertices, rawTriangles, bbox)
                }

                RenderMode.CURVATURE_MAP -> {
                    drawCurvatureMap(projectedVertices, rawTriangles, bbox)
                }

                RenderMode.CAD_TOLERANCE_HEATMAP -> {
                    drawCadToleranceHeatmap(projectedVertices, rawTriangles, cadToleranceAnalysis, bbox)
                }

                RenderMode.AR_PASSTHROUGH_HUD -> {
                    // Augmented Reality Pass-Through Wireframe + Spatial Points overlay
                    drawWireframe(projectedVertices, rawTriangles, bbox, isArMode = true)
                }

                RenderMode.XRAY_SLICE -> {
                    drawXRaySlice(projectedVertices, rawTriangles, sliceMaxZ, bbox)
                }
            }

            // 3. Draw Tactical Bounding Box & Coordinates
            if (showBoundingBox && rawVertices.isNotEmpty()) {
                drawTacticalBoundingBox(bbox, rotX, rotY, baseScale, center)
            }

            // 4. Draw 3D XYZ Axes Tripod in lower left
            if (showAxes && renderMode != RenderMode.AR_PASSTHROUGH_HUD) {
                drawAxesTripod(rotX, rotY, Offset(60f, height - 60f))
            }

            // 5. Draw Caliper Measurement Line if set
            drawCaliperOverlay(caliperPointA, caliperPointB, bbox, rotX, rotY, baseScale, center)

            // 6. Draw CAD Tolerance Legend if in CAD Heatmap mode
            if (renderMode == RenderMode.CAD_TOLERANCE_HEATMAP) {
                drawCadToleranceLegend(center, width, height, cadToleranceAnalysis)
            }

            // 6. Draw Designated Points of Interest (POIs) in 3D Space
            if (pointsOfInterest.isNotEmpty()) {
                val poiList = drawTacticalPointsOfInterest(
                    pois = pointsOfInterest,
                    selectedPoi = selectedPoi,
                    bbox = bbox,
                    rotX = rotX,
                    rotY = rotY,
                    baseScale = baseScale,
                    center = center
                )
                projectedPoisCache = poiList
            } else {
                projectedPoisCache = emptyList()
            }

            // 7. Draw HUD Reticle Frame & Overlays
            val statusLabel = when {
                renderMode == RenderMode.GAUSSIAN_SPLATS -> "3D GAUSSIAN SPLAT RADIANCE FIELD // ACTIVE"
                renderMode == RenderMode.THERMAL_FLIR -> "FLIR THERMAL RADIOMETRIC SENSOR // ${thermalTelemetry?.palette?.label ?: "IRONBOW"}"
                isLiveStream -> "LIVE LIDAR STREAM // ACCUMULATING"
                else -> "LATTICE 3D MODEL ACTIVE"
            }
            drawReticle(center, width, height, statusText = statusLabel)

            // 8. Draw LiDAR Viewfinder & Crosshair Designator Overlay
            val showCrosshair = isCrosshairActive || (viewfinderConfig?.isCrosshairDesignatorActive == true)
            if (showCrosshair) {
                drawCrosshairReticleOverlay(
                    center = center,
                    targetWorld = crosshairTargetWorld,
                    config = viewfinderConfig,
                    thermal = thermalTelemetry
                )
            }

            if (viewfinderConfig != null && viewfinderConfig.isViewfinderActive) {
                drawLidarViewfinderOverlay(
                    config = viewfinderConfig,
                    center = center,
                    width = width,
                    height = height,
                    thermal = thermalTelemetry,
                    isLocked = rawVertices.isNotEmpty()
                )
            }
        }

        // Overlay status text in viewport
        Text(
            text = "FOV: 43.4° // PITCH: ${(rotX * 180f / PI.toFloat()).toInt()}° // YAW: ${(rotY * 180f / PI.toFloat()).toInt()}° // POIs: ${pointsOfInterest.size}",
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = LatticeTextSecondary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
        )
    }
}

private data class ProjectedPoint(
    val originalIndex: Int,
    val screenPos: Offset,
    val depth: Float,
    val intensity: Float,
    val origZ: Float,
    val color: Long,
    val worldPos: Vec3D
)

private data class ProjectedTriangle(
    val p1: ProjectedPoint,
    val p2: ProjectedPoint,
    val p3: ProjectedPoint,
    val avgDepth: Float,
    val normal: Vec3D,
    val lighting: Float
)

private fun DrawScope.drawTacticalGrid(width: Float, height: Float) {
    val step = 40.dp.toPx()
    var x = 0f
    while (x < width) {
        drawLine(LatticeGridLine, Offset(x, 0f), Offset(x, height), 1f)
        x += step
    }
    var y = 0f
    while (y < height) {
        drawLine(LatticeGridLine, Offset(0f, y), Offset(width, y), 1f)
        y += step
    }
}

private fun DrawScope.drawReticle(center: Offset, width: Float, height: Float, statusText: String) {
    val reticleRadius = 36.dp.toPx()

    // Crosshair lines
    drawLine(LatticeCrosshair, Offset(center.x - reticleRadius * 1.5f, center.y), Offset(center.x + reticleRadius * 1.5f, center.y), 1f)
    drawLine(LatticeCrosshair, Offset(center.x, center.y - reticleRadius * 1.5f), Offset(center.x, center.y + reticleRadius * 1.5f), 1f)

    // Center circular reticle
    drawCircle(
        color = LatticeCyan.copy(alpha = 0.25f),
        radius = reticleRadius,
        center = center,
        style = Stroke(width = 1f)
    )

    // 4 Corner brackets (Lattice C2 Style)
    val margin = 12.dp.toPx()
    val bLen = 16.dp.toPx()
    val strokeW = 1.5f

    // Top-Left
    drawLine(LatticeCyan, Offset(margin, margin), Offset(margin + bLen, margin), strokeW)
    drawLine(LatticeCyan, Offset(margin, margin), Offset(margin, margin + bLen), strokeW)
    // Top-Right
    drawLine(LatticeCyan, Offset(width - margin, margin), Offset(width - margin - bLen, margin), strokeW)
    drawLine(LatticeCyan, Offset(width - margin, margin), Offset(width - margin, margin + bLen), strokeW)
    // Bottom-Left
    drawLine(LatticeCyan, Offset(margin, height - margin), Offset(margin + bLen, height - margin), strokeW)
    drawLine(LatticeCyan, Offset(margin, height - margin), Offset(margin, height - margin - bLen), strokeW)
    // Bottom-Right
    drawLine(LatticeCyan, Offset(width - margin, height - margin), Offset(width - margin - bLen, height - margin), strokeW)
    drawLine(LatticeCyan, Offset(width - margin, height - margin), Offset(width - margin, height - margin - bLen), strokeW)
}

// ----------------------------------------------------
// 3D GAUSSIAN SPLATS RENDERING (3DGS)
// ----------------------------------------------------
private fun DrawScope.drawGaussianSplats(
    points: List<ProjectedPoint>,
    splatModel: GaussianSplatModel?,
    bbox: com.example.model.BoundingBox3D,
    rotX: Float,
    rotY: Float,
    baseScale: Float
) {
    val splats = splatModel?.splats
    val count = points.size

    for (i in 0 until count) {
        val p = points[i]
        val splat = if (splats != null && i < splats.size) splats[i] else null

        val zNorm = if (bbox.sizeZ > 0.1f) ((p.origZ - bbox.minZ) / bbox.sizeZ).coerceIn(0f, 1f) else 0.5f

        // Gaussian Splat color palette blending
        val splatColor = when {
            splat != null -> Color(splat.color)
            zNorm > 0.75f -> LatticeRed
            zNorm > 0.45f -> LatticeAmber
            else -> LatticeCyan
        }

        val opacity = splat?.opacity ?: (0.85f + 0.15f * p.intensity)
        val splatRadius = if (splat != null) {
            max(2f, (splat.scale.x * baseScale * 0.8f))
        } else {
            max(2.5f, 4.5f.dp.toPx() * (0.8f + 0.4f * p.intensity))
        }

        // 1. Soft Outer Gaussian Halo
        drawCircle(
            color = splatColor.copy(alpha = (opacity * 0.22f).coerceIn(0.05f, 0.4f)),
            radius = splatRadius * 1.8f,
            center = p.screenPos
        )

        // 2. Mid Gaussian Density Ellipse
        drawCircle(
            color = splatColor.copy(alpha = (opacity * 0.55f).coerceIn(0.1f, 0.75f)),
            radius = splatRadius * 1.1f,
            center = p.screenPos
        )

        // 3. Dense Radiance Core
        drawCircle(
            color = splatColor.copy(alpha = (opacity * 0.95f).coerceIn(0.4f, 1.0f)),
            radius = splatRadius * 0.45f,
            center = p.screenPos
        )
    }
}

// ----------------------------------------------------
// FLIR THERMAL RADIOMETRIC RENDERING
// ----------------------------------------------------
private fun DrawScope.drawThermalFlir(
    points: List<ProjectedPoint>,
    triangles: List<Triangle3D>,
    thermal: ThermalTelemetryData,
    bbox: com.example.model.BoundingBox3D
) {
    val pointMap = points.associateBy { it.originalIndex }
    val palette = thermal.palette

    if (triangles.isNotEmpty()) {
        for (t in triangles) {
            val p1 = pointMap[t.v1] ?: continue
            val p2 = pointMap[t.v2] ?: continue
            val p3 = pointMap[t.v3] ?: continue

            val avgZ = (p1.origZ + p2.origZ + p3.origZ) / 3f
            val avgIntensity = (p1.intensity + p2.intensity + p3.intensity) / 3f

            // Blend height and laser reflectivity for radiometric heat distribution
            val heightNorm = if (bbox.sizeZ > 0.1f) ((avgZ - bbox.minZ) / bbox.sizeZ).coerceIn(0f, 1f) else 0.5f
            val thermalNorm = (heightNorm * 0.6f + avgIntensity * 0.4f).coerceIn(0f, 1f)

            val thermalColor = getFlirColor(thermalNorm, palette)

            val path = Path().apply {
                moveTo(p1.screenPos.x, p1.screenPos.y)
                lineTo(p2.screenPos.x, p2.screenPos.y)
                lineTo(p3.screenPos.x, p3.screenPos.y)
                close()
            }
            drawPath(path, thermalColor.copy(alpha = 0.88f))
            drawPath(path, thermalColor.copy(alpha = 0.35f), style = Stroke(0.5f))
        }
    } else {
        for (p in points) {
            val heightNorm = if (bbox.sizeZ > 0.1f) ((p.origZ - bbox.minZ) / bbox.sizeZ).coerceIn(0f, 1f) else 0.5f
            val thermalNorm = (heightNorm * 0.6f + p.intensity * 0.4f).coerceIn(0f, 1f)
            val thermalColor = getFlirColor(thermalNorm, palette)

            drawCircle(
                color = thermalColor.copy(alpha = 0.9f),
                radius = 2.5f.dp.toPx(),
                center = p.screenPos
            )
        }
    }
}

fun getFlirColor(t: Float, palette: FlirPalette): Color {
    val norm = t.coerceIn(0f, 1f)
    return when (palette) {
        FlirPalette.IRONBOW -> {
            when {
                norm < 0.25f -> {
                    val s = norm / 0.25f
                    Color(0.1f + 0.3f * s, 0f, 0.4f + 0.5f * s)
                }
                norm < 0.55f -> {
                    val s = (norm - 0.25f) / 0.30f
                    Color(0.4f + 0.55f * s, 0.1f * s, 0.9f * (1f - s))
                }
                norm < 0.82f -> {
                    val s = (norm - 0.55f) / 0.27f
                    Color(0.95f + 0.05f * s, 0.1f + 0.85f * s, 0.05f)
                }
                else -> {
                    val s = (norm - 0.82f) / 0.18f
                    Color(1f, 0.95f + 0.05f * s, 0.2f + 0.8f * s)
                }
            }
        }
        FlirPalette.WHITE_HOT -> {
            val v = 0.05f + 0.95f * norm
            Color(v, v, v)
        }
        FlirPalette.BLACK_HOT -> {
            val v = 0.95f - 0.90f * norm
            Color(v, v, v)
        }
        FlirPalette.RAINBOW_HC -> {
            when {
                norm < 0.25f -> Color(0f, 4f * norm, 1f)
                norm < 0.50f -> Color(0f, 1f, 1f - 4f * (norm - 0.25f))
                norm < 0.75f -> Color(4f * (norm - 0.5f), 1f, 0f)
                else -> Color(1f, 1f - 4f * (norm - 0.75f), 0f)
            }
        }
        FlirPalette.ARCTIC -> {
            when {
                norm < 0.5f -> Color(0.05f, 0.3f + 0.7f * (norm * 2f), 1f)
                else -> Color(0.1f + 0.9f * ((norm - 0.5f) * 2f), 0.95f, 0.2f)
            }
        }
    }
}

// ----------------------------------------------------
// LIDAR OPTICAL VIEWFINDER OVERLAY
// ----------------------------------------------------
private fun DrawScope.drawLidarViewfinderOverlay(
    config: ViewfinderConfig,
    center: Offset,
    width: Float,
    height: Float,
    thermal: ThermalTelemetryData?,
    isLocked: Boolean
) {
    val hudColor = when (config.mode) {
        ViewfinderMode.THERMAL_INFRARED -> LatticeRed
        ViewfinderMode.LASER_RANGEFINDER -> LatticeAmber
        ViewfinderMode.SPATIAL_TARGET_LOCK -> LatticeEmerald
        ViewfinderMode.TACTICAL_OPTICAL -> LatticeCyan
    }

    // 1. Dual-Axis Milliradian Scales
    if (config.showMilGrid) {
        val tickCount = 8
        val tickSpacing = 16.dp.toPx()
        val tickLen = 6.dp.toPx()

        for (i in -tickCount..tickCount) {
            if (i == 0) continue
            // Horizontal Mil-Ticks
            val hX = center.x + i * tickSpacing
            if (hX > 20f && hX < width - 20f) {
                drawLine(hudColor.copy(alpha = 0.6f), Offset(hX, center.y - tickLen), Offset(hX, center.y + tickLen), 1f)
            }
            // Vertical Mil-Ticks
            val vY = center.y + i * tickSpacing
            if (vY > 20f && vY < height - 20f) {
                drawLine(hudColor.copy(alpha = 0.6f), Offset(center.x - tickLen, vY), Offset(center.x + tickLen, vY), 1f)
            }
        }
    }

    // 2. Dynamic Laser Rangefinder Beam Sweep / Sweep Cone
    if (config.showLaserBeamSweep) {
        val sweepRadius = 65.dp.toPx()
        drawCircle(
            color = hudColor.copy(alpha = 0.12f),
            radius = sweepRadius,
            center = center
        )
        drawCircle(
            color = hudColor.copy(alpha = 0.55f),
            radius = sweepRadius,
            center = center,
            style = Stroke(width = 1.2f)
        )
        // Outer concentric range ring
        drawCircle(
            color = hudColor.copy(alpha = 0.25f),
            radius = sweepRadius * 1.5f,
            center = center,
            style = Stroke(width = 0.8f)
        )
    }

    // 3. Spatial Target Lock Bounding Box
    if (config.showTargetLockBox && isLocked) {
        val lock = config.selectedLock
        val boxW = 120.dp.toPx()
        val boxH = 90.dp.toPx()
        val left = center.x - boxW / 2f
        val top = center.y - boxH / 2f
        val bLen = 14.dp.toPx()
        val stroke = 1.8f

        // Corner Brackets for Target Lock
        // Top-Left
        drawLine(hudColor, Offset(left, top), Offset(left + bLen, top), stroke)
        drawLine(hudColor, Offset(left, top), Offset(left, top + bLen), stroke)
        // Top-Right
        drawLine(hudColor, Offset(left + boxW, top), Offset(left + boxW - bLen, top), stroke)
        drawLine(hudColor, Offset(left + boxW, top), Offset(left + boxW, top + bLen), stroke)
        // Bottom-Left
        drawLine(hudColor, Offset(left, top + boxH), Offset(left + bLen, top + boxH), stroke)
        drawLine(hudColor, Offset(left, top + boxH), Offset(left, top + boxH - bLen), stroke)
        // Bottom-Right
        drawLine(hudColor, Offset(left + boxW, top + boxH), Offset(left + boxW - bLen, top + boxH), stroke)
        drawLine(hudColor, Offset(left + boxW, top + boxH), Offset(left + boxW, top + boxH - bLen), stroke)
    }
}

// ----------------------------------------------------
// STANDARD DRAW FUNCTIONS
// ----------------------------------------------------
private fun DrawScope.drawPointCloud(points: List<ProjectedPoint>, bbox: com.example.model.BoundingBox3D) {
    for (p in points) {
        val zNorm = if (bbox.sizeZ > 0.1f) ((p.origZ - bbox.minZ) / bbox.sizeZ).coerceIn(0f, 1f) else 0.5f
        val pointColor = when {
            zNorm > 0.75f -> LatticeRed
            zNorm > 0.45f -> LatticeAmber
            else -> LatticeCyan
        }
        drawCircle(
            color = pointColor.copy(alpha = (0.5f + 0.5f * p.intensity).coerceIn(0.3f, 1f)),
            radius = (1.5f + p.intensity).dp.toPx(),
            center = p.screenPos
        )
    }
}

private fun DrawScope.drawWireframe(
    points: List<ProjectedPoint>,
    triangles: List<Triangle3D>,
    bbox: com.example.model.BoundingBox3D,
    isArMode: Boolean = false
) {
    val pointMap = points.associateBy { it.originalIndex }
    val wireColor = if (isArMode) LatticeEmerald.copy(alpha = 0.85f) else LatticeCyan.copy(alpha = 0.65f)
    val dotColor = if (isArMode) LatticeCyan else LatticeAmber

    if (triangles.isNotEmpty()) {
        for (t in triangles) {
            val p1 = pointMap[t.v1] ?: continue
            val p2 = pointMap[t.v2] ?: continue
            val p3 = pointMap[t.v3] ?: continue

            drawLine(wireColor, p1.screenPos, p2.screenPos, if (isArMode) 1.5f else 1.2f)
            drawLine(wireColor, p2.screenPos, p3.screenPos, if (isArMode) 1.5f else 1.2f)
            drawLine(wireColor, p3.screenPos, p1.screenPos, if (isArMode) 1.5f else 1.2f)
        }
    }

    for (p in points.take(400)) {
        drawCircle(dotColor, if (isArMode) 2.2f.dp.toPx() else 1.8f.dp.toPx(), p.screenPos)
    }
}

private fun DrawScope.drawCadToleranceHeatmap(
    points: List<ProjectedPoint>,
    triangles: List<Triangle3D>,
    toleranceData: CadToleranceAnalysis?,
    bbox: com.example.model.BoundingBox3D
) {
    val pointMap = points.associateBy { it.originalIndex }
    val devs = toleranceData?.vertexDeviations ?: emptyList()
    val upperTol = toleranceData?.upperToleranceMm ?: 0.15f

    if (triangles.isNotEmpty()) {
        for (t in triangles) {
            val p1 = pointMap[t.v1] ?: continue
            val p2 = pointMap[t.v2] ?: continue
            val p3 = pointMap[t.v3] ?: continue

            val dev1 = devs.getOrNull(t.v1) ?: 0f
            val dev2 = devs.getOrNull(t.v2) ?: 0f
            val dev3 = devs.getOrNull(t.v3) ?: 0f
            val avgDev = (dev1 + dev2 + dev3) / 3f

            val devColor = Color(CadToleranceEngine.getDeviationColor(avgDev, upperTol))

            val path = Path().apply {
                moveTo(p1.screenPos.x, p1.screenPos.y)
                lineTo(p2.screenPos.x, p2.screenPos.y)
                lineTo(p3.screenPos.x, p3.screenPos.y)
                close()
            }

            drawPath(path, devColor.copy(alpha = 0.88f))
            drawPath(path, devColor.copy(alpha = 0.4f), style = Stroke(0.6f))
        }
    } else {
        for (p in points) {
            val dev = devs.getOrNull(p.originalIndex) ?: 0f
            val devColor = Color(CadToleranceEngine.getDeviationColor(dev, upperTol))
            drawCircle(
                color = devColor,
                radius = 2.5f.dp.toPx(),
                center = p.screenPos
            )
        }
    }
}

private fun DrawScope.drawCadToleranceLegend(
    center: Offset,
    width: Float,
    height: Float,
    toleranceData: CadToleranceAnalysis?
) {
    val legendW = 190.dp.toPx()
    val legendH = 36.dp.toPx()
    val legendX = width - legendW - 12.dp.toPx()
    val legendY = height - legendH - 12.dp.toPx()

    // Background card
    drawRect(
        color = LatticeBlack.copy(alpha = 0.9f),
        topLeft = Offset(legendX, legendY),
        size = Size(legendW, legendH)
    )
    drawRect(
        color = LatticeBorderBright,
        topLeft = Offset(legendX, legendY),
        size = Size(legendW, legendH),
        style = Stroke(1f)
    )

    // Gradient bar blocks: [ -Tol Void (Cyan) | In-Tol (Green) | Marginal (Yellow) | Excess (Red) ]
    val barX = legendX + 8.dp.toPx()
    val barY = legendY + 8.dp.toPx()
    val barW = legendW - 16.dp.toPx()
    val barH = 8.dp.toPx()
    val segW = barW / 4f

    drawRect(color = Color(0xFF00E5FF), topLeft = Offset(barX, barY), size = Size(segW, barH))
    drawRect(color = Color(0xFF00E676), topLeft = Offset(barX + segW, barY), size = Size(segW, barH))
    drawRect(color = Color(0xFFFFD600), topLeft = Offset(barX + segW * 2, barY), size = Size(segW, barH))
    drawRect(color = Color(0xFFFF3D00), topLeft = Offset(barX + segW * 3, barY), size = Size(segW, barH))

    // Tick markers
    drawLine(Color.White, Offset(barX + segW, barY - 2.dp.toPx()), Offset(barX + segW, barY + barH + 2.dp.toPx()), 1.5f)
    drawLine(Color.White, Offset(barX + segW * 2, barY - 2.dp.toPx()), Offset(barX + segW * 2, barY + barH + 2.dp.toPx()), 1.5f)
}

private fun DrawScope.drawSolidShaded(
    points: List<ProjectedPoint>,
    triangles: List<Triangle3D>,
    rawVertices: List<Vec3D>,
    vertexNormals: List<Vec3D>,
    rotX: Float,
    rotY: Float,
    cameraLight: Vec3D,
    bbox: com.example.model.BoundingBox3D
) {
    if (triangles.isEmpty()) {
        drawPointCloud(points, bbox)
        return
    }

    val pointMap = points.associateBy { it.originalIndex }
    val renderList = mutableListOf<ProjectedTriangle>()

    for (t in triangles) {
        val p1 = pointMap[t.v1] ?: continue
        val p2 = pointMap[t.v2] ?: continue
        val p3 = pointMap[t.v3] ?: continue

        val avgDepth = (p1.depth + p2.depth + p3.depth) / 3f
        val rotNormal = t.normal.rotateX(rotX).rotateY(rotY)

        if (rotNormal.z < -0.15f) continue

        val lighting = (rotNormal.dot(cameraLight) * 0.5f + 0.5f).coerceIn(0.15f, 1f)
        renderList.add(ProjectedTriangle(p1, p2, p3, avgDepth, rotNormal, lighting))
    }

    renderList.sortBy { it.avgDepth }

    for (tri in renderList) {
        val path = Path().apply {
            moveTo(tri.p1.screenPos.x, tri.p1.screenPos.y)
            lineTo(tri.p2.screenPos.x, tri.p2.screenPos.y)
            lineTo(tri.p3.screenPos.x, tri.p3.screenPos.y)
            close()
        }

        val shade = tri.lighting
        val faceColor = Color(
            red = 0.08f * shade + 0.02f,
            green = 0.65f * shade + 0.1f,
            blue = 0.85f * shade + 0.15f,
            alpha = 0.88f
        )

        drawPath(path, faceColor)
        drawPath(path, LatticeBorderBright.copy(alpha = 0.45f), style = Stroke(0.8f))
    }
}

private fun DrawScope.drawHeatmap(points: List<ProjectedPoint>, triangles: List<Triangle3D>, bbox: com.example.model.BoundingBox3D) {
    val pointMap = points.associateBy { it.originalIndex }

    for (t in triangles) {
        val p1 = pointMap[t.v1] ?: continue
        val p2 = pointMap[t.v2] ?: continue
        val p3 = pointMap[t.v3] ?: continue

        val avgZ = (p1.origZ + p2.origZ + p3.origZ) / 3f
        val zNorm = if (bbox.sizeZ > 0.1f) ((avgZ - bbox.minZ) / bbox.sizeZ).coerceIn(0f, 1f) else 0.5f

        val heatColor = when {
            zNorm > 0.75f -> LatticeRed
            zNorm > 0.5f -> LatticeAmber
            zNorm > 0.25f -> LatticeEmerald
            else -> LatticeCyan
        }

        val path = Path().apply {
            moveTo(p1.screenPos.x, p1.screenPos.y)
            lineTo(p2.screenPos.x, p2.screenPos.y)
            lineTo(p3.screenPos.x, p3.screenPos.y)
            close()
        }
        drawPath(path, heatColor.copy(alpha = 0.75f))
        drawPath(path, LatticeBorder.copy(alpha = 0.5f), style = Stroke(0.6f))
    }
}

private fun DrawScope.drawCurvatureMap(points: List<ProjectedPoint>, triangles: List<Triangle3D>, bbox: com.example.model.BoundingBox3D) {
    val pointMap = points.associateBy { it.originalIndex }
    for (t in triangles) {
        val p1 = pointMap[t.v1] ?: continue
        val p2 = pointMap[t.v2] ?: continue
        val p3 = pointMap[t.v3] ?: continue

        val slope = abs(t.normal.z)
        val color = if (slope > 0.7f) LatticeCyan else LatticeAmber

        val path = Path().apply {
            moveTo(p1.screenPos.x, p1.screenPos.y)
            lineTo(p2.screenPos.x, p2.screenPos.y)
            lineTo(p3.screenPos.x, p3.screenPos.y)
            close()
        }
        drawPath(path, color.copy(alpha = 0.8f))
        drawPath(path, LatticeBlack, style = Stroke(0.7f))
    }
}

private fun DrawScope.drawXRaySlice(points: List<ProjectedPoint>, triangles: List<Triangle3D>, sliceZ: Float, bbox: com.example.model.BoundingBox3D) {
    val pointMap = points.associateBy { it.originalIndex }
    for (t in triangles) {
        val p1 = pointMap[t.v1] ?: continue
        val p2 = pointMap[t.v2] ?: continue
        val p3 = pointMap[t.v3] ?: continue

        val isNearSlice = abs((p1.origZ + p2.origZ + p3.origZ) / 3f - sliceZ) < (bbox.sizeZ * 0.08f)
        val color = if (isNearSlice) LatticeAmber else LatticeCyan.copy(alpha = 0.3f)

        val path = Path().apply {
            moveTo(p1.screenPos.x, p1.screenPos.y)
            lineTo(p2.screenPos.x, p2.screenPos.y)
            lineTo(p3.screenPos.x, p3.screenPos.y)
            close()
        }
        drawPath(path, color.copy(alpha = if (isNearSlice) 0.9f else 0.25f))
        drawPath(path, if (isNearSlice) LatticeAmber else LatticeCyanDim, style = Stroke(if (isNearSlice) 1.5f else 0.8f))
    }
}

private fun DrawScope.drawTacticalBoundingBox(
    bbox: com.example.model.BoundingBox3D,
    rotX: Float,
    rotY: Float,
    baseScale: Float,
    center: Offset
) {
    val corners = listOf(
        Vec3D(bbox.minX - bbox.centerX, bbox.minY - bbox.centerY, bbox.minZ - bbox.centerZ),
        Vec3D(bbox.maxX - bbox.centerX, bbox.minY - bbox.centerY, bbox.minZ - bbox.centerZ),
        Vec3D(bbox.maxX - bbox.centerX, bbox.maxY - bbox.centerY, bbox.minZ - bbox.centerZ),
        Vec3D(bbox.minX - bbox.centerX, bbox.maxY - bbox.centerY, bbox.minZ - bbox.centerZ),
        Vec3D(bbox.minX - bbox.centerX, bbox.minY - bbox.centerY, bbox.maxZ - bbox.centerZ),
        Vec3D(bbox.maxX - bbox.centerX, bbox.minY - bbox.centerY, bbox.maxZ - bbox.centerZ),
        Vec3D(bbox.maxX - bbox.centerX, bbox.maxY - bbox.centerY, bbox.maxZ - bbox.centerZ),
        Vec3D(bbox.minX - bbox.centerX, bbox.maxY - bbox.centerY, bbox.maxZ - bbox.centerZ)
    )

    val projCorners = corners.map { c ->
        val rot = c.rotateX(rotX).rotateY(rotY)
        Offset(center.x + rot.x * baseScale, center.y - rot.y * baseScale)
    }

    val edges = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 0,
        4 to 5, 5 to 6, 6 to 7, 7 to 4,
        0 to 4, 1 to 5, 2 to 6, 3 to 7
    )

    for ((a, b) in edges) {
        drawLine(LatticeBorderBright.copy(alpha = 0.5f), projCorners[a], projCorners[b], 1f)
    }
}

private fun DrawScope.drawAxesTripod(rotX: Float, rotY: Float, origin: Offset) {
    val axisLen = 35.dp.toPx()
    val axisX = Vec3D(1f, 0f, 0f).rotateX(rotX).rotateY(rotY)
    val axisY = Vec3D(0f, 1f, 0f).rotateX(rotX).rotateY(rotY)
    val axisZ = Vec3D(0f, 0f, 1f).rotateX(rotX).rotateY(rotY)

    drawLine(LatticeRed, origin, Offset(origin.x + axisX.x * axisLen, origin.y - axisX.y * axisLen), 2.5f)
    drawLine(LatticeEmerald, origin, Offset(origin.x + axisY.x * axisLen, origin.y - axisY.y * axisLen), 2.5f)
    drawLine(LatticeCyan, origin, Offset(origin.x + axisZ.x * axisLen, origin.y - axisZ.y * axisLen), 2.5f)
}

private fun DrawScope.drawCaliperOverlay(
    pointA: Vec3D?,
    pointB: Vec3D?,
    bbox: com.example.model.BoundingBox3D,
    rotX: Float,
    rotY: Float,
    baseScale: Float,
    center: Offset
) {
    if (pointA == null || pointB == null) return

    val cA = Vec3D(pointA.x - bbox.centerX, pointA.y - bbox.centerY, pointA.z - bbox.centerZ).rotateX(rotX).rotateY(rotY)
    val cB = Vec3D(pointB.x - bbox.centerX, pointB.y - bbox.centerY, pointB.z - bbox.centerZ).rotateX(rotX).rotateY(rotY)

    val posA = Offset(center.x + cA.x * baseScale, center.y - cA.y * baseScale)
    val posB = Offset(center.x + cB.x * baseScale, center.y - cB.y * baseScale)

    drawLine(LatticeAmber, posA, posB, 2f)
    drawCircle(LatticeAmber, 5.dp.toPx(), posA)
    drawCircle(LatticeAmber, 5.dp.toPx(), posB)
}

// ----------------------------------------------------
// TACTICAL 3D POINTS OF INTEREST (POI) OVERLAY
// ----------------------------------------------------
private fun DrawScope.drawTacticalPointsOfInterest(
    pois: List<PointOfInterest3D>,
    selectedPoi: PointOfInterest3D?,
    bbox: com.example.model.BoundingBox3D,
    rotX: Float,
    rotY: Float,
    baseScale: Float,
    center: Offset
): List<Pair<PointOfInterest3D, Offset>> {
    val results = mutableListOf<Pair<PointOfInterest3D, Offset>>()
    val maxDim = max(10f, bbox.diagonal)
    val cameraDistance = maxDim * 2.8f

    for (poi in pois) {
        val centered = Vec3D(
            x = poi.coordinates.x - bbox.centerX,
            y = poi.coordinates.y - bbox.centerY,
            z = poi.coordinates.z - bbox.centerZ
        )
        val rotated = centered.rotateX(rotX).rotateY(rotY)
        val depth = cameraDistance - rotated.z
        val factor = if (depth > 1f) (cameraDistance / depth) * baseScale else baseScale

        val screenX = center.x + rotated.x * factor
        val screenY = center.y - rotated.y * factor
        val screenPos = Offset(screenX, screenY)
        results.add(poi to screenPos)

        val isSelected = poi.id == selectedPoi?.id
        val poiColor = Color(poi.category.colorHex)

        // Draw connecting vertical drop stem to ground/plane
        val stemColor = poiColor.copy(alpha = if (isSelected) 0.6f else 0.35f)
        drawLine(stemColor, screenPos, Offset(screenPos.x, screenPos.y + 18.dp.toPx()), 1.2f)

        // Concentric target rings
        val outerRadius = if (isSelected) 14.dp.toPx() else 9.dp.toPx()
        drawCircle(
            color = poiColor.copy(alpha = if (isSelected) 0.35f else 0.18f),
            radius = outerRadius,
            center = screenPos
        )
        drawCircle(
            color = poiColor.copy(alpha = if (isSelected) 0.95f else 0.75f),
            radius = outerRadius,
            center = screenPos,
            style = Stroke(width = if (isSelected) 2.0f else 1.2f)
        )

        // Center Pin Target
        drawCircle(
            color = if (isSelected) LatticeCyan else poiColor,
            radius = 3.5f.dp.toPx(),
            center = screenPos
        )

        // Target Lock Reticle Diamond if Selected
        if (isSelected) {
            val d = 18.dp.toPx()
            val path = Path().apply {
                moveTo(screenPos.x, screenPos.y - d)
                lineTo(screenPos.x + d, screenPos.y)
                lineTo(screenPos.x, screenPos.y + d)
                lineTo(screenPos.x - d, screenPos.y)
                close()
            }
            drawPath(path, LatticeCyan.copy(alpha = 0.85f), style = Stroke(width = 1.5f))

            // Crosshair tick marks on selected POI
            val tickLen = 6.dp.toPx()
            drawLine(LatticeCyan, Offset(screenPos.x - d - tickLen, screenPos.y), Offset(screenPos.x - d + 2f, screenPos.y), 1.5f)
            drawLine(LatticeCyan, Offset(screenPos.x + d - 2f, screenPos.y), Offset(screenPos.x + d + tickLen, screenPos.y), 1.5f)
            drawLine(LatticeCyan, Offset(screenPos.x, screenPos.y - d - tickLen), Offset(screenPos.x, screenPos.y - d + 2f), 1.5f)
            drawLine(LatticeCyan, Offset(screenPos.x, screenPos.y + d - 2f), Offset(screenPos.x, screenPos.y + d + tickLen), 1.5f)
        }

        // Draw Callout Box Flag
        val flagLeft = screenPos.x + 12.dp.toPx()
        val flagTop = screenPos.y - 14.dp.toPx()
        val flagW = 105.dp.toPx()
        val flagH = 22.dp.toPx()

        // Background callout badge
        drawRect(
            color = LatticeSurface.copy(alpha = 0.88f),
            topLeft = Offset(flagLeft, flagTop),
            size = Size(flagW, flagH)
        )
        drawRect(
            color = if (isSelected) LatticeCyan else poiColor.copy(alpha = 0.7f),
            topLeft = Offset(flagLeft, flagTop),
            size = Size(flagW, flagH),
            style = Stroke(width = 1f)
        )
        // Left accent bar
        drawRect(
            color = poiColor,
            topLeft = Offset(flagLeft, flagTop),
            size = Size(3.dp.toPx(), flagH)
        )

        // Pointer leader line from marker to flag
        drawLine(
            color = poiColor.copy(alpha = 0.8f),
            start = screenPos,
            end = Offset(flagLeft, flagTop + flagH / 2f),
            strokeWidth = 1.2f
        )
    }
    return results
}

// ----------------------------------------------------
// CROSSHAIR RETICLE VIEWFINDER OVERLAY
// ----------------------------------------------------
private fun DrawScope.drawCrosshairReticleOverlay(
    center: Offset,
    targetWorld: Vec3D,
    config: ViewfinderConfig?,
    thermal: ThermalTelemetryData?
) {
    val reticleColor = when (config?.mode) {
        ViewfinderMode.THERMAL_INFRARED -> LatticeRed
        ViewfinderMode.LASER_RANGEFINDER -> LatticeAmber
        ViewfinderMode.SPATIAL_TARGET_LOCK -> LatticeEmerald
        else -> LatticeCyan
    }

    val reticleRadius = 24.dp.toPx()
    val outerRingRadius = 60.dp.toPx()
    val gap = 7.dp.toPx()
    val lineLen = 38.dp.toPx()

    // 1. Center Aperture Circle
    drawCircle(
        color = reticleColor.copy(alpha = 0.85f),
        radius = reticleRadius,
        center = center,
        style = Stroke(width = 1.4f)
    )

    // Center focal point dot
    drawCircle(
        color = reticleColor,
        radius = 2.5f.dp.toPx(),
        center = center
    )

    // Outer Target Acquisition Ring
    drawCircle(
        color = reticleColor.copy(alpha = 0.25f),
        radius = outerRingRadius,
        center = center,
        style = Stroke(width = 1.0f)
    )

    // 2. Primary 4-Quadrant Crosshair Reticle Lines (with gap at center)
    // Left
    drawLine(
        color = reticleColor.copy(alpha = 0.9f),
        start = Offset(center.x - reticleRadius - gap - lineLen, center.y),
        end = Offset(center.x - reticleRadius - gap, center.y),
        strokeWidth = 1.5f
    )
    // Right
    drawLine(
        color = reticleColor.copy(alpha = 0.9f),
        start = Offset(center.x + reticleRadius + gap, center.y),
        end = Offset(center.x + reticleRadius + gap + lineLen, center.y),
        strokeWidth = 1.5f
    )
    // Top
    drawLine(
        color = reticleColor.copy(alpha = 0.9f),
        start = Offset(center.x, center.y - reticleRadius - gap - lineLen),
        end = Offset(center.x, center.y - reticleRadius - gap),
        strokeWidth = 1.5f
    )
    // Bottom
    drawLine(
        color = reticleColor.copy(alpha = 0.9f),
        start = Offset(center.x, center.y + reticleRadius + gap),
        end = Offset(center.x, center.y + reticleRadius + gap + lineLen),
        strokeWidth = 1.5f
    )

    // 3. Precision Sub-Mil Graduation Ticks on Reticle
    val subTickCount = 4
    val subTickSpacing = 8.dp.toPx()
    val subTickSize = 3.5f.dp.toPx()
    for (i in 1..subTickCount) {
        val dist = reticleRadius + gap + i * subTickSpacing
        // Horizontal ticks
        drawLine(reticleColor.copy(alpha = 0.6f), Offset(center.x - dist, center.y - subTickSize), Offset(center.x - dist, center.y + subTickSize), 1f)
        drawLine(reticleColor.copy(alpha = 0.6f), Offset(center.x + dist, center.y - subTickSize), Offset(center.x + dist, center.y + subTickSize), 1f)
        // Vertical ticks
        drawLine(reticleColor.copy(alpha = 0.6f), Offset(center.x - subTickSize, center.y - dist), Offset(center.x + subTickSize, center.y - dist), 1f)
        drawLine(reticleColor.copy(alpha = 0.6f), Offset(center.x - subTickSize, center.y + dist), Offset(center.x + subTickSize, center.y + dist), 1f)
    }

    // 4. Tactical Reticle Brackets (4 corners)
    val bracketBox = 75.dp.toPx()
    val bracketLen = 10.dp.toPx()
    val bLeft = center.x - bracketBox / 2f
    val bTop = center.y - bracketBox / 2f
    val bRight = center.x + bracketBox / 2f
    val bBottom = center.y + bracketBox / 2f
    val bStroke = 1.6f

    // Top-Left
    drawLine(reticleColor, Offset(bLeft, bTop), Offset(bLeft + bracketLen, bTop), bStroke)
    drawLine(reticleColor, Offset(bLeft, bTop), Offset(bLeft, bTop + bracketLen), bStroke)
    // Top-Right
    drawLine(reticleColor, Offset(bRight, bTop), Offset(bRight - bracketLen, bTop), bStroke)
    drawLine(reticleColor, Offset(bRight, bTop), Offset(bRight, bTop + bracketLen), bStroke)
    // Bottom-Left
    drawLine(reticleColor, Offset(bLeft, bBottom), Offset(bLeft + bracketLen, bBottom), bStroke)
    drawLine(reticleColor, Offset(bLeft, bBottom), Offset(bLeft, bBottom - bracketLen), bStroke)
    // Bottom-Right
    drawLine(reticleColor, Offset(bRight, bBottom), Offset(bRight - bracketLen, bBottom), bStroke)
    drawLine(reticleColor, Offset(bRight, bBottom), Offset(bRight, bBottom - bracketLen), bStroke)

    // 5. Tactical Readout Callout Box below crosshair
    val hudBoxW = 160.dp.toPx()
    val hudBoxH = 26.dp.toPx()
    val hudBoxX = center.x - hudBoxW / 2f
    val hudBoxY = center.y + outerRingRadius + 8.dp.toPx()

    drawRect(
        color = LatticeBlack.copy(alpha = 0.85f),
        topLeft = Offset(hudBoxX, hudBoxY),
        size = Size(hudBoxW, hudBoxH)
    )
    drawRect(
        color = reticleColor.copy(alpha = 0.6f),
        topLeft = Offset(hudBoxX, hudBoxY),
        size = Size(hudBoxW, hudBoxH),
        style = Stroke(width = 1f)
    )
    // Small corner notches on HUD box
    drawLine(reticleColor, Offset(hudBoxX, hudBoxY), Offset(hudBoxX + 4.dp.toPx(), hudBoxY), 2f)
    drawLine(reticleColor, Offset(hudBoxX + hudBoxW - 4.dp.toPx(), hudBoxY), Offset(hudBoxX + hudBoxW, hudBoxY), 2f)
}
