package com.example.roomies.ui.attendance

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roomies.data.model.Attendance
import com.example.roomies.data.model.StudentProfile
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentAttendanceBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AttendanceFragment : Fragment() {

    private var _binding: FragmentAttendanceBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private lateinit var adapter: AttendanceAdapter

    private var allStudents: List<StudentProfile> = emptyList()
    private var selectedDateStr: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAttendanceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Set default date as today
        val today = Calendar.getInstance()
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        selectedDateStr = format.format(today.time)
        binding.btnSelectDate.text = selectedDateStr

        // Setup Date Picker
        binding.btnSelectDate.setOnClickListener {
            showDatePicker()
        }

        // Setup recycler view
        adapter = AttendanceAdapter()
        binding.rvAttendance.layoutManager = LinearLayoutManager(context)
        binding.rvAttendance.adapter = adapter

        // Submit Button Click
        binding.btnSubmitAttendance.setOnClickListener {
            saveAttendance()
        }

        // Search Input watcher
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterStudents(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadStudentsAndLog()
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(requireContext(), { _, selYear, selMonth, selDay ->
            val selCalendar = Calendar.getInstance().apply {
                set(Calendar.YEAR, selYear)
                set(Calendar.MONTH, selMonth)
                set(Calendar.DAY_OF_MONTH, selDay)
            }
            selectedDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(selCalendar.time)
            binding.btnSelectDate.text = selectedDateStr
            loadStudentsAndLog()
        }, year, month, day).show()
    }

    private fun loadStudentsAndLog() {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnSubmitAttendance.isEnabled = false
        
        lifecycleScope.launch {
            try {
                allStudents = repository.getAllStudentProfiles()
                
                // Get existing log for selected date
                val logs = repository.getAttendanceByDate(selectedDateStr)
                
                filterStudents(binding.etSearch.text.toString())
                
                // If log already exists, populate it in adapter states
                if (logs.isNotEmpty()) {
                    val states = adapter.getMarkedAttendance() as MutableMap<String, Boolean>
                    logs.forEach {
                        states[it.studentId] = it.present
                    }
                    adapter.notifyDataSetChanged()
                    Toast.makeText(context, "Loaded saved attendance for date: $selectedDateStr", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnSubmitAttendance.isEnabled = true
            }
        }
    }

    private fun filterStudents(query: String) {
        val filtered = allStudents.filter {
            it.email.lowercase().contains(query.lowercase()) ||
            it.rollNo.lowercase().contains(query.lowercase())
        }
        
        if (filtered.isEmpty()) {
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.rvAttendance.visibility = View.GONE
        } else {
            binding.layoutEmpty.visibility = View.GONE
            binding.rvAttendance.visibility = View.VISIBLE
            adapter.updateList(filtered)
        }
    }

    private fun saveAttendance() {
        binding.btnSubmitAttendance.isEnabled = false
        val states = adapter.getMarkedAttendance()
        
        val list = allStudents.map { student ->
            val isPresent = states[student.email] ?: true
            Attendance(
                id = "${selectedDateStr}_${student.rollNo}",
                date = selectedDateStr,
                studentId = student.email,
                studentName = student.email.substringBefore("@").replaceFirstChar { it.uppercase() },
                rollNo = student.rollNo,
                present = isPresent
            )
        }

        lifecycleScope.launch {
            try {
                repository.markAttendance(list)
                Toast.makeText(context, "Attendance saved successfully!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Error saving attendance: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.btnSubmitAttendance.isEnabled = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
