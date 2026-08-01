package com.example.roomies.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roomies.data.model.User
import com.example.roomies.data.repository.FirebaseRepository
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {

    private val repository = FirebaseRepository()

    private val _userRole = MutableLiveData<String?>()
    val userRole: LiveData<String?> = _userRole

    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> = _currentUser

    val currentUserEmail: String?
        get() = repository.getCurrentUserEmail()

    init {
        checkUserSession()
    }

    fun isLoggedIn(): Boolean = repository.isUserLoggedIn()

    fun checkUserSession() {
        val uid = repository.getCurrentUserUid()
        if (uid != null) {
            viewModelScope.launch {
                try {
                    val user = repository.getUserDetails(uid)
                    _currentUser.postValue(user)
                    _userRole.postValue(user.role)
                } catch (e: Exception) {
                    // Caching/Offline fallback
                    _userRole.postValue("student")
                }
            }
        } else {
            _currentUser.postValue(null)
            _userRole.postValue(null)
        }
    }

    fun setUserSession(user: User) {
        _currentUser.value = user
        _userRole.value = user.role
    }

    fun logout() {
        repository.logout()
        _currentUser.value = null
        _userRole.value = null
    }
}
