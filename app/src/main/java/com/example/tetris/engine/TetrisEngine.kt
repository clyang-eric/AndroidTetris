package com.example.tetris.engine

import com.example.tetris.model.ActivePiece
import com.example.tetris.model.CellOffset
import com.example.tetris.model.FailReason
import com.example.tetris.model.GameStatus
import com.example.tetris.model.LevelConfig
import com.example.tetris.model.TetrominoType
import kotlin.random.Random

class TetrisEngine(
    val level: LevelConfig,
    private val random: Random = Random.Default
) {

    interface GameEventListener {
        fun onStateChanged() {}
        fun onPieceMoved() {}
        fun onPieceRotated() {}
        fun onPieceHeld() {}
        fun onHardDrop(cellsDropped: Int) {}
        fun onLinesCleared(count: Int, clearedRows: List<Int>, combo: Int) {}
        fun onGarbageRaised() {}
        fun onLevelClear(score: Int, stars: Int, elapsedSec: Int) {}
        fun onGameOver(reason: FailReason, score: Int) {}
    }

    var listener: GameEventListener? = null

    val board: Array<IntArray> = Array(ROWS) { IntArray(COLS) }

    var status: GameStatus = GameStatus.READY
        private set

    var failReason: FailReason = FailReason.NONE
        private set

    var activePiece: ActivePiece? = null
        private set

    var heldPiece: TetrominoType? = null
        private set

    var nextPiece: TetrominoType = TetrominoType.I
        private set

    var score: Int = 0
        private set

    var linesCleared: Int = 0
        private set

    var combo: Int = 0
        private set

    var elapsedMs: Long = 0L
        private set

    var remainingTimeMs: Long = level.timeLimitSec * 1000L
        private set

    var garbageProgressFraction: Float = 0f
        private set

    private val bag = ArrayDeque<TetrominoType>()
    private var holdUsedThisTurn = false
    private var dropAccumulatorMs = 0L
    private var garbageAccumulatorMs = 0L

    init {
        reset()
    }

    fun reset() {
        for (r in 0 until ROWS) {
            board[r].fill(0)
        }
        bag.clear()
        heldPiece = null
        holdUsedThisTurn = false
        score = 0
        linesCleared = 0
        combo = 0
        elapsedMs = 0L
        remainingTimeMs = level.timeLimitSec * 1000L
        dropAccumulatorMs = 0L
        garbageAccumulatorMs = 0L
        garbageProgressFraction = 0f
        failReason = FailReason.NONE

        seedInitialObstacles(level.initialObstacleRows)

        nextPiece = drawFromBag()
        status = GameStatus.PLAYING
        spawnNextPiece()
        listener?.onStateChanged()
    }

    fun pause() {
        if (status == GameStatus.PLAYING) {
            status = GameStatus.PAUSED
            listener?.onStateChanged()
        }
    }

    fun resume() {
        if (status == GameStatus.PAUSED) {
            status = GameStatus.PLAYING
            listener?.onStateChanged()
        }
    }

    fun update(deltaMs: Long) {
        if (status != GameStatus.PLAYING || deltaMs <= 0L) return

        elapsedMs += deltaMs

        // Check countdown timer if this level has a time limit
        if (level.timeLimitSec > 0) {
            remainingTimeMs = (remainingTimeMs - deltaMs).coerceAtLeast(0L)
            if (remainingTimeMs == 0L) {
                triggerGameOver(FailReason.TIME_UP)
                return
            }
        }

        // Check periodic rising garbage lines
        if (level.garbageIntervalSec > 0) {
            val intervalMs = level.garbageIntervalSec * 1000L
            garbageAccumulatorMs += deltaMs
            garbageProgressFraction = (garbageAccumulatorMs.toFloat() / intervalMs).coerceIn(0f, 1f)
            if (garbageAccumulatorMs >= intervalMs) {
                garbageAccumulatorMs -= intervalMs
                garbageProgressFraction = 0f
                if (!pushGarbageRow()) {
                    return
                }
                listener?.onGarbageRaised()
            }
        }

        // Gravity drop
        dropAccumulatorMs += deltaMs
        val currentInterval = effectiveDropIntervalMs()
        if (dropAccumulatorMs >= currentInterval) {
            dropAccumulatorMs %= currentInterval
            stepDown(fromUser = false)
        }

        listener?.onStateChanged()
    }

    fun moveHorizontal(deltaCol: Int): Boolean {
        if (status != GameStatus.PLAYING) return false
        val piece = activePiece ?: return false
        val moved = piece.copy(col = piece.col + deltaCol)
        if (isValidPosition(moved)) {
            activePiece = moved
            listener?.onPieceMoved()
            listener?.onStateChanged()
            return true
        }
        return false
    }

    fun rotateClockwise(): Boolean {
        if (status != GameStatus.PLAYING) return false
        val piece = activePiece ?: return false
        val nextRotation = (piece.rotation + 1) % 4
        val kicks = TetrominoType.getClockwiseWallKicks(piece.type, piece.rotation)

        for (kick in kicks) {
            val candidate = piece.copy(
                rotation = nextRotation,
                row = piece.row + kick.row,
                col = piece.col + kick.col
            )
            if (isValidPosition(candidate)) {
                activePiece = candidate
                listener?.onPieceRotated()
                listener?.onStateChanged()
                return true
            }
        }
        return false
    }

    fun softDrop(): Boolean {
        if (status != GameStatus.PLAYING) return false
        dropAccumulatorMs = 0L
        return stepDown(fromUser = true)
    }

    fun hardDrop(): Int {
        if (status != GameStatus.PLAYING) return 0
        val piece = activePiece ?: return 0
        var dropped = 0
        var current = piece
        while (true) {
            val next = current.copy(row = current.row + 1)
            if (isValidPosition(next)) {
                current = next
                dropped++
            } else {
                break
            }
        }
        activePiece = current
        score += dropped * 2
        dropAccumulatorMs = 0L
        listener?.onHardDrop(dropped)
        lockActivePiece()
        listener?.onStateChanged()
        return dropped
    }

    fun holdCurrentPiece(): Boolean {
        if (status != GameStatus.PLAYING || holdUsedThisTurn) return false
        val piece = activePiece ?: return false
        val previousHeld = heldPiece
        heldPiece = piece.type
        holdUsedThisTurn = true
        dropAccumulatorMs = 0L

        if (previousHeld == null) {
            spawnNextPiece()
        } else {
            spawnPiece(previousHeld)
        }
        listener?.onPieceHeld()
        listener?.onStateChanged()
        return true
    }

    fun getGhostPiece(): ActivePiece? {
        if (!level.showGhostPiece) return null
        val piece = activePiece ?: return null
        var ghost = piece
        while (true) {
            val next = ghost.copy(row = ghost.row + 1)
            if (isValidPosition(next)) {
                ghost = next
            } else {
                break
            }
        }
        return ghost
    }

    private fun effectiveDropIntervalMs(): Long {
        // Subtle speed-up as the player approaches the level's target line count
        val progress = (linesCleared.toFloat() / level.targetLines.coerceAtLeast(1)).coerceIn(0f, 1f)
        val factor = 1f - progress * 0.12f
        return (level.dropIntervalMs * factor).toLong().coerceAtLeast(110L)
    }

    private fun stepDown(fromUser: Boolean): Boolean {
        val piece = activePiece ?: return false
        val moved = piece.copy(row = piece.row + 1)
        return if (isValidPosition(moved)) {
            activePiece = moved
            if (fromUser) {
                score += 1
            }
            listener?.onStateChanged()
            true
        } else {
            lockActivePiece()
            listener?.onStateChanged()
            false
        }
    }

    private fun lockActivePiece() {
        val piece = activePiece ?: return
        var overflowedTop = false
        for (cell in piece.occupiedCells()) {
            if (cell.row < 0) {
                overflowedTop = true
            } else if (cell.row in 0 until ROWS && cell.col in 0 until COLS) {
                board[cell.row][cell.col] = piece.type.color
            }
        }
        activePiece = null

        if (overflowedTop) {
            triggerGameOver(FailReason.BOARD_OVERFLOW)
            return
        }

        val clearedRows = clearCompletedLines()
        if (clearedRows.isNotEmpty()) {
            combo++
            linesCleared += clearedRows.size
            val basePoints = when (clearedRows.size) {
                1 -> 100
                2 -> 300
                3 -> 500
                else -> 800
            }
            score += basePoints + (combo - 1) * 50
            listener?.onLinesCleared(clearedRows.size, clearedRows, combo)

            if (linesCleared >= level.targetLines) {
                triggerLevelClear()
                return
            }
        } else {
            combo = 0
        }

        holdUsedThisTurn = false
        spawnNextPiece()
    }

    private fun clearCompletedLines(): List<Int> {
        val fullRows = mutableListOf<Int>()
        for (r in 0 until ROWS) {
            if (board[r].all { it != 0 }) {
                fullRows += r
            }
        }
        if (fullRows.isEmpty()) return emptyList()

        var writeRow = ROWS - 1
        for (readRow in ROWS - 1 downTo 0) {
            if (readRow !in fullRows) {
                if (writeRow != readRow) {
                    board[writeRow] = board[readRow].copyOf()
                }
                writeRow--
            }
        }
        while (writeRow >= 0) {
            board[writeRow] = IntArray(COLS)
            writeRow--
        }
        return fullRows
    }

    private fun seedInitialObstacles(rowCount: Int) {
        val count = rowCount.coerceIn(0, 10)
        for (i in 0 until count) {
            val targetRow = ROWS - 1 - i
            val gapCount = if (count <= 2) 2 else 1
            val gaps = mutableSetOf<Int>()
            while (gaps.size < gapCount) {
                gaps += random.nextInt(COLS)
            }
            for (c in 0 until COLS) {
                board[targetRow][c] = if (c in gaps) 0 else TetrominoType.OBSTACLE_COLOR
            }
        }
    }

    private fun pushGarbageRow(): Boolean {
        // Check if top row already contains blocks -> overflow
        if (board[0].any { it != 0 }) {
            triggerGameOver(FailReason.BOARD_OVERFLOW)
            return false
        }

        for (r in 0 until ROWS - 1) {
            board[r] = board[r + 1]
        }

        val gapCol = random.nextInt(COLS)
        board[ROWS - 1] = IntArray(COLS) { c ->
            if (c == gapCol) 0 else TetrominoType.OBSTACLE_COLOR
        }

        // If the active piece now intersects the shifted board, try nudging it up
        val piece = activePiece
        if (piece != null && !isValidPosition(piece)) {
            val nudged = piece.copy(row = piece.row - 1)
            if (isValidPosition(nudged)) {
                activePiece = nudged
            } else {
                triggerGameOver(FailReason.BOARD_OVERFLOW)
                return false
            }
        }
        return true
    }

    private fun spawnNextPiece() {
        val type = nextPiece
        nextPiece = drawFromBag()
        spawnPiece(type)
    }

    private fun spawnPiece(type: TetrominoType) {
        val spawn = ActivePiece(type = type, rotation = 0, row = 0, col = 3)
        if (!isValidPosition(spawn)) {
            val higher = spawn.copy(row = -1)
            if (isValidPosition(higher)) {
                activePiece = higher
            } else {
                activePiece = spawn
                triggerGameOver(FailReason.BOARD_OVERFLOW)
            }
        } else {
            activePiece = spawn
        }
    }

    private fun drawFromBag(): TetrominoType {
        if (bag.isEmpty()) {
            val shuffled = TetrominoType.entries.shuffled(random)
            bag.addAll(shuffled)
        }
        return bag.removeFirst()
    }

    private fun isValidPosition(piece: ActivePiece): Boolean {
        for (cell: CellOffset in piece.occupiedCells()) {
            if (cell.col < 0 || cell.col >= COLS || cell.row >= ROWS) {
                return false
            }
            if (cell.row >= 0 && board[cell.row][cell.col] != 0) {
                return false
            }
        }
        return true
    }

    private fun triggerLevelClear() {
        status = GameStatus.LEVEL_CLEAR
        activePiece = null
        val stars = calculateStars()
        val elapsedSec = (elapsedMs / 1000L).toInt()
        listener?.onLevelClear(score, stars, elapsedSec)
        listener?.onStateChanged()
    }

    private fun triggerGameOver(reason: FailReason) {
        status = GameStatus.GAME_OVER
        failReason = reason
        listener?.onGameOver(reason, score)
        listener?.onStateChanged()
    }

    private fun calculateStars(): Int {
        var stackHeight = 0
        for (r in 0 until ROWS) {
            if (board[r].any { it != 0 }) {
                stackHeight = ROWS - r
                break
            }
        }
        val expectedScorePerLine = 140
        val highScoreThreshold = level.targetLines * expectedScorePerLine
        val timeBonus = if (level.timeLimitSec > 0) {
            remainingTimeMs >= (level.timeLimitSec * 1000L * 0.35f)
        } else {
            true
        }

        return when {
            score >= highScoreThreshold && stackHeight <= 9 && timeBonus -> 3
            score >= (highScoreThreshold * 0.75f).toInt() || stackHeight <= 12 -> 2
            else -> 1
        }
    }

    companion object {
        const val ROWS = 20
        const val COLS = 10
    }
}
