package com.example.roomies.ui.resource

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roomies.data.model.Resource
import com.example.roomies.databinding.ItemResourceBinding

class ResourceAssetAdapter(
    private var resources: List<Resource> = emptyList(),
    private val isAdmin: Boolean,
    private val onRequestClick: (Resource) -> Unit
) : RecyclerView.Adapter<ResourceAssetAdapter.ViewHolder>() {

    fun updateList(newList: List<Resource>) {
        resources = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemResourceBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(resources[position])
    }

    override fun getItemCount(): Int = resources.size

    inner class ViewHolder(private val binding: ItemResourceBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Resource) {
            binding.tvResourceName.text = item.name
            binding.tvResourceDescription.text = item.description
            binding.tvResourceQuantity.text = "Available: ${item.availableQuantity} / Total: ${item.totalQuantity}"

            // Hide/Show request actions
            if (isAdmin) {
                binding.btnAction.visibility = View.GONE
            } else {
                binding.btnAction.visibility = View.VISIBLE
                binding.btnAction.isEnabled = item.availableQuantity > 0
                binding.btnAction.text = if (item.availableQuantity > 0) "Request" else "Out of Stock"
                
                binding.btnAction.setOnClickListener {
                    onRequestClick(item)
                }
            }
        }
    }
}
