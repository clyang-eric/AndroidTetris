package com.example.tetris

import com.example.tetris.engine.TetrisEngine
import com.example.tetris.level.LevelGenerator
import com.example.tetris.model.Difficulty
import com.example.tetris.model.FailReason
import com.example.tetris.model.GameStatus
import com.example.tetris.model.LevelConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TetrisEngineTest {

    @Test
    fun levelGeneratorScalesWithDifficulty() {
        val easy = LevelGenerator.generateLevel(11, Difficulty.EASY)
        val master = LevelGenerator.generateLevel(12, Difficulty.MASTER)

        assertTrue(master.dropIntervalMs < easy.dropIntervalMs)
        assertTrue(master.targetLines > easy.targetLines)
        assertTrue(master.initialObstacleRows > easy.initialObstacleRows)
        assertTrue(easy.isCustom)
    }

    @Test
    fun initialObstacleRowsAreSeededWithAtLeastOneGap() {
        val level = LevelConfig(
            id = 2,
            name = "障礙測試",
            description = "",
            difficulty = Difficulty.EASY,
            targetLines = 4,
            dropIntervalMs = 800L,
            initialObstacleRows = 3
        )
        val engine = TetrisEngine(level, Random(42))

        for (i in 0 until 3) {
            val row = engine.board[TetrisEngine.ROWS - 1 - i]
            assertTrue("Obstacle row should contain blocks", row.any { it != 0 })
            assertTrue("Obstacle row should have at least one gap", row.any { it == 0 })
        }
    }

    @Test
    fun timeLimitTriggersGameOverWithTimeUpReason() {
        val level = LevelConfig(
            id = 4,
            name = "限時測試",
            description = "",
            difficulty = Difficulty.NORMAL,
            targetLines = 10,
            dropIntervalMs = 900L,
            timeLimitSec = 10
        )
        var capturedReason = FailReason.NONE
        val engine = TetrisEngine(level, Random(7))
        engine.listener = object : TetrisEngine.GameEventListener {
            override fun onGameOver(reason: FailReason, score: Int) {
                capturedReason = reason
            }
        }

        engine.update(10_500L)

        assertEquals(GameStatus.GAME_OVER, engine.status)
        assertEquals(FailReason.TIME_UP, capturedReason)
    }

    @Test
    fun hardDropLocksPieceAndUpdatesScore() {
        val level = LevelConfig(
            id = 1,
            name = "基礎測試",
            description = "",
            difficulty = Difficulty.EASY,
            targetLines = 6,
            dropIntervalMs = 900L
        )
        val engine = TetrisEngine(level, Random(99))
        val dropped = engine.hardDrop()

        assertTrue(dropped > 0)
        assertTrue(engine.score >= dropped * 2)
        assertNotNull(engine.activePiece)
    }
}
