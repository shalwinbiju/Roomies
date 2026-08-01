package com.example.roomies.ui.announcement

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roomies.data.model.Announcement
import com.example.roomies.databinding.ItemAnnouncementBinding

class AnnouncementAdapter(
    private var list: List<Announcement> = emptyList(),
    private val isAdmin: Boolean,
    private val onDelete: (Announcement) -> Unit
) : RecyclerView.Adapter<AnnouncementAdapter.ViewHolder>() {

    fun updateList(newList: List<Announcement>) {
        list = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAnnouncementBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(list[position])
    }

    override fun getItemCount(): Int = list.size

    inner class ViewHolder(private val binding: ItemAnnouncementBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Announcement) {
            binding.tvAnnouncementTitle.text = item.title
            binding.tvAnnouncementContent.text = item.content
            binding.tvAnnouncementAuthor.text = "By: ${item.authorName}"

            // Formatting relative time
            val relativeTime = DateUtils.getRelativeTimeSpanString(
                item.timestamp,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS
            )
            binding.tvAnnouncementDate.text = relativeTime

            // Toggle delete button visibility based on role
            if (isAdmin) {
                binding.btnDeleteAnnouncement.visibility = View.VISIBLE
                binding.btnDeleteAnnouncement.setOnClickListener {
                    onDelete(item)
                }
            } else {
                binding.btnDeleteAnnouncement.visibility = View.GONE
            }
        }
    }
}
