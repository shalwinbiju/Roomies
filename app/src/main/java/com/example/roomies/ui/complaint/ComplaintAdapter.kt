package com.example.roomies.ui.complaint

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roomies.data.model.Complaint
import com.example.roomies.databinding.ItemComplaintBinding
import java.text.SimpleDateFormat
import java.util.*

class ComplaintAdapter(
    private var list: List<Complaint> = emptyList(),
    private val onItemClick: (Complaint) -> Unit
) : RecyclerView.Adapter<ComplaintAdapter.ViewHolder>() {

    fun updateList(newList: List<Complaint>) {
        list = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemComplaintBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(list[position])
    }

    override fun getItemCount(): Int = list.size

    inner class ViewHolder(private val binding: ItemComplaintBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Complaint) {
            binding.tvComplaintTitle.text = item.title
            binding.tvComplaintCategory.text = item.category
            binding.tvComplaintStatus.text = item.status
            binding.tvComplaintStudent.text = "By: ${item.studentName.ifEmpty { item.studentId.substringBefore("@") }}"
            
            val formattedDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(item.timestamp))
            binding.tvComplaintDate.text = formattedDate

            // Background status colors
            val colorRes = when (item.status) {
                "Pending" -> android.R.color.holo_orange_light
                "Assigned" -> android.R.color.holo_blue_light
                "In Progress" -> android.R.color.holo_blue_dark
                "Resolved" -> android.R.color.holo_green_dark
                else -> android.R.color.darker_gray // Closed
            }
            binding.tvComplaintStatus.setBackgroundResource(colorRes)

            binding.root.setOnClickListener {
                onItemClick(item)
            }
        }
    }
}
