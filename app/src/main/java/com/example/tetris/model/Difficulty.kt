package com.example.tetris.model

enum class Difficulty(
    val displayName: String,
    val badgeColor: Int,
    val baseDropIntervalMs: Long,
    val baseTargetLines: Int,
    val baseObstacleRows: Int,
    val defaultGarbageIntervalSec: Int,
    val defaultTimeLimitSec: Int,
    val defaultShowGhost: Boolean
) {
    EASY(
        displayName = "簡單",
        badgeColor = 0xFF22C55E.toInt(),
        baseDropIntervalMs = 820L,
        baseTargetLines = 8,
        baseObstacleRows = 1,
        defaultGarbageIntervalSec = 0,
        defaultTimeLimitSec = 0,
        defaultShowGhost = true
    ),
    NORMAL(
        displayName = "普通",
        badgeColor = 0xFF38BDF8.toInt(),
        baseDropIntervalMs = 540L,
        baseTargetLines = 14,
        baseObstacleRows = 2,
        defaultGarbageIntervalSec = 28,
        defaultTimeLimitSec = 190,
        defaultShowGhost = true
    ),
    HARD(
        displayName = "困難",
        badgeColor = 0xFFF59E0B.toInt(),
        baseDropIntervalMs = 360L,
        baseTargetLines = 18,
        baseObstacleRows = 3,
        defaultGarbageIntervalSec = 22,
        defaultTimeLimitSec = 200,
        defaultShowGhost = true
    ),
    EXPERT(
        displayName = "專家",
        badgeColor = 0xFFF97316.toInt(),
        baseDropIntervalMs = 260L,
        baseTargetLines = 22,
        baseObstacleRows = 4,
        defaultGarbageIntervalSec = 18,
        defaultTimeLimitSec = 210,
        defaultShowGhost = false
    ),
    MASTER(
        displayName = "大師",
        badgeColor = 0xFFEF4444.toInt(),
        baseDropIntervalMs = 190L,
        baseTargetLines = 26,
        baseObstacleRows = 5,
        defaultGarbageIntervalSec = 14,
        defaultTimeLimitSec = 240,
        defaultShowGhost = false
    );

    companion object {
        fun fromName(name: String): Difficulty {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NORMAL
        }
    }
}
