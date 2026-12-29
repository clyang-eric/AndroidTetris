package com.example.tetris.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import com.example.tetris.engine.TetrisEngine
import com.example.tetris.model.GameStatus
import kotlin.math.abs
import kotlin.math.min

class TetrisBoardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    interface BoardGestureListener {
        fun onMoveLeft()
        fun onMoveRight()
        fun onRotate()
        fun onSoftDrop()
        fun onHardDrop()
        fun onHold()
    }

    var engine: TetrisEngine? = null
    var gestureListener: BoardGestureListener? = null

    private val boardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0B1120")
        style = Paint.Style.FILL
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E293B")
        strokeWidth = 1.5f
        style = Paint.Style.STROKE
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#334155")
        strokeWidth = 3f
        style = Paint.Style.STROKE
    }

    private val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(75, 255, 255, 255)
        style = Paint.Style.FILL
    }

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(75, 0, 0, 0)
        style = Paint.Style.FILL
    }

    private val ghostFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val ghostStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    private val flashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        style = Paint.Style.FILL
    }

    private val garbageBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EF4444")
        style = Paint.Style.FILL
    }

    private val cellRect = RectF()
    private var cellSize = 48f
    private var boardLeft = 0f
    private var boardTop = 0f
    private var boardWidth = 0f
    private var boardHeight = 0f

    // Line-clear flash effect state
    private var flashRows: List<Int> = emptyList()
    private var flashStartMs: Long = 0L

    // Touch gesture tracking
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private var velocityTracker: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var anchorX = 0f
    private var anchorY = 0f
    private var didMoveHorizontal = false
    private var didSoftDrop = false
    private var didTriggerHold = false

    fun triggerLineClearFlash(rows: List<Int>) {
        flashRows = rows
        flashStartMs = SystemClock.elapsedRealtime()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val availW = (w - paddingLeft - paddingRight).toFloat().coerceAtLeast(1f)
        val availH = (h - paddingTop - paddingBottom).toFloat().coerceAtLeast(1f)
        cellSize = min(availW / TetrisEngine.COLS, availH / TetrisEngine.ROWS)
        boardWidth = cellSize * TetrisEngine.COLS
        boardHeight = cellSize * TetrisEngine.ROWS
        boardLeft = paddingLeft + (availW - boardWidth) / 2f
        boardTop = paddingTop + (availH - boardHeight) / 2f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Draw playfield background
        canvas.drawRect(
            boardLeft,
            boardTop,
            boardLeft + boardWidth,
            boardTop + boardHeight,
            boardBgPaint
        )

        // Draw grid lines
        for (c in 1 until TetrisEngine.COLS) {
            val x = boardLeft + c * cellSize
            canvas.drawLine(x, boardTop, x, boardTop + boardHeight, gridPaint)
        }
        for (r in 1 until TetrisEngine.ROWS) {
            val y = boardTop + r * cellSize
            canvas.drawLine(boardLeft, y, boardLeft + boardWidth, y, gridPaint)
        }

        val currentEngine = engine
        if (currentEngine != null) {
            // Draw locked board cells
            for (r in 0 until TetrisEngine.ROWS) {
                for (c in 0 until TetrisEngine.COLS) {
                    val color = currentEngine.board[r][c]
                    if (color != 0) {
                        drawBlock(canvas, r, c, color)
                    }
                }
            }

            // Draw ghost landing preview
            val ghost = currentEngine.getGhostPiece()
            if (ghost != null && currentEngine.status == GameStatus.PLAYING) {
                for (cell in ghost.occupiedCells()) {
                    if (cell.row in 0 until TetrisEngine.ROWS && cell.col in 0 until TetrisEngine.COLS) {
                        drawGhostBlock(canvas, cell.row, cell.col, ghost.type.color)
                    }
                }
            }

            // Draw active falling piece
            val active = currentEngine.activePiece
            if (active != null) {
                for (cell in active.occupiedCells()) {
                    if (cell.row in 0 until TetrisEngine.ROWS && cell.col in 0 until TetrisEngine.COLS) {
                        drawBlock(canvas, cell.row, cell.col, active.type.color)
                    }
                }
            }

            // Draw rising garbage warning progress bar along bottom edge
            if (currentEngine.level.garbageIntervalSec > 0 && currentEngine.garbageProgressFraction > 0f) {
                val barHeight = (cellSize * 0.16f).coerceAtLeast(5f)
                val barWidth = boardWidth * currentEngine.garbageProgressFraction
                canvas.drawRect(
                    boardLeft,
                    boardTop + boardHeight - barHeight,
                    boardLeft + barWidth,
                    boardTop + boardHeight,
                    garbageBarPaint
                )
            }
        }

        // Draw line-clear flash animation
        if (flashRows.isNotEmpty()) {
            val age = SystemClock.elapsedRealtime() - flashStartMs
            if (age < FLASH_DURATION_MS) {
                val alpha = ((1f - age.toFloat() / FLASH_DURATION_MS) * 190).toInt().coerceIn(0, 255)
                flashPaint.alpha = alpha
                for (row in flashRows) {
                    val top = boardTop + row * cellSize
                    canvas.drawRect(boardLeft, top, boardLeft + boardWidth, top + cellSize, flashPaint)
                }
                postInvalidateOnAnimation()
            } else {
                flashRows = emptyList()
            }
        }

        // Outer playfield border
        canvas.drawRect(
            boardLeft,
            boardTop,
            boardLeft + boardWidth,
            boardTop + boardHeight,
            borderPaint
        )
    }

    private fun drawBlock(canvas: Canvas, row: Int, col: Int, color: Int) {
        val pad = cellSize * 0.06f
        val left = boardLeft + col * cellSize + pad
        val top = boardTop + row * cellSize + pad
        val right = boardLeft + (col + 1) * cellSize - pad
        val bottom = boardTop + (row + 1) * cellSize - pad
        val radius = cellSize * 0.16f

        blockPaint.color = color
        cellRect.set(left, top, right, bottom)
        canvas.drawRoundRect(cellRect, radius, radius, blockPaint)

        // Top specular highlight bevel
        val bevel = cellSize * 0.16f
        cellRect.set(left + 2f, top + 2f, right - 2f, top + bevel)
        canvas.drawRoundRect(cellRect, radius * 0.5f, radius * 0.5f, highlightPaint)

        // Bottom subtle shadow bevel
        cellRect.set(left + 2f, bottom - bevel, right - 2f, bottom - 2f)
        canvas.drawRoundRect(cellRect, radius * 0.5f, radius * 0.5f, shadowPaint)
    }

    private fun drawGhostBlock(canvas: Canvas, row: Int, col: Int, color: Int) {
        val pad = cellSize * 0.1f
        val left = boardLeft + col * cellSize + pad
        val top = boardTop + row * cellSize + pad
        val right = boardLeft + (col + 1) * cellSize - pad
        val bottom = boardTop + (row + 1) * cellSize - pad
        val radius = cellSize * 0.14f

        ghostFillPaint.color = Color.argb(42, Color.red(color), Color.green(color), Color.blue(color))
        ghostStrokePaint.color = Color.argb(150, Color.red(color), Color.green(color), Color.blue(color))

        cellRect.set(left, top, right, bottom)
        canvas.drawRoundRect(cellRect, radius, radius, ghostFillPaint)
        canvas.drawRoundRect(cellRect, radius, radius, ghostStrokePaint)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val listener = gestureListener ?: return super.onTouchEvent(event)
        val currentEngine = engine
        if (currentEngine == null || currentEngine.status != GameStatus.PLAYING) {
            return false
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                velocityTracker?.recycle()
                velocityTracker = VelocityTracker.obtain().also { it.addMovement(event) }
                downX = event.x
                downY = event.y
                anchorX = event.x
                anchorY = event.y
                downTime = SystemClock.elapsedRealtime()
                didMoveHorizontal = false
                didSoftDrop = false
                didTriggerHold = false
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                velocityTracker?.addMovement(event)

                val stepX = (cellSize * 0.85f).coerceAtLeast(24f)
                val stepY = (cellSize * 0.82f).coerceAtLeast(24f)

                val dxFromAnchor = event.x - anchorX
                if (abs(dxFromAnchor) >= stepX) {
                    val steps = (dxFromAnchor / stepX).toInt()
                    if (steps > 0) {
                        repeat(steps) { listener.onMoveRight() }
                    } else if (steps < 0) {
                        repeat(-steps) { listener.onMoveLeft() }
                    }
                    anchorX += steps * stepX
                    didMoveHorizontal = true
                }

                val dyFromAnchor = event.y - anchorY
                val totalDx = event.x - downX
                val totalDy = event.y - downY

                // Swipe up to hold current piece
                if (!didTriggerHold && !didSoftDrop && totalDy < -(cellSize * 1.8f) && abs(totalDy) > abs(totalDx) * 1.3f) {
                    didTriggerHold = true
                    listener.onHold()
                } else if (dyFromAnchor >= stepY && abs(dyFromAnchor) > abs(dxFromAnchor) * 0.8f) {
                    val dropSteps = (dyFromAnchor / stepY).toInt()
                    repeat(dropSteps) { listener.onSoftDrop() }
                    anchorY += dropSteps * stepY
                    didSoftDrop = true
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                velocityTracker?.let { tracker ->
                    tracker.addMovement(event)
                    tracker.computeCurrentVelocity(1000)
                    val vy = tracker.yVelocity
                    val vx = tracker.xVelocity
                    val totalDx = event.x - downX
                    val totalDy = event.y - downY
                    val duration = SystemClock.elapsedRealtime() - downTime

                    val isFastFlickDown = vy > HARD_DROP_VELOCITY_PX_PER_SEC &&
                        abs(vy) > abs(vx) * 1.5f &&
                        totalDy > cellSize * 0.9f &&
                        !didTriggerHold

                    val isTap = !didMoveHorizontal &&
                        !didSoftDrop &&
                        !didTriggerHold &&
                        abs(totalDx) <= touchSlop &&
                        abs(totalDy) <= touchSlop &&
                        duration < 280L

                    if (isFastFlickDown) {
                        listener.onHardDrop()
                    } else if (isTap) {
                        listener.onRotate()
                        performClick()
                    }
                    tracker.recycle()
                }
                velocityTracker = null
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                velocityTracker?.recycle()
                velocityTracker = null
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    companion object {
        private const val FLASH_DURATION_MS = 260L
        private const val HARD_DROP_VELOCITY_PX_PER_SEC = 1450f
    }
}
