package com.zougouni.basebuilder.model

import org.json.JSONArray
import org.json.JSONObject

class World {
    val pieces = mutableListOf<Piece>()
    private val undoStack = ArrayList<Piece>()
    private val undoWasAdd = ArrayList<Boolean>()
    private val redoStack = ArrayList<Piece>()
    private val redoWasAdd = ArrayList<Boolean>()

    fun clear() {
        pieces.clear()
        undoStack.clear()
        undoWasAdd.clear()
        redoStack.clear()
        redoWasAdd.clear()
    }

    fun foundationAt(x: Int, z: Int): Piece? =
        pieces.firstOrNull {
            (it.kind == PieceKind.FOUNDATION || it.kind == PieceKind.FOUNDATION_TRI) && it.x == x && it.z == z
        }

    fun floorAt(x: Int, z: Int, level: Int): Piece? = pieces.firstOrNull {
        it.x == x && it.z == z && it.level == level && (
            ((it.kind == PieceKind.FOUNDATION || it.kind == PieceKind.FOUNDATION_TRI) && level == 0) ||
                it.kind == PieceKind.FLOOR ||
                it.kind == PieceKind.FLOOR_TRI ||
                it.kind == PieceKind.ROOF ||
                it.kind == PieceKind.ROOF_TRI
            )
    }

    fun supportAt(x: Int, z: Int, level: Int): Boolean = floorAt(x, z, level) != null

    fun wallAt(x: Int, z: Int, level: Int, edge: Int): Piece? = pieces.firstOrNull {
        it.kind.isWall && it.x == x && it.z == z && it.level == level && it.edge == edge
    }

    fun stairsAt(x: Int, z: Int, level: Int): Piece? = pieces.firstOrNull {
        it.kind.isStairs && it.x == x && it.z == z && it.level == level
    }

    private fun cellBusyAtFloor(x: Int, z: Int, level: Int): Boolean =
        floorAt(x, z, level) != null || stairsAt(x, z, level) != null

    private fun neighborAcross(edge: Int, x: Int, z: Int): Pair<Int, Int> = when (edge) {
        0 -> Pair(x, z - 1)   // N
        1 -> Pair(x + 1, z)   // E
        2 -> Pair(x, z + 1)   // S
        else -> Pair(x - 1, z) // W
    }

    fun canPlace(p: Piece): Boolean {
        if (p.kind == PieceKind.FOUNDATION || p.kind == PieceKind.FOUNDATION_TRI) {
            if (p.level != 0) return false
            return foundationAt(p.x, p.z) == null
        }
        if (p.kind.isFloor) {
            if (p.level < 1) return false
            if (!supportAt(p.x, p.z, p.level - 1)) return false
            return !cellBusyAtFloor(p.x, p.z, p.level)
        }
        if (p.kind.isStairs) {
            if (p.level < 1) return false
            if (!supportAt(p.x, p.z, p.level - 1)) return false
            return !cellBusyAtFloor(p.x, p.z, p.level)
        }
        if (p.kind.isWall) {
            if (p.level < 1 || p.edge !in 0..3) return false
            // jamais 2 murs sur la même arête
            if (wallAt(p.x, p.z, p.level, p.edge) != null) return false
            if (p.level == 1) {
                // étage 1 : uniquement sur une arête de fondation (cellule courante ou de l'autre côté de l'arête)
                if (foundationAt(p.x, p.z) != null) return true
                val (nx, nz) = neighborAcross(p.edge, p.x, p.z)
                return foundationAt(nx, nz) != null
            }
            // étages supérieurs : mur identique en dessous, ou plancher en dessous
            if (wallAt(p.x, p.z, p.level - 1, p.edge) != null) return true
            if (supportAt(p.x, p.z, p.level - 1)) return true
            val (nx, nz) = neighborAcross(p.edge, p.x, p.z)
            return supportAt(nx, nz, p.level - 1)
        }
        if (p.kind.isDeployable) {
            if (p.level < 0) return false
            if (!supportAt(p.x, p.z, p.level)) return false
            if (p.kind == PieceKind.TC) {
                val tcPresent = pieces.any {
                    it.kind == PieceKind.TC && it.x == p.x && it.z == p.z && it.level == p.level
                }
                if (tcPresent) return false
            }
            val count = pieces.count {
                it.kind.isDeployable && it.x == p.x && it.z == p.z && it.level == p.level
            }
            return count < 6
        }
        return false
    }

    fun add(p: Piece): Boolean {
        if (!canPlace(p)) return false
        pieces.add(p)
        undoStack.add(p)
        undoWasAdd.add(true)
        redoStack.clear()
        redoWasAdd.clear()
        return true
    }

    fun remove(p: Piece): Boolean {
        if (!pieces.remove(p)) return false
        undoStack.add(p)
        undoWasAdd.add(false)
        redoStack.clear()
        redoWasAdd.clear()
        return true
    }

    fun undo(): Boolean {
        if (undoStack.isEmpty()) return false
        val p = undoStack.removeAt(undoStack.size - 1)
        val wasAdd = undoWasAdd.removeAt(undoWasAdd.size - 1)
        if (wasAdd) pieces.remove(p) else pieces.add(p)
        redoStack.add(p)
        redoWasAdd.add(wasAdd)
        return true
    }

    fun redo(): Boolean {
        if (redoStack.isEmpty()) return false
        val p = redoStack.removeAt(redoStack.size - 1)
        val wasAdd = redoWasAdd.removeAt(redoWasAdd.size - 1)
        if (wasAdd) pieces.add(p) else pieces.remove(p)
        undoStack.add(p)
        undoWasAdd.add(wasAdd)
        return true
    }

    fun canUndo(): Boolean = undoStack.isNotEmpty()
    fun canRedo(): Boolean = redoStack.isNotEmpty()

    fun toJson(): JSONObject {
        val arr = JSONArray()
        pieces.forEach { arr.put(it.toJson()) }
        return JSONObject().put("v", 1).put("pieces", arr)
    }

    fun fromJson(o: JSONObject) {
        clear()
        val arr = o.optJSONArray("pieces") ?: return
        for (i in 0 until arr.length()) {
            val p = Piece.fromJson(arr.getJSONObject(i))
            if (canPlace(p)) pieces.add(p)
        }
    }
}
