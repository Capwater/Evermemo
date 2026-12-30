package com.evermemo.local

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView

class MemoAdapter(
    private val onClick: (Memo) -> Unit,
    private val onLongClick: (Memo) -> Unit
) : RecyclerView.Adapter<MemoAdapter.ViewHolder>() {

    private var items: List<Memo> = emptyList()

    init {
        setHasStableIds(true)
    }

    fun submitList(newItems: List<Memo>) {
        val oldItems = items
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldItems.size
            override fun getNewListSize(): Int = newItems.size

            override fun areItemsTheSame(oldPos: Int, newPos: Int): Boolean =
                oldItems[oldPos].id == newItems[newPos].id

            override fun areContentsTheSame(oldPos: Int, newPos: Int): Boolean =
                oldItems[oldPos] == newItems[newPos]
        })
        items = newItems
        diff.dispatchUpdatesTo(this)
    }

    override fun getItemId(position: Int): Long = items[position].id

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_memo, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val memo = items[position]
        holder.bind(memo, onClick, onLongClick)
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val textContent: TextView = itemView.findViewById(R.id.text_content)
        private val textTime: TextView = itemView.findViewById(R.id.text_time)
        private val bulletColor: Int = itemView.context.getColor(R.color.bullet_dot)

        fun bind(memo: Memo, onClick: (Memo) -> Unit, onLongClick: (Memo) -> Unit) {
            textContent.text = BulletEditText.styleBullets(memo.content.trimEnd(), bulletColor)
            textTime.text = MemoTimeFormatter.format(memo.updatedAt)
            itemView.setOnClickListener { onClick(memo) }
            itemView.setOnLongClickListener {
                onLongClick(memo)
                true
            }
        }
    }
}
