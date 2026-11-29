package io.github.dovahkiinyuzuko.wbms.core.model

enum class CardinalDirection(val dx: Int, val dz: Int, val cliName: String) {
    NORTH(0, -1, "north"),
    EAST(1, 0, "east"),
    SOUTH(0, 1, "south"),
    WEST(-1, 0, "west");

    fun turnRight(): CardinalDirection = when (this) {
        NORTH -> EAST
        EAST -> SOUTH
        SOUTH -> WEST
        WEST -> NORTH
    }

    fun turnLeft(): CardinalDirection = when (this) {
        NORTH -> WEST
        WEST -> SOUTH
        SOUTH -> EAST
        EAST -> NORTH
    }

    fun turn(rotation: RotationDirection): CardinalDirection = when (rotation) {
        RotationDirection.CLOCKWISE -> turnRight()
        RotationDirection.COUNTER_CLOCKWISE -> turnLeft()
    }

    companion object {
        fun fromCliName(name: String): CardinalDirection? =
            entries.firstOrNull { it.cliName.equals(name, ignoreCase = true) }
    }
}

enum class RotationDirection(val cliName: String) {
    CLOCKWISE("cw"),
    COUNTER_CLOCKWISE("ccw");

    companion object {
        fun fromCliName(name: String): RotationDirection? = when (name.lowercase()) {
            "cw", "clockwise", "right" -> CLOCKWISE
            "ccw", "counter_clockwise", "counterclockwise", "left" -> COUNTER_CLOCKWISE
            else -> null
        }
    }
}

data class MiningOrigin(
    val id: String,
    val x: Int,
    val y: Int,
    val z: Int,
    val dimension: String,
    val spacing: Int = 3,
    val initialDirection: CardinalDirection = CardinalDirection.NORTH,
    val rotation: RotationDirection = RotationDirection.CLOCKWISE,
    val visible: Boolean = true
) {
    init {
        require(id.isNotBlank()) { "id must not be blank" }
        require(spacing >= 1) { "spacing must be >= 1" }
    }

    /** 通路中心から次の通路中心までの間隔（3マス間隔なら4） */
    val pitch: Int get() = spacing + 1
}