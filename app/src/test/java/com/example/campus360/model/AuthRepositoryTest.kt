package com.example.campus360.model

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import model.AuthRepository
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations

class AuthRepositoryTest {

    @Mock
    private lateinit var mockAuth: FirebaseAuth

    @Mock
    private lateinit var mockUser: FirebaseUser

    private lateinit var repository: AuthRepository

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)

        repository = AuthRepository(mockAuth)
    }

    @Test
    fun signOut_callsAuthSignOut() {
        // Perform action
        repository.signOut()

        verify(mockAuth).signOut()
    }

    @Test
    fun currentUser_returnsAuthCurrentUser() {
        `when`(mockAuth.currentUser).thenReturn(mockUser)

        val result = repository.currentUser

        assertEquals(mockUser, result)
    }

    @Test
    fun currentUser_returnsNull_whenNotLoggedIn() {
        `when`(mockAuth.currentUser).thenReturn(null)

        val result = repository.currentUser

        assertEquals(null, result)
    }
}