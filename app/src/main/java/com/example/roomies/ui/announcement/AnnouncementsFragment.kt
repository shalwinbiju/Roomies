package com.example.roomies.ui.announcement

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roomies.data.model.Announcement
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentAnnouncementsBinding
import com.example.roomies.ui.MainViewModel
import kotlinx.coroutines.launch
import java.util.*

class AnnouncementsFragment : Fragment() {

    private var _binding: FragmentAnnouncementsBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()
    private val mainViewModel: MainViewModel by activityViewModels()

    private lateinit var adapter: AnnouncementAdapter
    private var isAdmin: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAnnouncementsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Setup layouts
        binding.rvAnnouncements.layoutManager = LinearLayoutManager(context)

        // Check user session
        mainViewModel.userRole.observe(viewLifecycleOwner) { role ->
            isAdmin = (role == "admin")
            if (isAdmin) {
                binding.cardComposer.visibility = View.VISIBLE
            } else {
                binding.cardComposer.visibility = View.GONE
            }

            adapter = AnnouncementAdapter(isAdmin = isAdmin) { announce ->
                showDeleteNoticeConfirmDialog(announce)
            }
            binding.rvAnnouncements.adapter = adapter

            subscribeToNoticeFeed()
        }

        binding.btnPostAnnouncement.setOnClickListener {
            postNewAnnouncement()
        }
    }

    private fun subscribeToNoticeFeed() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                repository.getAnnouncementsFlow().collect { list ->
                    binding.progressBar.visibility = View.GONE
                    if (list.isEmpty()) {
                        binding.layoutEmpty.visibility = View.VISIBLE
                        binding.rvAnnouncements.visibility = View.GONE
                    } else {
                        binding.layoutEmpty.visibility = View.GONE
                        binding.rvAnnouncements.visibility = View.VISIBLE
                        adapter.updateList(list)
                    }
                }
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun postNewAnnouncement() {
        val title = binding.etAnnounceTitle.text.toString().trim()
        val content = binding.etAnnounceContent.text.toString().trim()

        if (title.isEmpty() || content.isEmpty()) {
            Toast.makeText(context, "Title and Content are required", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnPostAnnouncement.isEnabled = false

        val announcement = Announcement(
            id = UUID.randomUUID().toString(),
            title = title,
            content = content,
            timestamp = System.currentTimeMillis(),
            authorName = "Hostel Warden"
        )

        lifecycleScope.launch {
            try {
                repository.addAnnouncement(announcement)
                Toast.makeText(context, "Announcement posted successfully!", Toast.LENGTH_SHORT).show()
                binding.etAnnounceTitle.text?.clear()
                binding.etAnnounceContent.text?.clear()
            } catch (e: Exception) {
                Toast.makeText(context, "Error posting: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.btnPostAnnouncement.isEnabled = true
            }
        }
    }

    private fun showDeleteNoticeConfirmDialog(announcement: Announcement) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Announcement")
            .setMessage("Are you sure you want to delete notice: ${announcement.title}?")
            .setPositiveButton("Delete") { _, _ ->
                deleteNotice(announcement.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteNotice(id: String) {
        lifecycleScope.launch {
            try {
                repository.deleteAnnouncement(id)
                Toast.makeText(context, "Announcement deleted", Toast.LENGTH_SHORT).show()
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
