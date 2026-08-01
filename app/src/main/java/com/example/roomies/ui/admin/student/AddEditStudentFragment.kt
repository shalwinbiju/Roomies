package com.example.roomies.ui.admin.student

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.roomies.data.model.StudentProfile
import com.example.roomies.data.model.User
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentAddEditStudentBinding
import com.bumptech.glide.Glide
import com.example.roomies.R
import kotlinx.coroutines.launch

class AddEditStudentFragment : Fragment() {

    private var _binding: FragmentAddEditStudentBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    
    private var editingProfile: StudentProfile? = null
    private var selectedImageUri: Uri? = null

    // Register activity result contract for gallery image selection
    private val selectImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            Glide.with(this).load(uri).into(binding.imgProfile)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddEditStudentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Read arguments to check if we are in Edit mode
        editingProfile = arguments?.getSerializable("student_profile") as? StudentProfile

        if (editingProfile != null) {
            // Edit Mode Configuration
            setupEditMode(editingProfile!!)
        } else {
            // Add Mode Configuration
            setupAddMode()
        }

        // Image Selection FAB
        binding.fabSelectPhoto.setOnClickListener {
            selectImageLauncher.launch("image/*")
        }

        // Save Button Action
        binding.btnSave.setOnClickListener {
            saveStudentProfile()
        }
    }

    private fun setupEditMode(profile: StudentProfile) {
        binding.etName.setText(profile.email.substringBefore("@").replaceFirstChar { it.uppercase() })
        binding.etRollNo.setText(profile.rollNo)
        
        binding.etEmail.setText(profile.email)
        binding.etEmail.isEnabled = false // email is key

        // Hide default password input in edit mode
        binding.layoutPassword.visibility = View.GONE

        binding.etDept.setText(profile.department)
        binding.etYear.setText(profile.year)
        binding.etBlood.setText(profile.bloodGroup)
        
        binding.etPhone.setText(profile.phone)
        binding.etParentContact.setText(profile.parentContact)
        binding.etEmergencyContact.setText(profile.emergencyContact)
        binding.etRoomNo.setText(profile.roomNumber)
        binding.etAddress.setText(profile.address)

        if (profile.profilePhoto.isNotEmpty()) {
            Glide.with(this)
                .load(profile.profilePhoto)
                .placeholder(R.drawable.ic_placeholder)
                .into(binding.imgProfile)
        }
    }

    private fun setupAddMode() {
        binding.layoutPassword.visibility = View.VISIBLE
        binding.etEmail.isEnabled = true
    }

    private fun saveStudentProfile() {
        val name = binding.etName.text.toString().trim()
        val rollNo = binding.etRollNo.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val dept = binding.etDept.text.toString().trim()
        val year = binding.etYear.text.toString().trim()
        val blood = binding.etBlood.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val parentContact = binding.etParentContact.text.toString().trim()
        val emergencyContact = binding.etEmergencyContact.text.toString().trim()
        val roomNo = binding.etRoomNo.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()

        // Validations
        if (name.isEmpty() || rollNo.isEmpty() || email.isEmpty()) {
            Toast.makeText(context, "Name, Roll Number, and Email are required", Toast.LENGTH_SHORT).show()
            return
        }

        if (editingProfile == null && password.isEmpty()) {
            Toast.makeText(context, "Initial password is required for new students", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSave.isEnabled = false
        Toast.makeText(context, "Saving student profile...", Toast.LENGTH_SHORT).show()

        lifecycleScope.launch {
            try {
                var photoUrl = editingProfile?.profilePhoto ?: ""

                // 1. Upload photo if selected
                if (selectedImageUri != null) {
                    try {
                        // Standard upload
                        photoUrl = repository.uploadProfilePhoto(rollNo, selectedImageUri!!)
                    } catch (e: Exception) {
                        // Fallback: If Firebase Storage configuration is missing, use local URI string
                        photoUrl = selectedImageUri.toString()
                    }
                }

                // 2. Build profile object
                val profile = StudentProfile(
                    rollNo = rollNo,
                    department = dept,
                    year = year,
                    phone = phone,
                    email = email,
                    parentContact = parentContact,
                    bloodGroup = blood,
                    roomNumber = roomNo,
                    profilePhoto = photoUrl,
                    emergencyContact = emergencyContact,
                    address = address
                )

                if (editingProfile != null) {
                    // Update Operation
                    repository.updateStudent(profile)
                    Toast.makeText(context, "Student profile updated successfully!", Toast.LENGTH_SHORT).show()
                } else {
                    // Add Operation: Create Firestore document placeholder
                    // Student will self-register into Auth on first login
                    val initialUser = User(
                        uid = rollNo, // placeholder UID
                        role = "student",
                        email = email,
                        name = name
                    )
                    repository.addStudent(profile, initialUser)
                    Toast.makeText(context, "Student record created! Student can now log in.", Toast.LENGTH_LONG).show()
                }

                findNavController().navigateUp()
            } catch (e: Exception) {
                Toast.makeText(context, "Error saving student: ${e.message}", Toast.LENGTH_LONG).show()
                binding.btnSave.isEnabled = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
