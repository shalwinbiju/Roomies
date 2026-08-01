package com.example.roomies.data.model

import java.io.Serializable

data class User(
    val uid: String = "",
    val role: String = "", // "admin" or "student"
    val email: String = "",
    val name: String = ""
) : Serializable

data class StudentProfile(
    val rollNo: String = "",
    val department: String = "",
    val year: String = "",
    val phone: String = "",
    val email: String = "",
    val parentContact: String = "",
    val bloodGroup: String = "",
    val roomNumber: String = "",
    val profilePhoto: String = "",
    val emergencyContact: String = "",
    val address: String = ""
) : Serializable

data class Room(
    val roomNumber: String = "",
    val block: String = "",
    val floor: Int = 1,
    val capacity: Int = 4,
    val currentOccupancy: Int = 0,
    val status: String = "Available", // "Available", "Full", "Maintenance"
    val facilities: List<String> = emptyList()
) : Serializable {
    val availableBeds: Int
        get() = (capacity - currentOccupancy).coerceAtLeast(0)
}

data class Attendance(
    val id: String = "",
    val date: String = "", // "yyyy-MM-dd"
    val studentId: String = "",
    val studentName: String = "",
    val rollNo: String = "",
    val present: Boolean = false
) : Serializable

data class Complaint(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "", // "Electrical", "Plumbing", "Cleaning", "WiFi", "Furniture", "Security", "Others"
    val status: String = "Pending", // "Pending", "Assigned", "In Progress", "Resolved", "Closed"
    val timestamp: Long = System.currentTimeMillis(),
    val assignedTo: String = "",
    val remarks: String = ""
) : Serializable

data class Fine(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val amount: Double = 0.0,
    val type: String = "", // "Late Entry", "Property Damage", "Mess Fine", "Electricity", "Others"
    val description: String = "",
    val status: String = "Unpaid", // "Unpaid", "Paid"
    val timestamp: Long = System.currentTimeMillis()
) : Serializable

data class Resource(
    val id: String = "",
    val name: String = "", // "Projector", "Vacuum Cleaner", "Sports Equipment", "First Aid Kit", "Laundry Tokens"
    val type: String = "",
    val description: String = "",
    val totalQuantity: Int = 1,
    val availableQuantity: Int = 1
) : Serializable

data class ResourceRequest(
    val id: String = "",
    val resourceId: String = "",
    val resourceName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val rollNo: String = "",
    val roomNumber: String = "",
    val status: String = "Pending", // "Pending", "Approved", "Rejected", "Returned"
    val requestDate: Long = System.currentTimeMillis()
) : Serializable

data class Announcement(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val authorName: String = "Admin"
) : Serializable

data class Notification(
    val id: String = "",
    val userId: String = "", // uid or "all"
    val title: String = "",
    val message: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val read: Boolean = false
) : Serializable
