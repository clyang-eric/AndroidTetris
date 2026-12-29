package com.example.tetris.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.example.tetris.model.TetrominoType
import kotlin.math.min

class MiniPieceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var pieceType: TetrominoType? = null
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(70, 255, 255, 255)
        style = Paint.Style.FILL
    }

    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val type = pieceType ?: return
        val cells = type.cells(0)
        if (cells.isEmpty()) return

        val minRow = cells.minOf { it.row }
        val maxRow = cells.maxOf { it.row }
        val minCol = cells.minOf { it.col }
        val maxCol = cells.maxOf { it.col }

        val spanRows = (maxRow - minRow + 1).coerceAtLeast(1)
        val spanCols = (maxCol - minCol + 1).coerceAtLeast(1)

        val cellSize = min(width.toFloat() / 4.2f, height.toFloat() / 3.4f)
        val totalW = spanCols * cellSize
        val totalH = spanRows * cellSize
        val startX = (width - totalW) / 2f
        val startY = (height - totalH) / 2f

        fillPaint.color = type.color
        val pad = cellSize * 0.08f
        val radius = cellSize * 0.18f

        for (cell in cells) {
            val left = startX + (cell.col - minCol) * cellSize + pad
            val top = startY + (cell.row - minRow) * cellSize + pad
            val right = left + cellSize - pad * 2f
            val bottom = top + cellSize - pad * 2f

            rect.set(left, top, right, bottom)
            canvas.drawRoundRect(rect, radius, radius, fillPaint)

            rect.set(left + 1.5f, top + 1.5f, right - 1.5f, top + cellSize * 0.22f)
            canvas.drawRoundRect(rect, radius * 0.5f, radius * 0.5f, highlightPaint)
        }
    }
}
