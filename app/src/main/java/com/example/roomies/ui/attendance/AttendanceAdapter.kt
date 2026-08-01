package com.example.roomies.ui.attendance

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roomies.data.model.StudentProfile
import com.example.roomies.databinding.ItemAttendanceBinding

class AttendanceAdapter(
    private var list: List<StudentProfile> = emptyList()
) : RecyclerView.Adapter<AttendanceAdapter.ViewHolder>() {

    // Store marked status (Present = true, Absent = false)
    private val attendanceStates = mutableMapOf<String, Boolean>()

    fun updateList(newList: List<StudentProfile>) {
        list = newList
        // Default all to Present
        newList.forEach {
            if (!attendanceStates.containsKey(it.email)) {
                attendanceStates[it.email] = true
            }
        }
        notifyDataSetChanged()
    }

    fun getMarkedAttendance(): Map<String, Boolean> = attendanceStates

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAttendanceBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(list[position])
    }

    override fun getItemCount(): Int = list.size

    inner class ViewHolder(private val binding: ItemAttendanceBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: StudentProfile) {
            binding.tvStudentName.text = item.email.substringBefore("@").replaceFirstChar { it.uppercase() }
            binding.tvRollNo.text = "Roll No: ${item.rollNo} | Room: ${item.roomNumber.ifEmpty { "N/A" }}"

            // Bind State
            val isPresent = attendanceStates[item.email] ?: true
            if (isPresent) {
                binding.rbPresent.isChecked = true
            } else {
                binding.rbAbsent.isChecked = true
            }

            binding.rgStatus.setOnCheckedChangeListener { _, checkedId ->
                when (checkedId) {
                    binding.rbPresent.id -> attendanceStates[item.email] = true
                    binding.rbAbsent.id -> attendanceStates[item.email] = false
                }
            }
        }
    }
}
