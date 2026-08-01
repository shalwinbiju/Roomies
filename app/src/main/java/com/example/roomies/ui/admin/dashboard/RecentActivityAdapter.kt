package com.example.roomies.ui.admin.dashboard

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roomies.databinding.ItemRecentActivityBinding

class RecentActivityAdapter(private var items: List<ActivityItem> = emptyList()) :
    RecyclerView.Adapter<RecentActivityAdapter.ViewHolder>() {

    fun updateData(newItems: List<ActivityItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRecentActivityBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(private val binding: ItemRecentActivityBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ActivityItem) {
            binding.tvActivityTitle.text = item.title
            binding.tvActivitySubtitle.text = item.subtitle
            
            // Relative time (e.g. 5m ago, 2h ago)
            val relativeTime = DateUtils.getRelativeTimeSpanString(
                item.timestamp,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS
            )
            binding.tvActivityTime.text = relativeTime

            // Dynamic icons based on item type
            val iconRes = when (item.type) {
                "complaint" -> android.R.drawable.ic_dialog_alert
                "fine" -> android.R.drawable.ic_delete
                else -> android.R.drawable.ic_input_add
            }
            binding.imgActivityIcon.setImageResource(iconRes)
        }
    }
}
