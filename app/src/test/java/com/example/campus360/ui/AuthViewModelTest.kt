package com.example.campus360.ui

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import model.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun init_checksCurrentUser() {
        val mockAuth = Mockito.mock(FirebaseAuth::class.java)
        val mockRepo = Mockito.mock(AuthRepository::class.java)
        val mockUser = Mockito.mock(FirebaseUser::class.java)

        Mockito.`when`(mockRepo.currentUser).thenReturn(mockUser)

        val viewModel = AuthViewModel(mockRepo, mockAuth)

        Assert.assertEquals(mockUser, viewModel.user.value)
        Mockito.verify(mockAuth).addAuthStateListener(Mockito.any())
    }

    @Test
    fun signOut_callsRepository() {
        val mockAuth = Mockito.mock(FirebaseAuth::class.java)
        val mockRepo = Mockito.mock(AuthRepository::class.java)

        val viewModel = AuthViewModel(mockRepo, mockAuth)
        viewModel.signOut()

        Mockito.verify(mockRepo).signOut()
    }

    @Test
    fun signIn_callsRepository() = runTest {
        val mockAuth = Mockito.mock(FirebaseAuth::class.java)
        val mockRepo = Mockito.mock(AuthRepository::class.java)
        
        Mockito.`when`(mockRepo.signIn("test@example.com", "password"))
            .thenReturn(Result.success(null))

        val viewModel = AuthViewModel(mockRepo, mockAuth)
        val error = viewModel.signIn("test@example.com", "password")

        Mockito.verify(mockRepo).signIn("test@example.com", "password")
        Assert.assertNull(error) // Success returns null error message
    }

    @Test
    fun signUp_callsRepository() = runTest {
        val mockAuth = Mockito.mock(FirebaseAuth::class.java)
        val mockRepo = Mockito.mock(AuthRepository::class.java)
        
        Mockito.`when`(mockRepo.signUp("test@example.com", "password"))
            .thenReturn(Result.success(null))

        val viewModel = AuthViewModel(mockRepo, mockAuth)
        val error = viewModel.signUp("test@example.com", "password")

        Mockito.verify(mockRepo).signUp("test@example.com", "password")
        Assert.assertNull(error)
    }
}