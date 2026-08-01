package com.example.roomies.ui.complaint

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.roomies.data.model.Complaint
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentComplaintDetailBinding
import com.example.roomies.ui.MainViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ComplaintDetailFragment : Fragment() {

    private var _binding: FragmentComplaintDetailBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private val mainViewModel: MainViewModel by activityViewModels()

    private lateinit var complaint: Complaint
    private var isAdmin: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentComplaintDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Read arguments
        complaint = arguments?.getSerializable("complaint_details") as? Complaint
            ?: Complaint()

        // Bind data
        bindComplaintDetails()

        // Check user role
        mainViewModel.userRole.observe(viewLifecycleOwner) { role ->
            isAdmin = (role == "admin")
            if (isAdmin) {
                binding.cardAdminActions.visibility = View.VISIBLE
                binding.cardStudentRemarks.visibility = View.GONE
                setupAdminPanel()
            } else {
                binding.cardAdminActions.visibility = View.GONE
                binding.cardStudentRemarks.visibility = View.VISIBLE
                setupStudentPanel()
            }
        }
    }

    private fun bindComplaintDetails() {
        binding.tvComplaintTitle.text = complaint.title
        binding.tvComplaintCategory.text = complaint.category
        binding.tvComplaintStatus.text = complaint.status
        binding.tvComplaintStudent.text = "Submitted by: ${complaint.studentName} (${complaint.studentId.substringBefore("@")})"
        
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(complaint.timestamp))
        binding.tvComplaintDate.text = "Date: $dateStr"
        binding.tvComplaintDescription.text = complaint.description

        // Set status colors
        val colorRes = when (complaint.status) {
            "Pending" -> android.R.color.holo_orange_light
            "Assigned" -> android.R.color.holo_blue_light
            "In Progress" -> android.R.color.holo_blue_dark
            "Resolved" -> android.R.color.holo_green_dark
            else -> android.R.color.darker_gray // Closed
        }
        binding.tvComplaintStatus.setBackgroundResource(colorRes)
    }

    private fun setupStudentPanel() {
        if (complaint.remarks.isNotEmpty()) {
            binding.tvAdminRemarksText.text = complaint.remarks
        } else {
            binding.tvAdminRemarksText.text = "No updates or remarks from administrators yet."
        }
    }

    private fun setupAdminPanel() {
        val statuses = listOf("Pending", "Assigned", "In Progress", "Resolved", "Closed")
        binding.spinnerStatus.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, statuses)
        
        // Select current status
        val currentPos = statuses.indexOf(complaint.status)
        if (currentPos >= 0) {
            binding.spinnerStatus.setSelection(currentPos)
        }

        binding.etRemarks.setText(complaint.remarks)

        binding.btnUpdateComplaint.setOnClickListener {
            val selectedStatus = binding.spinnerStatus.selectedItem?.toString() ?: "Pending"
            val remarks = binding.etRemarks.text.toString().trim()

            binding.btnUpdateComplaint.isEnabled = false

            lifecycleScope.launch {
                try {
                    val updatedComplaint = complaint.copy(
                        status = selectedStatus,
                        remarks = remarks
                    )
                    repository.updateComplaint(updatedComplaint)
                    Toast.makeText(context, "Complaint updated successfully!", Toast.LENGTH_SHORT).show()
                    complaint = updatedComplaint
                    bindComplaintDetails()
                } catch (e: Exception) {
                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    binding.btnUpdateComplaint.isEnabled = true
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
