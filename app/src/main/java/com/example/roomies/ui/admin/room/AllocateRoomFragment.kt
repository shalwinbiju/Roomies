package com.example.roomies.ui.admin.room

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.roomies.data.model.Room
import com.example.roomies.data.model.StudentProfile
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentAllocateRoomBinding
import kotlinx.coroutines.launch

class AllocateRoomFragment : Fragment() {

    private var _binding: FragmentAllocateRoomBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()

    private var studentsList: List<StudentProfile> = emptyList()
    private var roomsList: List<Room> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAllocateRoomBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Load selector lists
        loadAllocationData()

        binding.btnAllocate.setOnClickListener {
            performAllocation()
        }
    }

    private fun loadAllocationData() {
        lifecycleScope.launch {
            try {
                // Get all students
                val allStudents = repository.getAllStudentProfiles()
                // Filter unassigned students
                studentsList = allStudents.filter { it.roomNumber.isEmpty() }
                
                // Get all rooms
                roomsList = repository.getRooms()

                setupSpinners()
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupSpinners() {
        val studentNames = studentsList.map { "${it.rollNo} - ${it.email.substringBefore("@")}" }
        val roomNos = roomsList.map { it.roomNumber }

        context?.let { ctx ->
            binding.spinnerStudent.adapter = ArrayAdapter(
                ctx, android.R.layout.simple_spinner_dropdown_item, 
                studentNames.ifEmpty { listOf("No unallocated students found") }
            )

            binding.spinnerRoom.adapter = ArrayAdapter(
                ctx, android.R.layout.simple_spinner_dropdown_item, 
                roomNos.ifEmpty { listOf("No rooms configured") }
            )
        }

        binding.spinnerRoom.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (roomsList.isNotEmpty() && position < roomsList.size) {
                    val room = roomsList[position]
                    binding.tvRoomInfo.text = "Capacity: ${room.capacity} | Current Occupants: ${room.currentOccupancy} (${room.availableBeds} beds free)"
                    if (room.availableBeds == 0) {
                        binding.tvRoomInfo.setTextColor(resources.getColor(android.R.color.holo_red_dark, null))
                    } else {
                        binding.tvRoomInfo.setTextColor(resources.getColor(android.R.color.darker_gray, null))
                    }
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun performAllocation() {
        if (studentsList.isEmpty()) {
            Toast.makeText(context, "No unallocated students available", Toast.LENGTH_SHORT).show()
            return
        }
        if (roomsList.isEmpty()) {
            Toast.makeText(context, "No rooms configured", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedStudentPos = binding.spinnerStudent.selectedItemPosition
        val selectedRoomPos = binding.spinnerRoom.selectedItemPosition

        if (selectedStudentPos < 0 || selectedRoomPos < 0) return

        val student = studentsList[selectedStudentPos]
        val room = roomsList[selectedRoomPos]

        // Validation of Capacity
        if (room.currentOccupancy >= room.capacity) {
            Toast.makeText(context, "Cannot allocate: Room is already at full capacity!", Toast.LENGTH_LONG).show()
            return
        }

        binding.btnAllocate.isEnabled = false

        lifecycleScope.launch {
            try {
                repository.allocateRoom(student.email, room.roomNumber)
                Toast.makeText(context, "Room ${room.roomNumber} allocated to student successfully!", Toast.LENGTH_LONG).show()
                findNavController().navigateUp()
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                binding.btnAllocate.isEnabled = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
