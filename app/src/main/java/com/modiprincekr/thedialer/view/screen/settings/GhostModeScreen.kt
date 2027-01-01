package com.modiprincekr.thedialer.view.screen.settings

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.ViewQuilt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LooksOne
import androidx.compose.material.icons.outlined.LooksTwo
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Troubleshoot
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import com.modiprincekr.thedialer.view.components.rememberBottomSheetGlassState
import com.modiprincekr.thedialer.view.components.rivoGlassSheetSurface
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.expressive.MaterialExpressiveGroupedSection
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.ghost.GhostFormat
import com.modiprincekr.thedialer.ghost.GhostViewModel
import com.modiprincekr.thedialer.ghost.automation.AutomationReceiver
import com.modiprincekr.thedialer.ghost.data.ImsUnbindPolicy
import com.modiprincekr.thedialer.ghost.data.RestartHint
import com.modiprincekr.thedialer.ghost.data.SimSlotMode
import com.modiprincekr.thedialer.ghost.service.WorkProfileService
import com.modiprincekr.thedialer.ghost.shell.ShellBackend
import com.modiprincekr.thedialer.ghost.shell.ShizukuStatus
import com.modiprincekr.thedialer.ghost.system.SimCard
import com.modiprincekr.thedialer.ghost.system.SimCarriers
import com.modiprincekr.thedialer.ghost.tile.GhostTileService
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoIconBox
import com.modiprincekr.thedialer.view.components.RivoListItem
import com.modiprincekr.thedialer.view.components.RivoSettingsScaffold
import com.modiprincekr.thedialer.view.components.RivoSwitchListItem
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinActivityViewModel
import com.modiprincekr.thedialer.ghost.data.SessionStats
import com.modiprincekr.thedialer.view.components.rivoHeadingColor
import androidx.compose.material3.HorizontalDivider

private enum class GhostSubView { HOME, PRESETS, SCHEDULE, STATS, DIAGNOSTICS, LOG }

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun GhostModeScreen(navigator: DestinationsNavigator) {
    val vm: GhostViewModel = koinActivityViewModel()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(vm) {
        vm.onResume()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var currentSubView by rememberSaveable { mutableStateOf(GhostSubView.HOME) }
    var previousDiagParent by rememberSaveable { mutableStateOf(GhostSubView.HOME) }

    val navigateBack: () -> Unit = {
        when (currentSubView) {
            GhostSubView.LOG -> currentSubView = previousDiagParent
            GhostSubView.HOME -> navigator.navigateUp()
            else -> currentSubView = GhostSubView.HOME
        }
    }

    BackHandler(enabled = currentSubView != GhostSubView.HOME) { navigateBack() }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::readImport)
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(vm::exportPresets)
    }

    LaunchedEffect(Unit) {
        vm.messages.collect { msg ->
            Toast.makeText(
                context,
                context.getString(msg.text),
                if (msg.long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
            ).show()
        }
    }

    val backend by vm.backend.collectAsState()
    val shizukuStatus by vm.shizukuStatus.collectAsState()

    val screenTitle = when (currentSubView) {
        GhostSubView.HOME -> stringResource(R.string.ghost_app_name)
        GhostSubView.PRESETS -> stringResource(R.string.ghost_presets_title)
        GhostSubView.SCHEDULE -> stringResource(R.string.ghost_schedule_title)
        GhostSubView.STATS -> stringResource(R.string.ghost_stats_title)
        GhostSubView.DIAGNOSTICS -> stringResource(R.string.ghost_diagnostics_title)
        GhostSubView.LOG -> stringResource(R.string.ghost_log_title)
    }

    val onBackendPillClick: () -> Unit = {
        when (shizukuStatus) {
            ShizukuStatus.NO_PERMISSION -> vm.requestShizukuPermission()
            ShizukuStatus.NOT_RUNNING -> if (!vm.openShizuku()) vm.downloadShizuku()
            ShizukuStatus.NOT_INSTALLED -> vm.downloadShizuku()
            ShizukuStatus.READY -> Toast.makeText(context, "Shizuku connected and ready", Toast.LENGTH_SHORT).show()
        }
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = { Text(screenTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                onBackClick = navigateBack,
                endActions = {
                    val (label, dotColor) = when (backend) {
                        ShellBackend.ROOT -> stringResource(R.string.ghost_backend_root) to Color(0xFF4CAF50)
                        ShellBackend.SHIZUKU -> stringResource(R.string.ghost_backend_shizuku) to Color(0xFF4CAF50)
                        null -> when (shizukuStatus) {
                            ShizukuStatus.NO_PERMISSION -> stringResource(R.string.ghost_backend_no_permission) to Color(0xFFFF9800)
                            else -> stringResource(R.string.ghost_backend_none) to MaterialTheme.colorScheme.error
                        }
                    }
                    GhostStatusPill(text = label, dotColor = dotColor, onClick = onBackendPillClick)
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        when (currentSubView) {
            GhostSubView.HOME -> GhostHomeBody(
                vm = vm,
                topPadding = innerPadding.calculateTopPadding(),
                bottomPadding = navBarBottom,
                onOpenPresets = { currentSubView = GhostSubView.PRESETS },
                onOpenSchedule = { currentSubView = GhostSubView.SCHEDULE },
                onOpenStats = { currentSubView = GhostSubView.STATS },
                onOpenDiagnostics = { currentSubView = GhostSubView.DIAGNOSTICS },
                onOpenLog = {
                    previousDiagParent = GhostSubView.HOME
                    currentSubView = GhostSubView.LOG
                }
            )
            GhostSubView.PRESETS -> GhostPresetsSubView(
                vm = vm,
                topPadding = innerPadding.calculateTopPadding(),
                bottomPadding = navBarBottom,
                onImport = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                onExport = { exportLauncher.launch("ghost-mode-presets.json") }
            )
            GhostSubView.SCHEDULE -> GhostScheduleSubView(
                vm = vm,
                topPadding = innerPadding.calculateTopPadding(),
                bottomPadding = navBarBottom
            )
            GhostSubView.STATS -> GhostStatsSubView(
                vm = vm,
                topPadding = innerPadding.calculateTopPadding(),
                bottomPadding = navBarBottom
            )
            GhostSubView.DIAGNOSTICS -> GhostDiagnosticsSubView(
                vm = vm,
                topPadding = innerPadding.calculateTopPadding(),
                bottomPadding = navBarBottom,
                onOpenLog = {
                    previousDiagParent = GhostSubView.DIAGNOSTICS
                    currentSubView = GhostSubView.LOG
                }
            )
            GhostSubView.LOG -> GhostLogSubView(
                vm = vm,
                topPadding = innerPadding.calculateTopPadding(),
                bottomPadding = navBarBottom
            )
        }
    }
}

@Composable
private fun GhostHomeBody(
    vm: GhostViewModel,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onOpenPresets: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenLog: () -> Unit
) {
    val context = LocalContext.current
    val isOn by vm.isOn.collectAsState()
    val isBusy by vm.isBusy.collectAsState()
    val backend by vm.backend.collectAsState()
    val shizukuStatus by vm.shizukuStatus.collectAsState()
    val needsReapply by vm.needsReapply.collectAsState()
    val restartHint by vm.restartHint.collectAsState()
    val imsUnbindPolicy by vm.imsUnbindPolicy.collectAsState()
    val sinceMs by vm.isOnSinceMs.collectAsState()
    val presets by vm.presets.collectAsState()
    val activePresetId by vm.activePresetId.collectAsState()
    val snapshot by vm.appliedSnapshot.collectAsState()
    val pendingRestoreCommands by vm.pendingRestoreCommands.collectAsState()
    val simMode by vm.simSlotMode.collectAsState()
    val simCards by vm.simCards.collectAsState()
    val timerFireAt by vm.timerFireAtMs.collectAsState()
    val sessions by vm.sessions.collectAsState()
    val scheduleEnabled by vm.scheduleEnabled.collectAsState()
    val schedules by vm.schedules.collectAsState()
    val systemStatus by vm.systemStatus.collectAsState()
    val notificationEnabled by vm.notificationEnabled.collectAsState()
    val workProfileTrigger by vm.workProfileTriggerEnabled.collectAsState()
    val automationEnabled by vm.automationEnabled.collectAsState()
    val logEntries by vm.logEntries.collectAsState()

    var confirmRestart by rememberSaveable { mutableStateOf(false) }
    var showSimSheet by rememberSaveable { mutableStateOf(false) }
    var showAutomationHelp by rememberSaveable { mutableStateOf(false) }

    val now by produceState(System.currentTimeMillis(), isOn, timerFireAt) {
        while (true) {
            value = System.currentTimeMillis()
            delay(if (isOn && sinceMs > 0L) 1_000L else 15_000L)
        }
    }

    val isMaterialExpressiveGhost = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
    val appliedPresetId = if (isOn) snapshot?.presetId ?: activePresetId else activePresetId
    val preset = presets.firstOrNull { it.id == appliedPresetId }
    val hasBackend = backend != null
    val timerArmed = timerFireAt > now

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = topPadding + 10.dp,
                bottom = bottomPadding + 28.dp
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (pendingRestoreCommands.isNotEmpty()) {
            GhostAlertCard(
                icon = Icons.Outlined.RestartAlt,
                title = stringResource(R.string.ghost_restore_pending_title),
                text = stringResource(R.string.ghost_restore_pending_text),
                container = MaterialTheme.colorScheme.errorContainer,
                content = MaterialTheme.colorScheme.onErrorContainer
            ) {
                TextButton(onClick = vm::dismissPendingRestore, enabled = !isBusy) {
                    Text(stringResource(R.string.ghost_action_dismiss_restore))
                }
                Button(onClick = vm::retryRestore, enabled = hasBackend && !isBusy) {
                    Text(stringResource(R.string.ghost_action_retry_restore))
                }
            }
        }

        if (needsReapply) {
            GhostAlertCard(
                icon = Icons.Outlined.RestartAlt,
                title = stringResource(R.string.ghost_alert_reapply_title),
                text = stringResource(R.string.ghost_alert_reapply_text),
                container = MaterialTheme.colorScheme.errorContainer,
                content = MaterialTheme.colorScheme.onErrorContainer
            ) {
                TextButton(onClick = vm::turnOff, enabled = !isBusy) { Text(stringResource(R.string.ghost_action_turn_off)) }
                Button(onClick = vm::reapply, enabled = !isBusy) { Text(stringResource(R.string.ghost_action_reapply)) }
            }
        }

        if (imsUnbindPolicy == ImsUnbindPolicy.ASK) {
            GhostAlertCard(
                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                title = stringResource(R.string.ghost_alert_reboot_question_title),
                text = stringResource(R.string.ghost_alert_reboot_question_text),
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer
            ) {
                TextButton(onClick = { vm.answerRebootQuestion(restartedByUser = false) }) {
                    Text(stringResource(R.string.ghost_action_restarted_by_itself))
                }
                Button(onClick = { vm.answerRebootQuestion(restartedByUser = true) }) {
                    Text(stringResource(R.string.ghost_action_restarted_by_me))
                }
            }
        }

        if (restartHint != RestartHint.NONE && !needsReapply) {
            val needed = restartHint == RestartHint.NEEDED
            val unbindBlocked = needed && imsUnbindPolicy == ImsUnbindPolicy.BLOCKED
            val unbindBlockedForGood = needed && imsUnbindPolicy == ImsUnbindPolicy.BLOCKED_FOR_GOOD
            GhostAlertCard(
                icon = if (needed) Icons.Outlined.RestartAlt else Icons.Outlined.Call,
                title = stringResource(if (needed) R.string.ghost_alert_restart_title else R.string.ghost_alert_check_calls_title),
                text = stringResource(
                    when {
                        unbindBlockedForGood -> R.string.ghost_alert_restart_blocked_for_good_text
                        unbindBlocked -> R.string.ghost_alert_restart_blocked_text
                        needed -> R.string.ghost_alert_restart_text
                        else -> R.string.ghost_alert_check_calls_text
                    }
                ),
                container = if (needed) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                content = if (needed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
            ) {
                if (needed) {
                    if (unbindBlocked) {
                        TextButton(onClick = vm::retryWithoutRestart, enabled = hasBackend && !isBusy) {
                            Text(stringResource(R.string.ghost_action_retry_without_restart))
                        }
                    }
                    Button(onClick = { confirmRestart = true }, enabled = hasBackend && !isBusy) {
                        Text(stringResource(R.string.ghost_action_restart))
                    }
                } else {
                    TextButton(onClick = vm::confirmCallsBlocked) {
                        Text(stringResource(R.string.ghost_action_calls_blocked))
                    }
                    FilledTonalButton(onClick = { confirmRestart = true }, enabled = hasBackend && !isBusy) {
                        Text(stringResource(R.string.ghost_action_restart))
                    }
                }
            }
        }

        if (!hasBackend) {
            val (title, text) = when (shizukuStatus) {
                ShizukuStatus.NOT_INSTALLED -> R.string.ghost_alert_access_title to R.string.ghost_alert_access_not_installed
                ShizukuStatus.NOT_RUNNING -> R.string.ghost_alert_shizuku_stopped_title to R.string.ghost_alert_shizuku_stopped_text
                ShizukuStatus.NO_PERMISSION -> R.string.ghost_alert_shizuku_permission_title to R.string.ghost_alert_shizuku_permission_text
                ShizukuStatus.READY -> 0 to 0
            }
            if (title != 0) {
                GhostAlertCard(
                    icon = Icons.Outlined.Key,
                    title = stringResource(title),
                    text = stringResource(text),
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    when (shizukuStatus) {
                        ShizukuStatus.NOT_INSTALLED -> Button(onClick = vm::downloadShizuku) {
                            Text(stringResource(R.string.ghost_action_get_shizuku))
                        }
                        ShizukuStatus.NOT_RUNNING -> Button(onClick = { vm.openShizuku() }) {
                            Text(stringResource(R.string.ghost_action_open_shizuku))
                        }
                        ShizukuStatus.NO_PERMISSION -> {
                            TextButton(onClick = { vm.openShizuku() }) { Text(stringResource(R.string.ghost_action_open_shizuku)) }
                            Button(onClick = vm::requestShizukuPermission) { Text(stringResource(R.string.ghost_action_grant)) }
                        }
                        ShizukuStatus.READY -> Unit
                    }
                }
            }
        }

        val needsAlarms = scheduleEnabled || timerArmed
        if (needsAlarms && !systemStatus.canScheduleExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            GhostAlertCard(
                icon = Icons.Outlined.AlarmOff,
                title = stringResource(R.string.ghost_alert_alarms_title),
                text = stringResource(R.string.ghost_alert_alarms_text),
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer
            ) {
                FilledTonalButton(onClick = {
                    context.startGhostActivitySafely(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                    )
                }) { Text(stringResource(R.string.ghost_action_allow)) }
            }
        } else if (needsAlarms && !systemStatus.isBatteryExempt) {
            GhostAlertCard(
                icon = Icons.Outlined.BatteryAlert,
                title = stringResource(R.string.ghost_alert_battery_title),
                text = stringResource(R.string.ghost_alert_battery_text),
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer
            ) {
                FilledTonalButton(onClick = { context.requestIgnoreBatteryOptimizationsSafely() }) {
                    Text(stringResource(R.string.ghost_action_allow))
                }
            }
        }

        // ── Hero Toggle ──────────────────────────────────────────────────────────
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GhostHeroToggle(
                isOn = isOn,
                isBusy = isBusy,
                enabled = hasBackend || isOn,
                stateDescription = stringResource(if (isOn) R.string.ghost_status_title_on else R.string.ghost_status_title_off),
                onClick = vm::toggle
            )
            Text(
                text = stringResource(
                    when {
                        isBusy -> R.string.ghost_status_title_busy
                        isOn -> R.string.ghost_status_title_on
                        else -> R.string.ghost_status_title_off
                    }
                ),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    when {
                        !hasBackend && !isOn -> R.string.ghost_status_subtitle_no_access
                        isOn -> R.string.ghost_status_subtitle_on
                        else -> R.string.ghost_status_subtitle_off
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            if (!isMaterialExpressiveGhost || (isOn && sinceMs > 0)) {
                Spacer(Modifier.height(14.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!isMaterialExpressiveGhost) {
                        GhostInfoChip(
                            icon = Icons.Outlined.Layers,
                            text = preset?.let { GhostFormat.presetTitle(context, it) } ?: "Universal"
                        )
                        val chipMode = snapshot?.slots?.let(::simModeOfSlots) ?: simMode
                        GhostInfoChip(
                            icon = ghostSimIcon(chipMode),
                            text = ghostSimLabel(chipMode, simCards)
                        )
                    }
                    if (isOn && sinceMs > 0) {
                        GhostInfoChip(
                            icon = Icons.Outlined.Timer,
                            text = GhostFormat.elapsedClock(now - sinceMs)
                        )
                    }
                }
            }
        }

        // ── 2x2 Feature Cards ────────────────────────────────────────────────────
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GhostQuickTile(
                icon = Icons.Outlined.SimCard,
                title = stringResource(R.string.ghost_tile_sim),
                value = ghostSimLabel(simMode, simCards),
                onClick = { showSimSheet = true },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            GhostQuickTile(
                icon = Icons.Outlined.Schedule,
                title = stringResource(R.string.ghost_tile_schedule),
                value = GhostFormat.scheduleSummary(context, schedules, separator = "\n") ?: stringResource(R.string.ghost_value_off),
                onClick = onOpenSchedule,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GhostQuickTile(
                icon = Icons.Outlined.BarChart,
                title = stringResource(R.string.ghost_tile_today),
                value = GhostFormat.duration(context, SessionStats.durationInWindow(sessions, SessionStats.startOfDay(now), now)),
                onClick = onOpenStats,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            GhostQuickTile(
                icon = Icons.Outlined.Troubleshoot,
                title = stringResource(R.string.ghost_tile_diagnostics),
                value = stringResource(R.string.ghost_tile_diagnostics_value),
                onClick = onOpenDiagnostics,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        // ── Active Preset Picker Card ────────────────────────────────────────────
        RivoExpressiveCard {
            RivoListItem(
                headline = stringResource(R.string.ghost_home_preset_label),
                supporting = preset?.let { GhostFormat.presetTitle(context, it) } ?: "Universal",
                leadingIcon = Icons.Outlined.Layers,
                iconContainerColor = MaterialTheme.colorScheme.primary,
                trailingText = stringResource(R.string.ghost_action_change),
                trailingIcon = Icons.Default.ChevronRight,
                onClick = onOpenPresets
            )
        }

        // ── Controls Card (Notification, Timer, Work Profile, Automation, Tile, Log) ──
        Text(
            text = "Controls & Automation",
            style = MaterialTheme.typography.labelLarge,
            color = rivoHeadingColor(),
            modifier = Modifier.padding(start = 12.dp, top = 4.dp)
        )
        val ghostTimerSection: @Composable () -> Unit = {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp).animateContentSize()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RivoIconBox(Icons.Outlined.Timer, Color(0xFF009688), size = 44.dp, iconSize = 24.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.ghost_timer_title),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (timerArmed) {
                                stringResource(
                                    R.string.ghost_timer_armed,
                                    GhostFormat.clock(context, timerFireAt),
                                    GhostFormat.duration(context, timerFireAt - now)
                                )
                            } else {
                                stringResource(R.string.ghost_timer_hint)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (timerArmed) {
                        IconButton(onClick = vm::cancelTimer) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.ghost_timer_cancel))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isMaterialExpressiveGhost) {
                        val timerChipColors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val remainingMinutes = if (timerArmed) ((timerFireAt - now) / 60_000L).toInt() else -1
                        val timerOptions = listOf(
                            Triple(!timerArmed, stringResource(R.string.ghost_value_off), vm::cancelTimer),
                            Triple(timerArmed && remainingMinutes in 1..15, stringResource(R.string.ghost_timer_15m)) { vm.armTimerMinutes(15) },
                            Triple(timerArmed && remainingMinutes in 16..30, stringResource(R.string.ghost_timer_30m)) { vm.armTimerMinutes(30) },
                            Triple(timerArmed && remainingMinutes in 31..60, stringResource(R.string.ghost_timer_1h)) { vm.armTimerMinutes(60) },
                            Triple(timerArmed && remainingMinutes in 61..120, stringResource(R.string.ghost_timer_2h)) { vm.armTimerMinutes(120) },
                            Triple(false, stringResource(R.string.ghost_timer_morning), vm::armTimerUntilMorning)
                        )
                        timerOptions.forEach { (isChipSelected, chipLabel, chipAction) ->
                            FilterChip(
                                selected = isChipSelected,
                                onClick = chipAction,
                                label = { Text(chipLabel, style = MaterialTheme.typography.labelLarge) },
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = timerChipColors
                            )
                        }
                    } else {
                        AssistChip(
                            onClick = vm::cancelTimer,
                            label = { Text(stringResource(R.string.ghost_value_off)) },
                            colors = if (!timerArmed) AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) else AssistChipDefaults.assistChipColors()
                        )
                        AssistChip(onClick = { vm.armTimerMinutes(15) }, label = { Text(stringResource(R.string.ghost_timer_15m)) })
                        AssistChip(onClick = { vm.armTimerMinutes(30) }, label = { Text(stringResource(R.string.ghost_timer_30m)) })
                        AssistChip(onClick = { vm.armTimerMinutes(60) }, label = { Text(stringResource(R.string.ghost_timer_1h)) })
                        AssistChip(onClick = { vm.armTimerMinutes(120) }, label = { Text(stringResource(R.string.ghost_timer_2h)) })
                        AssistChip(onClick = vm::armTimerUntilMorning, label = { Text(stringResource(R.string.ghost_timer_morning)) })
                    }
                }
            }
        }

        if (isMaterialExpressiveGhost) {
            val ghostRows = buildList<@Composable () -> Unit> {
                add {
                    RivoSwitchListItem(
                        headline = "Status notification",
                        supporting = "Ongoing notification with elapsed timer and Turn off button",
                        leadingIcon = Icons.Outlined.Notifications,
                        iconContainerColor = Color(0xFF7B5CFF),
                        checked = notificationEnabled,
                        onCheckedChange = vm::setNotificationEnabled
                    )
                }
                add(ghostTimerSection)
                if (systemStatus.hasWorkProfile || workProfileTrigger) {
                    add {
                        RivoSwitchListItem(
                            headline = "Follow the work profile",
                            supporting = "Enable Ghost Mode when work profile pauses and disable on resume",
                            leadingIcon = Icons.Outlined.Work,
                            iconContainerColor = Color(0xFF3F51B5),
                            checked = workProfileTrigger,
                            onCheckedChange = vm::setWorkProfileTriggerEnabled
                        )
                    }
                    if (workProfileTrigger) {
                        add {
                            RivoListItem(
                                headline = "Work profile watch notification",
                                supporting = "Open system channel settings to minimize background notification",
                                leadingIcon = Icons.Outlined.NotificationsOff,
                                iconContainerColor = Color(0xFF607D8B),
                                trailingIcon = Icons.Default.ChevronRight,
                                onClick = {
                                    context.startGhostActivitySafely(
                                        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                            .putExtra(Settings.EXTRA_CHANNEL_ID, WorkProfileService.CHANNEL_ID)
                                    )
                                }
                            )
                        }
                    }
                }
                add {
                    RivoSwitchListItem(
                        headline = "Automation apps",
                        supporting = "Allow Tasker, MacroDroid or adb broadcasts to toggle Ghost Mode",
                        leadingIcon = Icons.Outlined.Bolt,
                        iconContainerColor = Color(0xFFFF9800),
                        checked = automationEnabled,
                        onCheckedChange = vm::setAutomationEnabled
                    )
                }
                if (automationEnabled) {
                    add {
                        RivoListItem(
                            headline = "Automation setup snippet",
                            supporting = "Broadcast package, actions & timer extras",
                            leadingIcon = Icons.Outlined.Code,
                            iconContainerColor = Color(0xFF009688),
                            trailingIcon = Icons.Default.ChevronRight,
                            onClick = { showAutomationHelp = true }
                        )
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add {
                        RivoListItem(
                            headline = "Add Quick Settings tile",
                            supporting = "Toggle Ghost Mode directly from Quick Settings",
                            leadingIcon = Icons.AutoMirrored.Outlined.ViewQuilt,
                            iconContainerColor = Color(0xFF2196F3),
                            trailingIcon = Icons.Default.ChevronRight,
                            onClick = {
                                val statusBar = context.getSystemService(StatusBarManager::class.java)
                                statusBar?.requestAddTileService(
                                    ComponentName(context, GhostTileService::class.java),
                                    context.getString(R.string.ghost_tile_label),
                                    Icon.createWithResource(context, R.drawable.ic_ghost),
                                    context.mainExecutor
                                ) { result -> vm.onTileRequestResult(result) }
                            }
                        )
                    }
                }
                add {
                    RivoListItem(
                        headline = stringResource(R.string.ghost_log_title),
                        supporting = if (logEntries.isEmpty()) stringResource(R.string.ghost_log_empty) else "${logEntries.size} executed entries",
                        leadingIcon = Icons.Outlined.Terminal,
                        iconContainerColor = Color(0xFF607D8B),
                        trailingIcon = Icons.Default.ChevronRight,
                        onClick = onOpenLog
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !systemStatus.canScheduleExact) {
                    add {
                        RivoListItem(
                            headline = "Alarms & reminders permission",
                            supporting = "Allow exact alarms for accurate schedule & timer execution",
                            leadingIcon = Icons.Outlined.Alarm,
                            iconContainerColor = Color(0xFFE53935),
                            trailingIcon = Icons.Default.ChevronRight,
                            onClick = {
                                context.startGhostActivitySafely(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                                )
                            }
                        )
                    }
                }
                if (!systemStatus.isBatteryExempt) {
                    add {
                        RivoListItem(
                            headline = "Background battery optimization",
                            supporting = "Set to Unrestricted so schedules and timers run on time",
                            leadingIcon = Icons.Outlined.BatterySaver,
                            iconContainerColor = Color(0xFF4CAF50),
                            trailingIcon = Icons.Default.ChevronRight,
                            onClick = { context.requestIgnoreBatteryOptimizationsSafely() }
                        )
                    }
                }
            }
            MaterialExpressiveGroupedSection(rows = ghostRows)
        } else {
            RivoExpressiveCard {
                RivoSwitchListItem(
                    headline = "Status notification",
                    supporting = "Ongoing notification with elapsed timer and Turn off button",
                    leadingIcon = Icons.Outlined.Notifications,
                    iconContainerColor = Color(0xFF7B5CFF),
                    checked = notificationEnabled,
                    onCheckedChange = vm::setNotificationEnabled
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                ghostTimerSection()

                if (systemStatus.hasWorkProfile || workProfileTrigger) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    RivoSwitchListItem(
                        headline = "Follow the work profile",
                        supporting = "Enable Ghost Mode when work profile pauses and disable on resume",
                        leadingIcon = Icons.Outlined.Work,
                        iconContainerColor = Color(0xFF3F51B5),
                        checked = workProfileTrigger,
                        onCheckedChange = vm::setWorkProfileTriggerEnabled
                    )
                    if (workProfileTrigger) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        RivoListItem(
                            headline = "Work profile watch notification",
                            supporting = "Open system channel settings to minimize background notification",
                            leadingIcon = Icons.Outlined.NotificationsOff,
                            iconContainerColor = Color(0xFF607D8B),
                            trailingIcon = Icons.Default.ChevronRight,
                            onClick = {
                                context.startGhostActivitySafely(
                                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        .putExtra(Settings.EXTRA_CHANNEL_ID, WorkProfileService.CHANNEL_ID)
                                )
                            }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                RivoSwitchListItem(
                    headline = "Automation apps",
                    supporting = "Allow Tasker, MacroDroid or adb broadcasts to toggle Ghost Mode",
                    leadingIcon = Icons.Outlined.Bolt,
                    iconContainerColor = Color(0xFFFF9800),
                    checked = automationEnabled,
                    onCheckedChange = vm::setAutomationEnabled
                )
                if (automationEnabled) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    RivoListItem(
                        headline = "Automation setup snippet",
                        supporting = "Broadcast package, actions & timer extras",
                        leadingIcon = Icons.Outlined.Code,
                        iconContainerColor = Color(0xFF009688),
                        trailingIcon = Icons.Default.ChevronRight,
                        onClick = { showAutomationHelp = true }
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    RivoListItem(
                        headline = "Add Quick Settings tile",
                        supporting = "Toggle Ghost Mode directly from Quick Settings",
                        leadingIcon = Icons.AutoMirrored.Outlined.ViewQuilt,
                        iconContainerColor = Color(0xFF2196F3),
                        trailingIcon = Icons.Default.ChevronRight,
                        onClick = {
                            val statusBar = context.getSystemService(StatusBarManager::class.java)
                            statusBar?.requestAddTileService(
                                ComponentName(context, GhostTileService::class.java),
                                context.getString(R.string.ghost_tile_label),
                                Icon.createWithResource(context, R.drawable.ic_ghost),
                                context.mainExecutor
                            ) { result -> vm.onTileRequestResult(result) }
                        }
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                RivoListItem(
                    headline = stringResource(R.string.ghost_log_title),
                    supporting = if (logEntries.isEmpty()) stringResource(R.string.ghost_log_empty) else "${logEntries.size} executed entries",
                    leadingIcon = Icons.Outlined.Terminal,
                    iconContainerColor = Color(0xFF607D8B),
                    trailingIcon = Icons.Default.ChevronRight,
                    onClick = onOpenLog
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !systemStatus.canScheduleExact) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    RivoListItem(
                        headline = "Alarms & reminders permission",
                        supporting = "Allow exact alarms for accurate schedule & timer execution",
                        leadingIcon = Icons.Outlined.Alarm,
                        iconContainerColor = Color(0xFFE53935),
                        trailingIcon = Icons.Default.ChevronRight,
                        onClick = {
                            context.startGhostActivitySafely(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                            )
                        }
                    )
                }
                if (!systemStatus.isBatteryExempt) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    RivoListItem(
                        headline = "Background battery optimization",
                        supporting = "Set to Unrestricted so schedules and timers run on time",
                        leadingIcon = Icons.Outlined.BatterySaver,
                        iconContainerColor = Color(0xFF4CAF50),
                        trailingIcon = Icons.Default.ChevronRight,
                        onClick = { context.requestIgnoreBatteryOptimizationsSafely() }
                    )
                }
            }
        }
    }

    if (confirmRestart) {
        val text = stringResource(R.string.ghost_restart_dialog_text)
        val shizukuNote = stringResource(R.string.ghost_restart_dialog_shizuku)
        AlertDialog(
            onDismissRequest = { confirmRestart = false },
            title = { Text(stringResource(R.string.ghost_restart_dialog_title)) },
            text = { Text(if (backend == ShellBackend.SHIZUKU) "$text\n\n$shizukuNote" else text) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestart = false
                    vm.restartPhone()
                }) { Text(stringResource(R.string.ghost_action_restart)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestart = false }) { Text(stringResource(R.string.ghost_action_cancel)) }
            }
        )
    }

    if (showSimSheet) {
        GhostSimSheet(
            current = simMode,
            cards = simCards,
            locked = isOn,
            onSelect = vm::setSimSlotMode,
            onDismiss = { showSimSheet = false }
        )
    }

    if (showAutomationHelp) {
        val clipboard = LocalClipboardManager.current
        val pkg = context.packageName
        val code = """
            |Package: $pkg
            |Action: ${AutomationReceiver.ACTION_TURN_ON}
            |        ${AutomationReceiver.ACTION_TURN_OFF}
            |        ${AutomationReceiver.ACTION_TOGGLE}
            |Timer extras (optional):
            |  minutes = 60
            |  seconds = 90
            |  until = Unix timestamp
            |
            |adb shell am broadcast -p $pkg \
            |  -a ${AutomationReceiver.ACTION_TURN_ON} --ei minutes 60
        """.trimMargin()
        AlertDialog(
            onDismissRequest = { showAutomationHelp = false },
            title = { Text("Automation setup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Send an explicit broadcast with package set to $pkg.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    GhostCodeBlock(code)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(code))
                    Toast.makeText(context, "Snippet copied", Toast.LENGTH_SHORT).show()
                }) { Text(stringResource(R.string.ghost_action_copy)) }
            },
            dismissButton = {
                TextButton(onClick = { showAutomationHelp = false }) { Text(stringResource(R.string.ghost_action_close)) }
            }
        )
    }
}

@Composable
private fun GhostHeroToggle(
    isOn: Boolean,
    isBusy: Boolean,
    enabled: Boolean,
    stateDescription: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val glow = scheme.primary
    val transition = rememberInfiniteTransition(label = "ghostHero")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )
    val floatAnim by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )
    val activeAmount by animateFloatAsState(if (isOn) 1f else 0f, tween(500), label = "active")
    val discTop by animateColorAsState(if (isOn) scheme.primary else scheme.surfaceContainerHighest, tween(500), label = "discTop")
    val discBottom by animateColorAsState(if (isOn) scheme.primaryContainer else scheme.surfaceContainerHigh, tween(500), label = "discBottom")
    val iconTint by animateColorAsState(if (isOn) scheme.onPrimary else scheme.onSurfaceVariant, tween(500), label = "icon")
    val pressScale by animateFloatAsState(if (isBusy) 0.96f else 1f, label = "busyScale")

    Box(modifier = Modifier.size(236.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = this.center
            val baseRadius = 78.dp.toPx()
            val maxRadius = size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.35f * activeAmount), Color.Transparent),
                    center = center,
                    radius = maxRadius
                ),
                radius = maxRadius,
                center = center
            )
            if (activeAmount > 0f) {
                repeat(3) { index ->
                    val phase = (pulse + index / 3f) % 1f
                    val radius = baseRadius + (maxRadius - baseRadius) * phase
                    drawCircle(
                        color = glow.copy(alpha = (1f - phase) * 0.45f * activeAmount),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
            drawCircle(
                color = scheme.outlineVariant.copy(alpha = 1f - activeAmount),
                radius = baseRadius + 14.dp.toPx(),
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(172.dp),
                strokeWidth = 3.dp,
                color = if (isOn) scheme.primary else scheme.secondary,
                trackColor = Color.Transparent
            )
        }

        val interaction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(156.dp)
                .scale(pressScale)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(discTop, discBottom)))
                .border(1.dp, if (isOn) Color.White.copy(alpha = 0.18f) else scheme.outlineVariant, CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    enabled = enabled && !isBusy,
                    role = Role.Switch,
                    onClick = onClick
                )
                .semantics { this.stateDescription = stateDescription },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_ghost),
                contentDescription = "Toggle Ghost Mode",
                tint = iconTint.copy(alpha = if (enabled) 1f else 0.5f),
                modifier = Modifier
                    .size(72.dp)
                    .offset { IntOffset(0, (floatAnim * 4f * activeAmount).dp.roundToPx()) }
            )
        }
    }
}

@Composable
private fun GhostStatusPill(text: String, dotColor: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
            Spacer(Modifier.width(7.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun GhostInfoChip(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GhostQuickTile(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    RivoExpressiveCard(modifier = modifier.clickable(onClick = onClick)) {
        RivoIconBox(icon = icon, iconContainerColor = MaterialTheme.colorScheme.primary, size = 38.dp, iconSize = 20.dp)
        Spacer(Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun GhostAlertCard(
    icon: ImageVector,
    title: String,
    text: String,
    container: Color,
    content: Color,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = container,
        contentColor = content,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(text, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.88f))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                content = actions
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GhostSimSheet(
    current: SimSlotMode,
    cards: List<SimCard>,
    locked: Boolean,
    onSelect: (SimSlotMode) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetGlass = rememberBottomSheetGlassState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (sheetGlass.isFeatureToggledOn) Color.Transparent else BottomSheetDefaults.ContainerColor
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .rivoGlassSheetSurface(sheetGlass)
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Text(stringResource(R.string.ghost_sim_sheet_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(if (locked) R.string.ghost_message_sim_locked else R.string.ghost_sim_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            SimSlotMode.entries.forEach { mode ->
                val description = when (mode) {
                    SimSlotMode.ALL -> stringResource(
                        if (SimCarriers.insertedCount(cards) == 1) R.string.ghost_sim_all_one_desc else R.string.ghost_sim_all_desc
                    )
                    SimSlotMode.SIM_1 -> ghostSingleSimDesc(blocked = 0, kept = 1, cards = cards)
                    SimSlotMode.SIM_2 -> ghostSingleSimDesc(blocked = 1, kept = 0, cards = cards)
                }
                val slotEmpty = mode != SimSlotMode.ALL && SimCarriers.isSlotEmpty(mode.slots.single(), cards)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (slotEmpty) 0.38f else 1f)
                        .selectable(
                            selected = mode == current,
                            enabled = !locked && !slotEmpty,
                            role = Role.RadioButton,
                            onClick = {
                                onSelect(mode)
                                onDismiss()
                            }
                        )
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = mode == current, onClick = null, enabled = !locked && !slotEmpty)
                    Spacer(Modifier.width(12.dp))
                    Icon(ghostSimIcon(mode), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(ghostSimLabel(mode, cards), style = MaterialTheme.typography.bodyLarge)
                        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ghostSlotLabel(slot: Int, cards: List<SimCard>): String {
    val carrier = cards.getOrNull(slot)?.carrier
    return when {
        SimCarriers.isSlotEmpty(slot, cards) -> stringResource(R.string.ghost_sim_slot_empty, slot + 1)
        carrier == null -> stringResource(if (slot == 0) R.string.ghost_sim_1 else R.string.ghost_sim_2)
        cards.count { it.carrier == carrier } > 1 -> stringResource(R.string.ghost_sim_slot_shared_carrier, carrier, slot + 1)
        else -> carrier
    }
}

@Composable
internal fun ghostSimLabel(mode: SimSlotMode, cards: List<SimCard>): String = when (mode) {
    SimSlotMode.ALL -> stringResource(R.string.ghost_sim_all)
    SimSlotMode.SIM_1 -> ghostSlotLabel(0, cards)
    SimSlotMode.SIM_2 -> ghostSlotLabel(1, cards)
}

@Composable
private fun ghostSingleSimDesc(blocked: Int, kept: Int, cards: List<SimCard>): String = when {
    SimCarriers.isSlotEmpty(blocked, cards) -> stringResource(R.string.ghost_sim_nothing_to_block_desc)
    SimCarriers.isSlotEmpty(kept, cards) -> stringResource(R.string.ghost_sim_this_blocked_desc)
    else -> stringResource(R.string.ghost_sim_still_reachable_desc, ghostSlotLabel(kept, cards))
}

private fun ghostSimIcon(mode: SimSlotMode): ImageVector = when (mode) {
    SimSlotMode.ALL -> Icons.Outlined.SimCard
    SimSlotMode.SIM_1 -> Icons.Outlined.LooksOne
    SimSlotMode.SIM_2 -> Icons.Outlined.LooksTwo
}

private fun simModeOfSlots(slots: List<Int>): SimSlotMode =
    SimSlotMode.entries.firstOrNull { it.slots == slots } ?: SimSlotMode.ALL

private fun Context.startGhostActivitySafely(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}

private fun Context.requestIgnoreBatteryOptimizationsSafely() {
    try {
        startActivity(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
        startGhostActivitySafely(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}
