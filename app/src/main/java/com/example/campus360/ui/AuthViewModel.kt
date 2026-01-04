package com.example.campus360.ui

import androidx.lifecycle.ViewModel
import model.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _user = MutableStateFlow<FirebaseUser?>(repository.currentUser)
    val user: StateFlow<FirebaseUser?> = _user.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        _user.value = firebaseAuth.currentUser
    }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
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
