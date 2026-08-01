package com.example.roomies.ui.splash

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.roomies.R
import com.example.roomies.databinding.FragmentSplashBinding
import com.example.roomies.ui.MainViewModel

class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!
    private val mainViewModel: MainViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Navigate after 2 seconds
        Handler(Looper.getMainLooper()).postDelayed({
            if (mainViewModel.isLoggedIn()) {
                mainViewModel.userRole.observe(viewLifecycleOwner) { role ->
                    if (role != null) {
                        if (role == "admin") {
                            findNavController().navigate(R.id.action_splash_to_adminDashboard)
                        } else {
                            findNavController().navigate(R.id.action_splash_to_studentDashboard)
                        }
                    }
                }
                mainViewModel.checkUserSession()
            } else {
                findNavController().navigate(R.id.action_splash_to_login)
            }
        }, 2000)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
