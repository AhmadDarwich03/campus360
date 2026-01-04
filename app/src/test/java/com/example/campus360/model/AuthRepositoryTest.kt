package com.example.campus360.model

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import model.AuthRepository
import org.junit.Assert
import org.junit.Test
import org.mockito.Mockito

class AuthRepositoryTest {

    @Test
    fun signOut_callsAuthSignOut() {
        // Create a mock FirebaseAuth
        val mockAuth = Mockito.mock(FirebaseAuth::class.java)

        // Inject it into the repository
        val repository = AuthRepository(mockAuth)

        // Perform action
        repository.signOut()

        // Verify the interaction
        Mockito.verify(mockAuth).signOut()
    }

    @Test
    fun currentUser_returnsAuthCurrentUser() {
        val mockAuth = Mockito.mock(FirebaseAuth::class.java)
        val mockUser = Mockito.mock(FirebaseUser::class.java)

        // Stub the method
        Mockito.`when`(mockAuth.currentUser).thenReturn(mockUser)

        val repository = AuthRepository(mockAuth)

        Assert.assertEquals(mockUser, repository.currentUser)
    }

}