package com.example.roomies.ui.complaint

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roomies.R
import com.example.roomies.data.model.Complaint
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentComplaintListBinding
import com.example.roomies.ui.MainViewModel
import kotlinx.coroutines.launch
import java.util.*

class ComplaintListFragment : Fragment() {

    private var _binding: FragmentComplaintListBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private val mainViewModel: MainViewModel by activityViewModels()

    private lateinit var adapter: ComplaintAdapter
    private var allComplaints: List<Complaint> = emptyList()
    private var filteredComplaints: List<Complaint> = emptyList()
    private var isAdmin: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentComplaintListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Setup spinners filters
        setupFilters()

        // Determine user role and setup recycler view
        mainViewModel.userRole.observe(viewLifecycleOwner) { role ->
            isAdmin = (role == "admin")
            if (isAdmin) {
                binding.fabCreateComplaint.visibility = View.GONE
            } else {
                binding.fabCreateComplaint.visibility = View.VISIBLE
            }

            adapter = ComplaintAdapter { complaint ->
                val bundle = Bundle().apply {
                    putSerializable("complaint_details", complaint)
                }
                findNavController().navigate(R.id.action_complaints_to_detail, bundle)
            }
            binding.rvComplaints.layoutManager = LinearLayoutManager(context)
            binding.rvComplaints.adapter = adapter

            loadComplaints()
        }

        binding.fabCreateComplaint.setOnClickListener {
            showCreateComplaintDialog()
        }

        binding.swipeRefresh.setOnRefreshListener {
            loadComplaints()
        }
    }

    private fun setupFilters() {
        val cats = listOf("All Categories", "Electrical", "Plumbing", "Cleaning", "WiFi", "Furniture", "Security", "Others")
        val stats = listOf("All Statuses", "Pending", "Assigned", "In Progress", "Resolved", "Closed")

        context?.let { ctx ->
            binding.spinnerCategoryFilter.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, cats)
            binding.spinnerStatusFilter.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, stats)
        }

        val listener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.spinnerCategoryFilter.onItemSelectedListener = listener
        binding.spinnerStatusFilter.onItemSelectedListener = listener
    }

    private fun loadComplaints() {
        binding.progressBar.visibility = View.VISIBLE
        val email = repository.getCurrentUserEmail() ?: return

        lifecycleScope.launch {
            try {
                allComplaints = if (isAdmin) {
                    repository.getComplaints()
                } else {
                    repository.getStudentComplaints(email)
                }
                applyFilters()
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun applyFilters() {
        val cat = binding.spinnerCategoryFilter.selectedItem?.toString() ?: "All Categories"
        val stat = binding.spinnerStatusFilter.selectedItem?.toString() ?: "All Statuses"

        filteredComplaints = allComplaints.filter { complaint ->
            val matchesCat = cat == "All Categories" || complaint.category == cat
            val matchesStat = stat == "All Statuses" || complaint.status == stat
            matchesCat && matchesStat
        }

        if (filteredComplaints.isEmpty()) {
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.rvComplaints.visibility = View.GONE
        } else {
            binding.layoutEmpty.visibility = View.GONE
            binding.rvComplaints.visibility = View.VISIBLE
            adapter.updateList(filteredComplaints)
        }
    }

    private fun showCreateComplaintDialog() {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_create_complaint, null)
        val spinnerCat = view.findViewById<Spinner>(R.id.spinnerDialogComplaintCategory)
        val etTitle = view.findViewById<EditText>(R.id.etDialogComplaintTitle)
        val etDesc = view.findViewById<EditText>(R.id.etDialogComplaintDesc)

        val cats = listOf("Electrical", "Plumbing", "Cleaning", "WiFi", "Furniture", "Security", "Others")
        spinnerCat.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, cats)

        AlertDialog.Builder(requireContext())
            .setTitle("File Complaint")
            .setView(view)
            .setPositiveButton("Submit") { _, _ ->
                val cat = spinnerCat.selectedItem?.toString() ?: "Others"
                val title = etTitle.text.toString().trim()
                val desc = etDesc.text.toString().trim()
                val email = repository.getCurrentUserEmail() ?: ""

                if (title.isNotEmpty() && desc.isNotEmpty()) {
                    val newComplaint = Complaint(
                        id = UUID.randomUUID().toString(),
                        studentId = email,
                        studentName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                        title = title,
                        description = desc,
                        category = cat,
                        status = "Pending"
                    )
                    submitComplaint(newComplaint)
                } else {
                    Toast.makeText(context, "Title and Description are required", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun submitComplaint(complaint: Complaint) {
        lifecycleScope.launch {
            try {
                repository.addComplaint(complaint)
                Toast.makeText(context, "Complaint filed successfully!", Toast.LENGTH_SHORT).show()
                loadComplaints()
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
