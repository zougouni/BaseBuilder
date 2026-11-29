package com.zougouni.basebuilder.model

enum class PieceKind(
    val label: String,
    val category: Category,
    val isWall: Boolean = false,
    val isFloor: Boolean = false,
    val isDeployable: Boolean = false,
    val isTriangle: Boolean = false,
    val isStairs: Boolean = false,
) {
    FOUNDATION("Fondation", Category.STRUCTURE, isFloor = true),
    FOUNDATION_TRI("Fondation tri.", Category.STRUCTURE, isFloor = true, isTriangle = true),
    FLOOR("Plancher", Category.STRUCTURE, isFloor = true),
    FLOOR_TRI("Plancher tri.", Category.STRUCTURE, isFloor = true, isTriangle = true),
    ROOF("Toit", Category.STRUCTURE, isFloor = true),
    ROOF_TRI("Toit tri.", Category.STRUCTURE, isFloor = true, isTriangle = true),
    WALL("Mur", Category.STRUCTURE, isWall = true),
    WALL_HALF("Demi-mur", Category.STRUCTURE, isWall = true),
    WALL_LOW("Mur bas", Category.STRUCTURE, isWall = true),
    DOORWAY("Porte", Category.STRUCTURE, isWall = true),
    WALL_WINDOW("Fenêtre", Category.STRUCTURE, isWall = true),
    WALL_FRAME("Ossature", Category.STRUCTURE, isWall = true),
    STAIRS_L("Escalier L", Category.STRUCTURE, isStairs = true),
    STAIRS_U("Escalier U", Category.STRUCTURE, isStairs = true),
    STAIRS_SPIRAL("Colimaçon", Category.STRUCTURE, isStairs = true, isTriangle = true),
    RAMP("Rampe", Category.STRUCTURE, isStairs = true),
    TC("Armoire à outils", Category.DEPLOYABLE, isDeployable = true),
    BOX_LARGE("Grand coffre", Category.DEPLOYABLE, isDeployable = true),
    BOX_SMALL("Petit coffre", Category.DEPLOYABLE, isDeployable = true),
    FURNACE("Fourneau", Category.DEPLOYABLE, isDeployable = true),
    TURRET("Tourelle", Category.DEPLOYABLE, isDeployable = true),
    BARRICADE("Barricade", Category.DEPLOYABLE, isDeployable = true);

    enum class Category(val label: String) {
        STRUCTURE("Structures"),
        DEPLOYABLE("Déployables"),
    }

    val isStructure: Boolean get() = category == Category.STRUCTURE
}
