package com.example.tetris.ui

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.tetris.R
import com.example.tetris.level.LevelRepository
import com.example.tetris.model.LevelConfig

class LevelAdapter(
    private val repository: LevelRepository,
    private val onLevelClick: (LevelConfig) -> Unit,
    private val onCustomLevelLongClick: (LevelConfig) -> Unit
) : RecyclerView.Adapter<LevelAdapter.LevelViewHolder>() {

    private val items = mutableListOf<LevelConfig>()

    fun submitList(newItems: List<LevelConfig>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LevelViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_level_card, parent, false)
        return LevelViewHolder(view)
    }

    override fun onBindViewHolder(holder: LevelViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class LevelViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvLevelNumber: TextView = itemView.findViewById(R.id.tvLevelNumber)
        private val tvBadge: TextView = itemView.findViewById(R.id.tvBadge)
        private val tvLevelName: TextView = itemView.findViewById(R.id.tvLevelName)
        private val tvLevelTags: TextView = itemView.findViewById(R.id.tvLevelTags)
        private val tvStars: TextView = itemView.findViewById(R.id.tvStars)
        private val tvLockOrScore: TextView = itemView.findViewById(R.id.tvLockOrScore)

        fun bind(level: LevelConfig) {
            val unlocked = repository.isLevelUnlocked(level)
            val stars = repository.getStars(level.id)
            val bestScore = repository.getBestScore(level.id)

            tvLevelNumber.text = if (level.isCustom) "LV ${level.id} ★自訂" else "LV ${level.id}"
            tvLevelName.text = level.name
            tvLevelTags.text = level.summaryTags()

            tvBadge.text = level.difficulty.displayName
            val badgeDrawable = (tvBadge.background.mutate() as? GradientDrawable)
            badgeDrawable?.setColor(level.difficulty.badgeColor)

            tvStars.text = buildString {
                repeat(3) { idx ->
                    append(if (idx < stars) "★" else "☆")
                }
            }

            if (!unlocked) {
                itemView.alpha = 0.50f
                tvLockOrScore.text = "🔒 未解鎖"
            } else {
                itemView.alpha = 1.0f
                tvLockOrScore.text = if (bestScore > 0) "最高 $bestScore" else "開始挑戰"
            }

            itemView.setOnClickListener {
                onLevelClick(level)
            }

            itemView.setOnLongClickListener {
                if (level.isCustom) {
                    onCustomLevelLongClick(level)
                    true
                } else {
                    false
                }
            }
        }
    }
}
