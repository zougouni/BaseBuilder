package com.zougouni.basebuilder.render

import com.zougouni.basebuilder.model.Piece
import com.zougouni.basebuilder.model.PieceKind

data class Box(val min: FloatArray, val max: FloatArray)

data class Part(val box: Box, val prism: Boolean = false, val diag: Int = 0)

object Geometry {
    const val S = 3f    // taille d'une cellule (m)
    const val H = 3f    // hauteur d'un étage (m)
    const val T = 0.3f  // épaisseur plancher / toit
    const val FT = 0.5f // épaisseur fondation
    const val WT = 0.25f // épaisseur mur

    fun surfaceY(level: Int): Float = if (level == 0) FT else level * H + T

    fun wallHeight(kind: PieceKind): Float = when (kind) {
        PieceKind.WALL_HALF -> H / 2f
        PieceKind.WALL_LOW -> H / 3f
        else -> H
    }

    private fun box(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float) =
        Box(floatArrayOf(x0, y0, z0), floatArrayOf(x1, y1, z1))

    private fun rotBox(b: Box, cx: Float, cz: Float, rot: Int): Box {
        if (rot % 4 == 0) return b
        val corners = arrayOf(
            floatArrayOf(b.min[0], b.min[2]),
            floatArrayOf(b.min[0], b.max[2]),
            floatArrayOf(b.max[0], b.min[2]),
            floatArrayOf(b.max[0], b.max[2]),
        )
        var minX = Float.MAX_VALUE
        var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxZ = -Float.MAX_VALUE
        for (c in corners) {
            val dx = c[0] - cx
            val dz = c[1] - cz
            val (rx, rz) = when (rot % 4) {
                1 -> -dz to dx
                2 -> -dx to -dz
                else -> dz to -dx
            }
            val wx = cx + rx
            val wz = cz + rz
            if (wx < minX) minX = wx
            if (wx > maxX) maxX = wx
            if (wz < minZ) minZ = wz
            if (wz > maxZ) maxZ = wz
        }
        return Box(floatArrayOf(minX, b.min[1], minZ), floatArrayOf(maxX, b.max[1], maxZ))
    }

    private fun wallEdgeBox(edge: Int, x0: Float, y0: Float, z0: Float, h: Float): Box = when (edge) {
        0 -> box(x0, y0, z0, x0 + S, y0 + h, z0 + WT)              // N
        1 -> box(x0 + S - WT, y0, z0, x0 + S, y0 + h, z0 + S)        // E
        2 -> box(x0, y0, z0 + S - WT, x0 + S, y0 + h, z0 + S)        // S
        else -> box(x0, y0, z0, x0 + WT, y0 + h, z0 + S)              // W
    }

    private fun alongX(edge: Int): Boolean = edge == 0 || edge == 2

    fun partsFor(p: Piece): List<Part> {
        val x0 = p.x * S
        val z0 = p.z * S
        // murs et escaliers partent de la surface du niveau inférieur, planchers/toits à leur niveau
        val y0 = if (p.kind.isWall || p.kind.isStairs) (p.level - 1) * H else p.level * H
        val cx = x0 + S / 2f
        val cz = z0 + S / 2f
        return when (p.kind) {
            PieceKind.FOUNDATION -> listOf(Part(box(x0, 0f, z0, x0 + S, FT, z0 + S)))
            PieceKind.FOUNDATION_TRI -> listOf(Part(box(x0, 0f, z0, x0 + S, FT, z0 + S), prism = true, diag = p.diag))
            PieceKind.FLOOR, PieceKind.ROOF -> listOf(Part(box(x0, y0, z0, x0 + S, y0 + T, z0 + S)))
            PieceKind.FLOOR_TRI, PieceKind.ROOF_TRI -> listOf(Part(box(x0, y0, z0, x0 + S, y0 + T, z0 + S), prism = true, diag = p.diag))
            PieceKind.WALL, PieceKind.WALL_HALF, PieceKind.WALL_LOW ->
                listOf(Part(wallEdgeBox(p.edge.coerceIn(0, 3), x0, y0, z0, wallHeight(p.kind))))
            PieceKind.DOORWAY -> {
                val h = wallHeight(p.kind)
                val e = wallEdgeBox(p.edge.coerceIn(0, 3), x0, y0, z0, h)
                if (alongX(p.edge)) {
                    val zA = e.min[2]; val zB = e.max[2]
                    listOf(
                        Part(box(e.min[0], y0, zA, e.min[0] + 0.3f, y0 + h, zB)),
                        Part(box(e.max[0] - 0.3f, y0, zA, e.max[0], y0 + h, zB)),
                        Part(box(e.min[0], y0 + h - 0.5f, zA, e.max[0], y0 + h, zB)),
                        // vantail (porte fermée)
                        Part(box(e.min[0] + 0.3f, y0, zA + (zB - zA) / 2f - 0.05f, e.max[0] - 0.3f, y0 + h - 0.5f, zA + (zB - zA) / 2f + 0.05f)),
                    )
                } else {
                    val xA = e.min[0]; val xB = e.max[0]
                    listOf(
                        Part(box(xA, y0, e.min[2], xB, y0 + h, e.min[2] + 0.3f)),
                        Part(box(xA, y0, e.max[2] - 0.3f, xB, y0 + h, e.max[2])),
                        Part(box(xA, y0 + h - 0.5f, e.min[2], xB, y0 + h, e.max[2])),
                        // vantail (porte fermée)
                        Part(box(xA + (xB - xA) / 2f - 0.05f, y0, e.min[2] + 0.3f, xA + (xB - xA) / 2f + 0.05f, y0 + h - 0.5f, e.max[2] - 0.3f)),
                    )
                }
            }
            PieceKind.WALL_WINDOW -> {
                val h = wallHeight(p.kind)
                val e = wallEdgeBox(p.edge.coerceIn(0, 3), x0, y0, z0, h)
                if (alongX(p.edge)) {
                    listOf(
                        Part(box(e.min[0], y0, e.min[2], e.max[0], y0 + 1f, e.max[2])),
                        Part(box(e.min[0], y0 + h - 1f, e.min[2], e.max[0], y0 + h, e.max[2])),
                    )
                } else {
                    listOf(
                        Part(box(e.min[0], y0, e.min[2], e.max[0], y0 + 1f, e.max[2])),
                        Part(box(e.min[0], y0 + h - 1f, e.min[2], e.max[0], y0 + h, e.max[2])),
                    )
                }
            }
            PieceKind.WALL_FRAME -> {
                val h = wallHeight(p.kind)
                val e = wallEdgeBox(p.edge.coerceIn(0, 3), x0, y0, z0, h)
                if (alongX(p.edge)) {
                    listOf(
                        Part(box(e.min[0], y0, e.min[2], e.min[0] + 0.3f, y0 + h, e.max[2])),
                        Part(box(e.max[0] - 0.3f, y0, e.min[2], e.max[0], y0 + h, e.max[2])),
                        Part(box(e.min[0], y0, e.min[2], e.max[0], y0 + 0.3f, e.max[2])),
                        Part(box(e.min[0], y0 + h - 0.3f, e.min[2], e.max[0], y0 + h, e.max[2])),
                    )
                } else {
                    listOf(
                        Part(box(e.min[0], y0, e.min[2], e.max[0], y0 + h, e.min[2] + 0.3f)),
                        Part(box(e.min[0], y0, e.max[2] - 0.3f, e.max[0], y0 + h, e.max[2])),
                        Part(box(e.min[0], y0, e.min[2], e.max[0], y0 + 0.3f, e.max[2])),
                        Part(box(e.min[0], y0 + h - 0.3f, e.min[2], e.max[0], y0 + h, e.max[2])),
                    )
                }
            }
            PieceKind.STAIRS_L -> {
                val half = if (p.kind == PieceKind.STAIRS_L) S / 2f else S
                val parts = (0..3).map { i ->
                    Part(rotBox(box(x0 + i * S / 4f, y0, z0, x0 + (i + 1) * S / 4f, y0 + (i + 1) * H / 4f, z0 + half), cx, cz, p.rot))
                }
                parts
            }
            PieceKind.RAMP -> {
                (0..3).map { i ->
                    Part(rotBox(box(x0 + i * S / 4f, y0, z0, x0 + (i + 1) * S / 4f, y0 + (i + 1) * H / 4f, z0 + S), cx, cz, p.rot))
                }
            }
            PieceKind.STAIRS_U -> {
                val parts = mutableListOf<Part>()
                for (i in 0..3) {
                    parts.add(Part(rotBox(box(x0 + i * S / 8f, y0, z0, x0 + (i + 1) * S / 8f, y0 + (i + 1) * H / 8f, z0 + S / 2f), cx, cz, p.rot)))
                }
                for (i in 0..3) {
                    parts.add(Part(rotBox(box(x0 + S / 2f, y0, z0 + S / 2f + i * S / 8f, x0 + S, y0 + H / 2f + (i + 1) * H / 8f, z0 + S / 2f + (i + 1) * S / 8f), cx, cz, p.rot)))
                }
                parts
            }
            PieceKind.STAIRS_SPIRAL -> {
                val parts = mutableListOf(
                    Part(box(cx - 0.25f, y0, cz - 0.25f, cx + 0.25f, y0 + H, cz + 0.25f))
                )
                for (i in 0..3) {
                    val h = y0 + (i + 1) * H / 4f
                    val side = i % 4
                    val b = when (side) {
                        0 -> box(cx, y0, cz, x0 + S, h, cz + S / 2f)
                        1 -> box(cx, y0, cz, cx + S / 2f, h, z0 + S)
                        2 -> box(x0, y0, cz, cx, h, cz + S / 2f)
                        else -> box(cx, y0, z0, cx + S / 2f, h, cz)
                    }
                    parts.add(Part(b))
                }
                parts
            }
            else -> {
                // Déployables
                val (w, h, d) = when (p.kind) {
                    PieceKind.TC -> Triple(1.5f, 2.0f, 0.9f)
                    PieceKind.BOX_LARGE -> Triple(1.8f, 1.1f, 1.0f)
                    PieceKind.BOX_SMALL -> Triple(1.0f, 0.8f, 0.8f)
                    PieceKind.FURNACE -> Triple(1.0f, 1.6f, 1.0f)
                    PieceKind.TURRET -> Triple(1.0f, 2.4f, 1.0f)
                    else -> Triple(2.0f, 1.0f, 0.4f)
                }
                val px = x0 + p.fx * S
                val pz = z0 + p.fz * S
                val py = surfaceY(p.level)
                listOf(Part(box(px - w / 2f, py, pz - d / 2f, px + w / 2f, py + h, pz + d / 2f)))
            }
        }
    }

    fun aabbOf(p: Piece): Box {
        val parts = partsFor(p)
        var min = floatArrayOf(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE)
        var max = floatArrayOf(-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE)
        for (part in parts) {
            for (i in 0..2) {
                if (part.box.min[i] < min[i]) min[i] = part.box.min[i]
                if (part.box.max[i] > max[i]) max[i] = part.box.max[i]
            }
        }
        return Box(min, max)
    }

    fun rayAabb(ray: Ray, box: Box): Float? {
        var tmin = 0f
        var tmax = Float.MAX_VALUE
        for (i in 0..2) {
            val o = ray.origin[i]
            val d = ray.dir[i]
            if (kotlin.math.abs(d) < 1e-6f) {
                if (o < box.min[i] || o > box.max[i]) return null
            } else {
                var t1 = (box.min[i] - o) / d
                var t2 = (box.max[i] - o) / d
                if (t1 > t2) {
                    val tmp = t1
                    t1 = t2
                    t2 = tmp
                }
                if (t1 > tmin) tmin = t1
                if (t2 < tmax) tmax = t2
                if (tmin > tmax) return null
            }
        }
        return tmin
    }

    fun rayPlane(ray: Ray, planeY: Float): Float? {
        if (kotlin.math.abs(ray.dir[1]) < 1e-6f) return null
        val t = (planeY - ray.origin[1]) / ray.dir[1]
        return if (t > 0f) t else null
    }
}
