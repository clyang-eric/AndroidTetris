package com.example.tetris.level

import android.content.Context
import android.content.SharedPreferences
import com.example.tetris.model.Difficulty
import com.example.tetris.model.LevelConfig
import org.json.JSONArray
import org.json.JSONObject

class LevelRepository(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private var cachedBaseLevels: List<LevelConfig>? = null

    fun getAllLevels(): List<LevelConfig> {
        return getBaseLevels() + getCustomLevels()
    }

    fun getLevelById(id: Int): LevelConfig? {
        return getAllLevels().firstOrNull { it.id == id }
    }

    fun getNextLevel(currentId: Int): LevelConfig? {
        return getAllLevels().firstOrNull { it.id > currentId }
    }

    fun getBaseLevels(): List<LevelConfig> {
        cachedBaseLevels?.let { return it }
        val loaded = loadBaseLevelsFromAssets()
        cachedBaseLevels = loaded
        return loaded
    }

    fun getCustomLevels(): List<LevelConfig> {
        val raw = prefs.getString(KEY_CUSTOM_LEVELS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val result = mutableListOf<LevelConfig>()
            for (i in 0 until array.length()) {
                result += LevelConfig.fromJson(array.getJSONObject(i), forceCustom = true)
            }
            result.sortedBy { it.id }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addLevelByDifficulty(difficulty: Difficulty, customName: String? = null): LevelConfig {
        val all = getAllLevels()
        val nextId = (all.maxOfOrNull { it.id } ?: 0) + 1
        val newLevel = LevelGenerator.generateLevel(nextId, difficulty, customName)
        val updatedCustom = getCustomLevels() + newLevel
        saveCustomLevels(updatedCustom)
        return newLevel
    }

    fun removeCustomLevel(levelId: Int) {
        val updatedCustom = getCustomLevels().filterNot { it.id == levelId }
        saveCustomLevels(updatedCustom)
    }

    fun getHighestUnlockedLevel(): Int {
        return prefs.getInt(KEY_UNLOCKED_LEVEL, 1)
    }

    fun isUnlockAllEnabled(): Boolean {
        return prefs.getBoolean(KEY_UNLOCK_ALL, false)
    }

    fun setUnlockAllEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_UNLOCK_ALL, enabled).apply()
    }

    fun isLevelUnlocked(level: LevelConfig): Boolean {
        if (isUnlockAllEnabled() || level.isCustom) return true
        return level.id <= getHighestUnlockedLevel()
    }

    fun getStars(levelId: Int): Int {
        return prefs.getInt("$KEY_STARS_PREFIX$levelId", 0)
    }

    fun getBestScore(levelId: Int): Int {
        return prefs.getInt("$KEY_SCORE_PREFIX$levelId", 0)
    }

    fun isSoundEnabled(): Boolean {
        return prefs.getBoolean(KEY_SOUND_ENABLED, true)
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    }

    fun isTouchButtonsVisible(): Boolean {
        return prefs.getBoolean(KEY_TOUCH_BUTTONS, true)
    }

    fun setTouchButtonsVisible(visible: Boolean) {
        prefs.edit().putBoolean(KEY_TOUCH_BUTTONS, visible).apply()
    }

    fun recordLevelClear(levelId: Int, score: Int, stars: Int) {
        val editor = prefs.edit()
        val currentUnlocked = getHighestUnlockedLevel()
        if (levelId >= currentUnlocked) {
            editor.putInt(KEY_UNLOCKED_LEVEL, levelId + 1)
        }
        val prevStars = getStars(levelId)
        if (stars > prevStars) {
            editor.putInt("$KEY_STARS_PREFIX$levelId", stars)
        }
        val prevScore = getBestScore(levelId)
        if (score > prevScore) {
            editor.putInt("$KEY_SCORE_PREFIX$levelId", score)
        }
        editor.apply()
    }

    private fun saveCustomLevels(levels: List<LevelConfig>) {
        val array = JSONArray()
        levels.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_CUSTOM_LEVELS, array.toString()).apply()
    }

    private fun loadBaseLevelsFromAssets(): List<LevelConfig> {
        return try {
            val jsonText = context.assets.open("levels.json").bufferedReader().use { it.readText() }
            val root = JSONObject(jsonText)
            val array = root.getJSONArray("levels")
            val levels = mutableListOf<LevelConfig>()
            for (i in 0 until array.length()) {
                levels += LevelConfig.fromJson(array.getJSONObject(i), forceCustom = false)
            }
            levels.sortedBy { it.id }
        } catch (_: Exception) {
            defaultFallbackLevels()
        }
    }

    private fun defaultFallbackLevels(): List<LevelConfig> {
        return (1..10).map { id ->
            val diff = when (id) {
                in 1..3 -> Difficulty.EASY
                in 4..6 -> Difficulty.NORMAL
                in 7..8 -> Difficulty.HARD
                9 -> Difficulty.EXPERT
                else -> Difficulty.MASTER
            }
            LevelGenerator.generateLevel(id, diff, "關卡 $id").copy(isCustom = false)
        }
    }

    companion object {
        private const val PREFS_NAME = "android_tetris_prefs"
        private const val KEY_CUSTOM_LEVELS = "custom_levels_json"
        private const val KEY_UNLOCKED_LEVEL = "unlocked_level"
        private const val KEY_UNLOCK_ALL = "unlock_all"
        private const val KEY_STARS_PREFIX = "stars_"
        private const val KEY_SCORE_PREFIX = "score_"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_TOUCH_BUTTONS = "touch_buttons_visible"
    }
}
