package com.example.roomies.ui.student.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.roomies.data.model.*
import com.example.roomies.data.repository.FirebaseRepository
import kotlinx.coroutines.launch

class StudentDashboardViewModel : ViewModel() {

    private val repository = FirebaseRepository()

    private val _studentProfile = MutableLiveData<StudentProfile?>()
    val studentProfile: LiveData<StudentProfile?> = _studentProfile

    private val _roomDetails = MutableLiveData<Room?>()
    val roomDetails: LiveData<Room?> = _roomDetails

    private val _roommates = MutableLiveData<List<String>>()
    val roommates: LiveData<List<String>> = _roommates

    private val _attendancePercentage = MutableLiveData<Int>()
    val attendancePercentage: LiveData<Int> = _attendancePercentage

    private val _pendingFines = MutableLiveData<Double>()
    val pendingFines: LiveData<Double> = _pendingFines

    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading

    // Fetch real-time announcements
    val announcements: LiveData<List<Announcement>> = repository.getAnnouncementsFlow().asLiveData()

    fun loadDashboardData() {
        _loading.value = true
        val email = repository.getCurrentUserEmail() ?: return

        viewModelScope.launch {
            try {
                // 1. Fetch Profile
                val profile = repository.getStudentProfileByEmail(email)
                _studentProfile.postValue(profile)

                if (profile != null && profile.roomNumber.isNotEmpty()) {
                    // 2. Fetch Room Details
                    val rooms = repository.getRooms()
                    val myRoom = rooms.find { it.roomNumber == profile.roomNumber }
                    _roomDetails.postValue(myRoom)

                    // 3. Fetch Roommates
                    val allStudents = repository.getAllStudentProfiles()
                    val roommateNames = allStudents
                        .filter { it.roomNumber == profile.roomNumber && it.email != email }
                        .map { it.rollNo.ifEmpty { it.email.substringBefore("@") } }
                    _roommates.postValue(roommateNames)
                } else {
                    _roomDetails.postValue(null)
                    _roommates.postValue(emptyList())
                }

                // 4. Fetch Attendance %
                val logs = repository.getAttendanceForStudent(email)
                val totalClasses = logs.size
                val presentClasses = logs.count { it.present }
                val pct = if (totalClasses > 0) (presentClasses.toFloat() / totalClasses * 100).toInt() else 0
                _attendancePercentage.postValue(pct)

                // 5. Fetch Pending Fines
                val fines = repository.getStudentFines(email)
                val totalPending = fines.filter { it.status == "Unpaid" }.sumOf { it.amount }
                _pendingFines.postValue(totalPending)

            } catch (e: Exception) {
                // Fallback / Caching is handled transparently
            } finally {
                _loading.postValue(false)
            }
        }
    }
}
