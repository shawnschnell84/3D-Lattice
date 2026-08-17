package com.example.engine

import com.example.model.CloudSyncStatus
import com.example.model.Mesh3D
import com.example.model.Triangle3D
import com.example.model.Vec3D
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object SampleScanGenerator {

    /**
     * Preset 1: Tactical Drone Airframe
     */
    fun createTacticalDroneAirframe(): Mesh3D {
        val vertices = mutableListOf<Vec3D>()
        val triangles = mutableListOf<Triangle3D>()

        // 1. Fuselage Body (Hexagonal aerodynamic cylinder with nose cone)
        val bodyRings = 12
        val bodySides = 8
        val length = 180f // mm
        val maxRadius = 35f

        for (r in 0..bodyRings) {
            val t = r.toFloat() / bodyRings
            val z = (t - 0.5f) * length
            // Aerodynamic taper at front (z > 0) and boat-tail at back
            val radius = when {
                t > 0.7f -> maxRadius * (1f - (t - 0.7f) / 0.3f).coerceAtLeast(0.1f)
                t < 0.2f -> maxRadius * (0.6f + 0.4f * (t / 0.2f))
                else -> maxRadius
            }

            for (s in 0 until bodySides) {
                val angle = (s.toFloat() / bodySides) * 2f * PI.toFloat()
                val x = cos(angle) * radius
                val y = sin(angle) * (radius * 0.7f) // flatter on Y
                val intensity = 0.8f + 0.2f * cos(angle * 2f)
                val color = if (t > 0.8f) 0xFFFFB300 else 0xFF00E5FF
                vertices.add(Vec3D(x, y, z, intensity, color))
            }
        }

        // Triangulate fuselage
        for (r in 0 until bodyRings) {
            val ringStart = r * bodySides
            val nextRingStart = (r + 1) * bodySides
            for (s in 0 until bodySides) {
                val nextS = (s + 1) % bodySides
                val v1 = ringStart + s
                val v2 = ringStart + nextS
                val v3 = nextRingStart + s
                val v4 = nextRingStart + nextS

                val n1 = (vertices[v2] - vertices[v1]).cross(vertices[v3] - vertices[v1]).normalized()
                val n2 = (vertices[v4] - vertices[v3]).cross(vertices[v2] - vertices[v3]).normalized()
                triangles.add(Triangle3D(v1, v2, v3, n1, (vertices[v2] - vertices[v1]).cross(vertices[v3] - vertices[v1]).length() * 0.5f))
                triangles.add(Triangle3D(v3, v2, v4, n2, (vertices[v4] - vertices[v3]).cross(vertices[v2] - vertices[v3]).length() * 0.5f))
            }
        }

        // 2. Delta Wings (Left & Right)
        val wingSteps = 8
        val wingSpan = 140f
        val wingRootZ = -20f
        val wingChord = 70f

        for (side in listOf(-1f, 1f)) {
            for (w in 0..wingSteps) {
                val wt = w.toFloat() / wingSteps
                val x = side * (30f + wt * wingSpan)
                val sweepZ = wingRootZ - wt * 50f
                val chord = wingChord * (1f - wt * 0.6f)
                val thickness = 6f * (1f - wt * 0.5f)

                // Upper & Lower wing airfoil profiles
                val vTopLeading = Vec3D(x, thickness, sweepZ + chord * 0.5f, 0.9f, 0xFF00E5FF)
                val vTopTrailing = Vec3D(x, thickness * 0.3f, sweepZ - chord * 0.5f, 0.7f, 0xFF00B4D8)
                val vBotLeading = Vec3D(x, -thickness, sweepZ + chord * 0.5f, 0.85f, 0xFF0097A7)
                val vBotTrailing = Vec3D(x, -thickness * 0.3f, sweepZ - chord * 0.5f, 0.65f, 0xFF00838F)

                val baseIdx = vertices.size
                vertices.add(vTopLeading)
                vertices.add(vTopTrailing)
                vertices.add(vBotLeading)
                vertices.add(vBotTrailing)

                if (w > 0) {
                    val prevBase = baseIdx - 4
                    // Top wing panel
                    triangles.add(Triangle3D(prevBase, prevBase + 1, baseIdx, Vec3D(0f, 1f, 0f), 25f))
                    triangles.add(Triangle3D(baseIdx, prevBase + 1, baseIdx + 1, Vec3D(0f, 1f, 0f), 25f))
                    // Bottom wing panel
                    triangles.add(Triangle3D(prevBase + 2, baseIdx + 2, prevBase + 3, Vec3D(0f, -1f, 0f), 25f))
                    triangles.add(Triangle3D(baseIdx + 2, baseIdx + 3, prevBase + 3, Vec3D(0f, -1f, 0f), 25f))
                }
            }
        }

        // 3. Sensor Gimbal Pod at Nose
        val gimbalCenter = Vec3D(0f, -15f, 75f)
        val gimbalR = 14f
        val gimbalLat = 6
        val gimbalLon = 8
        val gimbalBaseIdx = vertices.size

        for (i in 0..gimbalLat) {
            val lat = (i.toFloat() / gimbalLat) * PI.toFloat() * 0.5f // hemisphere
            for (j in 0 until gimbalLon) {
                val lon = (j.toFloat() / gimbalLon) * 2f * PI.toFloat()
                val gx = gimbalCenter.x + gimbalR * sin(lat) * cos(lon)
                val gy = gimbalCenter.y - gimbalR * cos(lat)
                val gz = gimbalCenter.z + gimbalR * sin(lat) * sin(lon)
                val isLens = (i in 1..2 && j in 0..2)
                val gColor = if (isLens) 0xFFFF3D00 else 0xFFFFB300
                vertices.add(Vec3D(gx, gy, gz, 0.95f, gColor))
            }
        }

        for (i in 0 until gimbalLat) {
            for (j in 0 until gimbalLon) {
                val nextJ = (j + 1) % gimbalLon
                val p1 = gimbalBaseIdx + i * gimbalLon + j
                val p2 = gimbalBaseIdx + i * gimbalLon + nextJ
                val p3 = gimbalBaseIdx + (i + 1) * gimbalLon + j
                val p4 = gimbalBaseIdx + (i + 1) * gimbalLon + nextJ
                triangles.add(Triangle3D(p1, p2, p3, Vec3D(0f, -1f, 0f), 12f))
                triangles.add(Triangle3D(p3, p2, p4, Vec3D(0f, -1f, 0f), 12f))
            }
        }

        val normals = MeshAlgorithms.calculateVertexNormals(vertices, triangles)
        val bbox = Mesh3D.calculateBoundingBox(vertices)

        return Mesh3D(
            id = "SCAN_DRONE_AF_09",
            name = "TACTICAL UAS AIRFRAME",
            vertices = vertices,
            triangles = triangles,
            vertexNormals = normals,
            boundingBox = bbox,
            resolutionMm = 0.25f,
            isWatertight = true,
            estimatedVolumeCm3 = 248.6f,
            estimatedSurfaceAreaCm2 = 612.4f,
            holesCount = 0,
            scannerModel = "EINSTAR SHINING 3D PRO",
            sensorSerial = "ES-3D-9482X",
            cloudSyncStatus = CloudSyncStatus.CLOUD_STORED,
            cloudUri = "s3://anduril-lattice-mesh/defense/uas_airframe_09.ply"
        )
    }

    /**
     * Preset 2: High-Precision Turbine Rotor Blade Assembly
     */
    fun createTurbineRotorAssembly(): Mesh3D {
        val vertices = mutableListOf<Vec3D>()
        val triangles = mutableListOf<Triangle3D>()

        // 1. Central Titanium Hub (Double Disc with Flange)
        val hubSlices = 20
        val hubRings = 4
        val hubRadius = 40f
        val hubHeight = 50f

        for (r in 0..hubRings) {
            val z = ((r.toFloat() / hubRings) - 0.5f) * hubHeight
            val radius = if (r == 2) hubRadius * 1.25f else hubRadius // Center mounting flange

            for (s in 0 until hubSlices) {
                val angle = (s.toFloat() / hubSlices) * 2f * PI.toFloat()
                val x = cos(angle) * radius
                val y = sin(angle) * radius
                val intensity = if (r % 2 == 0) 0.9f else 0.75f
                val color = if (r == 2) 0xFFFFB300 else 0xFF00E5FF
                vertices.add(Vec3D(x, y, z, intensity, color))
            }
        }

        // Triangulate Hub
        for (r in 0 until hubRings) {
            val ringStart = r * hubSlices
            val nextRingStart = (r + 1) * hubSlices
            for (s in 0 until hubSlices) {
                val nextS = (s + 1) % hubSlices
                val v1 = ringStart + s
                val v2 = ringStart + nextS
                val v3 = nextRingStart + s
                val v4 = nextRingStart + nextS
                triangles.add(Triangle3D(v1, v2, v3, Vec3D(0f, 0f, 1f), 15f))
                triangles.add(Triangle3D(v3, v2, v4, Vec3D(0f, 0f, 1f), 15f))
            }
        }

        // 2. 12 Twisted Airfoil Rotor Blades
        val numBlades = 12
        val bladeSections = 6
        val bladeLength = 75f

        for (b in 0 until numBlades) {
            val bladeAngle = (b.toFloat() / numBlades) * 2f * PI.toFloat()
            val cosB = cos(bladeAngle)
            val sinB = sin(bladeAngle)

            for (sec in 0..bladeSections) {
                val t = sec.toFloat() / bladeSections
                val rDist = hubRadius + t * bladeLength
                val twist = (t * 35f) * (PI.toFloat() / 180f) // aerodynamic twist
                val chord = (24f - t * 8f) // tapered tip

                val leadingEdge = Vec3D(
                    x = cosB * rDist - sinB * (cos(twist) * chord * 0.5f),
                    y = sinB * rDist + cosB * (cos(twist) * chord * 0.5f),
                    z = sin(twist) * chord * 0.5f,
                    intensity = 0.95f,
                    color = 0xFF00E5FF
                )
                val trailingEdge = Vec3D(
                    x = cosB * rDist + sinB * (cos(twist) * chord * 0.5f),
                    y = sinB * rDist - cosB * (cos(twist) * chord * 0.5f),
                    z = -sin(twist) * chord * 0.5f,
                    intensity = 0.7f,
                    color = 0xFF00B4D8
                )

                val baseIdx = vertices.size
                vertices.add(leadingEdge)
                vertices.add(trailingEdge)

                if (sec > 0) {
                    val prev = baseIdx - 2
                    triangles.add(Triangle3D(prev, prev + 1, baseIdx, Vec3D(0f, 0f, 1f), 20f))
                    triangles.add(Triangle3D(baseIdx, prev + 1, baseIdx + 1, Vec3D(0f, 0f, 1f), 20f))
                }
            }
        }

        val normals = MeshAlgorithms.calculateVertexNormals(vertices, triangles)
        val bbox = Mesh3D.calculateBoundingBox(vertices)

        return Mesh3D(
            id = "SCAN_TURBINE_BLADE_04",
            name = "TITANIUM TURBINE ROTOR",
            vertices = vertices,
            triangles = triangles,
            vertexNormals = normals,
            boundingBox = bbox,
            resolutionMm = 0.2f,
            isWatertight = true,
            estimatedVolumeCm3 = 185.3f,
            estimatedSurfaceAreaCm2 = 540.8f,
            holesCount = 0,
            scannerModel = "EINSTAR SHINING 3D PRO",
            sensorSerial = "ES-3D-9482X",
            cloudSyncStatus = CloudSyncStatus.CLOUD_STORED,
            cloudUri = "s3://anduril-lattice-mesh/propulsion/turbine_rotor_04.stl"
        )
    }

    /**
     * Preset 3: Ballistic Combat Helmet & NVG Shroud
     */
    fun createBallisticHelmet(): Mesh3D {
        val vertices = mutableListOf<Vec3D>()
        val triangles = mutableListOf<Triangle3D>()

        // Ballistic Dome
        val latRings = 10
        val lonSlices = 16
        val radiusX = 85f
        val radiusY = 95f
        val radiusZ = 75f

        for (i in 0..latRings) {
            val phi = (i.toFloat() / latRings) * (PI.toFloat() * 0.55f) // Dome down past equator
            for (j in 0 until lonSlices) {
                val theta = (j.toFloat() / lonSlices) * 2f * PI.toFloat()
                // Ear cutout notch shape
                val earNotch = if (sin(theta) < 0f && (cos(theta) > -0.6f && cos(theta) < 0.6f)) 0.85f else 1.0f

                val x = radiusX * sin(phi) * cos(theta) * earNotch
                val y = radiusY * sin(phi) * sin(theta) * earNotch
                val z = radiusZ * cos(phi)

                val intensity = 0.8f + 0.2f * sin(phi)
                val color = if (i <= 2) 0xFF00E5FF else 0xFF0097A7
                vertices.add(Vec3D(x, y, z, intensity, color))
            }
        }

        for (i in 0 until latRings) {
            for (j in 0 until lonSlices) {
                val nextJ = (j + 1) % lonSlices
                val v1 = i * lonSlices + j
                val v2 = i * lonSlices + nextJ
                val v3 = (i + 1) * lonSlices + j
                val v4 = (i + 1) * lonSlices + nextJ
                triangles.add(Triangle3D(v1, v2, v3, Vec3D(0f, 0f, 1f), 18f))
                triangles.add(Triangle3D(v3, v2, v4, Vec3D(0f, 0f, 1f), 18f))
            }
        }

        // NVG Shroud Bracket at Front
        val nvgCenter = Vec3D(0f, 95f, 15f)
        val nvgIdx = vertices.size
        val nvgPoints = listOf(
            Vec3D(nvgCenter.x - 18f, nvgCenter.y + 8f, nvgCenter.z + 18f, 1f, 0xFFFFB300),
            Vec3D(nvgCenter.x + 18f, nvgCenter.y + 8f, nvgCenter.z + 18f, 1f, 0xFFFFB300),
            Vec3D(nvgCenter.x + 18f, nvgCenter.y + 8f, nvgCenter.z - 18f, 1f, 0xFFFFB300),
            Vec3D(nvgCenter.x - 18f, nvgCenter.y + 8f, nvgCenter.z - 18f, 1f, 0xFFFFB300),
            Vec3D(nvgCenter.x, nvgCenter.y + 14f, nvgCenter.z, 1f, 0xFFFF3D00)
        )
        vertices.addAll(nvgPoints)
        triangles.add(Triangle3D(nvgIdx, nvgIdx + 1, nvgIdx + 4, Vec3D(0f, 1f, 0f), 15f))
        triangles.add(Triangle3D(nvgIdx + 1, nvgIdx + 2, nvgIdx + 4, Vec3D(0f, 1f, 0f), 15f))
        triangles.add(Triangle3D(nvgIdx + 2, nvgIdx + 3, nvgIdx + 4, Vec3D(0f, 1f, 0f), 15f))
        triangles.add(Triangle3D(nvgIdx + 3, nvgIdx, nvgIdx + 4, Vec3D(0f, 1f, 0f), 15f))

        val normals = MeshAlgorithms.calculateVertexNormals(vertices, triangles)
        val bbox = Mesh3D.calculateBoundingBox(vertices)

        return Mesh3D(
            id = "SCAN_HELMET_BALLISTIC_01",
            name = "BALLISTIC HELMET & NVG MOUNT",
            vertices = vertices,
            triangles = triangles,
            vertexNormals = normals,
            boundingBox = bbox,
            resolutionMm = 0.35f,
            isWatertight = false,
            estimatedVolumeCm3 = 512.0f,
            estimatedSurfaceAreaCm2 = 1240.5f,
            holesCount = 1,
            scannerModel = "EINSTAR SHINING 3D PRO",
            sensorSerial = "ES-3D-9482X",
            cloudSyncStatus = CloudSyncStatus.LOCAL_ONLY
        )
    }

    /**
     * Preset 4: Defense Cannons Interlocking Breechblock
     */
    fun createDefenseBreechblock(): Mesh3D {
        val vertices = mutableListOf<Vec3D>()
        val triangles = mutableListOf<Triangle3D>()

        val width = 110f
        val height = 90f
        val depth = 130f

        // Stepped block geometry with central bore cylinder
        val corners = listOf(
            // Bottom face
            Vec3D(-width / 2, -height / 2, -depth / 2, 0.8f, 0xFF00E5FF),
            Vec3D(width / 2, -height / 2, -depth / 2, 0.8f, 0xFF00E5FF),
            Vec3D(width / 2, -height / 2, depth / 2, 0.8f, 0xFF00E5FF),
            Vec3D(-width / 2, -height / 2, depth / 2, 0.8f, 0xFF00E5FF),
            // Top face
            Vec3D(-width / 2, height / 2, -depth / 2, 0.95f, 0xFF00E5FF),
            Vec3D(width / 2, height / 2, -depth / 2, 0.95f, 0xFF00E5FF),
            Vec3D(width / 2, height / 2, depth / 2, 0.95f, 0xFF00E5FF),
            Vec3D(-width / 2, height / 2, depth / 2, 0.95f, 0xFF00E5FF)
        )
        vertices.addAll(corners)

        // Cube triangles
        val quadFaces = listOf(
            listOf(0, 1, 5, 4), // Front
            listOf(1, 2, 6, 5), // Right
            listOf(2, 3, 7, 6), // Back
            listOf(3, 0, 4, 7), // Left
            listOf(4, 5, 6, 7), // Top
            listOf(3, 2, 1, 0)  // Bottom
        )

        for (quad in quadFaces) {
            val (a, b, c, d) = quad
            val n = (vertices[b] - vertices[a]).cross(vertices[c] - vertices[a]).normalized()
            triangles.add(Triangle3D(a, b, c, n, 40f))
            triangles.add(Triangle3D(a, c, d, n, 40f))
        }

        // Bore chamber cylinder through center
        val boreRings = 6
        val boreSides = 12
        val boreRadius = 24f
        val boreBase = vertices.size

        for (r in 0..boreRings) {
            val z = ((r.toFloat() / boreRings) - 0.5f) * (depth + 10f)
            for (s in 0 until boreSides) {
                val angle = (s.toFloat() / boreSides) * 2f * PI.toFloat()
                val x = cos(angle) * boreRadius
                val y = sin(angle) * boreRadius
                vertices.add(Vec3D(x, y, z, 0.85f, 0xFFFFB300))
            }
        }

        for (r in 0 until boreRings) {
            for (s in 0 until boreSides) {
                val nextS = (s + 1) % boreSides
                val v1 = boreBase + r * boreSides + s
                val v2 = boreBase + r * boreSides + nextS
                val v3 = boreBase + (r + 1) * boreSides + s
                val v4 = boreBase + (r + 1) * boreSides + nextS
                triangles.add(Triangle3D(v1, v2, v3, Vec3D(0f, 1f, 0f), 20f))
                triangles.add(Triangle3D(v3, v2, v4, Vec3D(0f, 1f, 0f), 20f))
            }
        }

        val normals = MeshAlgorithms.calculateVertexNormals(vertices, triangles)
        val bbox = Mesh3D.calculateBoundingBox(vertices)

        return Mesh3D(
            id = "SCAN_BREECHBLOCK_DEF_03",
            name = "DEFENSE ARTILLERY BREECHBLOCK",
            vertices = vertices,
            triangles = triangles,
            vertexNormals = normals,
            boundingBox = bbox,
            resolutionMm = 0.18f,
            isWatertight = true,
            estimatedVolumeCm3 = 960.4f,
            estimatedSurfaceAreaCm2 = 1420.0f,
            holesCount = 0,
            scannerModel = "EINSTAR SHINING 3D PRO",
            sensorSerial = "ES-3D-9482X",
            cloudSyncStatus = CloudSyncStatus.OUT_OF_SYNC
        )
    }

    /**
     * Preset 5: Tactical Topographical Terrain Tile
     */
    fun createTacticalTerrainTile(): Mesh3D {
        val vertices = mutableListOf<Vec3D>()
        val triangles = mutableListOf<Triangle3D>()

        val gridSize = 16
        val worldSize = 200f
        val step = worldSize / gridSize

        for (i in 0..gridSize) {
            val y = (i.toFloat() - gridSize / 2f) * step
            for (j in 0..gridSize) {
                val x = (j.toFloat() - gridSize / 2f) * step
                // Procedural ridgeline, trench, and radar hill
                val hill = 35f * expPeak(x + 30f, y - 20f, 40f)
                val trench = -25f * expPeak(x - 20f, y + 10f, 25f)
                val ridge = 18f * cos(x * 0.05f) * sin(y * 0.04f)
                val z = hill + trench + ridge

                val intensity = (z + 25f) / 60f
                val color = when {
                    z > 20f -> 0xFFFF3D00 // Tactical High Ground / Peak
                    z > 5f -> 0xFFFFB300  // Ridge
                    z > -10f -> 0xFF00E5FF // Lowland Plain
                    else -> 0xFF0097A7    // Trench Depression
                }
                vertices.add(Vec3D(x, y, z, intensity, color))
            }
        }

        val rowSize = gridSize + 1
        for (i in 0 until gridSize) {
            for (j in 0 until gridSize) {
                val v1 = i * rowSize + j
                val v2 = i * rowSize + (j + 1)
                val v3 = (i + 1) * rowSize + j
                val v4 = (i + 1) * rowSize + (j + 1)

                val n1 = (vertices[v2] - vertices[v1]).cross(vertices[v3] - vertices[v1]).normalized()
                val n2 = (vertices[v4] - vertices[v3]).cross(vertices[v2] - vertices[v3]).normalized()
                triangles.add(Triangle3D(v1, v2, v3, n1, 30f))
                triangles.add(Triangle3D(v3, v2, v4, n2, 30f))
            }
        }

        val normals = MeshAlgorithms.calculateVertexNormals(vertices, triangles)
        val bbox = Mesh3D.calculateBoundingBox(vertices)

        return Mesh3D(
            id = "SCAN_TOPOGRAPHY_SECTOR_07",
            name = "SECTOR 7 TACTICAL ELEVATION TILE",
            vertices = vertices,
            triangles = triangles,
            vertexNormals = normals,
            boundingBox = bbox,
            resolutionMm = 1.0f,
            isWatertight = false,
            estimatedVolumeCm3 = 1200.0f,
            estimatedSurfaceAreaCm2 = 4200.0f,
            holesCount = 0,
            scannerModel = "EINSTAR SHINING 3D PRO",
            sensorSerial = "ES-3D-9482X",
            cloudSyncStatus = CloudSyncStatus.CLOUD_STORED,
            cloudUri = "s3://anduril-lattice-mesh/recon/terrain_sector_07.obj"
        )
    }

    private fun expPeak(x: Float, y: Float, radius: Float): Float {
        val distSq = x * x + y * y
        val rSq = radius * radius
        return if (distSq < rSq) (1f - distSq / rSq) else 0f
    }
}
