package com.example.roomies.ui.fine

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roomies.R
import com.example.roomies.data.model.Fine
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentFineListBinding
import com.example.roomies.ui.MainViewModel
import kotlinx.coroutines.launch
import java.util.*

class FineListFragment : Fragment() {

    private var _binding: FragmentFineListBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private val mainViewModel: MainViewModel by activityViewModels()
    
    private lateinit var adapter: FineAdapter
    private var allFines: List<Fine> = emptyList()
    private var filteredFines: List<Fine> = emptyList()
    private var isAdmin: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFineListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Setup Spinners
        val filters = listOf("All Fines", "Unpaid Fines", "Paid Fines")
        binding.spinnerFineFilter.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, filters)
        binding.spinnerFineFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Determine user role and setup recycler view
        mainViewModel.userRole.observe(viewLifecycleOwner) { role ->
            isAdmin = (role == "admin")
            if (isAdmin) {
                binding.fabCreateFine.visibility = View.VISIBLE
            } else {
                binding.fabCreateFine.visibility = View.GONE
            }

            adapter = FineAdapter(isAdmin = isAdmin) { fine ->
                showMarkPaidDialog(fine)
            }
            binding.rvFines.layoutManager = LinearLayoutManager(context)
            binding.rvFines.adapter = adapter

            loadFines()
        }

        binding.fabCreateFine.setOnClickListener {
            showCreateFineDialog()
        }

        binding.swipeRefresh.setOnRefreshListener {
            loadFines()
        }
    }

    private fun loadFines() {
        binding.progressBar.visibility = View.VISIBLE
        val email = repository.getCurrentUserEmail() ?: return

        lifecycleScope.launch {
            try {
                allFines = if (isAdmin) {
                    repository.getFines()
                } else {
                    repository.getStudentFines(email)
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
        val filter = binding.spinnerFineFilter.selectedItem?.toString() ?: "All Fines"
        filteredFines = when (filter) {
            "Unpaid Fines" -> allFines.filter { it.status == "Unpaid" }
            "Paid Fines" -> allFines.filter { it.status == "Paid" }
            else -> allFines
        }

        if (filteredFines.isEmpty()) {
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.rvFines.visibility = View.GONE
        } else {
            binding.layoutEmpty.visibility = View.GONE
            binding.rvFines.visibility = View.VISIBLE
            adapter.updateList(filteredFines)
        }
    }

    private fun showMarkPaidDialog(fine: Fine) {
        AlertDialog.Builder(requireContext())
            .setTitle("Mark Fine Paid")
            .setMessage("Confirm payment of ₹${fine.amount} for student ${fine.studentId}?")
            .setPositiveButton("Confirm") { _, _ ->
                markFinePaid(fine.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun markFinePaid(fineId: String) {
        lifecycleScope.launch {
            try {
                repository.updateFineStatus(fineId, "Paid")
                Toast.makeText(context, "Fine marked as Paid!", Toast.LENGTH_SHORT).show()
                loadFines()
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showCreateFineDialog() {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_create_fine, null)
        val etEmail = view.findViewById<EditText>(R.id.etFineStudentEmail)
        val spinnerType = view.findViewById<Spinner>(R.id.spinnerFineType)
        val etAmount = view.findViewById<EditText>(R.id.etFineAmount)
        val etDesc = view.findViewById<EditText>(R.id.etFineDescription)

        val types = listOf("Late Entry", "Property Damage", "Mess Fine", "Electricity", "Others")
        spinnerType.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, types)

        AlertDialog.Builder(requireContext())
            .setTitle("Issue Fine")
            .setView(view)
            .setPositiveButton("Create") { _, _ ->
                val email = etEmail.text.toString().trim()
                val type = spinnerType.selectedItem?.toString() ?: "Others"
                val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
                val desc = etDesc.text.toString().trim()

                if (email.isNotEmpty() && amount > 0) {
                    val newFine = Fine(
                        id = UUID.randomUUID().toString(),
                        studentId = email,
                        studentName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                        amount = amount,
                        type = type,
                        description = desc,
                        status = "Unpaid"
                    )
                    createFine(newFine)
                } else {
                    Toast.makeText(context, "Valid email and amount are required", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createFine(fine: Fine) {
        lifecycleScope.launch {
            try {
                repository.addFine(fine)
                Toast.makeText(context, "Fine issued successfully!", Toast.LENGTH_SHORT).show()
                loadFines()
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
