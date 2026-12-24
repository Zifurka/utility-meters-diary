package ru.zifurka.metersdiary.ui.components

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import ru.zifurka.metersdiary.R

/** Строка для RecyclerView-экрана «Все данные». */
data class DatabaseRow(
    val key: String,
    val entityType: DbEntityType,
    val entityId: Any,
    val title: String,
    val subtitle: String,
    val badge: String? = null,
)

enum class DbEntityType {
    METERS,
    READINGS,
    TARIFFS,
    BILLS,
}

/** Цвета, которые Compose-тема передаёт в RecyclerView-адаптер. */
data class RecordPalette(
    val title: Int,
    val subtitle: Int,
    val accent: Int,
    val badgeContainer: Int,
    val badgeContent: Int,
    val divider: Int,
)

/**
 * Адаптер RecyclerView для просмотра записей всех четырёх таблиц.
 * Отображение, переход к редактированию и удаление работают для каждой сущности.
 */
class DatabaseRecordAdapter(
    private val onClick: (DatabaseRow) -> Unit,
    private val onDelete: (DatabaseRow) -> Unit,
    private var palette: RecordPalette,
) : RecyclerView.Adapter<DatabaseRecordAdapter.RowViewHolder>() {

    private var items: List<DatabaseRow> = emptyList()

    fun submitList(newItems: List<DatabaseRow>) {
        if (newItems == items) return
        items = newItems
        @Suppress("NotifyDataSetChanged")
        notifyDataSetChanged()
    }

    fun updatePalette(newPalette: RecordPalette) {
        if (palette == newPalette) return
        palette = newPalette
        @Suppress("NotifyDataSetChanged")
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_database_record, parent, false)
        return RowViewHolder(view)
    }

    override fun onBindViewHolder(holder: RowViewHolder, position: Int) {
        holder.bind(items[position], palette)
    }

    inner class RowViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.db_title)
        private val subtitle: TextView = itemView.findViewById(R.id.db_subtitle)
        private val badge: TextView = itemView.findViewById(R.id.db_badge)
        private val deleteButton: ImageButton = itemView.findViewById(R.id.db_delete)
        private val density = itemView.resources.displayMetrics.density

        fun bind(row: DatabaseRow, palette: RecordPalette) {
            title.text = row.title
            title.setTextColor(palette.title)
            subtitle.text = row.subtitle
            subtitle.setTextColor(palette.subtitle)
            deleteButton.setColorFilter(palette.subtitle)

            if (row.badge.isNullOrBlank()) {
                badge.visibility = View.GONE
            } else {
                badge.visibility = View.VISIBLE
                badge.text = row.badge
                badge.setTextColor(palette.badgeContent)
                badge.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 14f * density
                    setColor(palette.badgeContainer)
                }
                val padH = (8 * density).toInt()
                val padV = (3 * density).toInt()
                badge.setPadding(padH, padV, padH, padV)
            }

            itemView.setOnClickListener { onClick(row) }
            deleteButton.setOnClickListener { onDelete(row) }
            itemView.contentDescription = "${row.title}. ${row.subtitle}"
        }
    }
}

/** Простой разделитель-линия заданной толщины и цвета для RecyclerView. */
class HorizontalLineDecoration(
    private val color: Int,
    private val thicknessPx: Int,
    private val startPaddingPx: Int = 0,
) : RecyclerView.ItemDecoration() {
    override fun getItemOffsets(
        outRect: android.graphics.Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State,
    ) {
        // Отступы не нужны: линия рисуется поверх нижней границы элемента.
    }

    override fun onDrawOver(
        canvas: android.graphics.Canvas,
        parent: RecyclerView,
        state: RecyclerView.State,
    ) {
        val paint = android.graphics.Paint().apply {
            this.color = this@HorizontalLineDecoration.color
            strokeWidth = thicknessPx.toFloat()
        }
        val bottom = parent.height - parent.paddingBottom
        for (index in 0 until parent.childCount - 1) {
            val child = parent.getChildAt(index)
            if (child == null) continue
            val params = child.layoutParams as? RecyclerView.LayoutParams ?: continue
            if (params.bindingAdapterPosition == RecyclerView.NO_POSITION) continue
            val y = (child.bottom + params.bottomMargin).toFloat()
            canvas.drawLine(
                (parent.left + startPaddingPx).toFloat(),
                y,
                (parent.right - parent.paddingRight).toFloat(),
                y + 1f,
                paint,
            )
            if (y > bottom) break
        }
    }
}
