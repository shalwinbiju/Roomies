package com.example.roomies.ui.admin.student

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roomies.data.model.StudentProfile
import com.example.roomies.databinding.ItemStudentBinding

class StudentAdapter(
    private var list: List<StudentProfile> = emptyList(),
    private val onDetailClick: (StudentProfile) -> Unit
) : RecyclerView.Adapter<StudentAdapter.ViewHolder>() {

    fun updateList(newList: List<StudentProfile>) {
        list = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemStudentBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(list[position])
    }

    override fun getItemCount(): Int = list.size

    inner class ViewHolder(private val binding: ItemStudentBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: StudentProfile) {
            binding.tvStudentName.text = item.email.substringBefore("@").replaceFirstChar { it.uppercase() }
            binding.tvStudentRollDept.text = "Roll: ${item.rollNo} | ${item.department}"
            binding.tvStudentRoom.text = if (item.roomNumber.isNotEmpty()) {
                "Room: ${item.roomNumber}"
            } else {
                "Room: Unassigned"
            }

            binding.btnDetails.setOnClickListener {
                onDetailClick(item)
            }
        }
    }
}
