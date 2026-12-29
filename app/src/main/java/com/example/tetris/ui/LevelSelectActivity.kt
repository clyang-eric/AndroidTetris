package com.example.tetris.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tetris.R
import com.example.tetris.level.LevelGenerator
import com.example.tetris.level.LevelRepository
import com.example.tetris.model.Difficulty
import com.example.tetris.model.LevelConfig

class LevelSelectActivity : AppCompatActivity() {

    private lateinit var repository: LevelRepository
    private lateinit var adapter: LevelAdapter
    private lateinit var tvTotalStars: TextView
    private lateinit var switchSound: SwitchCompat
    private lateinit var switchUnlockAll: SwitchCompat

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_level_select)

        repository = LevelRepository(this)
        tvTotalStars = findViewById(R.id.tvTotalStars)
        switchSound = findViewById(R.id.switchSound)
        switchUnlockAll = findViewById(R.id.switchUnlockAll)

        val rvLevels: RecyclerView = findViewById(R.id.rvLevels)
        val btnAddLevel: TextView = findViewById(R.id.btnAddLevel)

        adapter = LevelAdapter(
            repository = repository,
            onLevelClick = { level -> handleLevelClicked(level) },
            onCustomLevelLongClick = { level -> confirmDeleteCustomLevel(level) }
        )
        rvLevels.layoutManager = GridLayoutManager(this, 2)
        rvLevels.adapter = adapter

        switchSound.isChecked = repository.isSoundEnabled()
        switchSound.setOnCheckedChangeListener { _, isChecked ->
            repository.setSoundEnabled(isChecked)
        }

        switchUnlockAll.isChecked = repository.isUnlockAllEnabled()
        switchUnlockAll.setOnCheckedChangeListener { _, isChecked ->
            repository.setUnlockAllEnabled(isChecked)
            refreshLevels()
        }

        btnAddLevel.setOnClickListener {
            showAddLevelDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        switchSound.isChecked = repository.isSoundEnabled()
        switchUnlockAll.isChecked = repository.isUnlockAllEnabled()
        refreshLevels()
    }

    private fun refreshLevels() {
        val levels = repository.getAllLevels()
        adapter.submitList(levels)

        val earnedStars = levels.sumOf { repository.getStars(it.id) }
        val maxStars = levels.size * 3
        tvTotalStars.text = "★ $earnedStars / $maxStars"
    }

    private fun handleLevelClicked(level: LevelConfig) {
        if (!repository.isLevelUnlocked(level)) {
            Toast.makeText(
                this,
                "請先通過上一關，或開啟上方「全部解鎖」開關！",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val intent = Intent(this, GameActivity::class.java).apply {
            putExtra(GameActivity.EXTRA_LEVEL_ID, level.id)
        }
        startActivity(intent)
    }

    private fun showAddLevelDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_level, null)
        val spinner: Spinner = dialogView.findViewById(R.id.spinnerDifficulty)
        val etName: EditText = dialogView.findViewById(R.id.etLevelName)
        val tvPreview: TextView = dialogView.findViewById(R.id.tvPreviewSpec)

        val difficulties = Difficulty.entries
        val labels = difficulties.map { "${it.displayName} (${it.name})" }
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        spinner.adapter = spinnerAdapter
        spinner.setSelection(1) // Default to NORMAL

        val nextId = (repository.getAllLevels().maxOfOrNull { it.id } ?: 10) + 1

        fun updatePreview(diff: Difficulty) {
            val preview = LevelGenerator.generateLevel(nextId, diff)
            val ghostLabel = if (preview.showGhostPiece) "開啟" else "關閉"
            val garbageLabel = if (preview.garbageIntervalSec > 0) "每 ${preview.garbageIntervalSec} 秒 +1 行" else "無"
            val timeLabel = if (preview.timeLimitSec > 0) "${preview.timeLimitSec} 秒" else "不限時"
            tvPreview.text = buildString {
                append("將建立：LV $nextId（${diff.displayName}）\n")
                append("• 目標消除：${preview.targetLines} 行\n")
                append("• 下落速度：每格 ${preview.dropIntervalMs} ms\n")
                append("• 初始障礙：${preview.initialObstacleRows} 層\n")
                append("• 垃圾行抬升：$garbageLabel\n")
                append("• 限時：$timeLabel  ｜  落點虛影：$ghostLabel")
            }
        }

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updatePreview(difficulties[position])
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        updatePreview(difficulties[1])

        AlertDialog.Builder(this)
            .setView(dialogView)
            .setPositiveButton("新增關卡") { _, _ ->
                val chosenDiff = difficulties[spinner.selectedItemPosition]
                val customName = etName.text?.toString()
                val created = repository.addLevelByDifficulty(chosenDiff, customName)
                refreshLevels()
                Toast.makeText(
                    this,
                    "已新增 LV ${created.id}「${created.name}」！（長按自訂關卡可刪除）",
                    Toast.LENGTH_LONG
                ).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun confirmDeleteCustomLevel(level: LevelConfig) {
        AlertDialog.Builder(this)
            .setTitle("刪除自訂關卡")
            .setMessage("確定要刪除 LV ${level.id}「${level.name}」嗎？")
            .setPositiveButton("刪除") { _, _ ->
                repository.removeCustomLevel(level.id)
                refreshLevels()
                Toast.makeText(this, "已刪除 LV ${level.id}", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }
}
