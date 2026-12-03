package com.zougouni.basebuilder.model

import com.zougouni.basebuilder.render.Box
import com.zougouni.basebuilder.render.Geometry
import java.util.PriorityQueue

object Costs {

    fun buildCost(world: World): Cost {
        val total = Cost()
        world.pieces.forEach { total += PieceData.costOf(it) }
        return total
    }

    fun upkeepPerDay(world: World): Cost {
        val total = Cost()
        world.pieces.forEach { total += PieceData.upkeepPerDay(it) }
        return total
    }

    fun raidTotal(world: World, e: Explosive): Int =
        world.pieces.filter { it.kind.isStructure }.sumOf { PieceData.explosiveCount(it, e) }

    data class RaidPath(val cost: Int, val path: List<Piece>)

    private fun overlaps(a: Box, b: Box): Boolean {
        val eps = 0.05f
        return a.min[0] <= b.max[0] + eps && a.max[0] >= b.min[0] - eps &&
            a.min[1] <= b.max[1] + eps && a.max[1] >= b.min[1] - eps &&
            a.min[2] <= b.max[2] + eps && a.max[2] >= b.min[2] - eps
    }

    /**
     * Coût le plus faible pour atteindre une armoire à outils depuis l'extérieur,
     * avec l'explosif choisi (Dijkstra sur le graphe de contact des pièces).
     */
    fun cheapestPathToTC(world: World, e: Explosive): RaidPath {
        val pieces = world.pieces
        if (pieces.isEmpty()) return RaidPath(0, emptyList())
        if (pieces.none { it.kind == PieceKind.TC }) return RaidPath(0, emptyList())

        val n = pieces.size
        val boxes = pieces.map { Geometry.aabbOf(it) }
        val adj = Array(n) { mutableListOf<Int>() }
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                if (overlaps(boxes[i], boxes[j])) {
                    adj[i].add(j)
                    adj[j].add(i)
                }
            }
        }

        // Nœud "extérieur" (indice n) : relié aux pièces exposées (fondations, toits, murs extérieurs).
        val exterior = mutableListOf<Int>()
        pieces.forEachIndexed { i, p ->
            if (p.level == 0 && (p.kind == PieceKind.FOUNDATION || p.kind == PieceKind.FOUNDATION_TRI)) {
                exterior.add(i)
            }
            if (p.kind == PieceKind.ROOF || p.kind == PieceKind.ROOF_TRI) exterior.add(i)
            if (p.kind.isWall) {
                val (nx, nz) = when (p.edge) {
                    0 -> p.x to p.z - 1
                    1 -> p.x + 1 to p.z
                    2 -> p.x to p.z + 1
                    else -> p.x - 1 to p.z
                }
                if (world.floorAt(nx, nz, p.level - 1) == null) exterior.add(i)
            }
        }

        val size = n + 1
        val dist = IntArray(size) { Int.MAX_VALUE }
        val prev = IntArray(size) { -1 }
        dist[n] = 0
        val pq = PriorityQueue<Pair<Int, Int>>(compareBy { it.first })
        pq.add(Pair(0, n))
        var target = -1
        while (pq.isNotEmpty()) {
            val (d, u) = pq.poll()
            if (d > dist[u]) continue
            if (u < n && pieces[u].kind == PieceKind.TC) {
                target = u
                break
            }
            val neighbors: List<Int> = if (u == n) exterior else adj[u] + n
            for (v in neighbors) {
                val w = if (v == n) 0 else PieceData.explosiveCount(pieces[v], e)
                if (d + w < dist[v]) {
                    dist[v] = d + w
                    prev[v] = u
                    pq.add(Pair(dist[v], v))
                }
            }
        }
        if (target < 0) return RaidPath(0, emptyList())
        val path = mutableListOf<Piece>()
        var cur = target
        while (cur >= 0 && cur != n) {
            path.add(pieces[cur])
            cur = prev[cur]
        }
        path.reverse()
        return RaidPath(dist[target], path)
    }
}
