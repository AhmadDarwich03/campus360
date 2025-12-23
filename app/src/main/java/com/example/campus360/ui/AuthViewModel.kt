package com.example.campus360.ui

import androidx.lifecycle.ViewModel
import com.example.campus360.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AuthViewModel : ViewModel() {
    private val repository = AuthRepository()

    private val _user = MutableStateFlow<FirebaseUser?>(repository.currentUser)
    val user: StateFlow<FirebaseUser?> = _user.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        _user.value = auth.currentUser
    }

    init {
        FirebaseAuth.getInstance().addAuthStateListener(authStateListener)
    }

    override fun onCleared() {
        super.onCleared()
        FirebaseAuth.getInstance().removeAuthStateListener(authStateListener)
    }

    suspend fun signIn(email: String, pass: String): String? {
        val result = repository.signIn(email, pass)
        return result.exceptionOrNull()?.message
    }

    suspend fun signUp(email: String, pass: String): String? {
        val result = repository.signUp(email, pass)
        return result.exceptionOrNull()?.message
    }

    fun signOut() {
        repository.signOut()
    }
}
