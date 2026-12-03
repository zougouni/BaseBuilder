package com.zougouni.basebuilder.model

enum class Tier(val label: String, val color: FloatArray) {
    TWIG("Tige", floatArrayOf(0.75f, 0.62f, 0.40f)),
    WOOD("Bois", floatArrayOf(0.62f, 0.42f, 0.24f)),
    STONE("Pierre", floatArrayOf(0.55f, 0.56f, 0.60f)),
    METAL("Métal", floatArrayOf(0.40f, 0.55f, 0.70f)),
    ARMORED("Armé", floatArrayOf(0.22f, 0.28f, 0.38f));
}
