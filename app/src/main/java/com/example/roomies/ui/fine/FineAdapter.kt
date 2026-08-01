package com.example.roomies.ui.fine

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roomies.data.model.Fine
import com.example.roomies.databinding.ItemFineBinding

class FineAdapter(
    private var list: List<Fine> = emptyList(),
    private val isAdmin: Boolean,
    private val onMarkPaid: (Fine) -> Unit
) : RecyclerView.Adapter<FineAdapter.ViewHolder>() {

    fun updateList(newList: List<Fine>) {
        list = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemFineBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(list[position])
    }

    override fun getItemCount(): Int = list.size

    inner class ViewHolder(private val binding: ItemFineBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Fine) {
            binding.tvFineType.text = item.type
            binding.tvFineAmount.text = "₹${"%.2f".format(item.amount)}"
            binding.tvFineDescription.text = item.description
            binding.tvFineStudent.text = "Student: ${item.studentName.ifEmpty { item.studentId.substringBefore("@") }}"
            binding.tvFineStatus.text = item.status

            if (item.status == "Paid") {
                binding.tvFineStatus.setBackgroundResource(android.R.color.holo_green_dark)
                binding.tvFineStatus.setTextColor(binding.root.context.resources.getColor(android.R.color.white, null))
            } else {
                binding.tvFineStatus.setBackgroundResource(android.R.color.holo_red_dark)
                binding.tvFineStatus.setTextColor(binding.root.context.resources.getColor(android.R.color.white, null))
            }

            // Click listener for Admin to mark fine as Paid
            if (isAdmin && item.status == "Unpaid") {
                binding.root.setOnClickListener {
                    onMarkPaid(item)
                }
            } else {
                binding.root.setOnClickListener(null)
            }
        }
    }
}
