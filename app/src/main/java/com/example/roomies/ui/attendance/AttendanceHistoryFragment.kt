package com.example.roomies.ui.attendance

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentAttendanceHistoryBinding
import kotlinx.coroutines.launch

class AttendanceHistoryFragment : Fragment() {

    private var _binding: FragmentAttendanceHistoryBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private lateinit var adapter: AttendanceHistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAttendanceHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = AttendanceHistoryAdapter()
        binding.rvAttendanceHistory.layoutManager = LinearLayoutManager(context)
        binding.rvAttendanceHistory.adapter = adapter

        loadAttendanceLogs()
    }

    private fun loadAttendanceLogs() {
        val studentEmail = repository.getCurrentUserEmail() ?: return
        
        lifecycleScope.launch {
            try {
                val logs = repository.getAttendanceForStudent(studentEmail)
                
                if (logs.isEmpty()) {
                    binding.layoutEmpty.visibility = View.VISIBLE
                    binding.rvAttendanceHistory.visibility = View.GONE
                } else {
                    binding.layoutEmpty.visibility = View.GONE
                    binding.rvAttendanceHistory.visibility = View.VISIBLE
                    
                    // Sort logs by date descending
                    val sortedLogs = logs.sortedByDescending { it.date }
                    adapter.updateLogs(sortedLogs)

                    // Calculate stats
                    val total = logs.size
                    val present = logs.count { it.present }
                    val absent = total - present
                    val pct = if (total > 0) (present.toFloat() / total * 100).toInt() else 0

                    binding.tvAttendanceSummary.text = "Present: $present | Absent: $absent | Total Classes: $total"
                    binding.tvAttendancePercentage.text = "Percentage: $pct%"
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
