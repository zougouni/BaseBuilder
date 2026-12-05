package com.zougouni.basebuilder.model

data class Cost(var wood: Long = 0, var stone: Long = 0, var metal: Long = 0, var hqm: Long = 0) {
    operator fun plusAssign(o: Cost) {
        wood += o.wood
        stone += o.stone
        metal += o.metal
        hqm += o.hqm
    }

    fun format(): String {
        val parts = mutableListOf<String>()
        if (wood > 0) parts.add("$wood bois")
        if (stone > 0) parts.add("$stone pierre")
        if (metal > 0) parts.add("$metal métal")
        if (hqm > 0) parts.add("$hqm HQM")
        return if (parts.isEmpty()) "0" else parts.joinToString(" · ")
    }
}

enum class Explosive(val label: String) {
    ROCKET("Roquette"),
    HV_ROCKET("Roquette HV"),
    C4("C4"),
    SATCHEL("Sacoche"),
}

data class TierInfo(
    val cost: Cost,
    val hp: Int,
    val rockets: Int,
    val hvRockets: Int,
    val c4: Int,
    val satchels: Int,
    val upkeepRate: Double,
) {
    fun explosiveCount(e: Explosive): Int = when (e) {
        Explosive.ROCKET -> rockets
        Explosive.HV_ROCKET -> hvRockets
        Explosive.C4 -> c4
        Explosive.SATCHEL -> satchels
    }
}

/**
 * Table des coûts / PV / explosifs / upkeep par pièce et par tier.
 * Valeurs indicatives (à affiner dans le jeu) : modifiables ici à volonté.
 */
object PieceData {

    private fun ti(
        w: Long, s: Long, m: Long, h: Long,
        hp: Int, r: Int, hv: Int, c4: Int, sat: Int,
        up: Double = 0.10,
    ) = TierInfo(Cost(w, s, m, h), hp, r, hv, c4, sat, up)

    private fun scaled(base: Map<Tier, TierInfo>, factor: Double): Map<Tier, TierInfo> =
        base.mapValues { (_, t) ->
            t.copy(
                cost = Cost(
                    (t.cost.wood * factor).toLong(),
                    (t.cost.stone * factor).toLong(),
                    (t.cost.metal * factor).toLong(),
                    (t.cost.hqm * factor).toLong(),
                )
            )
        }

    private val wallTiers = mapOf(
        Tier.TWIG to ti(50, 0, 0, 0, 10, 1, 1, 1, 1),
        Tier.WOOD to ti(300, 0, 0, 0, 250, 1, 1, 1, 1),
        Tier.STONE to ti(0, 300, 0, 0, 500, 2, 1, 1, 1),
        Tier.METAL to ti(0, 0, 200, 0, 1000, 3, 2, 2, 2),
        Tier.ARMORED to ti(0, 0, 0, 100, 2000, 6, 3, 4, 4),
    )

    private val foundationTiers = mapOf(
        Tier.TWIG to ti(50, 0, 0, 0, 10, 1, 1, 1, 1),
        Tier.WOOD to ti(100, 0, 0, 0, 250, 1, 1, 1, 1),
        Tier.STONE to ti(0, 300, 0, 0, 500, 2, 1, 1, 1),
        Tier.METAL to ti(0, 0, 150, 0, 1000, 4, 2, 2, 2),
        Tier.ARMORED to ti(0, 0, 0, 75, 2000, 8, 3, 4, 4),
    )

    private val floorTiers = mapOf(
        Tier.TWIG to ti(50, 0, 0, 0, 10, 1, 1, 1, 1),
        Tier.WOOD to ti(100, 0, 0, 0, 250, 1, 1, 1, 1),
        Tier.STONE to ti(0, 150, 0, 0, 500, 2, 1, 1, 1),
        Tier.METAL to ti(0, 0, 75, 0, 1000, 3, 2, 2, 2),
        Tier.ARMORED to ti(0, 0, 0, 50, 2000, 6, 3, 4, 4),
    )

    private val doorwayTiers = mapOf(
        Tier.TWIG to ti(100, 0, 0, 0, 10, 1, 1, 1, 1),
        Tier.WOOD to ti(200, 0, 0, 0, 100, 1, 1, 1, 1),
        Tier.STONE to ti(0, 200, 0, 0, 100, 1, 1, 1, 1),
        Tier.METAL to ti(0, 0, 200, 0, 250, 2, 1, 1, 1),
        Tier.ARMORED to ti(0, 0, 0, 75, 500, 4, 2, 2, 2),
    )

    private val windowTiers = mapOf(
        Tier.TWIG to ti(100, 0, 0, 0, 10, 1, 1, 1, 1),
        Tier.WOOD to ti(200, 0, 0, 0, 100, 1, 1, 1, 1),
        Tier.STONE to ti(0, 200, 0, 0, 250, 2, 1, 1, 1),
        Tier.METAL to ti(0, 0, 150, 0, 250, 2, 1, 1, 1),
        Tier.ARMORED to ti(0, 0, 0, 75, 500, 4, 2, 2, 2),
    )

    private val frameTiers = mapOf(
        Tier.TWIG to ti(50, 0, 0, 0, 10, 1, 1, 1, 1),
        Tier.WOOD to ti(100, 0, 0, 0, 100, 1, 1, 1, 1),
        Tier.STONE to ti(0, 100, 0, 0, 250, 2, 1, 1, 1),
        Tier.METAL to ti(0, 0, 75, 0, 500, 3, 2, 2, 2),
        Tier.ARMORED to ti(0, 0, 0, 50, 1000, 6, 3, 4, 4),
    )

    val structure: Map<PieceKind, Map<Tier, TierInfo>> = mapOf(
        PieceKind.WALL to wallTiers,
        PieceKind.WALL_HALF to scaled(wallTiers, 0.5),
        PieceKind.WALL_LOW to scaled(wallTiers, 0.5),
        PieceKind.DOORWAY to doorwayTiers,
        PieceKind.WALL_WINDOW to windowTiers,
        PieceKind.WALL_FRAME to frameTiers,
        PieceKind.FOUNDATION to foundationTiers,
        PieceKind.FOUNDATION_TRI to scaled(foundationTiers, 0.5),
        PieceKind.FLOOR to floorTiers,
        PieceKind.FLOOR_TRI to scaled(floorTiers, 0.5),
        PieceKind.ROOF to floorTiers,
        PieceKind.ROOF_TRI to scaled(floorTiers, 0.5),
        PieceKind.STAIRS_L to scaled(floorTiers, 2.0),
        PieceKind.STAIRS_U to scaled(floorTiers, 3.0),
        PieceKind.STAIRS_SPIRAL to scaled(floorTiers, 2.0),
        PieceKind.RAMP to scaled(floorTiers, 2.0),
    )

    val deployableCost: Map<PieceKind, Cost> = mapOf(
        PieceKind.TC to Cost(wood = 1000),
        PieceKind.BOX_LARGE to Cost(wood = 500),
        PieceKind.BOX_SMALL to Cost(wood = 100),
        PieceKind.FURNACE to Cost(stone = 200),
        PieceKind.TURRET to Cost(metal = 1000),
        PieceKind.BARRICADE to Cost(wood = 100),
    )

    fun costOf(p: Piece): Cost =
        if (p.kind.isDeployable) deployableCost[p.kind] ?: Cost()
        else structure[p.kind]?.get(p.tier)?.cost ?: Cost()

    fun tierInfoOf(p: Piece): TierInfo? =
        if (p.kind.isDeployable) null else structure[p.kind]?.get(p.tier)

    fun hpOf(p: Piece): Int = tierInfoOf(p)?.hp ?: 0

    fun explosiveCount(p: Piece, e: Explosive): Int {
        if (p.kind.isDeployable) return 0
        return tierInfoOf(p)?.explosiveCount(e) ?: 0
    }

    fun upkeepPerDay(p: Piece): Cost {
        val ti = tierInfoOf(p) ?: return Cost()
        val primary = when (p.tier) {
            Tier.TWIG, Tier.WOOD -> ti.cost.wood
            Tier.STONE -> ti.cost.stone
            Tier.METAL -> ti.cost.metal
            Tier.ARMORED -> ti.cost.hqm
        }
        val amount = kotlin.math.ceil(primary * ti.upkeepRate).toLong()
        return when (p.tier) {
            Tier.TWIG, Tier.WOOD -> Cost(wood = amount)
            Tier.STONE -> Cost(stone = amount)
            Tier.METAL -> Cost(metal = amount)
            Tier.ARMORED -> Cost(hqm = amount)
        }
    }
}
