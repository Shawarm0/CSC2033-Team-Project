package com.team45.mysustainablecity.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.team45.mysustainablecity.data.classes.AlertItem
import com.team45.mysustainablecity.viewmodel.AlertsViewModel
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.IconButton

/** Screen displaying the user's alerts grouped by time bucket (last hour, last 30 days, older). */
@Composable
fun AlertsScreen(
    navController: NavController,
    padding: PaddingValues,
    alertsViewModel: AlertsViewModel
) {
    val hourItems by alertsViewModel.hourAlertItems.collectAsState()
    val thirtyDayItems by alertsViewModel.thirtyDayAlertItems.collectAsState()
    val olderItems by alertsViewModel.olderAlertItems.collectAsState()
    val isLoading by alertsViewModel.isLoading.collectAsState()

    val hasAlerts = hourItems.isNotEmpty() || thirtyDayItems.isNotEmpty() || olderItems.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues = padding)
            .padding(horizontal = 16.dp)
    ) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Alerts",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        TextButton(onClick = {
            alertsViewModel.clearAll()
        }) {
            Text(
                text = "Clear all",
                color = MaterialTheme.colorScheme.primary
            )
        }
        }

        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            !hasAlerts -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No alerts yet",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }

            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (hourItems.isNotEmpty()) {
                        item { AlertSectionHeader("Last Hour") }
                        items(hourItems) { alert ->
                            AlertRow(
                                alert = alert,
                                onDismiss = { alertsViewModel.deleteAlert(alert.alertId)}
                            )
                            }
                        item { Spacer(modifier = Modifier.height(8.dp)) }
                    }

                    if (thirtyDayItems.isNotEmpty()) {
                        item { AlertSectionHeader("Last 30 Days") }
                        items(thirtyDayItems) { alert ->
                            AlertRow(
                                alert = alert,
                                onDismiss = { alertsViewModel.deleteAlert(alert.alertId)}
                            )
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)) }
                    }

                    if (olderItems.isNotEmpty()) {
                        item { AlertSectionHeader("Older") }
                        items(olderItems) { alert ->
                            AlertRow(
                                alert = alert,
                                onDismiss = { alertsViewModel.deleteAlert(alert.alertId)}
                            )
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

/** Section header label for an alert time bucket (e.g. "Last Hour"). */
@Composable
private fun AlertSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
    )
}

/** A single alert row displaying the message and relative timestamp. */
@Composable
private fun AlertRow(alert: AlertItem, onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = alert.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 2
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = alert.timeAgo,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss alert",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
            }
        }
    }
}
