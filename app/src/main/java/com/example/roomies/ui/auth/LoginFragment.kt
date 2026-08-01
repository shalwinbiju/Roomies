package com.example.roomies.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.roomies.R
import com.example.roomies.databinding.FragmentLoginBinding
import com.example.roomies.ui.MainViewModel

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    
    private val loginViewModel: LoginViewModel by viewModels()
    private val mainViewModel: MainViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Login Action Click
        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (email.isEmpty()) {
                binding.layoutEmail.error = "Email is required"
                return@setOnClickListener
            } else {
                binding.layoutEmail.error = null
            }

            if (password.isEmpty()) {
                binding.layoutPassword.error = "Password is required"
                return@setOnClickListener
            } else {
                binding.layoutPassword.error = null
            }

            loginViewModel.login(email, password)
        }

        // Forgot Password navigation
        binding.tvForgotPassword.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_forgotPassword)
        }

        // Observe Login States
        loginViewModel.loginState.observe(viewLifecycleOwner) { result ->
            when (result) {
                is LoginResult.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnLogin.isEnabled = false
                }
                is LoginResult.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnLogin.isEnabled = true
                    
                    // Update Main View Model State
                    mainViewModel.setUserSession(result.user)

                    Toast.makeText(context, "Welcome ${result.user.name}", Toast.LENGTH_SHORT).show()
                    
                    if (result.user.role == "admin") {
                        findNavController().navigate(R.id.action_login_to_adminDashboard)
                    } else {
                        findNavController().navigate(R.id.action_login_to_studentDashboard)
                    }
                }
                is LoginResult.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnLogin.isEnabled = true
                    Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
