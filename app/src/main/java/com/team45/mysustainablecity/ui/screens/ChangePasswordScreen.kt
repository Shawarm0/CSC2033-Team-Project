package com.team45.mysustainablecity.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.team45.mysustainablecity.ui.components.AppButton
import com.team45.mysustainablecity.ui.components.PasswordTextField
import com.team45.mysustainablecity.viewmodel.AuthViewModel

/** Screen for changing the user's password, requiring the current password for verification. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangePasswordScreen(
    navController: NavController,
    authViewModel: AuthViewModel
) {
    val isLoading by authViewModel.isLoading.collectAsState()
    val operationSuccess by authViewModel.operationSuccess.collectAsState()
    val errorState by authViewModel.errorState.collectAsState()
    val focusManager = LocalFocusManager.current

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    val passwordsMatch = newPassword == confirmPassword
    val confirmError = confirmPassword.isNotEmpty() && !passwordsMatch

    val canSubmit = currentPassword.isNotBlank() && newPassword.isNotBlank() &&
            confirmPassword.isNotBlank() && passwordsMatch && !isLoading

    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(Unit) {
        onDispose {
            authViewModel.clearOperationSuccess()
            authViewModel.clearError()
        }
    }

    LaunchedEffect(operationSuccess) {
        when (operationSuccess) {
            true -> {
                authViewModel.clearOperationSuccess()
                navController.popBackStack()
            }
            false -> {
                val message = errorState ?: "Something went wrong"
                snackbarHostState.showSnackbar(message)
                authViewModel.clearOperationSuccess()
            }
            null -> Unit
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Change Password", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            PasswordTextField(
                value = currentPassword,
                onValueChange = { currentPassword = it },
                label = "Current Password",
                modifier = Modifier.fillMaxWidth()
            )

            PasswordTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = "New Password",
                modifier = Modifier.fillMaxWidth()
            )

            PasswordTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = "Confirm New Password",
                modifier = Modifier.fillMaxWidth(),
                isError = confirmError,
                errorMessage = if (confirmError) "Passwords do not match" else null
            )

            Spacer(modifier = Modifier.height(4.dp))

            errorState?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }

            AppButton(
                text = if (isLoading) "Updating…" else "Update Password",
                enabled = canSubmit,
                modifier = Modifier.width(220.dp),
                onClick = {
                    focusManager.clearFocus()
                    authViewModel.updatePassword(currentPassword, newPassword)
                }
            )
        }
    }
}
