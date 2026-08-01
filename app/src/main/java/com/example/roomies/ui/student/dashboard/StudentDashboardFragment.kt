package com.example.roomies.ui.student.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.roomies.R
import com.example.roomies.databinding.FragmentStudentDashboardBinding

class StudentDashboardFragment : Fragment() {

    private var _binding: FragmentStudentDashboardBinding? = null
    private val binding get() = _binding!!

    private val viewModel: StudentDashboardViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStudentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Pull to refresh
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadDashboardData()
        }

        // Quick Actions Navigation
        binding.btnSubmitComplaint.setOnClickListener {
            findNavController().navigate(R.id.action_student_to_complaints)
        }
        binding.btnRequestResource.setOnClickListener {
            findNavController().navigate(R.id.action_student_to_resources)
        }

        // Observe Data
        viewModel.studentProfile.observe(viewLifecycleOwner) { profile ->
            if (profile != null) {
                binding.tvWelcome.text = "Welcome, ${profile.rollNo.ifEmpty { "Roomie" }}"
                binding.tvStudentRoomNo.text = if (profile.roomNumber.isNotEmpty()) {
                    "Room: ${profile.roomNumber}"
                } else {
                    "Room: Not Assigned"
                }
            }
        }

        viewModel.roomDetails.observe(viewLifecycleOwner) { room ->
            if (room != null) {
                binding.tvRoomBlockFloor.text = "Block: ${room.block} | Floor: ${room.floor}"
            } else {
                binding.tvRoomBlockFloor.text = "Block: - | Floor: -"
            }
        }

        viewModel.roommates.observe(viewLifecycleOwner) { roommates ->
            if (roommates.isNotEmpty()) {
                binding.tvRoommates.text = "Roommates: ${roommates.joinToString(", ")}"
            } else {
                binding.tvRoommates.text = "Roommates: None"
            }
        }

        viewModel.attendancePercentage.observe(viewLifecycleOwner) { pct ->
            binding.tvAttendancePct.text = "$pct%"
        }

        viewModel.pendingFines.observe(viewLifecycleOwner) { amount ->
            binding.tvPendingFinesAmount.text = "₹${"%.2f".format(amount)}"
        }

        viewModel.announcements.observe(viewLifecycleOwner) { list ->
            if (list.isNotEmpty()) {
                val latest = list[0]
                binding.tvAnnouncementTitle.text = latest.title
                binding.tvAnnouncementContent.text = latest.content
            } else {
                binding.tvAnnouncementTitle.text = "No Announcements Yet"
                binding.tvAnnouncementContent.text = "Check back later for any updates from the admin."
            }
        }

        viewModel.loading.observe(viewLifecycleOwner) { loading ->
            binding.swipeRefresh.isRefreshing = loading
        }

        // Initial Load
        viewModel.loadDashboardData()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
