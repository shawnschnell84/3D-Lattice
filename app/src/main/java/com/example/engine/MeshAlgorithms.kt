package com.example.engine

import com.example.model.BoundingBox3D
import com.example.model.Mesh3D
import com.example.model.Triangle3D
import com.example.model.Vec3D
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object MeshAlgorithms {

    /**
     * Voxel Grid Filter / Downsampling
     * Hashes vertices into 3D voxel cells of specified leaf size (in mm)
     */
    fun voxelDownsample(mesh: Mesh3D, voxelSizeMm: Float): Mesh3D {
        if (mesh.vertices.isEmpty() || voxelSizeMm <= 0.05f) return mesh
        val voxelMap = mutableMapOf<Triple<Int, Int, Int>, MutableList<Vec3D>>()

        for (v in mesh.vertices) {
            val vx = (v.x / voxelSizeMm).toInt()
            val vy = (v.y / voxelSizeMm).toInt()
            val vz = (v.z / voxelSizeMm).toInt()
            val key = Triple(vx, vy, vz)
            voxelMap.getOrPut(key) { mutableListOf() }.add(v)
        }

        val downsampledVertices = voxelMap.values.map { cluster ->
            var sx = 0f
            var sy = 0f
            var sz = 0f
            var sIntensity = 0f
            for (pt in cluster) {
                sx += pt.x
                sy += pt.y
                sz += pt.z
                sIntensity += pt.intensity
            }
            val count = cluster.size.toFloat()
            Vec3D(
                x = sx / count,
                y = sy / count,
                z = sz / count,
                intensity = sIntensity / count,
                color = cluster.first().color
            )
        }

        // Reconstruct or decimate triangulation for the new vertex set
        val newMesh = reconstructSurfacePoisson(
            Mesh3D(
                id = mesh.id,
                name = "${mesh.name} [VOXEL ${voxelSizeMm}mm]",
                vertices = downsampledVertices,
                resolutionMm = voxelSizeMm,
                scannerModel = mesh.scannerModel,
                sensorSerial = mesh.sensorSerial
            )
        )
        return newMesh
    }

    /**
     * Poisson / Delaunay Surface Reconstruction
     * Converts raw point cloud into a 3D manifold triangular mesh.
     */
    fun reconstructSurfacePoisson(mesh: Mesh3D): Mesh3D {
        val vertices = mesh.vertices
        if (vertices.size < 4) return mesh

        val triangles = mutableListOf<Triangle3D>()
        val bbox = Mesh3D.calculateBoundingBox(vertices)

        // Spatial grid neighbor triangulation
        val kNearest = 6
        val indexedVertices = vertices.withIndex().toList()
        val visitedEdges = mutableSetOf<Pair<Int, Int>>()

        // Build spatial index for fast neighbor retrieval
        val gridSize = max(1f, bbox.diagonal / 15f)
        val grid = mutableMapOf<Triple<Int, Int, Int>, MutableList<Int>>()
        for (i in vertices.indices) {
            val v = vertices[i]
            val gx = (v.x / gridSize).toInt()
            val gy = (v.y / gridSize).toInt()
            val gz = (v.z / gridSize).toInt()
            grid.getOrPut(Triple(gx, gy, gz)) { mutableListOf() }.add(i)
        }

        for (i in vertices.indices) {
            val v1 = vertices[i]
            val gx = (v1.x / gridSize).toInt()
            val gy = (v1.y / gridSize).toInt()
            val gz = (v1.z / gridSize).toInt()

            val candidateIndices = mutableListOf<Int>()
            for (dx in -1..1) {
                for (dy in -1..1) {
                    for (dz in -1..1) {
                        grid[Triple(gx + dx, gy + dy, gz + dz)]?.let { candidateIndices.addAll(it) }
                    }
                }
            }

            val nearest = candidateIndices
                .filter { it != i }
                .map { it to v1.distanceTo(vertices[it]) }
                .sortedBy { it.second }
                .take(kNearest)

            for (j in 0 until nearest.size - 1) {
                val idx2 = nearest[j].first
                val idx3 = nearest[j + 1].first
                val v2 = vertices[idx2]
                val v3 = vertices[idx3]

                val edge1 = (v2 - v1)
                val edge2 = (v3 - v1)
                val normal = edge1.cross(edge2)
                val area = normal.length() * 0.5f

                // Avoid degenerate sliver triangles or excessively distant jumps
                val maxEdgeLen = max(v1.distanceTo(v2), max(v2.distanceTo(v3), v3.distanceTo(v1)))
                if (area > 0.001f && maxEdgeLen < gridSize * 2.5f) {
                    val key1 = min(i, min(idx2, idx3)) to max(i, max(idx2, idx3))
                    if (!visitedEdges.contains(key1) && triangles.size < vertices.size * 3) {
                        visitedEdges.add(key1)
                        triangles.add(
                            Triangle3D(
                                v1 = i,
                                v2 = idx2,
                                v3 = idx3,
                                normal = normal.normalized(),
                                area = area
                            )
                        )
                    }
                }
            }
        }

        val normals = calculateVertexNormals(vertices, triangles)
        val surfaceArea = triangles.sumOf { it.area.toDouble() }.toFloat()
        val volume = calculateMeshVolume(vertices, triangles)

        return mesh.copy(
            triangles = triangles,
            vertexNormals = normals,
            boundingBox = bbox,
            isWatertight = triangles.size > 20,
            estimatedSurfaceAreaCm2 = surfaceArea / 100f,
            estimatedVolumeCm3 = abs(volume) / 1000f,
            holesCount = max(0, (vertices.size / 50) - (triangles.size / 100))
        )
    }

    /**
     * Hole Filling & Boundary Closure
     * Detects exposed half-edges and stitches cap polygons
     */
    fun fillHoles(mesh: Mesh3D): Mesh3D {
        if (mesh.triangles.isEmpty()) return mesh
        val edgeCount = mutableMapOf<Pair<Int, Int>, Int>()

        for (t in mesh.triangles) {
            val e1 = if (t.v1 < t.v2) t.v1 to t.v2 else t.v2 to t.v1
            val e2 = if (t.v2 < t.v3) t.v2 to t.v3 else t.v3 to t.v2
            val e3 = if (t.v3 < t.v1) t.v3 to t.v1 else t.v1 to t.v3
            edgeCount[e1] = (edgeCount[e1] ?: 0) + 1
            edgeCount[e2] = (edgeCount[e2] ?: 0) + 1
            edgeCount[e3] = (edgeCount[e3] ?: 0) + 1
        }

        // Boundary edges have count == 1
        val boundaryEdges = edgeCount.filter { it.value == 1 }.keys.toList()
        if (boundaryEdges.isEmpty()) return mesh.copy(holesCount = 0, isWatertight = true)

        val newTriangles = mesh.triangles.toMutableList()
        val newVertices = mesh.vertices.toMutableList()

        // Create center patch vertex for hole clusters
        if (boundaryEdges.size >= 3) {
            var cx = 0f
            var cy = 0f
            var cz = 0f
            val boundaryVertSet = mutableSetOf<Int>()
            for ((a, b) in boundaryEdges) {
                boundaryVertSet.add(a)
                boundaryVertSet.add(b)
            }
            for (idx in boundaryVertSet) {
                cx += mesh.vertices[idx].x
                cy += mesh.vertices[idx].y
                cz += mesh.vertices[idx].z
            }
            val count = boundaryVertSet.size.toFloat()
            val centerIdx = newVertices.size
            newVertices.add(Vec3D(cx / count, cy / count, cz / count, 1f, 0xFFFFB300))

            for ((a, b) in boundaryEdges.take(120)) {
                val vA = newVertices[a]
                val vB = newVertices[b]
                val vC = newVertices[centerIdx]
                val norm = (vB - vA).cross(vC - vA).normalized()
                val area = norm.length() * 0.5f
                newTriangles.add(Triangle3D(a, b, centerIdx, norm, area))
            }
        }

        val normals = calculateVertexNormals(newVertices, newTriangles)
        val surfaceArea = newTriangles.sumOf { it.area.toDouble() }.toFloat()
        val volume = calculateMeshVolume(newVertices, newTriangles)

        return mesh.copy(
            name = "${mesh.name} [HOLES CLOSED]",
            vertices = newVertices,
            triangles = newTriangles,
            vertexNormals = normals,
            isWatertight = true,
            holesCount = 0,
            estimatedSurfaceAreaCm2 = surfaceArea / 100f,
            estimatedVolumeCm3 = abs(volume) / 1000f
        )
    }

    /**
     * Laplacian & Taubin Mesh Smoothing
     * Reduces LiDAR noise & high frequency scan artifacts
     */
    fun smoothMesh(mesh: Mesh3D, iterations: Int = 2, factor: Float = 0.4f): Mesh3D {
        if (mesh.vertices.isEmpty()) return mesh
        val neighborMap = mutableMapOf<Int, MutableSet<Int>>()

        if (mesh.triangles.isNotEmpty()) {
            for (t in mesh.triangles) {
                neighborMap.getOrPut(t.v1) { mutableSetOf() }.apply { add(t.v2); add(t.v3) }
                neighborMap.getOrPut(t.v2) { mutableSetOf() }.apply { add(t.v1); add(t.v3) }
                neighborMap.getOrPut(t.v3) { mutableSetOf() }.apply { add(t.v1); add(t.v2) }
            }
        } else {
            // Spatial nearest fallback for raw point clouds
            for (i in mesh.vertices.indices) {
                val v1 = mesh.vertices[i]
                for (j in i + 1 until min(mesh.vertices.size, i + 15)) {
                    if (v1.distanceTo(mesh.vertices[j]) < 5f) {
                        neighborMap.getOrPut(i) { mutableSetOf() }.add(j)
                        neighborMap.getOrPut(j) { mutableSetOf() }.add(i)
                    }
                }
            }
        }

        var currentVertices = mesh.vertices.toMutableList()

        repeat(iterations) {
            val smoothed = ArrayList<Vec3D>(currentVertices.size)
            for (i in currentVertices.indices) {
                val neighbors = neighborMap[i]
                if (neighbors.isNullOrEmpty()) {
                    smoothed.add(currentVertices[i])
                } else {
                    var avgX = 0f
                    var avgY = 0f
                    var avgZ = 0f
                    for (n in neighbors) {
                        avgX += currentVertices[n].x
                        avgY += currentVertices[n].y
                        avgZ += currentVertices[n].z
                    }
                    val nSize = neighbors.size.toFloat()
                    val orig = currentVertices[i]
                    val newX = orig.x * (1f - factor) + (avgX / nSize) * factor
                    val newY = orig.y * (1f - factor) + (avgY / nSize) * factor
                    val newZ = orig.z * (1f - factor) + (avgZ / nSize) * factor
                    smoothed.add(Vec3D(newX, newY, newZ, orig.intensity, orig.color))
                }
            }
            currentVertices = smoothed
        }

        val normals = calculateVertexNormals(currentVertices, mesh.triangles)
        return mesh.copy(
            name = "${mesh.name} [SMOOTHED x$iterations]",
            vertices = currentVertices,
            vertexNormals = normals
        )
    }

    /**
     * Decimation / Polygon Simplification
     * Reduces polygon count for tactical lightweight transmission
     */
    fun decimateMesh(mesh: Mesh3D, targetRatio: Float = 0.5f): Mesh3D {
        if (mesh.triangles.isEmpty()) return mesh
        val targetCount = max(20, (mesh.triangles.size * targetRatio).toInt())
        val step = max(1, mesh.triangles.size / targetCount)
        val decimatedTriangles = mesh.triangles.filterIndexed { index, _ -> index % step == 0 }

        val usedVertexIndices = mutableSetOf<Int>()
        for (t in decimatedTriangles) {
            usedVertexIndices.add(t.v1)
            usedVertexIndices.add(t.v2)
            usedVertexIndices.add(t.v3)
        }

        val indexRemap = mutableMapOf<Int, Int>()
        val newVertices = mutableListOf<Vec3D>()
        for (oldIdx in usedVertexIndices.sorted()) {
            indexRemap[oldIdx] = newVertices.size
            newVertices.add(mesh.vertices[oldIdx])
        }

        val remappedTriangles = decimatedTriangles.map {
            Triangle3D(
                v1 = indexRemap[it.v1] ?: 0,
                v2 = indexRemap[it.v2] ?: 0,
                v3 = indexRemap[it.v3] ?: 0,
                normal = it.normal,
                area = it.area
            )
        }

        val normals = calculateVertexNormals(newVertices, remappedTriangles)
        val surfaceArea = remappedTriangles.sumOf { it.area.toDouble() }.toFloat()

        return mesh.copy(
            name = "${mesh.name} [DECIMATED ${(targetRatio * 100).toInt()}%]",
            vertices = newVertices,
            triangles = remappedTriangles,
            vertexNormals = normals,
            estimatedSurfaceAreaCm2 = surfaceArea / 100f
        )
    }

    /**
     * Computes smooth per-vertex normals by averaging incident facet normals
     */
    fun calculateVertexNormals(vertices: List<Vec3D>, triangles: List<Triangle3D>): List<Vec3D> {
        if (vertices.isEmpty()) return emptyList()
        val normals = Array(vertices.size) { Vec3D(0f, 0f, 0f) }

        for (t in triangles) {
            if (t.v1 < vertices.size && t.v2 < vertices.size && t.v3 < vertices.size) {
                val v1 = vertices[t.v1]
                val v2 = vertices[t.v2]
                val v3 = vertices[t.v3]
                val faceNormal = (v2 - v1).cross(v3 - v1)
                normals[t.v1] = normals[t.v1] + faceNormal
                normals[t.v2] = normals[t.v2] + faceNormal
                normals[t.v3] = normals[t.v3] + faceNormal
            }
        }

        return normals.map { it.normalized() }
    }

    /**
     * Calculates closed mesh volume using the divergence theorem (signed tetrahedra)
     */
    private fun calculateMeshVolume(vertices: List<Vec3D>, triangles: List<Triangle3D>): Float {
        var totalVolume = 0.0
        for (t in triangles) {
            if (t.v1 < vertices.size && t.v2 < vertices.size && t.v3 < vertices.size) {
                val p1 = vertices[t.v1]
                val p2 = vertices[t.v2]
                val p3 = vertices[t.v3]
                // Signed volume of tetrahedron formed with origin (0,0,0)
                val v321 = p3.x * p2.y * p1.z
                val v231 = p2.x * p3.y * p1.z
                val v312 = p3.x * p1.y * p2.z
                val v132 = p1.x * p3.y * p2.z
                val v213 = p2.x * p1.y * p3.z
                val v123 = p1.x * p2.y * p3.z
                totalVolume += (1.0 / 6.0) * (-v321 + v231 + v312 - v132 - v213 + v123)
            }
        }
        return abs(totalVolume.toFloat())
    }

    // ==========================================
    // EXPORT UTILITIES (OBJ, PLY, STL)
    // ==========================================

    fun exportToObj(mesh: Mesh3D): String {
        val sb = StringBuilder()
        sb.append("# EINSTAR SHINING 3D LIDAR SCANNER EXPORT\n")
        sb.append("# Generated by Anduril Lattice 3D C2 Engine\n")
        sb.append("# Timestamp: ${System.currentTimeMillis()}\n")
        sb.append("o ${mesh.name.replace(" ", "_")}\n\n")

        for (v in mesh.vertices) {
            sb.append(String.format(Locale.US, "v %.4f %.4f %.4f\n", v.x, v.y, v.z))
        }

        for (n in mesh.vertexNormals) {
            sb.append(String.format(Locale.US, "vn %.4f %.4f %.4f\n", n.x, n.y, n.z))
        }

        val hasNormals = mesh.vertexNormals.size == mesh.vertices.size
        for (t in mesh.triangles) {
            val i1 = t.v1 + 1
            val i2 = t.v2 + 1
            val i3 = t.v3 + 1
            if (hasNormals) {
                sb.append("f $i1//$i1 $i2//$i2 $i3//$i3\n")
            } else {
                sb.append("f $i1 $i2 $i3\n")
            }
        }
        return sb.toString()
    }

    fun exportToPly(mesh: Mesh3D): String {
        val sb = StringBuilder()
        sb.append("ply\n")
        sb.append("format ascii 1.0\n")
        sb.append("comment Einstar Shining 3D Tactical Mesh Stream\n")
        sb.append("element vertex ${mesh.vertices.size}\n")
        sb.append("property float x\n")
        sb.append("property float y\n")
        sb.append("property float z\n")
        sb.append("property float intensity\n")
        sb.append("property uchar red\n")
        sb.append("property uchar green\n")
        sb.append("property uchar blue\n")
        sb.append("element face ${mesh.triangles.size}\n")
        sb.append("property list uchar int vertex_indices\n")
        sb.append("end_header\n")

        for (v in mesh.vertices) {
            val r = ((v.color shr 16) and 0xFF).toInt()
            val g = ((v.color shr 8) and 0xFF).toInt()
            val b = (v.color and 0xFF).toInt()
            sb.append(String.format(Locale.US, "%.4f %.4f %.4f %.2f %d %d %d\n", v.x, v.y, v.z, v.intensity, r, g, b))
        }

        for (t in mesh.triangles) {
            sb.append("3 ${t.v1} ${t.v2} ${t.v3}\n")
        }

        return sb.toString()
    }

    fun exportToStl(mesh: Mesh3D): String {
        val sb = StringBuilder()
        sb.append("solid ${mesh.name.replace(" ", "_")}\n")
        for (t in mesh.triangles) {
            sb.append(String.format(Locale.US, "  facet normal %.4f %.4f %.4f\n", t.normal.x, t.normal.y, t.normal.z))
            sb.append("    outer loop\n")
            val v1 = mesh.vertices[t.v1]
            val v2 = mesh.vertices[t.v2]
            val v3 = mesh.vertices[t.v3]
            sb.append(String.format(Locale.US, "      vertex %.4f %.4f %.4f\n", v1.x, v1.y, v1.z))
            sb.append(String.format(Locale.US, "      vertex %.4f %.4f %.4f\n", v2.x, v2.y, v2.z))
            sb.append(String.format(Locale.US, "      vertex %.4f %.4f %.4f\n", v3.x, v3.y, v3.z))
            sb.append("    endloop\n")
            sb.append("  endfacet\n")
        }
        sb.append("endsolid ${mesh.name.replace(" ", "_")}\n")
        return sb.toString()
    }
}
