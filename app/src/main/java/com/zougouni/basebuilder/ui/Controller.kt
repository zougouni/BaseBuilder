package com.zougouni.basebuilder.ui

import android.content.Context
import android.util.Base64
import com.zougouni.basebuilder.model.Cost
import com.zougouni.basebuilder.model.Costs
import com.zougouni.basebuilder.model.Explosive
import com.zougouni.basebuilder.model.Piece
import com.zougouni.basebuilder.model.PieceKind
import com.zougouni.basebuilder.model.Tier
import com.zougouni.basebuilder.model.World
import com.zougouni.basebuilder.render.Camera
import com.zougouni.basebuilder.render.Geometry
import com.zougouni.basebuilder.render.Ray
import org.json.JSONObject

enum class Tool { SELECT, PLACE, DELETE }

class Controller(val context: Context) {

    val world = World()
    val camera = Camera()
    @Volatile var tool = Tool.SELECT
    var kind = PieceKind.FOUNDATION
    var tier = Tier.WOOD
    var explosive = Explosive.ROCKET
    var level = 0
    var rot = 0
    var selected: Piece? = null
    var transparentMode = false
    var ghost: Piece? = null
    var ghostValid = false
    var ghostSpots: List<Piece> = emptyList()

    /** Snapshot immuable publié par le thread UI et lu par le thread GL (évite toute ConcurrentModificationException). */
    class RenderState(
        val pieces: List<Piece>,
        val ghost: Piece?,
        val ghostValid: Boolean,
        val spots: List<Piece>,
        val selected: Piece?,
        val path: Set<Piece>,
        val transparent: Boolean,
        val level: Int,
    )

    @Volatile var renderState: RenderState =
        RenderState(emptyList(), null, false, emptyList(), null, emptySet(), false, 0)

    private fun publishRender() {
        renderState = RenderState(
            pieces = world.pieces.toList(),
            ghost = ghost,
            ghostValid = ghostValid,
            spots = ghostSpots.toList(),
            selected = selected,
            path = raidPath.toHashSet(),
            transparent = transparentMode,
            level = level,
        )
    }

    fun setTransparent(v: Boolean) {
        transparentMode = v
        publishRender()
    }
    var raidPath: List<Piece> = emptyList()
    var raidPathCost = 0
    var buildCost = Cost()
    var upkeep = Cost()
    var raidTotal = 0
    var onChange: (() -> Unit)? = null

    fun refresh() {
        buildCost = Costs.buildCost(world)
        upkeep = Costs.upkeepPerDay(world)
        raidTotal = Costs.raidTotal(world, explosive)
        val rp = Costs.cheapestPathToTC(world, explosive)
        raidPath = rp.path
        raidPathCost = rp.cost
        recomputeSpots()
        publishRender()
        onChange?.invoke()
    }

    fun changeLevel(l: Int) {
        level = l.coerceIn(0, 8)
        refresh()
    }

    /** Easy Place : tous les emplacements valides pour la pièce courante, à l'étage courant. */
    fun recomputeSpots() {
        val spots = mutableListOf<Piece>()
        if (tool == Tool.PLACE && !kind.isDeployable) {
            val lvl = if (kind.isWall || kind.isFloor || kind.isStairs) level.coerceAtLeast(1) else 0
            val minX: Int
            val minZ: Int
            val maxX: Int
            val maxZ: Int
            if (world.pieces.isEmpty()) {
                minX = -1; minZ = -1; maxX = 2; maxZ = 2
            } else {
                minX = world.pieces.minOf { it.x } - 1
                minZ = world.pieces.minOf { it.z } - 1
                maxX = world.pieces.maxOf { it.x } + 1
                maxZ = world.pieces.maxOf { it.z } + 1
            }
            outer@ for (x in minX..maxX) {
                for (z in minZ..maxZ) {
                    if (spots.size >= 300) break@outer
                    if (kind.isWall) {
                        for (edge in 0..3) {
                            val p = Piece(kind, tier, x, z, lvl, edge = edge, rot = rot)
                            if (world.canPlace(p)) spots.add(p)
                        }
                    } else {
                        val p = Piece(kind, tier, x, z, lvl, rot = rot, diag = if (kind.isTriangle) rot % 2 else 0)
                        if (world.canPlace(p)) spots.add(p)
                    }
                }
            }
        }
        ghostSpots = spots
    }

    private fun pickSpot(ray: Ray): Piece? {
        var best: Piece? = null
        var bestT = Float.MAX_VALUE
        for (s in ghostSpots) {
            val t = Geometry.rayAabb(ray, Geometry.aabbOf(s)) ?: continue
            if (t < bestT) {
                bestT = t
                best = s
            }
        }
        return best
    }

    fun onTap(ray: Ray) {
        when (tool) {
            Tool.SELECT -> {
                selected = pickPiece(ray)
                publishRender()
                onChange?.invoke()
            }
            Tool.DELETE -> {
                val p = pickPiece(ray)
                if (p != null) {
                    world.remove(p)
                    if (selected == p) selected = null
                    refresh()
                }
            }
            Tool.PLACE -> {
                // Easy Place : on pose d'abord l'emplacement pré-surligné touché, sinon le fantôme
                val spot = pickSpot(ray)
                val target = spot ?: run {
                    updateGhost(ray)
                    if (ghostValid) ghost else null
                }
                if (target != null && world.add(target)) {
                    // P0 : aucun changement de calque à la pose — seul le sélecteur d'étage modifie 'level'
                    refresh()
                }
            }
        }
    }

    fun updateGhost(ray: Ray) {
        val p = candidateFromRay(ray)
        ghost = p
        ghostValid = p != null && world.canPlace(p)
        publishRender()
    }

    fun clearGhost() {
        ghost = null
        ghostValid = false
    }

    fun pickPiece(ray: Ray): Piece? {
        var best: Piece? = null
        var bestT = Float.MAX_VALUE
        for (p in world.pieces) {
            val t = Geometry.rayAabb(ray, Geometry.aabbOf(p)) ?: continue
            if (t < bestT) {
                bestT = t
                best = p
            }
        }
        return best
    }

    private fun candidateFromRay(ray: Ray): Piece? {
        // murs/planchers/escaliers ne se posent jamais sous l'étage 1 (jamais sous le sol)
        val lvl = if (kind.isWall || kind.isFloor || kind.isStairs) level.coerceAtLeast(1) else level
        val planeY = when {
            kind == PieceKind.FOUNDATION || kind == PieceKind.FOUNDATION_TRI -> 0f
            kind.isDeployable -> Geometry.surfaceY(level)
            else -> if (lvl >= 1) Geometry.surfaceY(lvl - 1) else 0f
        }
        val t = Geometry.rayPlane(ray, planeY) ?: return null
        val px = ray.origin[0] + ray.dir[0] * t
        val pz = ray.origin[2] + ray.dir[2] * t
        val cx = kotlin.math.floor(px / Geometry.S).toInt()
        val cz = kotlin.math.floor(pz / Geometry.S).toInt()
        val lx = (px / Geometry.S - cx).coerceIn(0f, 0.999f)
        val lz = (pz / Geometry.S - cz).coerceIn(0f, 0.999f)
        return when {
            kind == PieceKind.FOUNDATION || kind == PieceKind.FOUNDATION_TRI ->
                Piece(kind, tier, cx, cz, 0, diag = rot % 2)
            kind.isWall -> {
                val d = floatArrayOf(lz, 1f - lx, 1f - lz, lx) // distances aux bords N, E, S, W
                var edge = 0
                var best = d[0]
                for (i in 1..3) if (d[i] < best) {
                    best = d[i]
                    edge = i
                }
                Piece(kind, tier, cx, cz, lvl, edge = edge, rot = rot)
            }
            kind.isDeployable ->
                Piece(kind, Tier.WOOD, cx, cz, level, fx = lx.coerceIn(0.15f, 0.85f), fz = lz.coerceIn(0.15f, 0.85f))
            else ->
                Piece(kind, tier, cx, cz, lvl, rot = rot, diag = if (kind.isTriangle) rot % 2 else 0)
        }
    }

    fun rotateGhost() {
        rot = (rot + 1) % 4
    }

    fun undo() {
        if (world.undo()) {
            selected = null
            refresh()
        }
    }

    fun redo() {
        if (world.redo()) refresh()
    }

    fun newDesign() {
        world.clear()
        selected = null
        level = 0
        refresh()
    }

    fun exportJson(): String = world.toJson().toString()

    fun exportCode(): String =
        Base64.encodeToString(exportJson().toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP)

    fun importJson(json: String): Boolean = try {
        world.fromJson(JSONObject(json))
        selected = null
        refresh()
        true
    } catch (e: Exception) {
        false
    }

    fun importCode(code: String): Boolean = try {
        val json = String(Base64.decode(code.trim(), Base64.URL_SAFE), Charsets.UTF_8)
        importJson(json)
    } catch (e: Exception) {
        false
    }
}
