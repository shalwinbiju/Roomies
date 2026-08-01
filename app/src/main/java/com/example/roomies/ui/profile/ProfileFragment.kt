package com.example.roomies.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.roomies.R
import com.example.roomies.data.model.User
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentProfileBinding
import com.example.roomies.ui.MainViewModel
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private val mainViewModel: MainViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observe Current User details from shared MainViewModel
        mainViewModel.currentUser.observe(viewLifecycleOwner) { user ->
            if (user != null) {
                bindUserDetails(user)
            }
        }

        binding.btnSaveProfile.setOnClickListener {
            saveProfileChanges()
        }

        binding.btnLogout.setOnClickListener {
            mainViewModel.logout()
            findNavController().navigate(R.id.loginFragment)
            Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
        }
    }

    private fun bindUserDetails(user: User) {
        binding.tvProfileName.text = user.name
        binding.tvProfileRole.text = "Role: ${user.role.replaceFirstChar { it.uppercase() }}"
        binding.etEmail.setText(user.email)
        binding.etName.setText(user.name)
    }

    private fun saveProfileChanges() {
        val user = mainViewModel.currentUser.value ?: return
        val newName = binding.etName.text.toString().trim()

        if (newName.isEmpty()) {
            Toast.makeText(context, "Name cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSaveProfile.isEnabled = false

        lifecycleScope.launch {
            try {
                val updatedUser = user.copy(name = newName)
                repository.saveUserDetails(updatedUser)
                
                // Update Session Details
                mainViewModel.setUserSession(updatedUser)
                Toast.makeText(context, "Profile details updated successfully!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Error updating profile: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.btnSaveProfile.isEnabled = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
