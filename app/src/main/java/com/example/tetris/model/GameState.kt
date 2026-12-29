package com.example.tetris.model

enum class GameStatus {
    READY,
    PLAYING,
    PAUSED,
    LEVEL_CLEAR,
    GAME_OVER
}

enum class FailReason {
    NONE,
    BOARD_OVERFLOW,
    TIME_UP
}

data class ActivePiece(
    val type: TetrominoType,
    val rotation: Int = 0,
    val row: Int = 0,
    val col: Int = 3
) {
    fun occupiedCells(): List<CellOffset> {
        return type.cells(rotation).map { CellOffset(row + it.row, col + it.col) }
    }
}
