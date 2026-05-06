package com.team45.mysustainablecity.ui.screens

import android.util.Patterns
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.ui.components.AppButton
import com.team45.mysustainablecity.ui.components.CustomTextField
import com.team45.mysustainablecity.viewmodel.AuthViewModel

/** Screen for editing account settings: username, email, and password, with account deletion. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSettingsScreen(
    navController: NavController,
    authViewModel: AuthViewModel
) {
    val authUser by authViewModel.authState.collectAsState()
    val isLoading by authViewModel.isLoading.collectAsState()
    val operationSuccess by authViewModel.operationSuccess.collectAsState()
    val errorState by authViewModel.errorState.collectAsState()
    val focusManager = LocalFocusManager.current

    var username by remember(authUser) { mutableStateOf(authUser?.username ?: "") }
    var email by remember(authUser) { mutableStateOf(authUser?.email ?: "") }

    val emailValid = email.isEmpty() || Patterns.EMAIL_ADDRESS.matcher(email).matches()
    val usernameChanged = username.isNotBlank() && username != authUser?.username
    val emailChanged = email.isNotBlank() && email != authUser?.email && emailValid
    val hasChanges = usernameChanged || emailChanged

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
                snackbarHostState.showSnackbar("Updated successfully")
                authViewModel.clearOperationSuccess()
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
                title = { Text("Account", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = {
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("return_to_profile", true)
                        navController.popBackStack()
                    }) {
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
            CustomTextField(
                value = username,
                onValueChange = { username = it },
                label = "Username",
                placeholder = authUser?.username ?: "Enter username",
                modifier = Modifier.fillMaxWidth()
            )

            CustomTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                placeholder = authUser?.email ?: "Enter email",
                modifier = Modifier.fillMaxWidth(),
                isError = email.isNotEmpty() && !emailValid,
                errorMessage = if (email.isNotEmpty() && !emailValid) "Invalid email address" else null
            )

            Spacer(modifier = Modifier.height(4.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                ListItem(
                    headlineContent = {
                        Text("Change Password", style = MaterialTheme.typography.bodyLarge)
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                    },
                    modifier = Modifier.clickable {
                        navController.navigate(Screen.ChangePassword.route)
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }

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
                text = if (isLoading) "Saving…" else "Save Changes",
                enabled = hasChanges && !isLoading,
                modifier = Modifier.width(200.dp),
                onClick = {
                    focusManager.clearFocus()
                    if (usernameChanged) authViewModel.setUsername(username)
                    if (emailChanged) authViewModel.updateEmail(email)
                }
            )
        }
    }
}
