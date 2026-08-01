package com.example.roomies.ui.attendance

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roomies.data.model.Attendance
import com.example.roomies.databinding.ItemAttendanceHistoryBinding

class AttendanceHistoryAdapter(
    private var logs: List<Attendance> = emptyList()
) : RecyclerView.Adapter<AttendanceHistoryAdapter.ViewHolder>() {

    fun updateLogs(newLogs: List<Attendance>) {
        logs = newLogs
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAttendanceHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(logs[position])
    }

    override fun getItemCount(): Int = logs.size

    inner class ViewHolder(private val binding: ItemAttendanceHistoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Attendance) {
            binding.tvDate.text = item.date
            if (item.present) {
                binding.tvStatus.text = "Present"
                binding.tvStatus.setBackgroundResource(android.R.color.holo_green_dark)
            } else {
                binding.tvStatus.text = "Absent"
                binding.tvStatus.setBackgroundResource(android.R.color.holo_red_dark)
            }
        }
    }
}
