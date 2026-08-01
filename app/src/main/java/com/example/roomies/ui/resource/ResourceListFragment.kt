package com.example.roomies.ui.resource

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roomies.R
import com.example.roomies.data.model.Resource
import com.example.roomies.data.model.ResourceRequest
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentResourceListBinding
import com.example.roomies.ui.MainViewModel
import kotlinx.coroutines.launch
import java.util.*

class ResourceListFragment : Fragment() {

    private var _binding: FragmentResourceListBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private val mainViewModel: MainViewModel by activityViewModels()

    private lateinit var assetAdapter: ResourceAssetAdapter
    private lateinit var requestAdapter: ResourceRequestAdapter
    
    private var allAssets: List<Resource> = emptyList()
    private var allRequests: List<ResourceRequest> = emptyList()
    private var isAdmin: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResourceListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Determine user role and setup spinners/adapters
        mainViewModel.userRole.observe(viewLifecycleOwner) { role ->
            isAdmin = (role == "admin")
            setupViews()
        }

        binding.swipeRefresh.setOnRefreshListener {
            loadSelectedData()
        }
    }

    private fun setupViews() {
        val options = if (isAdmin) {
            listOf("Browse Assets", "Active Borrowing Requests")
        } else {
            listOf("Browse Assets", "My Request History")
        }

        binding.spinnerResourceView.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, options)
        binding.spinnerResourceView.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                toggleAdapters()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Initialize adapters
        assetAdapter = ResourceAssetAdapter(isAdmin = isAdmin) { resource ->
            submitBorrowRequest(resource)
        }

        requestAdapter = ResourceRequestAdapter(
            isAdmin = isAdmin,
            onApprove = { updateRequestStatus(it.id, "Approved", it.resourceId, -1) },
            onReject = { updateRequestStatus(it.id, "Rejected", it.resourceId, 0) },
            onReturn = { updateRequestStatus(it.id, "Returned", it.resourceId, 1) }
        )

        binding.rvResources.layoutManager = LinearLayoutManager(context)

        if (isAdmin) {
            binding.fabAddResource.visibility = View.VISIBLE
            binding.fabAddResource.setOnClickListener {
                showAddResourceDialog()
            }
        } else {
            binding.fabAddResource.visibility = View.GONE
        }

        toggleAdapters()
    }

    private fun toggleAdapters() {
        val selectedOption = binding.spinnerResourceView.selectedItemPosition
        if (selectedOption == 0) {
            binding.rvResources.adapter = assetAdapter
        } else {
            binding.rvResources.adapter = requestAdapter
        }
        loadSelectedData()
    }

    private fun loadSelectedData() {
        binding.progressBar.visibility = View.VISIBLE
        val selectedOption = binding.spinnerResourceView.selectedItemPosition
        val email = repository.getCurrentUserEmail() ?: ""

        lifecycleScope.launch {
            try {
                if (selectedOption == 0) {
                    // Load assets list
                    allAssets = repository.getResources()
                    if (allAssets.isEmpty()) {
                        seedDefaultResources()
                    } else {
                        displayAssets()
                    }
                } else {
                    // Load requests
                    allRequests = if (isAdmin) {
                        repository.getResourceRequests()
                    } else {
                        repository.getStudentResourceRequests(email)
                    }
                    displayRequests()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.swipeRefresh.isRefreshing = false
            }
        }
    }

    private suspend fun seedDefaultResources() {
        val seed = listOf(
            Resource(id = "res_proj", name = "Projector", type = "Electronics", description = "HD EPSON Projector for study sessions", totalQuantity = 2, availableQuantity = 2),
            Resource(id = "res_vac", name = "Vacuum Cleaner", type = "Cleaning", description = "High power room vacuum cleaner", totalQuantity = 3, availableQuantity = 3),
            Resource(id = "res_aid", name = "First Aid Kit", type = "Medical", description = "Emergency first aid medical supplies box", totalQuantity = 5, availableQuantity = 5),
            Resource(id = "res_lnd", name = "Laundry Tokens", type = "Laundry", description = "Washing machine run activation tokens", totalQuantity = 20, availableQuantity = 20)
        )
        seed.forEach { repository.addResource(it) }
        allAssets = repository.getResources()
        displayAssets()
    }

    private fun displayAssets() {
        if (allAssets.isEmpty()) {
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.rvResources.visibility = View.GONE
        } else {
            binding.layoutEmpty.visibility = View.GONE
            binding.rvResources.visibility = View.VISIBLE
            assetAdapter.updateList(allAssets)
        }
    }

    private fun displayRequests() {
        if (allRequests.isEmpty()) {
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.rvResources.visibility = View.GONE
        } else {
            binding.layoutEmpty.visibility = View.GONE
            binding.rvResources.visibility = View.VISIBLE
            requestAdapter.updateList(allRequests)
        }
    }

    private fun submitBorrowRequest(resource: Resource) {
        val email = repository.getCurrentUserEmail() ?: return
        
        lifecycleScope.launch {
            try {
                val profile = repository.getStudentProfileByEmail(email)
                val request = ResourceRequest(
                    id = UUID.randomUUID().toString(),
                    resourceId = resource.id,
                    resourceName = resource.name,
                    studentId = email,
                    studentName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                    rollNo = profile?.rollNo ?: "N/A",
                    roomNumber = profile?.roomNumber ?: "N/A",
                    status = "Pending"
                )
                repository.submitResourceRequest(request)
                Toast.makeText(context, "Borrow request submitted successfully!", Toast.LENGTH_SHORT).show()
                loadSelectedData()
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateRequestStatus(requestId: String, status: String, resourceId: String, qtyChange: Int) {
        lifecycleScope.launch {
            try {
                repository.updateResourceRequestStatus(requestId, status, resourceId, qtyChange)
                Toast.makeText(context, "Request updated successfully!", Toast.LENGTH_SHORT).show()
                loadSelectedData()
            } catch (e: Exception) {
                Toast.makeText(context, "Error updating request: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddResourceDialog() {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_add_resource, null)
        val etName = view.findViewById<EditText>(R.id.etResourceName)
        val etDesc = view.findViewById<EditText>(R.id.etResourceDesc)
        val etQty = view.findViewById<EditText>(R.id.etResourceQty)

        AlertDialog.Builder(requireContext())
            .setTitle("Add New Asset")
            .setView(view)
            .setPositiveButton("Create") { _, _ ->
                val name = etName.text.toString().trim()
                val desc = etDesc.text.toString().trim()
                val qty = etQty.text.toString().toIntOrNull() ?: 1

                if (name.isNotEmpty()) {
                    val newRes = Resource(
                        id = "res_" + name.lowercase().replace(" ", "_"),
                        name = name,
                        type = "General",
                        description = desc,
                        totalQuantity = qty,
                        availableQuantity = qty
                    )
                    createAsset(newRes)
                } else {
                    Toast.makeText(context, "Resource Name is required", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createAsset(resource: Resource) {
        lifecycleScope.launch {
            try {
                repository.addResource(resource)
                Toast.makeText(context, "Resource created successfully!", Toast.LENGTH_SHORT).show()
                loadSelectedData()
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
