package com.example.roomies.ui.admin.room

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roomies.R
import com.example.roomies.data.model.Room
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentRoomListBinding
import kotlinx.coroutines.launch

class RoomListFragment : Fragment() {

    private var _binding: FragmentRoomListBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private lateinit var adapter: RoomAdapter

    private var allRooms: List<Room> = emptyList()
    private var filteredRooms: List<Room> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoomListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Set up recycler view
        adapter = RoomAdapter { room ->
            val bundle = Bundle().apply {
                putSerializable("room_details", room)
            }
            findNavController().navigate(R.id.action_roomList_to_detail, bundle)
        }
        binding.rvRooms.layoutManager = LinearLayoutManager(context)
        binding.rvRooms.adapter = adapter

        // Setup Spinners
        setupFilters()

        // FAB Clicks
        binding.fabAllocate.setOnClickListener {
            findNavController().navigate(R.id.action_roomList_to_allocate)
        }

        binding.fabAddRoom.setOnClickListener {
            showAddRoomDialog()
        }

        // Swipe Refresh
        binding.swipeRefresh.setOnRefreshListener {
            loadRooms()
        }

        loadRooms()
    }

    private fun setupFilters() {
        val blocks = listOf("All Blocks", "Block A", "Block B", "Block C")
        val statuses = listOf("All Statuses", "Available", "Full", "Maintenance")

        context?.let { ctx ->
            binding.spinnerBlockFilter.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, blocks)
            binding.spinnerStatusFilter.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, statuses)
        }

        val listener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.spinnerBlockFilter.onItemSelectedListener = listener
        binding.spinnerStatusFilter.onItemSelectedListener = listener
    }

    private fun loadRooms() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                allRooms = repository.getRooms()
                // Auto seed rooms if Firestore is empty
                if (allRooms.isEmpty()) {
                    seedDefaultRooms()
                } else {
                    applyFilters()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error loading rooms: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.swipeRefresh.isRefreshing = false
            }
        }
    }

    private suspend fun seedDefaultRooms() {
        val seedList = listOf(
            Room(roomNumber = "A101", block = "Block A", floor = 1, capacity = 4, status = "Available", facilities = listOf("Wi-Fi", "Fan")),
            Room(roomNumber = "A102", block = "Block A", floor = 1, capacity = 4, status = "Available", facilities = listOf("Wi-Fi", "Fan")),
            Room(roomNumber = "B201", block = "Block B", floor = 2, capacity = 2, status = "Available", facilities = listOf("Wi-Fi", "AC", "Attached Bath")),
            Room(roomNumber = "B202", block = "Block B", floor = 2, capacity = 2, status = "Available", facilities = listOf("Wi-Fi", "AC", "Attached Bath")),
            Room(roomNumber = "C301", block = "Block C", floor = 3, capacity = 1, status = "Available", facilities = listOf("Wi-Fi", "AC", "Attached Bath", "Balcony"))
        )
        seedList.forEach { repository.saveRoom(it) }
        allRooms = repository.getRooms()
        applyFilters()
    }

    private fun applyFilters() {
        val selectedBlock = binding.spinnerBlockFilter.selectedItem?.toString() ?: "All Blocks"
        val selectedStatus = binding.spinnerStatusFilter.selectedItem?.toString() ?: "All Statuses"

        filteredRooms = allRooms.filter { room ->
            val matchesBlock = selectedBlock == "All Blocks" || room.block == selectedBlock
            val matchesStatus = selectedStatus == "All Statuses" || room.status == selectedStatus
            matchesBlock && matchesStatus
        }

        if (filteredRooms.isEmpty()) {
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.rvRooms.visibility = View.GONE
        } else {
            binding.layoutEmpty.visibility = View.GONE
            binding.rvRooms.visibility = View.VISIBLE
            adapter.updateRooms(filteredRooms)
        }
    }

    private fun showAddRoomDialog() {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_add_room, null)
        val etNo = view.findViewById<EditText>(R.id.etDialogRoomNo)
        val etBlock = view.findViewById<EditText>(R.id.etDialogBlock)
        val etFloor = view.findViewById<EditText>(R.id.etDialogFloor)
        val etCap = view.findViewById<EditText>(R.id.etDialogCapacity)
        val etFac = view.findViewById<EditText>(R.id.etDialogFacilities)

        AlertDialog.Builder(requireContext())
            .setTitle("Add New Room")
            .setView(view)
            .setPositiveButton("Create") { _, _ ->
                val no = etNo.text.toString().trim()
                val blockStr = etBlock.text.toString().trim()
                val floorVal = etFloor.text.toString().toIntOrNull() ?: 1
                val capVal = etCap.text.toString().toIntOrNull() ?: 4
                val facList = etFac.text.toString().split(",").map { it.trim() }.filter { it.isNotEmpty() }

                if (no.isNotEmpty() && blockStr.isNotEmpty()) {
                    val newRoom = Room(
                        roomNumber = no,
                        block = blockStr,
                        floor = floorVal,
                        capacity = capVal,
                        status = "Available",
                        facilities = facList
                    )
                    createRoom(newRoom)
                } else {
                    Toast.makeText(context, "Room number and Block are required", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createRoom(room: Room) {
        lifecycleScope.launch {
            try {
                repository.saveRoom(room)
                Toast.makeText(context, "Room ${room.roomNumber} created successfully!", Toast.LENGTH_SHORT).show()
                loadRooms()
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
