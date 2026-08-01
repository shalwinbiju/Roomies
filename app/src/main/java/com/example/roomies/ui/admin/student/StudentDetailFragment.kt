package com.example.roomies.ui.admin.student

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.roomies.R
import com.example.roomies.data.model.StudentProfile
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentStudentDetailBinding
import com.example.roomies.ui.MainViewModel
import com.bumptech.glide.Glide
import kotlinx.coroutines.launch

class StudentDetailFragment : Fragment() {

    private var _binding: FragmentStudentDetailBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private val mainViewModel: MainViewModel by activityViewModels()
    
    private lateinit var profile: StudentProfile

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStudentDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Read profile argument
        profile = arguments?.getSerializable("student_profile") as? StudentProfile
            ?: StudentProfile()

        // Bind data
        bindProfileDetails()

        // Check user role
        mainViewModel.userRole.observe(viewLifecycleOwner) { role ->
            if (role == "admin") {
                binding.layoutAdminActions.visibility = View.VISIBLE
            } else {
                binding.layoutAdminActions.visibility = View.GONE
            }
        }

        // Action click listeners
        binding.btnEditStudent.setOnClickListener {
            val bundle = Bundle().apply {
                putSerializable("student_profile", profile)
            }
            findNavController().navigate(R.id.action_detail_to_addEdit, bundle)
        }

        binding.btnVacateStudent.setOnClickListener {
            if (profile.roomNumber.isEmpty()) {
                Toast.makeText(context, "Student has no room allocated", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AlertDialog.Builder(requireContext())
                .setTitle("Vacate Room")
                .setMessage("Are you sure you want to vacate room ${profile.roomNumber} for this student?")
                .setPositiveButton("Yes") { _, _ ->
                    vacateStudentRoom()
                }
                .setNegativeButton("No", null)
                .show()
        }

        binding.btnTransferStudent.setOnClickListener {
            showTransferRoomDialog()
        }

        binding.btnDeleteStudent.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Delete Student")
                .setMessage("Are you sure you want to permanently delete this student record? This cannot be undone.")
                .setPositiveButton("Delete") { _, _ ->
                    deleteStudent()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun bindProfileDetails() {
        binding.tvStudentName.text = profile.email.substringBefore("@").replaceFirstChar { it.uppercase() }
        binding.tvRollNoDept.text = "Roll No: ${profile.rollNo} | ${profile.department}"
        binding.tvStudentRoomNo.text = if (profile.roomNumber.isNotEmpty()) {
            "Room Number: ${profile.roomNumber}"
        } else {
            "Room: Not Allocated"
        }

        binding.tvEmail.text = "Email: ${profile.email}"
        binding.tvPhone.text = "Phone: ${profile.phone}"
        binding.tvYear.text = "Academic Year: ${profile.year}"
        binding.tvBloodGroup.text = "Blood Group: ${profile.bloodGroup}"
        binding.tvAddress.text = "Address: ${profile.address}"
        
        binding.tvParentContact.text = "Parent/Guardian Contact: ${profile.parentContact}"
        binding.tvEmergencyContact.text = "Emergency Contact Number: ${profile.emergencyContact}"

        if (profile.profilePhoto.isNotEmpty()) {
            Glide.with(this)
                .load(profile.profilePhoto)
                .placeholder(R.drawable.ic_placeholder)
                .into(binding.imgProfilePhoto)
        } else {
            binding.imgProfilePhoto.setImageResource(R.drawable.ic_placeholder)
        }
    }

    private fun vacateStudentRoom() {
        lifecycleScope.launch {
            try {
                repository.vacateRoom(profile.email, profile.roomNumber)
                Toast.makeText(context, "Room vacated successfully", Toast.LENGTH_SHORT).show()
                profile = profile.copy(roomNumber = "")
                bindProfileDetails()
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showTransferRoomDialog() {
        val input = EditText(context).apply {
            hint = "Enter New Room Number"
        }
        AlertDialog.Builder(requireContext())
            .setTitle("Transfer Student Room")
            .setView(input)
            .setPositiveButton("Transfer") { _, _ ->
                val newRoom = input.text.toString().trim()
                if (newRoom.isNotEmpty()) {
                    transferStudentRoom(newRoom)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun transferStudentRoom(newRoom: String) {
        lifecycleScope.launch {
            try {
                repository.transferRoom(profile.email, profile.roomNumber, newRoom)
                Toast.makeText(context, "Room transferred successfully to $newRoom", Toast.LENGTH_SHORT).show()
                profile = profile.copy(roomNumber = newRoom)
                bindProfileDetails()
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun deleteStudent() {
        lifecycleScope.launch {
            try {
                // Delete user records (auth registration mock delete, users & profile collections delete)
                // Note: The standard way is using admin auth tools, our transaction handles users & student_profiles tables.
                repository.deleteStudent(profile.email, profile.rollNo)
                Toast.makeText(context, "Student deleted successfully", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            } catch (e: Exception) {
                Toast.makeText(context, "Error deleting student: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
