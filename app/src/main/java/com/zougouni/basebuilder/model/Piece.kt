package com.zougouni.basebuilder.model

import org.json.JSONObject

data class Piece(
    val kind: PieceKind,
    val tier: Tier,
    val x: Int,
    val z: Int,
    val level: Int,
    val edge: Int = -1,
    val rot: Int = 0,
    val diag: Int = 0,
    val fx: Float = 0.5f,
    val fz: Float = 0.5f,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("k", kind.name)
        put("t", tier.name)
        put("x", x)
        put("z", z)
        put("l", level)
        put("e", edge)
        put("r", rot)
        put("d", diag)
        put("fx", fx.toDouble())
        put("fz", fz.toDouble())
    }

    companion object {
        fun fromJson(o: JSONObject): Piece = Piece(
            kind = PieceKind.valueOf(o.getString("k")),
            tier = Tier.valueOf(o.getString("t")),
            x = o.getInt("x"),
            z = o.getInt("z"),
            level = o.getInt("l"),
            edge = o.optInt("e", -1),
            rot = o.optInt("r", 0),
            diag = o.optInt("d", 0),
            fx = o.optDouble("fx", 0.5).toFloat(),
            fz = o.optDouble("fz", 0.5).toFloat(),
        )
    }
}
