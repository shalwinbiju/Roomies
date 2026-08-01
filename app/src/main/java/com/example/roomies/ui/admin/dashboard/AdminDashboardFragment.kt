package com.example.roomies.ui.admin.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roomies.R
import com.example.roomies.databinding.FragmentAdminDashboardBinding

class AdminDashboardFragment : Fragment() {

    private var _binding: FragmentAdminDashboardBinding? = null
    private val binding get() = _binding!!
    
    private val viewModel: AdminDashboardViewModel by viewModels()
    private lateinit var adapter: RecentActivityAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Set up Recent Activity Recycler View
        adapter = RecentActivityAdapter()
        binding.rvRecentActivities.layoutManager = LinearLayoutManager(context)
        binding.rvRecentActivities.adapter = adapter

        // Swipe Refresh listener
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.fetchStats()
        }

        // Quick Actions clicks
        binding.btnQuickAddStudent.setOnClickListener {
            findNavController().navigate(R.id.action_admin_to_studentList)
        }
        binding.btnQuickAllocate.setOnClickListener {
            findNavController().navigate(R.id.action_admin_to_roomList)
        }
        binding.btnQuickAttendance.setOnClickListener {
            findNavController().navigate(R.id.action_admin_to_attendance)
        }

        // Observe Data
        viewModel.dashboardStats.observe(viewLifecycleOwner) { stats ->
            binding.tvTotalStudents.text = stats.totalStudents.toString()
            binding.tvOccupiedRooms.text = stats.occupiedRooms.toString()
            binding.tvAvailableRooms.text = stats.availableRooms.toString()
            binding.tvAttendanceToday.text = "${stats.attendancePct}%"
            binding.tvPendingComplaints.text = stats.pendingComplaints.toString()
            binding.tvPendingFines.text = "₹${"%.2f".format(stats.pendingFineAmount)}"
        }

        viewModel.recentActivities.observe(viewLifecycleOwner) { activities ->
            if (activities.isEmpty()) {
                binding.layoutEmptyDashboard.visibility = View.VISIBLE
                binding.rvRecentActivities.visibility = View.GONE
            } else {
                binding.layoutEmptyDashboard.visibility = View.GONE
                binding.rvRecentActivities.visibility = View.VISIBLE
                adapter.updateData(activities)
            }
        }

        viewModel.loading.observe(viewLifecycleOwner) { loading ->
            binding.swipeRefresh.isRefreshing = loading
        }

        // Initial Load
        viewModel.fetchStats()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
