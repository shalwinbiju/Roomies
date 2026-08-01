package com.example.roomies.data.repository

import android.net.Uri
import com.example.roomies.data.model.*
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class FirebaseRepository {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()

    init {
        // Enable Firestore offline persistence
        val settings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .build()
        db.firestoreSettings = settings
    }

    // --- Authentication ---

    fun getCurrentUserUid(): String? = auth.currentUser?.uid

    fun getCurrentUserEmail(): String? = auth.currentUser?.email

    fun isUserLoggedIn(): Boolean = auth.currentUser != null

    suspend fun login(email: String, password: String): User = suspendCancellableCoroutine { cont ->
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid ?: ""
                db.collection("users").document(uid).get()
                    .addOnSuccessListener { document ->
                        val user = document.toObject(User::class.java) ?: User(uid = uid, email = email, role = "student")
                        cont.resume(user)
                    }
                    .addOnFailureListener { e ->
                        // Fallback in case user document is not created yet
                        cont.resume(User(uid = uid, email = email, role = "student"))
                    }
            }
            .addOnFailureListener { e ->
                cont.resumeWithException(e)
            }
    }

    fun logout() {
        auth.signOut()
    }

    suspend fun sendPasswordResetEmail(email: String): Unit = suspendCancellableCoroutine { cont ->
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    // --- User Profile Details ---

    suspend fun getUserDetails(uid: String): User = suspendCancellableCoroutine { cont ->
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                val user = doc.toObject(User::class.java) ?: User()
                cont.resume(user)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun saveUserDetails(user: User): Unit = suspendCancellableCoroutine { cont ->
        db.collection("users").document(user.uid).set(user)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    // --- Student Management ---

    suspend fun addStudent(profile: StudentProfile, initialUser: User): Unit = suspendCancellableCoroutine { cont ->
        // To add a student, we first write their user entry, then student_profile
        // Note: Creating authentication accounts is usually done via FirebaseAuth.
        // For simplicity, we store student records in users collection and student_profiles collection.
        db.runTransaction { transaction ->
            val userRef = db.collection("users").document(initialUser.uid)
            val profileRef = db.collection("student_profiles").document(profile.email)
            
            transaction.set(userRef, initialUser)
            transaction.set(profileRef, profile)
            
            // If room is assigned, we should increment room occupancy
            if (profile.roomNumber.isNotEmpty()) {
                val roomRef = db.collection("rooms").document(profile.roomNumber)
                val roomSnap = transaction.get(roomRef)
                if (roomSnap.exists()) {
                    val currentOccupancy = roomSnap.getLong("currentOccupancy") ?: 0L
                    val capacity = roomSnap.getLong("capacity") ?: 4L
                    if (currentOccupancy < capacity) {
                        transaction.update(roomRef, "currentOccupancy", currentOccupancy + 1)
                    }
                }
            }
        }.addOnSuccessListener {
            cont.resume(Unit)
        }.addOnFailureListener { e ->
            cont.resumeWithException(e)
        }
    }

    suspend fun updateStudent(profile: StudentProfile): Unit = suspendCancellableCoroutine { cont ->
        // Get old profile to see if room number changed
        db.collection("student_profiles").document(profile.email).get()
            .addOnSuccessListener { oldDoc ->
                val oldProfile = oldDoc.toObject(StudentProfile::class.java)
                val oldRoom = oldProfile?.roomNumber ?: ""
                val newRoom = profile.roomNumber

                db.runTransaction { transaction ->
                    val profileRef = db.collection("student_profiles").document(profile.email)
                    transaction.set(profileRef, profile)

                    // Also update users collection if it exists
                    val name = "${profile.rollNo} - ${profile.email.substringBefore("@")}"
                    // We need to look up uid by email to update the user details
                    // We will update the user collection separately or in code.
                    
                    if (oldRoom != newRoom) {
                        if (oldRoom.isNotEmpty()) {
                            val oldRoomRef = db.collection("rooms").document(oldRoom)
                            val snap = transaction.get(oldRoomRef)
                            if (snap.exists()) {
                                val occ = snap.getLong("currentOccupancy") ?: 0L
                                transaction.update(oldRoomRef, "currentOccupancy", (occ - 1).coerceAtLeast(0))
                            }
                        }
                        if (newRoom.isNotEmpty()) {
                            val newRoomRef = db.collection("rooms").document(newRoom)
                            val snap = transaction.get(newRoomRef)
                            if (snap.exists()) {
                                val occ = snap.getLong("currentOccupancy") ?: 0L
                                transaction.update(newRoomRef, "currentOccupancy", occ + 1)
                            }
                        }
                    }
                }.addOnSuccessListener {
                    cont.resume(Unit)
                }.addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
            }
            .addOnFailureListener { e ->
                cont.resumeWithException(e)
            }
    }

    suspend fun deleteStudent(email: String, uid: String): Unit = suspendCancellableCoroutine { cont ->
        db.collection("student_profiles").document(email).get()
            .addOnSuccessListener { doc ->
                val profile = doc.toObject(StudentProfile::class.java)
                val room = profile?.roomNumber ?: ""

                db.runTransaction { transaction ->
                    val profileRef = db.collection("student_profiles").document(email)
                    val userRef = db.collection("users").document(uid)
                    
                    transaction.delete(profileRef)
                    transaction.delete(userRef)

                    if (room.isNotEmpty()) {
                        val roomRef = db.collection("rooms").document(room)
                        val snap = transaction.get(roomRef)
                        if (snap.exists()) {
                            val occ = snap.getLong("currentOccupancy") ?: 0L
                            transaction.update(roomRef, "currentOccupancy", (occ - 1).coerceAtLeast(0))
                        }
                    }
                }.addOnSuccessListener {
                    cont.resume(Unit)
                }.addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
            }
            .addOnFailureListener { e ->
                cont.resumeWithException(e)
            }
    }

    suspend fun getStudentProfileByEmail(email: String): StudentProfile? = suspendCancellableCoroutine { cont ->
        db.collection("student_profiles").document(email).get()
            .addOnSuccessListener { doc ->
                cont.resume(doc.toObject(StudentProfile::class.java))
            }
            .addOnFailureListener {
                cont.resume(null)
            }
    }

    suspend fun getAllStudentProfiles(): List<StudentProfile> = suspendCancellableCoroutine { cont ->
        db.collection("student_profiles").get()
            .addOnSuccessListener { result ->
                val list = result.mapNotNull { it.toObject(StudentProfile::class.java) }
                cont.resume(list)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    // --- Room Management ---

    suspend fun getRooms(): List<Room> = suspendCancellableCoroutine { cont ->
        db.collection("rooms").get()
            .addOnSuccessListener { result ->
                val list = result.mapNotNull { it.toObject(Room::class.java) }
                cont.resume(list)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun saveRoom(room: Room): Unit = suspendCancellableCoroutine { cont ->
        db.collection("rooms").document(room.roomNumber).set(room)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun allocateRoom(studentEmail: String, roomNumber: String): Unit = suspendCancellableCoroutine { cont ->
        db.collection("student_profiles").document(studentEmail).get()
            .addOnSuccessListener { doc ->
                val profile = doc.toObject(StudentProfile::class.java)
                if (profile == null) {
                    cont.resumeWithException(Exception("Student profile not found"))
                    return@addOnSuccessListener
                }
                
                val updatedProfile = profile.copy(roomNumber = roomNumber)
                
                db.runTransaction { transaction ->
                    val profileRef = db.collection("student_profiles").document(studentEmail)
                    transaction.set(profileRef, updatedProfile)
                    
                    // Increment new room occupancy
                    val roomRef = db.collection("rooms").document(roomNumber)
                    val roomSnap = transaction.get(roomRef)
                    if (roomSnap.exists()) {
                        val occ = roomSnap.getLong("currentOccupancy") ?: 0L
                        transaction.update(roomRef, "currentOccupancy", occ + 1)
                    }
                }.addOnSuccessListener {
                    cont.resume(Unit)
                }.addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun transferRoom(studentEmail: String, oldRoomNumber: String, newRoomNumber: String): Unit = suspendCancellableCoroutine { cont ->
        db.collection("student_profiles").document(studentEmail).get()
            .addOnSuccessListener { doc ->
                val profile = doc.toObject(StudentProfile::class.java) ?: return@addOnSuccessListener cont.resumeWithException(Exception("Student not found"))
                val updatedProfile = profile.copy(roomNumber = newRoomNumber)

                db.runTransaction { transaction ->
                    transaction.set(db.collection("student_profiles").document(studentEmail), updatedProfile)

                    if (oldRoomNumber.isNotEmpty()) {
                        val oldRef = db.collection("rooms").document(oldRoomNumber)
                        val snap = transaction.get(oldRef)
                        if (snap.exists()) {
                            val occ = snap.getLong("currentOccupancy") ?: 0L
                            transaction.update(oldRef, "currentOccupancy", (occ - 1).coerceAtLeast(0))
                        }
                    }

                    if (newRoomNumber.isNotEmpty()) {
                        val newRef = db.collection("rooms").document(newRoomNumber)
                        val snap = transaction.get(newRef)
                        if (snap.exists()) {
                            val occ = snap.getLong("currentOccupancy") ?: 0L
                            transaction.update(newRef, "currentOccupancy", occ + 1)
                        }
                    }
                }.addOnSuccessListener {
                    cont.resume(Unit)
                }.addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun vacateRoom(studentEmail: String, roomNumber: String): Unit = suspendCancellableCoroutine { cont ->
        db.collection("student_profiles").document(studentEmail).get()
            .addOnSuccessListener { doc ->
                val profile = doc.toObject(StudentProfile::class.java) ?: return@addOnSuccessListener cont.resumeWithException(Exception("Student not found"))
                val updatedProfile = profile.copy(roomNumber = "")

                db.runTransaction { transaction ->
                    transaction.set(db.collection("student_profiles").document(studentEmail), updatedProfile)

                    if (roomNumber.isNotEmpty()) {
                        val ref = db.collection("rooms").document(roomNumber)
                        val snap = transaction.get(ref)
                        if (snap.exists()) {
                            val occ = snap.getLong("currentOccupancy") ?: 0L
                            transaction.update(ref, "currentOccupancy", (occ - 1).coerceAtLeast(0))
                        }
                    }
                }.addOnSuccessListener {
                    cont.resume(Unit)
                }.addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    // --- Attendance Module ---

    suspend fun markAttendance(attendanceList: List<Attendance>): Unit = suspendCancellableCoroutine { cont ->
        val batch = db.batch()
        attendanceList.forEach { att ->
            val ref = db.collection("attendance").document(att.id)
            batch.set(ref, att)
        }
        batch.commit()
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun getAttendanceByDate(date: String): List<Attendance> = suspendCancellableCoroutine { cont ->
        db.collection("attendance").whereEqualTo("date", date).get()
            .addOnSuccessListener { result ->
                val list = result.mapNotNull { it.toObject(Attendance::class.java) }
                cont.resume(list)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun getAttendanceForStudent(studentId: String): List<Attendance> = suspendCancellableCoroutine { cont ->
        db.collection("attendance").whereEqualTo("studentId", studentId).get()
            .addOnSuccessListener { result ->
                val list = result.mapNotNull { it.toObject(Attendance::class.java) }
                cont.resume(list)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    // --- Fine Management ---

    suspend fun addFine(fine: Fine): Unit = suspendCancellableCoroutine { cont ->
        db.collection("fines").document(fine.id).set(fine)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun updateFineStatus(fineId: String, status: String): Unit = suspendCancellableCoroutine { cont ->
        db.collection("fines").document(fineId).update("status", status)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun getFines(): List<Fine> = suspendCancellableCoroutine { cont ->
        db.collection("fines").orderBy("timestamp", Query.Direction.DESCENDING).get()
            .addOnSuccessListener { result ->
                val list = result.mapNotNull { it.toObject(Fine::class.java) }
                cont.resume(list)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun getStudentFines(studentId: String): List<Fine> = suspendCancellableCoroutine { cont ->
        db.collection("fines").whereEqualTo("studentId", studentId).get()
            .addOnSuccessListener { result ->
                val list = result.mapNotNull { it.toObject(Fine::class.java) }
                cont.resume(list)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    // --- Complaint Management ---

    suspend fun addComplaint(complaint: Complaint): Unit = suspendCancellableCoroutine { cont ->
        db.collection("complaints").document(complaint.id).set(complaint)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun updateComplaint(complaint: Complaint): Unit = suspendCancellableCoroutine { cont ->
        db.collection("complaints").document(complaint.id).set(complaint)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun getComplaints(): List<Complaint> = suspendCancellableCoroutine { cont ->
        db.collection("complaints").orderBy("timestamp", Query.Direction.DESCENDING).get()
            .addOnSuccessListener { result ->
                val list = result.mapNotNull { it.toObject(Complaint::class.java) }
                cont.resume(list)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun getStudentComplaints(studentId: String): List<Complaint> = suspendCancellableCoroutine { cont ->
        db.collection("complaints").whereEqualTo("studentId", studentId).get()
            .addOnSuccessListener { result ->
                val list = result.mapNotNull { it.toObject(Complaint::class.java) }
                cont.resume(list)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    // --- Resource Management ---

    suspend fun getResources(): List<Resource> = suspendCancellableCoroutine { cont ->
        db.collection("resources").get()
            .addOnSuccessListener { result ->
                val list = result.mapNotNull { it.toObject(Resource::class.java) }
                cont.resume(list)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun addResource(resource: Resource): Unit = suspendCancellableCoroutine { cont ->
        db.collection("resources").document(resource.id).set(resource)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun submitResourceRequest(request: ResourceRequest): Unit = suspendCancellableCoroutine { cont ->
        db.collection("resource_requests").document(request.id).set(request)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun getResourceRequests(): List<ResourceRequest> = suspendCancellableCoroutine { cont ->
        db.collection("resource_requests").orderBy("requestDate", Query.Direction.DESCENDING).get()
            .addOnSuccessListener { result ->
                val list = result.mapNotNull { it.toObject(ResourceRequest::class.java) }
                cont.resume(list)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun getStudentResourceRequests(studentId: String): List<ResourceRequest> = suspendCancellableCoroutine { cont ->
        db.collection("resource_requests").whereEqualTo("studentId", studentId).get()
            .addOnSuccessListener { result ->
                val list = result.mapNotNull { it.toObject(ResourceRequest::class.java) }
                cont.resume(list)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun updateResourceRequestStatus(requestId: String, status: String, resourceId: String, qtyChange: Int): Unit = suspendCancellableCoroutine { cont ->
        db.runTransaction { transaction ->
            val requestRef = db.collection("resource_requests").document(requestId)
            transaction.update(requestRef, "status", status)

            if (qtyChange != 0) {
                val resRef = db.collection("resources").document(resourceId)
                val snap = transaction.get(resRef)
                if (snap.exists()) {
                    val avail = snap.getLong("availableQuantity") ?: 0L
                    transaction.update(resRef, "availableQuantity", (avail + qtyChange).coerceAtLeast(0L))
                }
            }
        }.addOnSuccessListener {
            cont.resume(Unit)
        }.addOnFailureListener { e ->
            cont.resumeWithException(e)
        }
    }

    // --- Announcements (Real-time Flow Listener) ---

    fun getAnnouncementsFlow(): Flow<List<Announcement>> = callbackFlow {
        val listenerRegistration = db.collection("announcements")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { querySnapshot, firebaseFirestoreException ->
                if (firebaseFirestoreException != null) {
                    close(firebaseFirestoreException)
                    return@addSnapshotListener
                }
                val list = querySnapshot?.mapNotNull { it.toObject(Announcement::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { listenerRegistration.remove() }
    }

    suspend fun addAnnouncement(announcement: Announcement): Unit = suspendCancellableCoroutine { cont ->
        db.collection("announcements").document(announcement.id).set(announcement)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun deleteAnnouncement(id: String): Unit = suspendCancellableCoroutine { cont ->
        db.collection("announcements").document(id).delete()
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    // --- Notifications ---

    fun getNotificationsFlow(userId: String): Flow<List<Notification>> = callbackFlow {
        // Fetch notifications specific to user or global notifications (userId = "all")
        val listenerRegistration = db.collection("notifications")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { querySnapshot, firebaseFirestoreException ->
                if (firebaseFirestoreException != null) {
                    close(firebaseFirestoreException)
                    return@addSnapshotListener
                }
                val list = querySnapshot?.mapNotNull { it.toObject(Notification::class.java) } ?: emptyList()
                // Filter notifications manually (since standard compound indexes might be missing)
                val filteredList = list.filter { it.userId == userId || it.userId == "all" }
                trySend(filteredList)
            }
        awaitClose { listenerRegistration.remove() }
    }

    suspend fun addNotification(notification: Notification): Unit = suspendCancellableCoroutine { cont ->
        db.collection("notifications").document(notification.id).set(notification)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun markNotificationAsRead(id: String): Unit = suspendCancellableCoroutine { cont ->
        db.collection("notifications").document(id).update("read", true)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    // --- Storage Photo Upload ---

    suspend fun uploadProfilePhoto(uid: String, fileUri: Uri): String = suspendCancellableCoroutine { cont ->
        val fileRef = storage.reference.child("profile_photos/$uid.jpg")
        fileRef.putFile(fileUri)
            .addOnSuccessListener {
                fileRef.downloadUrl.addOnSuccessListener { downloadUri ->
                    cont.resume(downloadUri.toString())
                }.addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
            }
            .addOnFailureListener { e ->
                cont.resumeWithException(e)
            }
    }
}
