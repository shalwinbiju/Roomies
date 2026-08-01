package com.example.roomies.ui.admin.reports

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.roomies.R
import com.example.roomies.data.model.*
import com.example.roomies.data.repository.FirebaseRepository
import com.example.roomies.databinding.FragmentReportsBinding
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class ReportsFragment : Fragment() {

    private var _binding: FragmentReportsBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Setup Spinners
        val scopes = listOf("All Items Scope", "Filter Active Only", "Filter Closed Only")
        binding.spinnerReportScope.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, scopes)

        binding.btnExportPDF.setOnClickListener {
            generatePDFReport()
        }
    }

    private fun generatePDFReport() {
        binding.btnExportPDF.isEnabled = false
        binding.progressBar.visibility = View.VISIBLE

        val selectedReportType = binding.rgReportType.checkedRadioButtonId
        val scope = binding.spinnerReportScope.selectedItem?.toString() ?: "All Items Scope"

        lifecycleScope.launch {
            try {
                val pdfDocument = PdfDocument()
                // A4 size page: 595 x 842 points
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas

                val titlePaint = Paint().apply {
                    color = Color.BLACK
                    textSize = 18f
                    isFakeBoldText = true
                }
                val headerPaint = Paint().apply {
                    color = Color.DKGRAY
                    textSize = 12f
                    isFakeBoldText = true
                }
                val textPaint = Paint().apply {
                    color = Color.BLACK
                    textSize = 10f
                }
                val linePaint = Paint().apply {
                    color = Color.LTGRAY
                    strokeWidth = 1f
                }

                // Header
                canvas.drawText("Roomies - Hostel Management System Report", 40f, 50f, titlePaint)
                canvas.drawText("Generated on: " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()), 40f, 75f, textPaint)
                canvas.drawText("Filter Scope: $scope", 40f, 95f, textPaint)
                canvas.drawLine(40f, 105f, 555f, 105f, linePaint)

                var y = 140f

                when (selectedReportType) {
                    R.id.rbStudentList -> {
                        canvas.drawText("Student Directory Report", 40f, 125f, headerPaint)
                        canvas.drawText("Roll No", 40f, y, headerPaint)
                        canvas.drawText("Email Address", 140f, y, headerPaint)
                        canvas.drawText("Dept", 360f, y, headerPaint)
                        canvas.drawText("Room No", 460f, y, headerPaint)
                        canvas.drawLine(40f, y + 5, 555f, y + 5, linePaint)
                        y += 24f

                        val list = repository.getAllStudentProfiles()
                        list.forEach {
                            if (y < 800) {
                                canvas.drawText(it.rollNo.ifEmpty { "-" }, 40f, y, textPaint)
                                canvas.drawText(it.email, 140f, y, textPaint)
                                canvas.drawText(it.department.ifEmpty { "-" }, 360f, y, textPaint)
                                canvas.drawText(it.roomNumber.ifEmpty { "Unassigned" }, 460f, y, textPaint)
                                y += 20f
                            }
                        }
                    }
                    R.id.rbRoomOccupancy -> {
                        canvas.drawText("Room Occupancy & Bed Status", 40f, 125f, headerPaint)
                        canvas.drawText("Room No", 40f, y, headerPaint)
                        canvas.drawText("Block Name", 140f, y, headerPaint)
                        canvas.drawText("Occupancy", 280f, y, headerPaint)
                        canvas.drawText("Capacity", 380f, y, headerPaint)
                        canvas.drawText("Status", 480f, y, headerPaint)
                        canvas.drawLine(40f, y + 5, 555f, y + 5, linePaint)
                        y += 24f

                        val rooms = repository.getRooms()
                        rooms.forEach {
                            if (y < 800) {
                                canvas.drawText(it.roomNumber, 40f, y, textPaint)
                                canvas.drawText(it.block, 140f, y, textPaint)
                                canvas.drawText(it.currentOccupancy.toString(), 280f, y, textPaint)
                                canvas.drawText(it.capacity.toString(), 380f, y, textPaint)
                                canvas.drawText(it.status, 480f, y, textPaint)
                                y += 20f
                            }
                        }
                    }
                    R.id.rbFineCollection -> {
                        canvas.drawText("Fine Collection Summaries", 40f, 125f, headerPaint)
                        canvas.drawText("Type", 40f, y, headerPaint)
                        canvas.drawText("Student Email", 160f, y, headerPaint)
                        canvas.drawText("Amount", 360f, y, headerPaint)
                        canvas.drawText("Payment Status", 460f, y, headerPaint)
                        canvas.drawLine(40f, y + 5, 555f, y + 5, linePaint)
                        y += 24f

                        var fines = repository.getFines()
                        if (scope == "Filter Active Only") {
                            fines = fines.filter { it.status == "Unpaid" }
                        } else if (scope == "Filter Closed Only") {
                            fines = fines.filter { it.status == "Paid" }
                        }

                        fines.forEach {
                            if (y < 800) {
                                canvas.drawText(it.type, 40f, y, textPaint)
                                canvas.drawText(it.studentId, 160f, y, textPaint)
                                canvas.drawText("₹" + "%.2f".format(it.amount), 360f, y, textPaint)
                                canvas.drawText(it.status, 460f, y, textPaint)
                                y += 20f
                            }
                        }
                    }
                    R.id.rbComplaintsReport -> {
                        canvas.drawText("Complaints Summary Report", 40f, 125f, headerPaint)
                        canvas.drawText("Category", 40f, y, headerPaint)
                        canvas.drawText("Complaint Title", 130f, y, headerPaint)
                        canvas.drawText("Submitted By", 350f, y, headerPaint)
                        canvas.drawText("Status", 470f, y, headerPaint)
                        canvas.drawLine(40f, y + 5, 555f, y + 5, linePaint)
                        y += 24f

                        var complaints = repository.getComplaints()
                        if (scope == "Filter Active Only") {
                            complaints = complaints.filter { it.status != "Resolved" && it.status != "Closed" }
                        } else if (scope == "Filter Closed Only") {
                            complaints = complaints.filter { it.status == "Resolved" || it.status == "Closed" }
                        }

                        complaints.forEach {
                            if (y < 800) {
                                canvas.drawText(it.category, 40f, y, textPaint)
                                // Truncate title if too long to fit in pdf column
                                val shortTitle = if (it.title.length > 30) it.title.take(28) + ".." else it.title
                                canvas.drawText(shortTitle, 130f, y, textPaint)
                                canvas.drawText(it.studentId.substringBefore("@"), 350f, y, textPaint)
                                canvas.drawText(it.status, 470f, y, textPaint)
                                y += 20f
                            }
                        }
                    }
                }

                pdfDocument.finishPage(page)

                // Save to file
                val reportsDir = File(requireContext().getExternalFilesDir(null), "Reports")
                if (!reportsDir.exists()) {
                    reportsDir.mkdirs()
                }

                val fileName = "RoomiesReport_" + System.currentTimeMillis() + ".pdf"
                val file = File(reportsDir, fileName)
                val fos = FileOutputStream(file)
                pdfDocument.writeTo(fos)
                pdfDocument.close()
                fos.close()

                Toast.makeText(context, "PDF Report exported successfully!\nPath: ${file.absolutePath}", Toast.LENGTH_LONG).show()

            } catch (e: Exception) {
                Toast.makeText(context, "Error exporting PDF: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.btnExportPDF.isEnabled = true
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
