package com.example.roomies.ui.admin.student

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roomies.R
import com.example.roomies.data.model.StudentProfile
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentStudentListBinding
import kotlinx.coroutines.launch

class StudentListFragment : Fragment() {

    private var _binding: FragmentStudentListBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private lateinit var adapter: StudentAdapter
    
    private var allStudents: List<StudentProfile> = emptyList()
    private var filteredStudents: List<StudentProfile> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStudentListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Set up recycler view
        adapter = StudentAdapter { student ->
            val bundle = Bundle().apply {
                putSerializable("student_profile", student)
            }
            findNavController().navigate(R.id.action_studentList_to_detail, bundle)
        }
        binding.rvStudents.layoutManager = LinearLayoutManager(context)
        binding.rvStudents.adapter = adapter

        // Setup Spinners
        setupFilters()

        // FAB Click
        binding.fabAddStudent.setOnClickListener {
            findNavController().navigate(R.id.action_studentList_to_addEdit)
        }

        // Swipe Refresh
        binding.swipeRefresh.setOnRefreshListener {
            loadStudents()
        }

        // Search Input listener
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadStudents()
    }

    private fun setupFilters() {
        val depts = listOf("All Departments", "CSE", "ECE", "MECH", "CIVIL", "EEE", "MBA")
        val years = listOf("All Years", "1st Year", "2nd Year", "3rd Year", "4th Year")
        val blocks = listOf("All Blocks", "Block A", "Block B", "Block C")

        context?.let { ctx ->
            binding.spinnerDept.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, depts)
            binding.spinnerYear.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, years)
            binding.spinnerBlock.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, blocks)
        }

        val listener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.spinnerDept.onItemSelectedListener = listener
        binding.spinnerYear.onItemSelectedListener = listener
        binding.spinnerBlock.onItemSelectedListener = listener
    }

    private fun loadStudents() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                allStudents = repository.getAllStudentProfiles()
                applyFilters()
            } catch (e: Exception) {
                Toast.makeText(context, "Error loading students: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun applyFilters() {
        val query = binding.etSearch.text.toString().trim().lowercase()
        val selectedDept = binding.spinnerDept.selectedItem?.toString() ?: "All Departments"
        val selectedYear = binding.spinnerYear.selectedItem?.toString() ?: "All Years"
        val selectedBlock = binding.spinnerBlock.selectedItem?.toString() ?: "All Blocks"

        filteredStudents = allStudents.filter { student ->
            val matchesQuery = student.email.lowercase().contains(query) || 
                               student.rollNo.lowercase().contains(query) || 
                               student.department.lowercase().contains(query)
            
            val matchesDept = selectedDept == "All Departments" || student.department == selectedDept
            val matchesYear = selectedYear == "All Years" || student.year == selectedYear
            // Block matching: checks if room number starts with block letters or room hasblock fields
            val matchesBlock = selectedBlock == "All Blocks" || student.roomNumber.startsWith(selectedBlock.last().toString())

            matchesQuery && matchesDept && matchesYear && matchesBlock
        }

        if (filteredStudents.isEmpty()) {
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.rvStudents.visibility = View.GONE
        } else {
            binding.layoutEmpty.visibility = View.GONE
            binding.rvStudents.visibility = View.VISIBLE
            adapter.updateList(filteredStudents)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
