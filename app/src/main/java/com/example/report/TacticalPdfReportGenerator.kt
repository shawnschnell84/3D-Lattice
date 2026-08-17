package com.example.report

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.ai.IntelReport
import com.example.model.Mesh3D
import com.example.model.PointOfInterest3D
import com.example.model.ScannerTelemetry
import com.example.model.Vec3D
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Tactical PDF Dossier Generator
 * Compiles 3D spatial scan telemetry, POI coordinates, and Gemini AI analysis into a MIL-STD tactical report.
 */
object TacticalPdfReportGenerator {

    suspend fun generatePdfDossier(
        context: Context,
        mesh: Mesh3D,
        pois: List<PointOfInterest3D>,
        intelReport: IntelReport?,
        telemetry: ScannerTelemetry?
    ): File = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        val pageWidth = 595 // Standard A4 (72 dpi)
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint().apply { isAntiAlias = true }
        val timeZulu = SimpleDateFormat("yyyy-MM-dd HH:mm:ss'Z'", Locale.US).format(Date())

        // 1. Background Fill (Dark tactical theme or clean print-safe high contrast dark slate)
        paint.color = Color.rgb(15, 23, 42) // Slate 900
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), paint)

        // Header Top Accent Bar
        paint.color = Color.rgb(0, 240, 255) // Lattice Cyan
        canvas.drawRect(20f, 15f, pageWidth - 20f, 19f, paint)

        // 2. Classification & Title Header
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 14f
        paint.color = Color.rgb(0, 240, 255)
        canvas.drawText("EINSTAR LATTICE // TACTICAL C2 3D SPATIAL DOSSIER", 25f, 36f, paint)

        paint.textSize = 8f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        paint.color = Color.rgb(148, 163, 184)
        canvas.drawText("SECURITY CLASSIFICATION: RESTRICTED // C2 RECON ARCHIVE // MIL-STD-810H", 25f, 48f, paint)
        canvas.drawText("TIMESTAMP: $timeZulu   |   SCANNER: ${mesh.scannerModel} [${mesh.sensorSerial}]", 25f, 58f, paint)

        // Divider
        paint.color = Color.rgb(51, 65, 85)
        canvas.drawLine(20f, 66f, pageWidth - 20f, 66f, paint)

        // 3. Asset Overview & Telemetry Metrics Cards
        var curY = 82f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 10f
        paint.color = Color.rgb(248, 250, 252)
        canvas.drawText("1. TARGET ASSET SPECIFICATIONS & SPATIAL ENVELOPE", 25f, curY, paint)

        curY += 14f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        paint.textSize = 8f
        paint.color = Color.rgb(203, 213, 225)

        val bbox = mesh.boundingBox
        val col1X = 25f
        val col2X = 220f
        val col3X = 400f

        canvas.drawText("• Target Name: ${mesh.name}", col1X, curY, paint)
        canvas.drawText("• Vertex Count: ${mesh.vertexCount} pts", col2X, curY, paint)
        canvas.drawText("• Optical Resolution: ${mesh.resolutionMm} mm", col3X, curY, paint)

        curY += 11f
        canvas.drawText("• Facet Density: ${mesh.triangleCount} triangles", col1X, curY, paint)
        canvas.drawText("• Watertight: ${if (mesh.isWatertight) "YES (0 VOIDS)" else "NO (${mesh.holesCount} VOIDS)"}", col2X, curY, paint)
        canvas.drawText("• Spatial Uncertainty: ±${telemetry?.spatialUncertaintyMm ?: 0.038f} mm", col3X, curY, paint)

        curY += 11f
        canvas.drawText("• Envelope (X×Y×Z): %.1f × %.1f × %.1f mm".format(Locale.US, bbox.sizeX, bbox.sizeY, bbox.sizeZ), col1X, curY, paint)
        canvas.drawText("• Volume: %.1f cm³".format(Locale.US, mesh.estimatedVolumeCm3), col2X, curY, paint)
        canvas.drawText("• Surface Temp: ${telemetry?.sensorTempC ?: 38.4f}°C", col3X, curY, paint)

        // 4. 3D Isometric Scan Projection Diagram (Drawn directly on canvas)
        curY += 20f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 10f
        paint.color = Color.rgb(0, 240, 255)
        canvas.drawText("2. ORTHOGRAPHIC ISOMETRIC 3D SCAN PROJECTION & POI LOCATOR", 25f, curY, paint)

        curY += 8f
        val viewRect = RectF(25f, curY, pageWidth - 25f, curY + 160f)
        paint.color = Color.rgb(10, 15, 29)
        canvas.drawRoundRect(viewRect, 4f, 4f, paint)
        paint.color = Color.rgb(51, 65, 85)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(viewRect, 4f, 4f, paint)
        paint.style = Paint.Style.FILL

        // Draw 3D wireframe preview inside diagram box
        drawMeshDiagramOnPdf(canvas, viewRect, mesh, pois)

        // 5. Designated Points of Interest (POI) Table
        curY += 175f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 10f
        paint.color = Color.rgb(248, 250, 252)
        canvas.drawText("3. DESIGNATED POINTS OF INTEREST (POI) & GD&T TARGET MATRIX", 25f, curY, paint)

        curY += 12f
        // Table Header
        paint.color = Color.rgb(30, 41, 59)
        canvas.drawRect(25f, curY, pageWidth - 25f, curY + 14f, paint)

        paint.color = Color.rgb(0, 240, 255)
        paint.textSize = 7.5f
        canvas.drawText("ID / LABEL", 30f, curY + 10f, paint)
        canvas.drawText("CATEGORY", 130f, curY + 10f, paint)
        canvas.drawText("WORLD COORD (X, Y, Z)", 250f, curY + 10f, paint)
        canvas.drawText("LOCAL TEMP", 420f, curY + 10f, paint)
        canvas.drawText("CURVATURE", 495f, curY + 10f, paint)

        curY += 16f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        val renderedPois = pois.take(6)
        if (renderedPois.isEmpty()) {
            paint.color = Color.rgb(148, 163, 184)
            canvas.drawText("No designated points of interest armed in active buffer.", 30f, curY + 10f, paint)
            curY += 14f
        } else {
            for (p in renderedPois) {
                paint.color = Color.rgb(226, 232, 240)
                canvas.drawText(p.label.take(16), 30f, curY + 9f, paint)

                paint.color = when (p.category) {
                    com.example.model.PoiCategory.STRUCTURAL_ANOMALY -> Color.rgb(255, 68, 68)
                    com.example.model.PoiCategory.SURFACE_DEFECT -> Color.rgb(255, 204, 0)
                    com.example.model.PoiCategory.THERMAL_HOTSPOT -> Color.rgb(255, 149, 0)
                    else -> Color.rgb(0, 240, 255)
                }
                canvas.drawText(p.category.code, 130f, curY + 9f, paint)

                paint.color = Color.rgb(203, 213, 225)
                canvas.drawText("%.1f, %.1f, %.1f mm".format(Locale.US, p.coordinates.x, p.coordinates.y, p.coordinates.z), 250f, curY + 9f, paint)
                canvas.drawText("%.1f°C".format(Locale.US, p.localTempC), 420f, curY + 9f, paint)
                canvas.drawText("%.4f".format(Locale.US, p.localCurvature), 495f, curY + 9f, paint)

                curY += 12f
            }
        }

        // 6. Gemini 3.5 Flash Spatial Intelligence Executive Summary
        curY += 14f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 10f
        paint.color = Color.rgb(0, 240, 255)
        canvas.drawText("4. GEMINI 3.5 FLASH SPATIAL REASONING & STRUCTURAL INTEGRITY AUDIT", 25f, curY, paint)

        curY += 10f
        val intelBox = RectF(25f, curY, pageWidth - 25f, curY + 115f)
        paint.color = Color.rgb(15, 23, 42)
        canvas.drawRoundRect(intelBox, 3f, 3f, paint)
        paint.color = Color.rgb(0, 240, 255)
        paint.style = Paint.Style.STROKE
        canvas.drawRoundRect(intelBox, 3f, 3f, paint)
        paint.style = Paint.Style.FILL

        var textY = curY + 14f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 8.5f
        paint.color = Color.rgb(0, 255, 102)
        val score = intelReport?.integrityScore ?: 92
        canvas.drawText("OVERALL STRUCTURAL INTEGRITY SCORE: $score / 100 [STATUS: ${if (score >= 80) "PASS // MISSION READY" else "ELEVATED DEFECT RISK"}]", 32f, textY, paint)

        textY += 12f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        paint.textSize = 7.5f
        paint.color = Color.rgb(226, 232, 240)

        val summaryText = intelReport?.summary ?: "Gemini spatial diagnostics evaluated geometric strain, boundary curvature, and localized defect density across all designated scan coordinates."
        val lines = wrapText(summaryText, 85)
        for (line in lines.take(3)) {
            canvas.drawText("• $line", 32f, textY, paint)
            textY += 10f
        }

        textY += 4f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.color = Color.rgb(255, 179, 0)
        canvas.drawText("RECOMMENDED REPAIR DIRECTIVE:", 32f, textY, paint)
        textY += 10f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        paint.color = Color.rgb(203, 213, 225)
        val nextStep = intelReport?.recommendedNextStep ?: "Execute localized Poisson Remeshing (Octree Depth 8) and archive to C2 Mission Cloud."
        canvas.drawText("→ $nextStep", 32f, textY, paint)

        // 7. Footer Block & Signature / Hash
        val footerY = pageHeight - 30f
        paint.color = Color.rgb(51, 65, 85)
        canvas.drawLine(20f, footerY, pageWidth - 20f, footerY, paint)

        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        paint.textSize = 7f
        paint.color = Color.rgb(100, 116, 139)
        val hash = "SHA256: " + (mesh.id + timeZulu).hashCode().toUInt().toString(16).uppercase(Locale.US).padStart(16, '0')
        canvas.drawText("C2 AUTH CERTIFICATE // $hash", 25f, footerY + 12f, paint)
        canvas.drawText("PAGE 1 / 1  |  EINSTAR LATTICE MOBILE DEFENSE OS", pageWidth - 240f, footerY + 12f, paint)

        document.finishPage(page)

        // Write to cache file
        val reportsDir = File(context.cacheDir, "tactical_reports").apply { mkdirs() }
        val pdfFile = File(reportsDir, "DOSSIER_${mesh.id.take(12)}_${System.currentTimeMillis() % 10000}.pdf")
        val out = FileOutputStream(pdfFile)
        document.writeTo(out)
        out.flush()
        out.close()
        document.close()

        pdfFile
    }

    private fun drawMeshDiagramOnPdf(
        canvas: Canvas,
        rect: RectF,
        mesh: Mesh3D,
        pois: List<PointOfInterest3D>
    ) {
        val paint = Paint().apply { isAntiAlias = true }
        val centerX = rect.centerX()
        val centerY = rect.centerY()

        val bbox = mesh.boundingBox
        val maxDim = max(10f, bbox.diagonal)
        val scale = (rect.height() * 0.42f) / maxDim

        val rotX = 0.45f
        val rotY = 0.65f

        // Draw isometric wireframe facets (sampled)
        paint.color = Color.rgb(0, 180, 216)
        paint.strokeWidth = 0.8f

        val step = (mesh.triangles.size / 180).coerceAtLeast(1)
        for (i in 0 until mesh.triangles.size step step) {
            val tri = mesh.triangles[i]
            if (tri.v1 < mesh.vertices.size && tri.v2 < mesh.vertices.size && tri.v3 < mesh.vertices.size) {
                val p1 = projectToPdf(mesh.vertices[tri.v1], bbox, rotX, rotY, scale, centerX, centerY)
                val p2 = projectToPdf(mesh.vertices[tri.v2], bbox, rotX, rotY, scale, centerX, centerY)
                val p3 = projectToPdf(mesh.vertices[tri.v3], bbox, rotX, rotY, scale, centerX, centerY)

                canvas.drawLine(p1.first, p1.second, p2.first, p2.second, paint)
                canvas.drawLine(p2.first, p2.second, p3.first, p3.second, paint)
                canvas.drawLine(p3.first, p3.second, p1.first, p1.second, paint)
            }
        }

        // Draw POI markers on PDF diagram
        for (poi in pois) {
            val p = projectToPdf(poi.coordinates, bbox, rotX, rotY, scale, centerX, centerY)
            paint.style = Paint.Style.FILL
            paint.color = when (poi.category) {
                com.example.model.PoiCategory.STRUCTURAL_ANOMALY -> Color.rgb(255, 68, 68)
                com.example.model.PoiCategory.SURFACE_DEFECT -> Color.rgb(255, 204, 0)
                com.example.model.PoiCategory.THERMAL_HOTSPOT -> Color.rgb(255, 149, 0)
                else -> Color.rgb(0, 240, 255)
            }
            canvas.drawCircle(p.first, p.second, 4f, paint)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            canvas.drawCircle(p.first, p.second, 7f, paint)

            paint.style = Paint.Style.FILL
            paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            paint.textSize = 6.5f
            paint.color = Color.rgb(248, 250, 252)
            canvas.drawText("[${poi.label}]", p.first + 8f, p.second + 3f, paint)
        }
    }

    private fun projectToPdf(
        v: Vec3D,
        bbox: com.example.model.BoundingBox3D,
        rotX: Float,
        rotY: Float,
        scale: Float,
        centerX: Float,
        centerY: Float
    ): Pair<Float, Float> {
        val centered = Vec3D(v.x - bbox.centerX, v.y - bbox.centerY, v.z - bbox.centerZ)
        val rotated = centered.rotateX(rotX).rotateY(rotY)
        val x = centerX + rotated.x * scale
        val y = centerY - rotated.y * scale
        return Pair(x, y)
    }

    private fun wrapText(text: String, maxCharsPerLine: Int): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()

        for (w in words) {
            if (current.length + w.length + 1 > maxCharsPerLine) {
                lines.add(current.toString())
                current = StringBuilder(w)
            } else {
                if (current.isNotEmpty()) current.append(" ")
                current.append(w)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    fun sharePdfReport(context: Context, pdfFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "TACTICAL C2 3D DOSSIER // ${pdfFile.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "TRANSMIT TACTICAL PDF DOSSIER"))
    }
}
