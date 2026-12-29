package com.example.tetris.level

import com.example.tetris.model.Difficulty
import com.example.tetris.model.LevelConfig

/**
 * Generates new extensible levels dynamically based on the requested [Difficulty]
 * and level number so players or developers can expand beyond the initial 10 levels.
 */
object LevelGenerator {

    private val titlePrefixes = mapOf(
        Difficulty.EASY to listOf("微風漫步", "晨光練習", "輕快節奏", "悠閒方塊"),
        Difficulty.NORMAL to listOf("穩定推進", "中階考驗", "節奏升溫", "平衡戰場"),
        Difficulty.HARD to listOf("極速突襲", "高壓防線", "烈焰考驗", "危牆求生"),
        Difficulty.EXPERT to listOf("暗影試煉", "無盡壓迫", "巔峰戰局", "極限突破"),
        Difficulty.MASTER to listOf("煉獄降臨", "傳奇挑戰", "光速終局", "神級試煉")
    )

    fun generateLevel(
        levelId: Int,
        difficulty: Difficulty,
        customName: String? = null
    ): LevelConfig {
        val extraTier = ((levelId - 11).coerceAtLeast(0)) / 3

        val dropInterval = (difficulty.baseDropIntervalMs - extraTier * 15L)
            .coerceAtLeast(130L)
        val targetLines = (difficulty.baseTargetLines + extraTier * 2)
            .coerceAtMost(45)
        val obstacleRows = (difficulty.baseObstacleRows + (extraTier / 2))
            .coerceAtMost(8)
        val garbageSec = if (difficulty.defaultGarbageIntervalSec > 0) {
            (difficulty.defaultGarbageIntervalSec - extraTier).coerceAtLeast(10)
        } else {
            0
        }
        val timeLimitSec = if (difficulty.defaultTimeLimitSec > 0) {
            difficulty.defaultTimeLimitSec + extraTier * 10
        } else {
            0
        }

        val prefixes = titlePrefixes[difficulty] ?: listOf("進階關卡")
        val resolvedName = customName?.trim()?.takeIf { it.isNotEmpty() }
            ?: "${prefixes[(levelId - 1) % prefixes.size]} #$levelId"

        val descParts = mutableListOf("依「${difficulty.displayName}」難度建立的新關卡")
        if (garbageSec > 0) descParts += "每 ${garbageSec} 秒底部上升垃圾行"
        if (!difficulty.defaultShowGhost) descParts += "關閉落點虛影"

        return LevelConfig(
            id = levelId,
            name = resolvedName,
            description = descParts.joinToString("，") + "。",
            difficulty = difficulty,
            targetLines = targetLines,
            dropIntervalMs = dropInterval,
            initialObstacleRows = obstacleRows,
            garbageIntervalSec = garbageSec,
            timeLimitSec = timeLimitSec,
            showGhostPiece = difficulty.defaultShowGhost,
            isCustom = true
        )
    }
}
