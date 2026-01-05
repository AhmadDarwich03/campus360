package com.example.campus360.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext // IMPORTED
import androidx.compose.ui.res.stringResource   // IMPORTED
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.campus360.R                // IMPORTED
import com.example.campus360.ui.AuthViewModel
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    viewModel: AuthViewModel
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current // Need context for non-UI strings

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // FIX: stringResource
            Text(text = stringResource(R.string.login_welcome), style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(32.dp))

            TextField(
                value = email,
                onValueChange = { email = it },
                // FIX: stringResource
                label = { Text(stringResource(R.string.label_email)) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))

            TextField(
                value = password,
                onValueChange = { password = it },
                // FIX: stringResource
                label = { Text(stringResource(R.string.label_password)) },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    scope.launch {
                        isLoading = true
                        val error = viewModel.signIn(email, password)
                        isLoading = false
                        if (error == null) {
                            onLoginSuccess()
                        } else {
                            // FIX: Use context.getString for logic errors
                            val defaultError = context.getString(R.string.error_unknown)
                            snackbarHostState.showSnackbar(error ?: defaultError)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                // FIX: stringResource
                Text(stringResource(R.string.btn_sign_in))
            }
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = {
                    scope.launch {
                        isLoading = true
                        val error = viewModel.signUp(email, password)
                        isLoading = false
                        if (error == null) {
                            onLoginSuccess()
                        } else {
                            // FIX: Use context.getString for logic errors
                            val defaultError = context.getString(R.string.error_unknown)
                            snackbarHostState.showSnackbar(error ?: defaultError)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                // FIX: stringResource
                Text(stringResource(R.string.btn_create_account))
            }

            if (isLoading) {
                Spacer(modifier = Modifier.height(16.dp))
                CircularProgressIndicator()
            }
        }
    }
}