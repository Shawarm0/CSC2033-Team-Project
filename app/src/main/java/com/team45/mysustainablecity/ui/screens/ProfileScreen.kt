package com.team45.mysustainablecity.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.team45.mysustainablecity.Screen
import com.team45.mysustainablecity.viewmodel.AppTheme
import com.team45.mysustainablecity.viewmodel.AuthViewModel
import com.team45.mysustainablecity.viewmodel.ThemeViewModel

/** A menu item displayed in the profile screen's action list. */
data class ProfileMenuItem(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit = {}
)

/** Maps an [AppTheme] to its primary and secondary preview colours for the theme selector. */
private data class ThemeOption(
    val theme: AppTheme,
    val color: Color,
    val secondaryColor: Color
)

private val themeOptions = listOf(
    ThemeOption(AppTheme.SUSTAINABLE, Color(0xFF1E8449), Color(0xFFE8F1EC)),
    ThemeOption(AppTheme.SUNRISE,     Color(0xFFBF5700), Color(0xFFFFF0D4)),
    ThemeOption(AppTheme.OCEAN,       Color(0xFF005F8E), Color(0xFFE3F3FB)),
    ThemeOption(AppTheme.DARK,        Color(0xFF5ECBA1), Color(0xFF0F1811)),
    ThemeOption(AppTheme.MIDNIGHT,    Color(0xFF9EABEC), Color(0xFF0D1120)),
    ThemeOption(AppTheme.EMBER,       Color(0xFFFBBD68), Color(0xFF150F07)),
)

/** User profile screen displaying account info, theme selection, and navigation to settings. */
@Composable
fun ProfileScreen(
    navController: NavController,
    authViewModel: AuthViewModel,
    themeViewModel: ThemeViewModel,
    onLogOut: () -> Unit,
    onNavigateToAccount: () -> Unit = {},
    onNavigateToPosts: () -> Unit = {}
) {
    val username = authViewModel.getUser() ?: ""

    val menuItems = listOf(
        ProfileMenuItem("Account", Icons.Default.AccountBox, onNavigateToAccount),
        ProfileMenuItem("Posts", Icons.Default.AccountBox, onNavigateToPosts),
        ProfileMenuItem("Final thing", Icons.Default.AccountBox) {},
    )

    val isLoggedOut by authViewModel.isLoggedOut.collectAsState()

    LaunchedEffect(isLoggedOut) {
        if (isLoggedOut) {
            authViewModel.clearLoggedOut()
            navController.navigate(Screen.Login.route) {
                popUpTo(Screen.Home.route) { inclusive = true }
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBox,
                    contentDescription = "Profile picture",
                    modifier = Modifier.size(60.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = username,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Menu list in a rounded surface card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column {
                    menuItems.forEachIndexed { index, item ->
                        ListItem(
                            headlineContent = {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            modifier = Modifier.clickable(onClick = item.onClick),
                            colors = ListItemDefaults.colors(
                                containerColor = Color.Transparent
                            )
                        )
                        if (index < menuItems.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                thickness = 1.dp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Colour picker in a matching card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column {
                    ListItem(
                        headlineContent = { Text("Colour", style = MaterialTheme.typography.bodyLarge) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        thickness = 1.dp
                    )
                    LazyRow(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(themeOptions) { option ->
                            val isSelected = themeViewModel.currentTheme == option.theme
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(option.color)
                                    .then(
                                        if (isSelected) Modifier.border(
                                            width = 3.dp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            shape = CircleShape
                                        ) else Modifier
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { themeViewModel.setTheme(option.theme) }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawArc(
                                        color = option.secondaryColor,
                                        startAngle = 270f,
                                        sweepAngle = 180f,
                                        useCenter = true
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    onLogOut()
                    authViewModel.logout()
                }
            ) {
                Text("Log Out")
            }
        }
    }
}
