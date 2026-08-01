package com.example.roomies.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roomies.data.model.User
import com.example.roomies.data.repository.FirebaseRepository
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class LoginViewModel : ViewModel() {

    private val repository = FirebaseRepository()

    private val _loginState = MutableLiveData<LoginResult>()
    val loginState: LiveData<LoginResult> = _loginState

    fun login(email: String, password: String) {
        _loginState.value = LoginResult.Loading

        viewModelScope.launch {
            try {
                val user = repository.login(email, password)
                _loginState.postValue(LoginResult.Success(user))
            } catch (e: Exception) {
                // Check for Auto-Seed Admin credentials: admin@roomies.com / admin123
                if (email == "admin@roomies.com" && password == "admin123") {
                    try {
                        autoSeedAdmin()
                    } catch (seedEx: Exception) {
                        _loginState.postValue(LoginResult.Error(seedEx.message ?: "Authentication failed"))
                    }
                } else {
                    // Try student auto-registration if admin created their profile in Firestore
                    try {
                        autoRegisterStudent(email, password)
                    } catch (studentEx: Exception) {
                        _loginState.postValue(LoginResult.Error(e.message ?: "Authentication failed"))
                    }
                }
            }
        }
    }

    private suspend fun autoSeedAdmin() {
        val auth = FirebaseAuth.getInstance()
        val db = FirebaseFirestore.getInstance()
        
        // 1. Create firebase auth user
        val authResult = auth.createUserWithEmailAndPassword("admin@roomies.com", "admin123").await()
        val uid = authResult.user?.uid ?: throw Exception("Failed to retrieve user uid")
        
        // 2. Create firestore user document
        val adminUser = User(uid = uid, role = "admin", email = "admin@roomies.com", name = "Hostel Admin")
        db.collection("users").document(uid).set(adminUser).await()
        
        // 3. Post success state
        _loginState.postValue(LoginResult.Success(adminUser))
    }

    private suspend fun autoRegisterStudent(email: String, password: String) {
        val db = FirebaseFirestore.getInstance()
        val auth = FirebaseAuth.getInstance()

        // Check if student profile was created by admin in Firestore users collection (queried by email)
        val querySnap = db.collection("users")
            .whereEqualTo("email", email)
            .whereEqualTo("role", "student")
            .get()
            .await()

        if (querySnap.isEmpty) {
            throw Exception("Student record not found in database. Contact administrator.")
        }

        val doc = querySnap.documents[0]
        val name = doc.getString("name") ?: "Student"
        val oldUid = doc.id

        // Create the user in FirebaseAuth
        val authResult = auth.createUserWithEmailAndPassword(email, password).await()
        val newUid = authResult.user?.uid ?: throw Exception("Auth registration failed")

        // Update UID in Firestore collections
        val updatedUser = User(uid = newUid, role = "student", email = email, name = name)
        
        // Write the new user details, and clean up the old placeholder document if necessary
        db.collection("users").document(newUid).set(updatedUser).await()
        if (oldUid != newUid) {
            db.collection("users").document(oldUid).delete().await()
        }

        _loginState.postValue(LoginResult.Success(updatedUser))
    }

    // Custom Await helper to avoid kotlinx-coroutines-play-services dependency issues
    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
    }
}

sealed class LoginResult {
    object Loading : LoginResult()
    data class Success(val user: User) : LoginResult()
    data class Error(val message: String) : LoginResult()
}
