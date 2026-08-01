package com.example.roomies.ui.admin.room

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roomies.R
import com.example.roomies.data.model.Room
import com.example.roomies.data.model.StudentProfile
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentRoomDetailBinding
import com.example.roomies.ui.admin.student.StudentAdapter
import kotlinx.coroutines.launch

class RoomDetailFragment : Fragment() {

    private var _binding: FragmentRoomDetailBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private lateinit var adapter: StudentAdapter

    private lateinit var room: Room

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoomDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Read room arguments
        room = arguments?.getSerializable("room_details") as? Room
            ?: Room()

        // Bind basic stats
        bindRoomDetails()

        // Setup RecyclerView for roommates
        adapter = StudentAdapter { student ->
            val bundle = Bundle().apply {
                putSerializable("student_profile", student)
            }
            findNavController().navigate(R.id.action_roomList_to_detail, bundle) // standard student detail link
        }
        binding.rvRoommates.layoutManager = LinearLayoutManager(context)
        binding.rvRoommates.adapter = adapter

        loadRoommates()
    }

    private fun bindRoomDetails() {
        binding.tvRoomNumber.text = "Room ${room.roomNumber}"
        binding.tvRoomBlockFloor.text = "Block: ${room.block} | Floor: ${room.floor} Floor"
        binding.tvRoomBeds.text = "Capacity: ${room.capacity} beds | Occupancy: ${room.currentOccupancy} (${room.availableBeds} beds free)"
        binding.tvRoomStatus.text = "Status: ${room.status}"
        binding.tvFacilities.text = if (room.facilities.isNotEmpty()) {
            room.facilities.joinToString(", ")
        } else {
            "No facilities listed."
        }
    }

    private fun loadRoommates() {
        lifecycleScope.launch {
            try {
                val list = repository.getAllStudentProfiles()
                val roommates = list.filter { it.roomNumber == room.roomNumber }
                adapter.updateList(roommates)
            } catch (e: Exception) {
                Toast.makeText(context, "Error loading roommates: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
