package com.example.tetris.model

data class CellOffset(val row: Int, val col: Int)

enum class TetrominoType(
    val color: Int,
    val rotations: Array<Array<CellOffset>>
) {
    I(
        color = 0xFF06B6D4.toInt(),
        rotations = arrayOf(
            arrayOf(CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2), CellOffset(1, 3)),
            arrayOf(CellOffset(0, 2), CellOffset(1, 2), CellOffset(2, 2), CellOffset(3, 2)),
            arrayOf(CellOffset(2, 0), CellOffset(2, 1), CellOffset(2, 2), CellOffset(2, 3)),
            arrayOf(CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 1), CellOffset(3, 1))
        )
    ),
    O(
        color = 0xFFFACC15.toInt(),
        rotations = arrayOf(
            arrayOf(CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 1), CellOffset(1, 2)),
            arrayOf(CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 1), CellOffset(1, 2)),
            arrayOf(CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 1), CellOffset(1, 2)),
            arrayOf(CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 1), CellOffset(1, 2))
        )
    ),
    T(
        color = 0xFFA855F7.toInt(),
        rotations = arrayOf(
            arrayOf(CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2)),
            arrayOf(CellOffset(0, 1), CellOffset(1, 1), CellOffset(1, 2), CellOffset(2, 1)),
            arrayOf(CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2), CellOffset(2, 1)),
            arrayOf(CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1), CellOffset(2, 1))
        )
    ),
    S(
        color = 0xFF22C55E.toInt(),
        rotations = arrayOf(
            arrayOf(CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 0), CellOffset(1, 1)),
            arrayOf(CellOffset(0, 1), CellOffset(1, 1), CellOffset(1, 2), CellOffset(2, 2)),
            arrayOf(CellOffset(1, 1), CellOffset(1, 2), CellOffset(2, 0), CellOffset(2, 1)),
            arrayOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(1, 1), CellOffset(2, 1))
        )
    ),
    Z(
        color = 0xFFEF4444.toInt(),
        rotations = arrayOf(
            arrayOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(1, 2)),
            arrayOf(CellOffset(0, 2), CellOffset(1, 1), CellOffset(1, 2), CellOffset(2, 1)),
            arrayOf(CellOffset(1, 0), CellOffset(1, 1), CellOffset(2, 1), CellOffset(2, 2)),
            arrayOf(CellOffset(0, 1), CellOffset(1, 0), CellOffset(1, 1), CellOffset(2, 0))
        )
    ),
    J(
        color = 0xFF3B82F6.toInt(),
        rotations = arrayOf(
            arrayOf(CellOffset(0, 0), CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2)),
            arrayOf(CellOffset(0, 1), CellOffset(0, 2), CellOffset(1, 1), CellOffset(2, 1)),
            arrayOf(CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2), CellOffset(2, 2)),
            arrayOf(CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 0), CellOffset(2, 1))
        )
    ),
    L(
        color = 0xFFF97316.toInt(),
        rotations = arrayOf(
            arrayOf(CellOffset(0, 2), CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2)),
            arrayOf(CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 1), CellOffset(2, 2)),
            arrayOf(CellOffset(1, 0), CellOffset(1, 1), CellOffset(1, 2), CellOffset(2, 0)),
            arrayOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(2, 1))
        )
    );

    fun cells(rotation: Int): Array<CellOffset> = rotations[Math.floorMod(rotation, 4)]

    companion object {
        val OBSTACLE_COLOR: Int = 0xFF64748B.toInt()

        /**
         * Wall kick offsets (rowOffset, colOffset) for clockwise rotation (SRS-inspired).
         */
        fun getClockwiseWallKicks(type: TetrominoType, fromRotation: Int): Array<CellOffset> {
            if (type == O) return arrayOf(CellOffset(0, 0))
            if (type == I) {
                return when (Math.floorMod(fromRotation, 4)) {
                    0 -> arrayOf(CellOffset(0, 0), CellOffset(0, -2), CellOffset(0, 1), CellOffset(1, -2), CellOffset(-2, 1))
                    1 -> arrayOf(CellOffset(0, 0), CellOffset(0, -1), CellOffset(0, 2), CellOffset(-2, -1), CellOffset(1, 2))
                    2 -> arrayOf(CellOffset(0, 0), CellOffset(0, 2), CellOffset(0, -1), CellOffset(-1, 2), CellOffset(2, -1))
                    else -> arrayOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(0, -2), CellOffset(2, 1), CellOffset(-1, -2))
                }
            }
            return when (Math.floorMod(fromRotation, 4)) {
                0 -> arrayOf(CellOffset(0, 0), CellOffset(0, -1), CellOffset(-1, -1), CellOffset(2, 0), CellOffset(2, -1))
                1 -> arrayOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(1, 1), CellOffset(-2, 0), CellOffset(-2, 1))
                2 -> arrayOf(CellOffset(0, 0), CellOffset(0, 1), CellOffset(-1, 1), CellOffset(2, 0), CellOffset(2, 1))
                else -> arrayOf(CellOffset(0, 0), CellOffset(0, -1), CellOffset(1, -1), CellOffset(-2, 0), CellOffset(-2, -1))
            }
        }
    }
}
