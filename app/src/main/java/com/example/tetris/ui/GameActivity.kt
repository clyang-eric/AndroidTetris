package com.example.tetris.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.tetris.R
import com.example.tetris.audio.SoundEngine
import com.example.tetris.engine.TetrisEngine
import com.example.tetris.level.LevelRepository
import com.example.tetris.model.FailReason
import com.example.tetris.model.GameStatus
import com.example.tetris.model.LevelConfig
import java.util.Locale

class GameActivity : AppCompatActivity() {

    private lateinit var repository: LevelRepository
    private lateinit var soundEngine: SoundEngine
    private lateinit var levelConfig: LevelConfig
    private lateinit var engine: TetrisEngine

    private lateinit var boardView: TetrisBoardView
    private lateinit var nextPieceView: MiniPieceView
    private lateinit var holdPieceView: MiniPieceView
    private lateinit var tvLevelTitle: TextView
    private lateinit var tvDifficultyBadge: TextView
    private lateinit var tvLevelDesc: TextView
    private lateinit var tvLines: TextView
    private lateinit var progressLines: ProgressBar
    private lateinit var tvScore: TextView
    private lateinit var cardTimer: View
    private lateinit var tvTimer: TextView
    private lateinit var tvCombo: TextView
    private lateinit var btnToggleSound: TextView
    private lateinit var btnTogglePad: TextView
    private lateinit var btnPause: TextView
    private lateinit var layoutPauseOverlay: View
    private lateinit var layoutTouchControls: LinearLayout

    private val loopHandler = Handler(Looper.getMainLooper())
    private var lastFrameMs = 0L
    private var isLoopRunning = false
    private var resultDialog: AlertDialog? = null

    private val gameTickRunnable = object : Runnable {
        override fun run() {
            if (!isLoopRunning) return
            val now = SystemClock.elapsedRealtime()
            val delta = (now - lastFrameMs).coerceIn(0L, 100L)
            lastFrameMs = now

            if (engine.status == GameStatus.PLAYING) {
                engine.update(delta)
            }
            loopHandler.postDelayed(this, FRAME_INTERVAL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)

        repository = LevelRepository(this)
        soundEngine = SoundEngine().apply {
            isEnabled = repository.isSoundEnabled()
        }

        bindViews()

        val levelId = intent.getIntExtra(EXTRA_LEVEL_ID, 1)
        levelConfig = repository.getLevelById(levelId) ?: repository.getAllLevels().first()

        setupControls()
        startLevel(levelConfig)
    }

    override fun onResume() {
        super.onResume()
        startGameLoop()
    }

    override fun onPause() {
        super.onPause()
        stopGameLoop()
        if (::engine.isInitialized && engine.status == GameStatus.PLAYING) {
            engine.pause()
            syncPauseOverlay()
        }
    }

    override fun onDestroy() {
        resultDialog?.dismiss()
        stopGameLoop()
        soundEngine.release()
        super.onDestroy()
    }

    private fun bindViews() {
        boardView = findViewById(R.id.tetrisBoardView)
        nextPieceView = findViewById(R.id.nextPieceView)
        holdPieceView = findViewById(R.id.holdPieceView)
        tvLevelTitle = findViewById(R.id.tvLevelTitle)
        tvDifficultyBadge = findViewById(R.id.tvDifficultyBadge)
        tvLevelDesc = findViewById(R.id.tvLevelDesc)
        tvLines = findViewById(R.id.tvLines)
        progressLines = findViewById(R.id.progressLines)
        tvScore = findViewById(R.id.tvScore)
        cardTimer = findViewById(R.id.cardTimer)
        tvTimer = findViewById(R.id.tvTimer)
        tvCombo = findViewById(R.id.tvCombo)
        btnToggleSound = findViewById(R.id.btnToggleSound)
        btnTogglePad = findViewById(R.id.btnTogglePad)
        btnPause = findViewById(R.id.btnPause)
        layoutPauseOverlay = findViewById(R.id.layoutPauseOverlay)
        layoutTouchControls = findViewById(R.id.layoutTouchControls)
    }

    private fun setupControls() {
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        updateSoundButtonUi()
        btnToggleSound.setOnClickListener {
            val enabled = !soundEngine.isEnabled
            soundEngine.isEnabled = enabled
            repository.setSoundEnabled(enabled)
            updateSoundButtonUi()
        }

        updateTouchPadVisibility(repository.isTouchButtonsVisible())
        btnTogglePad.setOnClickListener {
            val nextVisible = layoutTouchControls.visibility != View.VISIBLE
            repository.setTouchButtonsVisible(nextVisible)
            updateTouchPadVisibility(nextVisible)
        }

        btnPause.setOnClickListener {
            togglePause()
        }

        findViewById<View>(R.id.btnResumeOverlay).setOnClickListener {
            engine.resume()
            syncPauseOverlay()
        }

        findViewById<View>(R.id.btnRestartOverlay).setOnClickListener {
            startLevel(levelConfig)
        }

        findViewById<View>(R.id.cardHoldPiece).setOnClickListener {
            engine.holdCurrentPiece()
        }

        // Direct touch panel gestures on the Tetris board
        boardView.gestureListener = object : TetrisBoardView.BoardGestureListener {
            override fun onMoveLeft() {
                engine.moveHorizontal(-1)
            }

            override fun onMoveRight() {
                engine.moveHorizontal(1)
            }

            override fun onRotate() {
                engine.rotateClockwise()
            }

            override fun onSoftDrop() {
                engine.softDrop()
            }

            override fun onHardDrop() {
                engine.hardDrop()
            }

            override fun onHold() {
                engine.holdCurrentPiece()
            }
        }

        // On-screen ergonomic touch buttons with press-and-hold auto-repeat
        findViewById<View>(R.id.btnLeft).setOnTouchListener(
            RepeatTouchListener { engine.moveHorizontal(-1) }
        )
        findViewById<View>(R.id.btnRight).setOnTouchListener(
            RepeatTouchListener { engine.moveHorizontal(1) }
        )
        findViewById<View>(R.id.btnDown).setOnTouchListener(
            RepeatTouchListener(initialDelayMs = 120L, repeatIntervalMs = 45L) { engine.softDrop() }
        )
        findViewById<View>(R.id.btnHardDrop).setOnClickListener {
            engine.hardDrop()
        }
        findViewById<View>(R.id.btnRotate).setOnClickListener {
            engine.rotateClockwise()
        }
    }

    private fun startLevel(config: LevelConfig) {
        resultDialog?.dismiss()
        levelConfig = config

        tvLevelTitle.text = "LV ${config.id} ${config.name}"
        tvLevelDesc.text = config.description
        tvDifficultyBadge.text = config.difficulty.displayName
        (tvDifficultyBadge.background.mutate() as? GradientDrawable)
            ?.setColor(config.difficulty.badgeColor)

        cardTimer.visibility = if (config.timeLimitSec > 0) View.VISIBLE else View.GONE
        tvCombo.text = ""

        engine = TetrisEngine(config)
        engine.listener = object : TetrisEngine.GameEventListener {
            override fun onStateChanged() {
                renderUi()
            }

            override fun onPieceMoved() {
                soundEngine.playMove()
            }

            override fun onPieceRotated() {
                soundEngine.playRotate()
            }

            override fun onPieceHeld() {
                soundEngine.playHold()
            }

            override fun onHardDrop(cellsDropped: Int) {
                soundEngine.playHardDrop()
                vibrateShort(22L)
            }

            override fun onLinesCleared(count: Int, clearedRows: List<Int>, combo: Int) {
                soundEngine.playLineClear(count)
                boardView.triggerLineClearFlash(clearedRows)
                vibrateShort(if (count >= 4) 60L else 30L)
                tvCombo.text = when {
                    count >= 4 -> "TETRIS! x$combo"
                    combo >= 2 -> "COMBO x$combo"
                    else -> "+$count 行"
                }
            }

            override fun onGarbageRaised() {
                soundEngine.playGarbageRise()
                vibrateShort(45L)
            }

            override fun onLevelClear(score: Int, stars: Int, elapsedSec: Int) {
                // Play celebratory victory fanfare (闖關成功音效)
                soundEngine.playLevelClear()
                vibratePattern(longArrayOf(0, 45, 50, 75))
                repository.recordLevelClear(config.id, score, stars)
                showLevelClearDialog(score, stars, elapsedSec)
            }

            override fun onGameOver(reason: FailReason, score: Int) {
                // Play distinct descending failure sound (闖關失敗音效)
                soundEngine.playGameOver()
                vibratePattern(longArrayOf(0, 120, 60, 180))
                showGameOverDialog(reason, score)
            }
        }

        boardView.engine = engine
        syncPauseOverlay()
        renderUi()
        lastFrameMs = SystemClock.elapsedRealtime()
    }

    private fun renderUi() {
        boardView.invalidate()
        nextPieceView.pieceType = engine.nextPiece
        holdPieceView.pieceType = engine.heldPiece

        tvLines.text = "${engine.linesCleared} / ${levelConfig.targetLines}"
        val pct = ((engine.linesCleared * 100f) / levelConfig.targetLines.coerceAtLeast(1))
            .toInt()
            .coerceIn(0, 100)
        progressLines.progress = pct
        tvScore.text = engine.score.toString()

        if (levelConfig.timeLimitSec > 0) {
            val secs = ((engine.remainingTimeMs + 999L) / 1000L).toInt().coerceAtLeast(0)
            val mm = secs / 60
            val ss = secs % 60
            tvTimer.text = String.format(Locale.US, "%02d:%02d", mm, ss)
            val timerColorRes = if (secs <= 20) R.color.accent_rose else R.color.accent_amber
            tvTimer.setTextColor(ContextCompat.getColor(this, timerColorRes))
        }
    }

    private fun togglePause() {
        when (engine.status) {
            GameStatus.PLAYING -> engine.pause()
            GameStatus.PAUSED -> engine.resume()
            else -> return
        }
        syncPauseOverlay()
    }

    private fun syncPauseOverlay() {
        val paused = engine.status == GameStatus.PAUSED
        layoutPauseOverlay.visibility = if (paused) View.VISIBLE else View.GONE
        btnPause.text = if (paused) "▶" else "❚❚"
    }

    private fun updateSoundButtonUi() {
        btnToggleSound.text = if (soundEngine.isEnabled) "🔊" else "🔇"
    }

    private fun updateTouchPadVisibility(visible: Boolean) {
        layoutTouchControls.visibility = if (visible) View.VISIBLE else View.GONE
        btnTogglePad.alpha = if (visible) 1.0f else 0.55f
    }

    private fun showLevelClearDialog(score: Int, stars: Int, elapsedSec: Int) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_result, null)
        val tvIcon: TextView = view.findViewById(R.id.tvResultIcon)
        val tvTitle: TextView = view.findViewById(R.id.tvResultTitle)
        val tvStars: TextView = view.findViewById(R.id.tvResultStars)
        val tvDetail: TextView = view.findViewById(R.id.tvResultDetail)
        val btnPrimary: TextView = view.findViewById(R.id.btnResultPrimary)
        val btnSecondary: TextView = view.findViewById(R.id.btnResultSecondary)
        val btnBack: TextView = view.findViewById(R.id.btnResultBack)

        tvIcon.text = "🏆"
        tvTitle.text = "闖關成功！"
        tvTitle.setTextColor(ContextCompat.getColor(this, R.color.accent_emerald))
        tvStars.visibility = View.VISIBLE
        tvStars.text = buildString {
            repeat(3) { idx -> append(if (idx < stars) "★" else "☆") }
        }
        tvDetail.text = "LV ${levelConfig.id} ${levelConfig.name}\n分數：$score  ｜  用時：${elapsedSec} 秒\n消除行數：${engine.linesCleared} / ${levelConfig.targetLines}"

        val nextLevel = repository.getNextLevel(levelConfig.id)
        if (nextLevel != null) {
            btnPrimary.text = "前往下一關（LV ${nextLevel.id}）"
            btnPrimary.setOnClickListener {
                resultDialog?.dismiss()
                startLevel(nextLevel)
            }
        } else {
            btnPrimary.text = "產生下一個更高難度關卡"
            btnPrimary.setOnClickListener {
                resultDialog?.dismiss()
                val generated = repository.addLevelByDifficulty(levelConfig.difficulty)
                startLevel(generated)
            }
        }

        btnSecondary.text = "再玩一次本關"
        btnSecondary.setOnClickListener {
            resultDialog?.dismiss()
            startLevel(levelConfig)
        }

        btnBack.setOnClickListener {
            resultDialog?.dismiss()
            finish()
        }

        resultDialog = AlertDialog.Builder(this)
            .setView(view)
            .setCancelable(false)
            .create()
        resultDialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
        resultDialog?.show()
    }

    private fun showGameOverDialog(reason: FailReason, score: Int) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_result, null)
        val tvIcon: TextView = view.findViewById(R.id.tvResultIcon)
        val tvTitle: TextView = view.findViewById(R.id.tvResultTitle)
        val tvStars: TextView = view.findViewById(R.id.tvResultStars)
        val tvDetail: TextView = view.findViewById(R.id.tvResultDetail)
        val btnPrimary: TextView = view.findViewById(R.id.btnResultPrimary)
        val btnSecondary: TextView = view.findViewById(R.id.btnResultSecondary)
        val btnBack: TextView = view.findViewById(R.id.btnResultBack)

        val reasonText = when (reason) {
            FailReason.TIME_UP -> "挑戰時間已到！"
            FailReason.BOARD_OVERFLOW -> "方塊已堆疊至頂部！"
            FailReason.NONE -> "闖關失敗"
        }

        tvIcon.text = "💥"
        tvTitle.text = "闖關失敗"
        tvTitle.setTextColor(ContextCompat.getColor(this, R.color.accent_rose))
        tvStars.visibility = View.GONE
        tvDetail.text = "$reasonText\n分數：$score\n消除進度：${engine.linesCleared} / ${levelConfig.targetLines} 行"

        btnPrimary.text = "重新挑戰本關"
        btnPrimary.setOnClickListener {
            resultDialog?.dismiss()
            startLevel(levelConfig)
        }

        btnSecondary.visibility = View.GONE

        btnBack.setOnClickListener {
            resultDialog?.dismiss()
            finish()
        }

        resultDialog = AlertDialog.Builder(this)
            .setView(view)
            .setCancelable(false)
            .create()
        resultDialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
        resultDialog?.show()
    }

    private fun startGameLoop() {
        if (isLoopRunning) return
        isLoopRunning = true
        lastFrameMs = SystemClock.elapsedRealtime()
        loopHandler.post(gameTickRunnable)
    }

    private fun stopGameLoop() {
        isLoopRunning = false
        loopHandler.removeCallbacks(gameTickRunnable)
    }

    private fun vibrateShort(durationMs: Long) {
        try {
            val vibrator = obtainVibrator() ?: return
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {
        }
    }

    private fun vibratePattern(timings: LongArray) {
        try {
            val vibrator = obtainVibrator() ?: return
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
        } catch (_: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    private fun obtainVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    companion object {
        const val EXTRA_LEVEL_ID = "extra_level_id"
        private const val FRAME_INTERVAL_MS = 16L
    }
}
