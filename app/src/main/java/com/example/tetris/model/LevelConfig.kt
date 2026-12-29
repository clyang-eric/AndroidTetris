package com.example.tetris.model

import org.json.JSONObject

data class LevelConfig(
    val id: Int,
    val name: String,
    val description: String,
    val difficulty: Difficulty,
    val targetLines: Int,
    val dropIntervalMs: Long,
    val initialObstacleRows: Int = 0,
    val garbageIntervalSec: Int = 0,
    val timeLimitSec: Int = 0,
    val showGhostPiece: Boolean = true,
    val isCustom: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("description", description)
        put("difficulty", difficulty.name)
        put("targetLines", targetLines)
        put("dropIntervalMs", dropIntervalMs)
        put("initialObstacleRows", initialObstacleRows)
        put("garbageIntervalSec", garbageIntervalSec)
        put("timeLimitSec", timeLimitSec)
        put("showGhostPiece", showGhostPiece)
        put("isCustom", isCustom)
    }

    fun summaryTags(): String {
        val parts = mutableListOf("目標 ${targetLines} 行")
        if (initialObstacleRows > 0) parts += "初始障礙 ${initialObstacleRows} 層"
        if (garbageIntervalSec > 0) parts += "每 ${garbageIntervalSec}s 上升"
        if (timeLimitSec > 0) parts += "限時 ${timeLimitSec}s"
        if (!showGhostPiece) parts += "無虛影"
        return parts.joinToString(" · ")
    }

    companion object {
        fun fromJson(obj: JSONObject, forceCustom: Boolean? = null): LevelConfig {
            return LevelConfig(
                id = obj.getInt("id"),
                name = obj.getString("name"),
                description = obj.optString("description", ""),
                difficulty = Difficulty.fromName(obj.optString("difficulty", "NORMAL")),
                targetLines = obj.getInt("targetLines"),
                dropIntervalMs = obj.getLong("dropIntervalMs"),
                initialObstacleRows = obj.optInt("initialObstacleRows", 0),
                garbageIntervalSec = obj.optInt("garbageIntervalSec", 0),
                timeLimitSec = obj.optInt("timeLimitSec", 0),
                showGhostPiece = obj.optBoolean("showGhostPiece", true),
                isCustom = forceCustom ?: obj.optBoolean("isCustom", false)
            )
        }
    }
}
