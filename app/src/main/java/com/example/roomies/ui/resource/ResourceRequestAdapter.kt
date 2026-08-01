package com.example.roomies.ui.resource

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roomies.data.model.ResourceRequest
import com.example.roomies.databinding.ItemResourceRequestBinding
import java.text.SimpleDateFormat
import java.util.*

class ResourceRequestAdapter(
    private var requests: List<ResourceRequest> = emptyList(),
    private val isAdmin: Boolean,
    private val onApprove: (ResourceRequest) -> Unit,
    private val onReject: (ResourceRequest) -> Unit,
    private val onReturn: (ResourceRequest) -> Unit
) : RecyclerView.Adapter<ResourceRequestAdapter.ViewHolder>() {

    fun updateList(newList: List<ResourceRequest>) {
        requests = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemResourceRequestBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(requests[position])
    }

    override fun getItemCount(): Int = requests.size

    inner class ViewHolder(private val binding: ItemResourceRequestBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ResourceRequest) {
            binding.tvStudentName.text = "Student: ${item.studentName.ifEmpty { item.studentId.substringBefore("@") }}"
            binding.tvResourceDetails.text = "Resource: ${item.resourceName}"
            binding.tvRequestStatus.text = item.status

            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(item.requestDate))
            binding.tvRollRoomDate.text = "Roll: ${item.rollNo} | Room: ${item.roomNumber.ifEmpty { "N/A" }} | Date: $dateStr"

            // Status colors
            val colorRes = when (item.status) {
                "Pending" -> android.R.color.holo_orange_light
                "Approved" -> android.R.color.holo_green_dark
                "Rejected" -> android.R.color.holo_red_dark
                else -> android.R.color.darker_gray // Returned
            }
            binding.tvRequestStatus.setBackgroundResource(colorRes)

            // Dynamic Action Button management
            if (isAdmin) {
                binding.layoutActions.visibility = View.VISIBLE
                when (item.status) {
                    "Pending" -> {
                        binding.btnApprove.visibility = View.VISIBLE
                        binding.btnReject.visibility = View.VISIBLE
                        binding.btnReturn.visibility = View.GONE
                        
                        binding.btnApprove.setOnClickListener { onApprove(item) }
                        binding.btnReject.setOnClickListener { onReject(item) }
                    }
                    "Approved" -> {
                        binding.btnApprove.visibility = View.GONE
                        binding.btnReject.visibility = View.GONE
                        binding.btnReturn.visibility = View.VISIBLE
                        
                        binding.btnReturn.setOnClickListener { onReturn(item) }
                    }
                    else -> {
                        binding.layoutActions.visibility = View.GONE
                    }
                }
            } else {
                binding.layoutActions.visibility = View.GONE
            }
        }
    }
}
