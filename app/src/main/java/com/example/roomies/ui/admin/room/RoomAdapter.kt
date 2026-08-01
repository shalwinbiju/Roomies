package com.example.roomies.ui.admin.room

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roomies.data.model.Room
import com.example.roomies.databinding.ItemRoomBinding
import com.example.roomies.R

class RoomAdapter(
    private var rooms: List<Room> = emptyList(),
    private val onItemClick: (Room) -> Unit
) : RecyclerView.Adapter<RoomAdapter.ViewHolder>() {

    fun updateRooms(newRooms: List<Room>) {
        rooms = newRooms
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRoomBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(rooms[position])
    }

    override fun getItemCount(): Int = rooms.size

    inner class ViewHolder(private val binding: ItemRoomBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Room) {
            binding.tvRoomNumber.text = "Room ${item.roomNumber}"
            binding.tvRoomBlock.text = "Block: ${item.block} | Floor: ${item.floor}"
            binding.tvRoomStatus.text = item.status
            
            // Set badge colors based on status
            val statusColor = when (item.status) {
                "Available" -> android.R.color.holo_green_dark
                "Full" -> android.R.color.holo_red_dark
                else -> android.R.color.holo_orange_dark // Maintenance
            }
            binding.tvRoomStatus.setBackgroundResource(statusColor)

            binding.progressOccupancy.max = item.capacity
            binding.progressOccupancy.progress = item.currentOccupancy
            binding.tvRoomOccupancyText.text = "${item.currentOccupancy}/${item.capacity} beds"

            binding.root.setOnClickListener {
                onItemClick(item)
            }
        }
    }
}
