package com.modiprincekr.thedialer.view.screen

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.ai.core.ActionCategory
import com.modiprincekr.thedialer.ai.core.ActionHistoryEntry
import com.modiprincekr.thedialer.ai.core.ActionHistoryStore
import com.modiprincekr.thedialer.ai.core.ActionStatus
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoSectionHeader
import com.modiprincekr.thedialer.view.components.RivoSettingsScaffold
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.components.performAppHaptic
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ActionHistoryFilter(val label: String) {
    ALL("All"),
    COMPLETED("Completed"),
    PENDING("Pending"),
    FAILED("Failed"),
    CANCELLED("Cancelled")
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun OieAiActionHistoryScreen(
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        ActionHistoryStore.initialize(context.applicationContext)
    }

    val entries by ActionHistoryStore.entries.collectAsState()
    var selectedFilter by remember { mutableStateOf(ActionHistoryFilter.ALL) }
    var showClearDialog by remember { mutableStateOf(false) }
    var undoingActionId by remember { mutableStateOf<String?>(null) }

    val filteredEntries = remember(entries, selectedFilter) {
        when (selectedFilter) {
            ActionHistoryFilter.ALL -> entries
            ActionHistoryFilter.COMPLETED -> entries.filter { it.status == ActionStatus.COMPLETED }
            ActionHistoryFilter.PENDING -> entries.filter { it.status == ActionStatus.PENDING }
            ActionHistoryFilter.FAILED -> entries.filter { it.status == ActionStatus.FAILED }
            ActionHistoryFilter.CANCELLED -> entries.filter { it.status == ActionStatus.CANCELLED }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Action History") },
            text = {
                Text("Remove all recorded Oie Ai action logs from this device? Undo actions for past edits will no longer be available from this list.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        performAppHaptic(context, "tick")
                        scope.launch {
                            ActionHistoryStore.clearHistory(context.applicationContext)
                            Toast.makeText(context, "Action history cleared", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "Action History",
                onBackClick = { navigator.navigateUp() },
                actions = {
                    if (entries.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                performAppHaptic(context, "tick")
                                showClearDialog = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = "Clear history"
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            padding.calculateBottomPadding()
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionHistoryFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            ActionHistoryFilter.ALL -> entries.size
                            ActionHistoryFilter.COMPLETED -> entries.count { it.status == ActionStatus.COMPLETED }
                            ActionHistoryFilter.PENDING -> entries.count { it.status == ActionStatus.PENDING }
                            ActionHistoryFilter.FAILED -> entries.count { it.status == ActionStatus.FAILED }
                            ActionHistoryFilter.CANCELLED -> entries.count { it.status == ActionStatus.CANCELLED }
                        }
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = {
                                performAppHaptic(context, "tick")
                                selectedFilter = filter
                            },
                            label = { Text("${filter.label} ($count)") }
                        )
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item {
                    RivoAnimatedSection(delayMs = 40L) {
                        RivoExpressiveCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = if (entries.isEmpty()) "No Recorded Actions Yet" else "No ${selectedFilter.label} Actions",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Verified calls, SMS sends, contact edits, finance fixes, privacy toggles, notes, and learned memories appear here with timestamps, verification status, and 1-tap Undo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    RivoSectionHeader("LOGGED EXECUTIONS (${filteredEntries.size})")
                }
                items(
                    items = filteredEntries,
                    key = { it.actionId }
                ) { entry ->
                    ActionHistoryCard(
                        entry = entry,
                        isUndoing = undoingActionId == entry.actionId,
                        onUndoClick = {
                            if (undoingActionId == null) {
                                performAppHaptic(context, "tick")
                                undoingActionId = entry.actionId
                                scope.launch {
                                    try {
                                        val (_, message) = ActionHistoryStore.undoAction(
                                            context.applicationContext,
                                            entry.actionId
                                        )
                                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                    } finally {
                                        undoingActionId = null
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionHistoryCard(
    entry: ActionHistoryEntry,
    isUndoing: Boolean,
    onUndoClick: () -> Unit
) {
    val categoryIcon = remember(entry.category) { iconForCategory(entry.category) }
    val statusStyle = rememberStatusStyle(entry.status)
    val formattedTime = remember(entry.timestamp) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
    }

    RivoExpressiveCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(statusStyle.containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon,
                        contentDescription = null,
                        tint = statusStyle.contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.title.ifBlank { entry.toolName },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${entry.category.label} • $formattedTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusStyle.containerColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = statusStyle.icon,
                            contentDescription = null,
                            tint = statusStyle.contentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = entry.status.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = statusStyle.contentColor
                        )
                    }
                }
            }

            Text(
                text = entry.redactedSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (entry.verificationNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = statusStyle.icon,
                            contentDescription = null,
                            tint = statusStyle.contentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = entry.verificationNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (entry.undoAvailable) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    FilledTonalButton(
                        onClick = onUndoClick,
                        enabled = !isUndoing,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        if (isUndoing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Undo", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

private data class StatusBadgeStyle(
    val containerColor: Color,
    val contentColor: Color,
    val icon: ImageVector
)

@Composable
private fun rememberStatusStyle(status: ActionStatus): StatusBadgeStyle {
    return when (status) {
        ActionStatus.COMPLETED -> StatusBadgeStyle(
            containerColor = Color(0xFF1B5E20).copy(alpha = 0.14f),
            contentColor = Color(0xFF2E7D32),
            icon = Icons.Outlined.Verified
        )
        ActionStatus.PENDING -> StatusBadgeStyle(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            icon = Icons.Outlined.Schedule
        )
        ActionStatus.FAILED -> StatusBadgeStyle(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
            contentColor = MaterialTheme.colorScheme.error,
            icon = Icons.Outlined.ErrorOutline
        )
        ActionStatus.CANCELLED -> StatusBadgeStyle(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = Icons.Outlined.Block
        )
        ActionStatus.UNDONE -> StatusBadgeStyle(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            icon = Icons.AutoMirrored.Outlined.Undo
        )
    }
}

private fun iconForCategory(category: ActionCategory): ImageVector = when (category) {
    ActionCategory.CONTACTS -> Icons.Outlined.Person
    ActionCategory.SMS -> Icons.Outlined.Chat
    ActionCategory.CALLS -> Icons.Outlined.Call
    ActionCategory.FINANCE -> Icons.Outlined.AccountBalanceWallet
    ActionCategory.PRIVACY -> Icons.Outlined.Security
    ActionCategory.SCHEDULE -> Icons.Outlined.Event
    ActionCategory.MEMORY -> Icons.Outlined.Psychology
}
