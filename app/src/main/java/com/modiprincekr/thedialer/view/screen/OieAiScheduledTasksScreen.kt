package com.modiprincekr.thedialer.view.screen

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.modiprincekr.thedialer.ai.scheduling.ParsedScheduleDraft
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskEntity
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskRepository
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskStatus
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskType
import com.modiprincekr.thedialer.ai.scheduling.TaskRecurrence
import com.modiprincekr.thedialer.ai.scheduling.TaskScheduler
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
import java.time.Instant
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

private enum class ScheduledTasksFilter(val label: String) {
    UPCOMING("Upcoming"),
    RECURRING("Recurring"),
    MISSED("Missed"),
    COMPLETED("Completed"),
    ALL("All")
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun OieAiScheduledTasksScreen(
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        ScheduledTaskRepository.initializeAsync(context.applicationContext)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ScheduledTaskRepository.refreshSystemHealth(context.applicationContext)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val allTasks by ScheduledTaskRepository.tasks.collectAsState()
    val canScheduleExact by ScheduledTaskRepository.canScheduleExact.collectAsState()
    val batteryOptIgnored by ScheduledTaskRepository.batteryOptIgnored.collectAsState()

    var selectedFilter by remember { mutableStateOf(ScheduledTasksFilter.UPCOMING) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<ScheduledTaskEntity?>(null) }

    val filteredTasks = remember(allTasks, selectedFilter) {
        when (selectedFilter) {
            ScheduledTasksFilter.UPCOMING -> allTasks.filter {
                it.statusEnum() in setOf(
                    ScheduledTaskStatus.SCHEDULED,
                    ScheduledTaskStatus.SNOOZED,
                    ScheduledTaskStatus.PENDING_CONFIRMATION
                )
            }
            ScheduledTasksFilter.RECURRING -> allTasks.filter {
                it.recurrenceEnum() != TaskRecurrence.NONE &&
                    it.statusEnum() != ScheduledTaskStatus.CANCELLED
            }
            ScheduledTasksFilter.MISSED -> allTasks.filter {
                it.statusEnum() == ScheduledTaskStatus.MISSED || it.statusEnum() == ScheduledTaskStatus.TRIGGERED
            }
            ScheduledTasksFilter.COMPLETED -> allTasks.filter {
                it.statusEnum() in setOf(ScheduledTaskStatus.COMPLETED, ScheduledTaskStatus.CANCELLED)
            }
            ScheduledTasksFilter.ALL -> allTasks
        }
    }

    if (showCreateDialog) {
        TaskEditorDialog(
            initial = null,
            onDismiss = { showCreateDialog = false },
            onSave = { title, type, triggerMs, recurrence ->
                val zdt = Instant.ofEpochMilli(triggerMs).atZone(ZoneId.systemDefault())
                scope.launch {
                    ScheduledTaskRepository.createAndScheduleTask(
                        context = context.applicationContext,
                        draft = ParsedScheduleDraft(
                            taskType = type,
                            title = title,
                            description = title,
                            triggerAtMillis = triggerMs,
                            timeZoneId = zdt.zone.id,
                            recurrence = recurrence,
                            recurrenceDaysCsv = if (recurrence == TaskRecurrence.WEEKLY) zdt.dayOfWeek.name else "",
                            recurrenceIntervalDays = 0,
                            localHour = zdt.hour,
                            localMinute = zdt.minute,
                            targetHint = null,
                            smsMessageBody = null,
                            originalRequest = title
                        ),
                        idempotencyKey = "ui_task_${UUID.randomUUID()}"
                    )
                    Toast.makeText(context, "Reminder scheduled", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    editingTask?.let { task ->
        TaskEditorDialog(
            initial = task,
            onDismiss = { editingTask = null },
            onSave = { title, type, triggerMs, recurrence ->
                val zdt = Instant.ofEpochMilli(triggerMs).atZone(ZoneId.systemDefault())
                scope.launch {
                    ScheduledTaskRepository.updateTask(
                        context.applicationContext,
                        task.copy(
                            title = if (task.isHiddenTarget) task.title else title,
                            taskType = type.name,
                            triggerAtMillis = triggerMs,
                            timeZoneId = zdt.zone.id,
                            localHour = zdt.hour,
                            localMinute = zdt.minute,
                            recurrence = recurrence.name,
                            status = ScheduledTaskStatus.SCHEDULED.name
                        )
                    )
                    Toast.makeText(context, "Reminder updated", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "Scheduled Tasks",
                onBackClick = { navigator.navigateUp() },
                actions = {
                    IconButton(
                        onClick = {
                            performAppHaptic(context, "tick")
                            showCreateDialog = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "New Reminder"
                        )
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
            if (!canScheduleExact || !batteryOptIgnored) {
                item {
                    RivoAnimatedSection(delayMs = 0L) {
                        RivoExpressiveCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (!canScheduleExact) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Alarm,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Exact Alarms Permission Recommended",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Reminders are using inexact fallback and may trigger a few minutes late.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = { TaskScheduler.openExactAlarmSettings(context) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("Allow", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                if (!batteryOptIgnored) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BatteryAlert,
                                            contentDescription = null,
                                            tint = Color(0xFFE65100)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Battery Optimization Active",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Allow unrestricted battery use if your phone delays background alarms.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = { TaskScheduler.openBatteryOptimizationSettings(context) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("Settings", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScheduledTasksFilter.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedFilter == tab,
                            onClick = {
                                performAppHaptic(context, "tick")
                                selectedFilter = tab
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                item {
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
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EventAvailable,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "No ${selectedFilter.label} Reminders",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Ask Oie Ai naturally (e.g. \"Kal subah 7 baje uthne ke liye remind karna\" or \"Har Sunday expenses check\") or tap + above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                item {
                    RivoSectionHeader("${selectedFilter.label.uppercase(Locale.ROOT)} (${filteredTasks.size})")
                }
                items(
                    items = filteredTasks,
                    key = { it.taskId }
                ) { task ->
                    ScheduledTaskCard(
                        task = task,
                        onMarkDone = {
                            performAppHaptic(context, "tick")
                            scope.launch {
                                ScheduledTaskRepository.completeTask(context.applicationContext, task.taskId)
                                Toast.makeText(context, "Marked done", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onSnooze = {
                            performAppHaptic(context, "tick")
                            scope.launch {
                                ScheduledTaskRepository.snoozeTask(context.applicationContext, task.taskId, 10)
                                Toast.makeText(context, "Snoozed for 10 minutes", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onEdit = {
                            performAppHaptic(context, "tick")
                            editingTask = task
                        },
                        onCancel = {
                            performAppHaptic(context, "tick")
                            scope.launch {
                                ScheduledTaskRepository.cancelTask(context.applicationContext, task.taskId)
                                Toast.makeText(context, "Reminder cancelled", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onDelete = {
                            performAppHaptic(context, "tick")
                            scope.launch {
                                ScheduledTaskRepository.deleteTask(context.applicationContext, task.taskId)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduledTaskCard(
    task: ScheduledTaskEntity,
    onMarkDone: () -> Unit,
    onSnooze: () -> Unit,
    onEdit: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val typeEnum = task.typeEnum()
    val statusEnum = task.statusEnum()
    val recEnum = task.recurrenceEnum()
    val (typeIcon, typeColor) = remember(typeEnum) { visualForTaskType(typeEnum) }
    val formattedTrigger = remember(task.triggerAtMillis) {
        SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()).format(Date(task.triggerAtMillis))
    }

    val (statusColor, statusBg) = when (statusEnum) {
        ScheduledTaskStatus.SCHEDULED -> Color(0xFF1565C0) to Color(0xFF1565C0).copy(alpha = 0.14f)
        ScheduledTaskStatus.SNOOZED -> Color(0xFF6A1B9A) to Color(0xFF6A1B9A).copy(alpha = 0.14f)
        ScheduledTaskStatus.COMPLETED -> Color(0xFF2E7D32) to Color(0xFF1B5E20).copy(alpha = 0.14f)
        ScheduledTaskStatus.MISSED, ScheduledTaskStatus.FAILED ->
            MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceContainerHighest
    }

    val displayTitle = if (task.isHiddenTarget) "Private Reminder" else task.title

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
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(typeColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = null,
                        tint = typeColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formattedTrigger,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusBg
                ) {
                    Text(
                        text = statusEnum.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (recEnum != TaskRecurrence.NONE) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Repeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = buildString {
                            append(recEnum.label)
                            if (task.recurrenceDaysCsv.isNotBlank()) append(" (${task.recurrenceDaysCsv})")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (statusEnum in setOf(
                        ScheduledTaskStatus.SCHEDULED,
                        ScheduledTaskStatus.SNOOZED,
                        ScheduledTaskStatus.TRIGGERED,
                        ScheduledTaskStatus.MISSED
                    )
                ) {
                    FilledTonalButton(
                        onClick = onMarkDone,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF1B5E20).copy(alpha = 0.14f),
                            contentColor = Color(0xFF2E7D32)
                        )
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Done", style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.width(6.dp))
                    FilledTonalButton(
                        onClick = onSnooze,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Outlined.Snooze, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("10m", style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit task", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onCancel, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Cancel, contentDescription = "Cancel task", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                    }
                } else {
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
    initial: ScheduledTaskEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, type: ScheduledTaskType, triggerAtMillis: Long, recurrence: TaskRecurrence) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var selectedType by remember(initial) { mutableStateOf(initial?.typeEnum() ?: ScheduledTaskType.REMINDER) }
    var selectedRecurrence by remember(initial) { mutableStateOf(initial?.recurrenceEnum() ?: TaskRecurrence.NONE) }
    var delayOffsetMinutes by remember(initial) {
        val diffMins = initial?.let {
            ((it.triggerAtMillis - System.currentTimeMillis()) / 60_000L).coerceAtLeast(10L)
        } ?: 60L
        mutableStateOf(diffMins)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "New Reminder" else "Edit Reminder",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Reminder title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("When", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        15L to "In 15m",
                        60L to "In 1 hr",
                        180L to "In 3 hrs",
                        1440L to "Tomorrow"
                    ).forEach { (mins, label) ->
                        FilterChip(
                            selected = delayOffsetMinutes == mins,
                            onClick = { delayOffsetMinutes = mins },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Repeat", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        TaskRecurrence.NONE,
                        TaskRecurrence.DAILY,
                        TaskRecurrence.WEEKLY,
                        TaskRecurrence.WEEKDAYS,
                        TaskRecurrence.MONTHLY
                    ).forEach { rec ->
                        FilterChip(
                            selected = selectedRecurrence == rec,
                            onClick = { selectedRecurrence = rec },
                            label = { Text(rec.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    val targetMs = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(delayOffsetMinutes)
                    onSave(title.trim(), selectedType, targetMs, selectedRecurrence)
                    onDismiss()
                }
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun visualForTaskType(type: ScheduledTaskType): Pair<ImageVector, Color> = when (type) {
    ScheduledTaskType.CALL_REMINDER -> Icons.Outlined.Call to Color(0xFF1565C0)
    ScheduledTaskType.SMS_DRAFT_REMINDER, ScheduledTaskType.SCHEDULED_SMS_CONFIRMED ->
        Icons.Outlined.Chat to Color(0xFF00897B)
    ScheduledTaskType.FINANCE_CHECK -> Icons.Outlined.AccountBalanceWallet to Color(0xFF6A1B9A)
    ScheduledTaskType.FAKE_CALL_LINK -> Icons.Outlined.NotificationsActive to Color(0xFFD84315)
    ScheduledTaskType.REMINDER, ScheduledTaskType.CUSTOM_AUTOMATION ->
        Icons.Outlined.Schedule to Color(0xFF2B32FF)
}
