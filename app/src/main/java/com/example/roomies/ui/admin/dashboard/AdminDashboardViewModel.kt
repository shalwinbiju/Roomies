package com.example.roomies.ui.admin.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roomies.data.model.*
import com.example.roomies.data.repository.FirebaseRepository
import kotlinx.coroutines.launch

class AdminDashboardViewModel : ViewModel() {

    private val repository = FirebaseRepository()

    private val _dashboardStats = MutableLiveData<DashboardStats>()
    val dashboardStats: LiveData<DashboardStats> = _dashboardStats

    private val _recentActivities = MutableLiveData<List<ActivityItem>>()
    val recentActivities: LiveData<List<ActivityItem>> = _recentActivities

    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading

    fun fetchStats() {
        _loading.value = true
        viewModelScope.launch {
            try {
                val students = repository.getAllStudentProfiles()
                val rooms = repository.getRooms()
                val complaints = repository.getComplaints()
                val fines = repository.getFines()
                
                // Fetch attendance for today's date "yyyy-MM-dd"
                val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
                val attendance = repository.getAttendanceByDate(todayStr)

                // Compute Stats
                val totalStudents = students.size
                val occupiedRooms = rooms.count { it.currentOccupancy > 0 }
                val availableRooms = rooms.count { it.status == "Available" && it.availableBeds > 0 }
                
                val presentCount = attendance.count { it.present }
                val attendanceTodayPct = if (attendance.isNotEmpty()) {
                    (presentCount.toFloat() / attendance.size * 100).toInt()
                } else 0

                val pendingComplaints = complaints.count { it.status == "Pending" }
                val pendingFineAmount = fines.filter { it.status == "Unpaid" }.sumOf { it.amount }

                val stats = DashboardStats(
                    totalStudents = totalStudents,
                    occupiedRooms = occupiedRooms,
                    availableRooms = availableRooms,
                    attendancePct = attendanceTodayPct,
                    pendingComplaints = pendingComplaints,
                    pendingFineAmount = pendingFineAmount
                )
                _dashboardStats.postValue(stats)

                // Synthesize Recent Activities from Complaints, Fines, and Students
                val activityList = mutableListOf<ActivityItem>()

                complaints.take(5).forEach {
                    activityList.add(
                        ActivityItem(
                            title = "Complaint: ${it.category}",
                            subtitle = "${it.studentName} filed a complaint: ${it.title}",
                            timestamp = it.timestamp,
                            type = "complaint"
                        )
                    )
                }

                fines.take(5).forEach {
                    activityList.add(
                        ActivityItem(
                            title = "Fine Issued: ${it.type}",
                            subtitle = "₹${it.amount} fine issued to ${it.studentName}",
                            timestamp = it.timestamp,
                            type = "fine"
                        )
                    )
                }

                students.take(5).forEach {
                    activityList.add(
                        ActivityItem(
                            title = "Student Directory",
                            subtitle = "${it.rollNo} joined hostel in Room ${it.roomNumber.ifEmpty { "Pending" }}",
                            timestamp = System.currentTimeMillis() - 86400000, // mock date yesterday
                            type = "student"
                        )
                    )
                }

                activityList.sortByDescending { it.timestamp }
                _recentActivities.postValue(activityList.take(6))

            } catch (e: Exception) {
                // Default fallback
            } finally {
                _loading.postValue(false)
            }
        }
    }
}

data class DashboardStats(
    val totalStudents: Int = 0,
    val occupiedRooms: Int = 0,
    val availableRooms: Int = 0,
    val attendancePct: Int = 0,
    val pendingComplaints: Int = 0,
    val pendingFineAmount: Double = 0.0
)

data class ActivityItem(
    val title: String,
    val subtitle: String,
    val timestamp: Long,
    val type: String
)
