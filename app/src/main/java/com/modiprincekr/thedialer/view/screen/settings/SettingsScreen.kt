package com.modiprincekr.thedialer.view.screen.settings

import android.app.Activity

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.outlined.CallReceived
import androidx.compose.material.icons.outlined.TextFormat
import androidx.compose.material.icons.rounded.RingVolume
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.ghost.GhostEngine
import com.modiprincekr.thedialer.ghost.GhostFormat
import com.modiprincekr.thedialer.ghost.data.SimSlotMode
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.modiprincekr.thedialer.APP_VERSION
import com.modiprincekr.thedialer.controller.util.BackupManager
import com.modiprincekr.thedialer.controller.util.DefaultDialerManager
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.liquidglass.glass3dSurface
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.OxygenOsColors
import com.modiprincekr.thedialer.view.theme.oxygenGlass
import com.modiprincekr.thedialer.view.theme.oxygenOsIsDark
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.expressive.MaterialExpressiveGroupedSection
import com.modiprincekr.thedialer.view.theme.expressive.expressiveGroupedItemShape
import com.coolappstore.everdialer.by.svhp.feature.AppFeatures
import com.modiprincekr.thedialer.controller.util.SearchHistoryManager
import com.modiprincekr.thedialer.controller.util.rememberAdaptiveVoiceSearchAction
import com.modiprincekr.thedialer.modal.`interface`.ICallLogRepository
import com.modiprincekr.thedialer.modal.`interface`.IContactsRepository
import com.modiprincekr.thedialer.view.components.AnimatedTypingTextField
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.SearchHistorySection
import com.modiprincekr.thedialer.view.components.RivoAvatar
import com.modiprincekr.thedialer.view.components.RivoCollapsibleSwitchItem
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoListItem
import com.modiprincekr.thedialer.view.components.RivoSwitchListItem
import com.modiprincekr.thedialer.view.components.ScrollHapticsEffect
import com.modiprincekr.thedialer.view.components.postUpdateCategoryGlow
import com.modiprincekr.thedialer.view.components.settingsSearchHighlight
import com.modiprincekr.thedialer.view.components.globalSettingsSearchEntries
import com.modiprincekr.thedialer.view.components.rivoHeadingColor
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.*
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.modiprincekr.thedialer.view.components.NavBarVisibilityState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.io.File
import kotlin.math.roundToInt

import com.modiprincekr.thedialer.view.theme.SettingsClickTracker
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.modiprincekr.thedialer.view.theme.wpTurnstileControl
import com.modiprincekr.thedialer.view.theme.wpTurnstileItem
import com.modiprincekr.thedialer.view.theme.LocalEyeOsLiquidGlass

private val ColorPurple  = Color(0xFF9C27B0)
private val ColorOrange  = Color(0xFFFF9800)
private val ColorBlue    = Color(0xFF2196F3)
private val ColorGreen   = Color(0xFF4CAF50)
private val ColorRed     = Color(0xFFE91E63)
private val ColorTeal    = Color(0xFF009688)
private val ColorIndigo  = Color(0xFF3F51B5)
private val ColorBluGrey = Color(0xFF607D8B)
private val ColorAmber   = Color(0xFFFFC107)
private val ColorBrown   = Color(0xFF795548)
private val ColorCyan    = Color(0xFF00BCD4)

/**
 * The main settings list is built from a fixed sequence of `item { }` blocks (one per section
 * card), in this exact order, after the always-present search field item and the conditional
 * "Set as Default Dialer" banner item. Each entry here lists the `settingsSearchHighlight` keys
 * that live inside that section's item, so a search-result tap can resolve straight to which
 * LazyColumn item index needs to be scrolled to before that row can be brought into view.
 */
private val settingsSectionKeyGroups: List<List<String>> = listOf(
    listOf("appearance", "interface", "navigation_settings_link", "swipe_actions", "app_icon_and_name"),
    listOf("sim_and_call_placement", "call_logs_settings_link", "dialpad_settings_link", "app_settings", "call_recording"),
    listOf("incoming_call_ui_link", "caller_ui_link", "floating_ongoing_call", "missed_call_popup"),
    listOf("ghost_mode", "contacts_hider", "alternate_numbers", "fake_call", "silence_unknown", "blocked_numbers", "global_spam_protection", "passwords_and_security", "authentication"),
    listOf("sms_settings_link", "contacts_settings_link", "contact_info_settings_link", "favourites_settings_link", "notes_settings_link", "offline_ai_models"),
    listOf("sound_vibration_link", "tap_haptics", "ring_haptic", "scroll_haptics", "notifications"),
    listOf("pc_connect", "network_switcher", "volume_dnd", "backup_and_restore", "create_backup", "restore_backup", "app_language", "check_for_updates", "about_app")
)

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun SettingsScreen(navigator: DestinationsNavigator, highlightKey: String? = null) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val prefs: PreferenceManager = koinInject()
    val scope = rememberCoroutineScope()

    var blockedContactsList by remember {
        mutableStateOf(
            com.modiprincekr.thedialer.controller.util.BlockedNumbersManager.getBlockedList(context, prefs)
        )
    }

    var ringHapticEnabled by remember { mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_RING_HAPTIC_ENABLED, false)) }
    var ringPattern by remember { mutableStateOf(prefs.getString(PreferenceManager.KEY_RING_HAPTIC_PATTERN, "Heavy") ?: "Heavy") }
    var isRingAuto by remember { mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_RING_HAPTIC_AUTO, false)) }
    var hasCustomSeq by remember { mutableStateOf(!prefs.getRingHapticCustomSequence().isEmpty) }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        SettingsClickTracker.isSettingsOpening = true
        SettingsClickTracker.onSettingsScreenEntered()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                SettingsClickTracker.isSettingsOpening = true
                blockedContactsList = com.modiprincekr.thedialer.controller.util.BlockedNumbersManager.getBlockedList(context, prefs)
                ringHapticEnabled = prefs.getBoolean(PreferenceManager.KEY_RING_HAPTIC_ENABLED, false)
                ringPattern = prefs.getString(PreferenceManager.KEY_RING_HAPTIC_PATTERN, "Heavy") ?: "Heavy"
                isRingAuto = prefs.getBoolean(PreferenceManager.KEY_RING_HAPTIC_AUTO, false)
                hasCustomSeq = !prefs.getRingHapticCustomSequence().isEmpty
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            SettingsClickTracker.isSettingsOpening = false
            SettingsClickTracker.notifyClosing()
            SettingsClickTracker.triggerSettingsCloseBounce()
        }
    }

    var silenceUnknown by remember { mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, false)) }
    val settingsVer by prefs.settingsChanged.collectAsState()
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(settingsVer, isDark) { prefs.isSaturatedForTheme(isDark) }
    val isSaturatedContainer = remember(settingsVer) { prefs.getSaturatedTarget() == PreferenceManager.SATURATED_TARGET_CONTAINER }
    val isBackgroundTarget = remember(settingsVer) { prefs.getSaturatedTarget() == PreferenceManager.SATURATED_TARGET_BACKGROUND }
    val rateReviewSettingsVersion = settingsVer
    // Set from the bundled Ever Call Recorder module's own Settings screen (writes straight into
    // this same "rivo_prefs" file), so just read it fresh each time this screen composes.
    val showRecordingMenuBelowUpdates = remember { prefs.getBoolean(PreferenceManager.KEY_SHOW_RECORDING_MENU_BELOW_UPDATES, false) }
    val hideRateAndReview = remember(rateReviewSettingsVersion) {
        prefs.getBoolean(PreferenceManager.KEY_HIDE_RATE_AND_REVIEW, false) ||
            prefs.getBoolean(PreferenceManager.KEY_RATE_REVIEW_HIDDEN_SECRET, false)
    }
    var notesEnabled by remember { mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_NOTES_ENABLED, true)) }
    var proximityBg by remember { mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_PROXIMITY_BG, true)) }
    var tapHapticsEnabled by remember { mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) }
    var triggerOnlyByTouching by remember { mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_HAPTIC_TOUCH_ONLY, false)) }
    var scrollHapticsEnabled by remember { mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_SCROLL_HAPTICS, false)) }
    var scrollCmPerHaptic by remember { mutableFloatStateOf(prefs.getFloat(PreferenceManager.KEY_SCROLL_CM_PER_HAPTIC, 1.5f)) }
    var scrollHapticStrength by remember { mutableIntStateOf(prefs.getInt(PreferenceManager.KEY_SCROLL_HAPTIC_STRENGTH, 60)) }
    var pocketModePrevention by remember { mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_POCKET_MODE_PREVENTION, false)) }
    var directCallOnTap by remember { mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_DIRECT_CALL_ON_TAP, true)) }

    // Haptics popup state
    var showHapticsDialog by remember { mutableStateOf(false) }
    var hapticsStrength by remember { mutableStateOf(prefs.getString(PreferenceManager.KEY_HAPTICS_STRENGTH, "light") ?: "light") }

    // Keep this in sync if a number gets blocked/unblocked elsewhere (Calls tab or Contacts tab
    // context menus) while this screen is alive in the back stack.
    LaunchedEffect(rateReviewSettingsVersion) {
        blockedContactsList = com.modiprincekr.thedialer.controller.util.BlockedNumbersManager.getBlockedList(context, prefs)
    }

    var backupState       by remember { mutableStateOf<BackupDialogState>(BackupDialogState.Idle) }
    var showBackupDialog  by remember { mutableStateOf(false) }
    var pendingBackupSettings by remember { mutableStateOf(true) }
    var pendingBackupCallingCards by remember { mutableStateOf(true) }
    var pendingBackupNotes by remember { mutableStateOf(true) }
    var pendingBackupContactGroups by remember { mutableStateOf(false) }
    var pendingBackupRecordings by remember { mutableStateOf(true) }
    var pendingBackupContacts by remember { mutableStateOf(false) }
    var pendingBackupCallLogs by remember { mutableStateOf(false) }
    var pendingBackupSms by remember { mutableStateOf(false) }

    var showRestoreDialog by remember { mutableStateOf(false) }
    var pendingRestoreFile by remember { mutableStateOf<File?>(null) }
    var pendingRestoreContents by remember { mutableStateOf<BackupManager.BackupContents?>(null) }

    // Save backup file picker
    val saveBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) {
            backupState = BackupDialogState.Creating
            scope.launch(Dispatchers.IO) {
                try {
                    val ok = context.contentResolver.openOutputStream(uri)?.use { output ->
                        BackupManager.writeBackup(
                            context,
                            output,
                            pendingBackupSettings,
                            pendingBackupCallingCards,
                            pendingBackupNotes,
                            pendingBackupContactGroups,
                            pendingBackupRecordings,
                            pendingBackupContacts,
                            pendingBackupCallLogs,
                            pendingBackupSms
                        )
                    } ?: false
                    withContext(Dispatchers.Main) {
                        backupState = if (ok) {
                            BackupDialogState.BackupSuccess("Backup saved successfully")
                        } else {
                            BackupDialogState.Error("Failed to save backup")
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        backupState = BackupDialogState.Error(e.message ?: "Failed to save backup")
                    }
                }
            }
        }
    }

    // Restore file picker
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    val tmpFile = File(context.cacheDir, "restore_tmp.everdialer")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        tmpFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    val contents = BackupManager.inspectBackup(tmpFile)
                    withContext(Dispatchers.Main) {
                        pendingRestoreFile = tmpFile
                        pendingRestoreContents = contents
                        showRestoreDialog = true
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        backupState = BackupDialogState.Error(e.message ?: "Failed to read backup file")
                    }
                }
            }
        }
    }

    // Default dialer
    var isDefaultDialer by remember { mutableStateOf(DefaultDialerManager.isDefaultDialer(context)) }
    val defaultDialerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefaultDialer = DefaultDialerManager.isDefaultDialer(context)
    }
    val activity = context as? Activity
    DisposableEffect(activity) {
        val lifecycleOwner = activity as? androidx.lifecycle.LifecycleOwner
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME)
                isDefaultDialer = DefaultDialerManager.isDefaultDialer(context)
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    // ── Haptics Dialog ────────────────────────────────────────────────────────
    if (showHapticsDialog) {
        fun triggerPreviewVibration(strength: String) {
            val duration = if (strength == "strong") 80L else 40L
            val amplitude = if (strength == "strong") 255 else 80
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude))
                } else {
                    @Suppress("DEPRECATION")
                    val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    v.vibrate(VibrationEffect.createOneShot(duration, amplitude))
                }
            } catch (_: Exception) {}
        }

        // Custom intensity: 0f..1f stored in prefs
        var customIntensity by remember {
            mutableFloatStateOf(prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f))
        }

        AlertDialog(
            onDismissRequest = { showHapticsDialog = false },
            icon = { Icon(Icons.Outlined.Vibration, null, tint = ColorPurple) },
            title = { Text("Tap Haptics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable Tap Haptics", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = tapHapticsEnabled,
                            onCheckedChange = {
                                tapHapticsEnabled = it
                                prefs.setBoolean(PreferenceManager.KEY_APP_HAPTICS, it)
                            }
                        )
                    }

                    if (tapHapticsEnabled) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.4f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("Trigger only by just touching screen", style = MaterialTheme.typography.bodyLarge)
                                Text("Haptics trigger directly on touching anywhere on screen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = triggerOnlyByTouching,
                                onCheckedChange = {
                                    triggerOnlyByTouching = it
                                    prefs.setBoolean(PreferenceManager.KEY_HAPTIC_TOUCH_ONLY, it)
                                }
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.4f))

                        Text("Strength", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

                        // Three-way segmented control: Light / Strong / Custom
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            listOf("light" to "Light", "strong" to "Strong", "custom" to "Custom").forEach { (key, label) ->
                                val selected = hapticsStrength == key
                                Surface(
                                    onClick = {
                                        hapticsStrength = key
                                        prefs.setString(PreferenceManager.KEY_HAPTICS_STRENGTH, key)
                                        if (key != "custom") triggerPreviewVibration(key)
                                        else {
                                            // preview with current custom intensity
                                            val dur = (10 + customIntensity * 70).toLong().coerceIn(10, 80)
                                            val amp = (40  + (customIntensity * 215)).toInt().coerceIn(40, 255)
                                            try {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                                                    vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(dur, amp))
                                                } else {
                                                    @Suppress("DEPRECATION")
                                                    val v = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                                                    v.vibrate(VibrationEffect.createOneShot(dur, amp))
                                                }
                                            } catch (_: Exception) {}
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier.weight(1f).height(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Custom intensity slider — only shown when "Custom" is selected
                        androidx.compose.animation.AnimatedVisibility(
                            visible = hapticsStrength == "custom",
                            enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                            exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
                        ) {
                            var lastVibratedSegment by remember { mutableIntStateOf(-1) }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Custom Intensity",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = customIntensity,
                                    onValueChange = { v ->
                                        customIntensity = v
                                        prefs.setFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, v)
                                        // Vibrate every ~6% of range change for continuous multi-level feedback
                                        val segment = (v * 16).toInt()
                                        if (segment != lastVibratedSegment) {
                                            lastVibratedSegment = segment
                                            val dur = (8 + v * 55).toLong().coerceIn(8, 63)
                                            val amp = (30 + (v * 180)).toInt().coerceIn(30, 210)
                                            try {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                                                    vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(dur, amp))
                                                } else {
                                                    @Suppress("DEPRECATION")
                                                    val v2 = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                        v2.vibrate(VibrationEffect.createOneShot(dur, amp))
                                                    } else {
                                                        @Suppress("DEPRECATION")
                                                        v2.vibrate(dur)
                                                    }
                                                }
                                            } catch (_: Exception) {}
                                        }
                                    },
                                    onValueChangeFinished = {
                                        // Final vibration at full saved intensity
                                        val dur = (10 + customIntensity * 70).toLong().coerceIn(10, 80)
                                        val amp = (40  + (customIntensity * 215)).toInt().coerceIn(40, 255)
                                        try {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                                                vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(dur, amp))
                                            } else {
                                                @Suppress("DEPRECATION")
                                                val v2 = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                                                v2.vibrate(VibrationEffect.createOneShot(dur, amp))
                                            }
                                        } catch (_: Exception) {}
                                        lastVibratedSegment = -1
                                    },
                                    valueRange = 0f..1f,
                                    steps = 15,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Softer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Stronger", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (hapticsStrength == "custom") {
                                    val dur = (10 + customIntensity * 70).toLong().coerceIn(10, 80)
                                    val amp = (40  + (customIntensity * 215)).toInt().coerceIn(40, 255)
                                    try {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                                            vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(dur, amp))
                                        } else {
                                            @Suppress("DEPRECATION")
                                            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                                            v.vibrate(VibrationEffect.createOneShot(dur, amp))
                                        }
                                    } catch (_: Exception) {}
                                } else {
                                    triggerPreviewVibration(hapticsStrength)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Default.Vibration, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Preview Haptic")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHapticsDialog = false }) { Text("Done") }
            }
        )
    }

    // ── Backup Dialogs ────────────────────────────────────────────────────────
    if (showBackupDialog) {
        CreateBackupDialog(
            onDismiss = { showBackupDialog = false },
            onShare = { backupSettings, backupCallingCards, backupNotes, backupContactGroups, backupRecordings, backupContacts, backupCallLogs, backupSms ->
                showBackupDialog = false
                backupState = BackupDialogState.Creating
                scope.launch(Dispatchers.IO) {
                    val file = BackupManager.createBackup(
                        context,
                        backupSettings,
                        backupCallingCards,
                        backupNotes,
                        backupContactGroups,
                        backupRecordings,
                        backupContacts,
                        backupCallLogs,
                        backupSms
                    )
                    withContext(Dispatchers.Main) {
                        if (file != null) {
                            val uri = androidx.core.content.FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.provider",
                                file
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/octet-stream"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Backup"))
                            backupState = BackupDialogState.BackupSuccess(file.absolutePath)
                        } else {
                            backupState = BackupDialogState.Error("Failed to create backup")
                        }
                    }
                }
            },
            onSave = { backupSettings, backupCallingCards, backupNotes, backupContactGroups, backupRecordings, backupContacts, backupCallLogs, backupSms ->
                showBackupDialog = false
                pendingBackupSettings = backupSettings
                pendingBackupCallingCards = backupCallingCards
                pendingBackupNotes = backupNotes
                pendingBackupContactGroups = backupContactGroups
                pendingBackupRecordings = backupRecordings
                pendingBackupContacts = backupContacts
                pendingBackupCallLogs = backupCallLogs
                pendingBackupSms = backupSms
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                saveBackupLauncher.launch("EverDialer_Backup_$timestamp.everdialer")
            }
        )
    }

    if (showRestoreDialog && pendingRestoreContents != null && pendingRestoreFile != null) {
        val restoreFile = pendingRestoreFile!!
        val contents = pendingRestoreContents!!
        RestoreBackupDialog(
            contents = contents,
            onDismiss = {
                showRestoreDialog = false
                pendingRestoreFile?.delete()
                pendingRestoreFile = null
                pendingRestoreContents = null
            },
            onRestore = { restoreSettings, restoreCallingCards, restoreNotes, restoreContactGroups, restoreRecordings, restoreContacts, restoreCallLogs, restoreSms ->
                showRestoreDialog = false
                backupState = BackupDialogState.Restoring
                scope.launch(Dispatchers.IO) {
                    try {
                        val ok = BackupManager.restoreBackup(
                            context,
                            restoreFile,
                            restoreSettings,
                            restoreCallingCards,
                            restoreNotes,
                            restoreContactGroups,
                            restoreRecordings,
                            restoreContacts,
                            restoreCallLogs,
                            restoreSms
                        )
                        restoreFile.delete()
                        withContext(Dispatchers.Main) {
                            pendingRestoreFile = null
                            pendingRestoreContents = null
                            backupState = if (ok) BackupDialogState.RestoreSuccess else BackupDialogState.Error("Restore failed")
                        }
                    } catch (e: Exception) {
                        restoreFile.delete()
                        withContext(Dispatchers.Main) {
                            pendingRestoreFile = null
                            pendingRestoreContents = null
                            backupState = BackupDialogState.Error(e.message ?: "Unknown error")
                        }
                    }
                }
            }
        )
    }

    when (val state = backupState) {
        is BackupDialogState.Creating -> Dialog(onDismissRequest = {}) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    CircularProgressIndicator()
                    Text("Creating backup…", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        is BackupDialogState.Restoring -> Dialog(onDismissRequest = {}) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    CircularProgressIndicator()
                    Text("Restoring backup…", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        is BackupDialogState.BackupSuccess -> AlertDialog(onDismissRequest = { backupState = BackupDialogState.Idle }, icon = { Icon(Icons.Default.CheckCircle, null, tint = ColorGreen) }, title = { Text("Backup created") }, text = { Text("Backup saved to:\n${state.path}") }, confirmButton = { TextButton(onClick = { backupState = BackupDialogState.Idle }) { Text("OK") } })
        is BackupDialogState.RestoreSuccess -> AlertDialog(onDismissRequest = { backupState = BackupDialogState.Idle }, icon = { Icon(Icons.Default.CheckCircle, null, tint = ColorGreen) }, title = { Text("Restore complete") }, text = { Text("Your data has been restored successfully. Please restart the app.") }, confirmButton = { TextButton(onClick = { backupState = BackupDialogState.Idle }) { Text("OK") } })
        is BackupDialogState.Error -> AlertDialog(onDismissRequest = { backupState = BackupDialogState.Idle }, icon = { Icon(Icons.Default.Error, null, tint = ColorRed) }, title = { Text("Operation failed") }, text = { Text(state.message) }, confirmButton = { TextButton(onClick = { backupState = BackupDialogState.Idle }) { Text("OK") } })
        else -> {}
    }

    // ── Settings-only search ─────────────────────────────────────────────────
    // Deliberately separate from the app-wide unified search (Contacts / Non contacts / Notes /
    // Recordings) — typing here only ever searches settings screens and toggles, never contacts
    // or notes, and there's no Filter button since there's nothing to filter by category.
    var settingsSearchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    val settingsSearchHistory = remember(rateReviewSettingsVersion) {
        SearchHistoryManager.getHistory(prefs, SearchHistoryManager.Type.SETTINGS)
    }
    fun saveSettingsSearchQuery(q: String = settingsSearchQuery) {
        if (q.isNotBlank()) {
            SearchHistoryManager.addHistory(prefs, SearchHistoryManager.Type.SETTINGS, q)
        }
    }
    val startVoiceSearch = rememberAdaptiveVoiceSearchAction { spokenText ->
        settingsSearchQuery = spokenText
        saveSettingsSearchQuery(spokenText)
    }
    val settingsSearchEntries = globalSettingsSearchEntries
    val filteredSettingsResults = remember(settingsSearchQuery) {
        val q = settingsSearchQuery.trim()
        if (q.isBlank()) emptyList()
        else settingsSearchEntries.filter {
            com.modiprincekr.thedialer.controller.util.matchesFuzzySearch(it.title, q) ||
                    com.modiprincekr.thedialer.controller.util.matchesFuzzySearch(it.subtitle, q)
        }
    }
    // The key of the setting row that should scroll into view and flash, most recently
    // requested from a search result tap. Rows read this via settingsSearchHighlight().
    // Seeded from the `highlightKey` nav arg when arriving here from a search result tapped
    // on a different settings page (see SettingsSearchEntryPoint).
    var highlightedSettingKey by remember { mutableStateOf(highlightKey) }
    // The main settings list below is a LazyColumn: rows far down (e.g. "About The Dialer")
    // simply aren't composed until scrolled near, so settingsSearchHighlight()'s
    // BringIntoViewRequester silently has nothing to scroll to and a search-result tap on a
    // far-down setting appeared to do nothing. Each `item { }` block below corresponds to one
    // entry here, in the same order, so we can resolve a highlighted key to its containing
    // item's index and jump the list there first — after that, the row itself is composed and
    // settingsSearchHighlight can bring it precisely into view and flash it.
    LaunchedEffect(highlightedSettingKey) {
        val key = highlightedSettingKey
        if (key != null && settingsSearchQuery.isBlank()) {
            val sectionIndex = settingsSectionKeyGroups.indexOfFirst { key in it }
            if (sectionIndex >= 0) {
                val searchFieldItem = 1
                val bannerItem = if (!isDefaultDialer) 1 else 0
                listState.scrollToItem((searchFieldItem + bannerItem + sectionIndex).coerceAtLeast(0))
            }
        }
    }
    LaunchedEffect(settingsSearchQuery.isNotBlank()) {
        if (settingsSearchQuery.isNotBlank()) {
            listState.scrollToItem(0)
        }
    }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val isMaterialExpressiveLook = com.modiprincekr.thedialer.view.theme.LocalAppLook.current == com.modiprincekr.thedialer.view.theme.AppLook.MATERIAL_EXPRESSIVE
    // ── Screen ────────────────────────────────────────────────────────────────
    com.modiprincekr.thedialer.view.theme.ExpandingScreenContainer(onClose = { navigator.navigateUp() }) { closeWithAnimation ->
        com.modiprincekr.thedialer.view.components.RivoSettingsScaffold(
            modifier = Modifier.settingsMotionBlur(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar(
                    title = com.modiprincekr.thedialer.controller.util.tr("Settings"),
                    onBackClick = {
                        closeWithAnimation()
                    }
                )
            },
            containerColor = MaterialTheme.colorScheme.surface
        ) { padding ->
            ScrollHapticsEffect(listState = listState)
            val isScrollingDown = com.modiprincekr.thedialer.view.components.rememberIsScrollingDown(listState)
            val searchController = com.modiprincekr.thedialer.view.components.LocalSettingsSearchController.current
            val searchCollapseProgress = com.modiprincekr.thedialer.view.components.LocalSettingsSearchCollapseProgress.current
            val searchFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
            DisposableEffect(searchController) {
                searchController?.hasSearchBar = true
                searchController?.scrollToTopAction = {
                    scope.launch {
                        searchController.resetScroll(smoothHero = true)
                        listState.animateScrollToItem(0)
                        runCatching { searchFocusRequester.requestFocus() }
                        keyboardController?.show()
                    }
                }
                onDispose {
                    searchController?.hasSearchBar = false
                    searchController?.isSearchActive = false
                    searchController?.scrollToTopAction = null
                }
            }
            LaunchedEffect(isSearchFocused, settingsSearchQuery) {
                searchController?.isSearchActive = isSearchFocused || settingsSearchQuery.isNotBlank()
            }
            LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
                if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                    searchController?.bodyScrollPx = 0f
                }
            }
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            padding.calculateBottomPadding()
        )
        CompositionLocalProvider(com.modiprincekr.thedialer.view.components.LocalScrollDirectionIsDown provides isScrollingDown) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(start = 16.dp, top = padding.calculateTopPadding() + 16.dp, end = 16.dp, bottom = 16.dp + navBarBottom),
            // While showing search results, every visible item below the search field is one
            // row of the same result group, so the list-wide gap must be 0 there — otherwise the
            // grouped rows render with a visible gap between them despite [groupedRowShape]
            // making them look like a single continuous card. A separate Spacer item restores the
            // normal 16dp gap between the search field and the results/empty-state below it.
            verticalArrangement = if (settingsSearchQuery.isNotBlank()) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(16.dp)

        ) {

            item {
                Column(
                    modifier = Modifier.fillMaxWidth().wpTurnstileControl(delayMs = 30),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Calm category & feature summary subtitle above search bar
                    Text(
                        text = "7 categories • ${settingsSearchEntries.size} features",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )

                    val settingsSearchGlassState = com.modiprincekr.thedialer.view.components.rememberElementLiquidBlurState(
                        lgKey = PreferenceManager.KEY_LG_SETTINGS_TOP_BAR,
                        blurKey = PreferenceManager.KEY_BLUR_SETTINGS_TOP_BAR,
                        defaultElementEnabled = false,
                        backdrop = null
                    )
                    val isOxygenSettings = LocalAppLook.current == AppLook.OXYGEN_OS && LocalEyeOsLiquidGlass.current
                    val useSettingsSearchGlass = settingsSearchGlassState.isFeatureToggledOn || isOxygenSettings
                    val searchContainerBg = if (useSettingsSearchGlass) {
                        Color.Transparent
                    } else if (isSaturatedActive && isSaturatedContainer) {
                        MaterialTheme.colorScheme.primary
                    } else if (isSaturatedActive && isBackgroundTarget) {
                        if (isDark) Color.Black else Color.White
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.50f)
                    }
                    val searchContentColor = if (isSaturatedActive && isSaturatedContainer) {
                        if (isDark) Color.Black else MaterialTheme.colorScheme.onPrimary
                    } else if (isSaturatedActive && isBackgroundTarget) {
                        if (isDark) Color.White else Color(0xFF111827)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    val searchPlaceholderColor = if (isSaturatedActive && isSaturatedContainer) {
                        (if (isDark) Color.Black else MaterialTheme.colorScheme.onPrimary).copy(alpha = 0.7f)
                    } else if (isSaturatedActive && isBackgroundTarget) {
                        (if (isDark) Color.White else Color(0xFF111827)).copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val searchIconColor = if (isSaturatedActive && isSaturatedContainer) {
                        if (isDark) Color.Black else MaterialTheme.colorScheme.onPrimary
                    } else if (isSaturatedActive && isBackgroundTarget) {
                        if (isDark) Color.White else Color(0xFF111827)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    val searchShape = RoundedCornerShape(28.dp)

                    // Main Search Box (Smoothly shrinks to top-right/bottom-right circular Search icon on scroll)
                    com.modiprincekr.thedialer.view.components.CollapsibleSettingsSearchPillContainer(
                        collapseProgress = searchCollapseProgress,
                        shape = searchShape,
                        containerColor = searchContainerBg,
                        border = if (useSettingsSearchGlass) null else BorderStroke(1.dp, if (isSaturatedActive && (isBackgroundTarget || isSaturatedContainer)) Color.Transparent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)),
                        surfaceModifier = if (useSettingsSearchGlass) Modifier.glass3dSurface(
                            shape = searchShape,
                            config = settingsSearchGlassState.glass3dConfig,
                            isDark = isDark
                        ) else Modifier,
                        leadingIconTint = searchIconColor
                    ) { textAndMicAlpha ->
                        AnimatedTypingTextField(
                            value = settingsSearchQuery,
                            onValueChange = { settingsSearchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .onFocusChanged { isSearchFocused = it.isFocused }
                                .graphicsLayer { alpha = textAndMicAlpha },
                            placeholder = { Text(com.modiprincekr.thedialer.controller.util.tr("Search settings"), color = searchPlaceholderColor) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = searchIconColor) },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AnimatedVisibility(visible = settingsSearchQuery.isNotEmpty(), enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                                        IconButton(onClick = { settingsSearchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = searchIconColor)
                                        }
                                    }
                                    IconButton(onClick = {
                                        startVoiceSearch()
                                    }) {
                                        Icon(Icons.Default.Mic, contentDescription = "Voice Search", tint = searchIconColor)
                                    }
                                }
                            },
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = searchContentColor,
                                unfocusedTextColor = searchContentColor,
                                cursorColor = searchContentColor,
                                focusedLeadingIconColor = searchIconColor,
                                unfocusedLeadingIconColor = searchIconColor,
                                focusedTrailingIconColor = searchIconColor,
                                unfocusedTrailingIconColor = searchIconColor,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                imeAction = androidx.compose.ui.text.input.ImeAction.Search
                            ),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onSearch = {
                                    saveSettingsSearchQuery()
                                    keyboardController?.hide()
                                }
                            ),
                            singleLine = true
                        )
                    }
                }
            }

            if (settingsSearchQuery.isNotBlank()) {
                item { Spacer(modifier = Modifier.height(16.dp)) }
                if (filteredSettingsResults.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "No settings found for \"$settingsSearchQuery\"",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    // Each matched row is its own LazyColumn item (itemsIndexed) instead of being
                    // eagerly forEach-composed inside a single non-lazy item {}. That non-lazy
                    // pattern is what made typing feel laggy/hardcoded: every keystroke recomposed
                    // and measured every matched row at once before the frame could show the new
                    // character. Rows are now composed/measured only as they scroll into view,
                    // while [groupedRowShape] keeps the same rounded-card look as RivoExpressiveCard
                    // — and since verticalArrangement is 0dp while searching (see above), there's
                    // no gap between rows either.
                    itemsIndexed(
                        items = filteredSettingsResults,
                        key = { index, entry -> "settings_search_${entry.key}_$index" }
                    ) { index, entry ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().wpTurnstileItem(index),
                            shape = if (isMaterialExpressiveLook) {
                                expressiveGroupedItemShape(index, filteredSettingsResults.size, 18.dp, 4.dp)
                            } else {
                                groupedRowShape(index, filteredSettingsResults.size)
                            },
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column {
                                RivoListItem(
                                    headline = entry.title,
                                    supporting = entry.subtitle,
                                    leadingIcon = entry.icon,
                                    iconContainerColor = entry.iconContainerColor,
                                    trailingIcon = Icons.Default.ChevronRight,
                                    onClick = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus(force = true)
                                        saveSettingsSearchQuery()
                                        settingsSearchQuery = ""
                                        if (entry.navigateTo != null) {
                                            entry.navigateTo.invoke(navigator)
                                        } else {
                                            highlightedSettingKey = entry.key
                                        }
                                    }
                                )
                                if (!isMaterialExpressiveLook && index < filteredSettingsResults.size - 1) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                        if (isMaterialExpressiveLook && index < filteredSettingsResults.size - 1) {
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    }
                }
            } else {

            item {
                AnimatedVisibility(
                    visible = isSearchFocused && settingsSearchQuery.isBlank() && settingsSearchHistory.isNotEmpty(),
                    enter = fadeIn(tween(250)) + expandVertically(tween(300)),
                    exit = fadeOut(tween(200)) + shrinkVertically(tween(250))
                ) {
                    SearchHistorySection(
                        history = settingsSearchHistory,
                        onItemClick = { item ->
                            settingsSearchQuery = item
                            saveSettingsSearchQuery(item)
                        },
                        onRemoveItem = { item ->
                            SearchHistoryManager.removeHistoryItem(
                                prefs,
                                SearchHistoryManager.Type.SETTINGS,
                                item
                            )
                        },
                        onClearAll = {
                            SearchHistoryManager.clearHistory(
                                prefs,
                                SearchHistoryManager.Type.SETTINGS
                            )
                        },
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
            }

            // ── Default Dialer Warning Banner ──────────────────────────────────
            if (!isDefaultDialer) {
                item {
                    RivoAnimatedSection(delayMs = 0L) {
                        Surface(
                            onClick = {
                                DefaultDialerManager.requestDefaultDialer(defaultDialerLauncher, context)
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFD32F2F),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.Error, null, tint = Color.White, modifier = Modifier.size(24.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Set as Default Dialer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("Required for calls and call log access", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = Color.White)
                            }
                        }
                    }
                }
            }

            // ── 1. Appearance & Navigation ─────────────────────────────────────
            item {
                RivoAnimatedSection(delayMs = 0L) {
                    Column {
                        SectionLabel("Appearance & Navigation")
                        if (isMaterialExpressiveLook) {
                            Box(modifier = Modifier.postUpdateCategoryGlow("cat_appearance", cornerRadiusDp = 24f)) {
                                MaterialExpressiveGroupedSection(
                                rows = listOf(
                                    {
                                        RivoListItem(
                                            headline = "Appearance",
                                            supporting = "Color Mode, skins, display & font size, shapes, animations & Liquid Glass",
                                            leadingIcon = Icons.Outlined.Palette,
                                            iconContainerColor = ColorPurple,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier
                                                .settingsSearchHighlight("appearance", highlightedSettingKey) { highlightedSettingKey = null }
                                                .settingsSearchHighlight("interface", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(InterfaceScreenDestination()) }
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "Navigation & Swipe Actions",
                                            supporting = "Tab order, default tab, pill nav, slide-to-open & swipe gestures",
                                            leadingIcon = Icons.Default.ViewWeek,
                                            iconContainerColor = ColorIndigo,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier
                                                .settingsSearchHighlight("navigation_settings_link", highlightedSettingKey) { highlightedSettingKey = null }
                                                .settingsSearchHighlight("swipe_actions", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(NavigationSettingsScreenDestination()) }
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "App Icon & Name",
                                            supporting = "Launcher icons, labels & drawer shortcuts for Phone, SMS & Contacts",
                                            leadingIcon = Icons.Outlined.Apps,
                                            iconContainerColor = ColorTeal,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("app_icon_and_name", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(AppIconAndNameScreenDestination()) }
                                        )
                                    }
                                )
                            )
                            }
                        } else {
                        RivoExpressiveCard(modifier = Modifier.postUpdateCategoryGlow("cat_appearance")) {
                            RivoListItem(
                                headline = "Appearance",
                                supporting = "Color Mode, skins, display & font size, shapes, animations & Liquid Glass",
                                leadingIcon = Icons.Outlined.Palette,
                                iconContainerColor = ColorPurple,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier
                                    .settingsSearchHighlight("appearance", highlightedSettingKey) { highlightedSettingKey = null }
                                    .settingsSearchHighlight("interface", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(InterfaceScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Navigation & Swipe Actions",
                                supporting = "Tab order, default tab, pill nav, slide-to-open & swipe gestures",
                                leadingIcon = Icons.Default.ViewWeek,
                                iconContainerColor = ColorIndigo,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier
                                    .settingsSearchHighlight("navigation_settings_link", highlightedSettingKey) { highlightedSettingKey = null }
                                    .settingsSearchHighlight("swipe_actions", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(NavigationSettingsScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "App Icon & Name",
                                supporting = "Launcher icons, labels & drawer shortcuts for Phone, SMS & Contacts",
                                leadingIcon = Icons.Outlined.Apps,
                                iconContainerColor = ColorTeal,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("app_icon_and_name", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(AppIconAndNameScreenDestination()) }
                            )
                        }
                        }
                    }
                }
            }

            // ── 2. Calling & SIM ───────────────────────────────────────────────
            item {
                RivoAnimatedSection(delayMs = 35L) {
                    Column {
                        SectionLabel("Calling & SIM")
                        if (isMaterialExpressiveLook) {
                            Box(modifier = Modifier.postUpdateCategoryGlow("cat_calling", cornerRadiusDp = 24f)) {
                                MaterialExpressiveGroupedSection(
                                rows = buildList {
                                    add {
                                        RivoListItem(
                                            headline = "SIM & Call Placement",
                                            supporting = "Default SIM, confirm call, SIM buttons, colors & accounts",
                                            leadingIcon = Icons.Outlined.SimCard,
                                            iconContainerColor = ColorGreen,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("sim_and_call_placement", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(SimAndCallPlacementScreenDestination()) }
                                        )
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "Call Logs & History",
                                            supporting = "Call Overview, grouping, SIM icons, WhatsApp calls & duration",
                                            leadingIcon = Icons.Outlined.History,
                                            iconContainerColor = ColorBlue,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("call_logs_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(CallLogsSettingsScreenDestination()) }
                                        )
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "Call Insights",
                                            supporting = "Call usage analytics, WA/SIM stats & goals",
                                            leadingIcon = Icons.Outlined.BarChart,
                                            iconContainerColor = ColorTeal,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("call_insights", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(CallInsightsScreenDestination) }
                                        )
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "Kadi",
                                            supporting = "3D relationship orbit, links & AI memory",
                                            leadingIcon = Icons.Outlined.BubbleChart,
                                            iconContainerColor = ColorPurple,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("kadi", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(KadiScreenDestination) }
                                        )
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "Dialpad",
                                            supporting = "Container height, spacing, button shapes, speed dial & USSD",
                                            leadingIcon = Icons.Outlined.Dialpad,
                                            iconContainerColor = ColorPurple,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("dialpad_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(DialpadSettingsScreenDestination()) }
                                        )
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "Call Sensors & Gestures",
                                            supporting = "Raise to Answer, Rain Mode, proximity, auto speaker & buttons",
                                            leadingIcon = Icons.Outlined.Sensors,
                                            iconContainerColor = ColorTeal,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("app_settings", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(AppSettingsScreenDestination()) }
                                        )
                                    }
                                    if (AppFeatures.isCallRecorderAvailable) {
                                        add {
                                            RivoListItem(
                                                headline = "Call Recording",
                                                supporting = "Auto-record rules, audio format, auto-delete, Shizuku & WhatsApp",
                                                leadingIcon = Icons.Default.FiberManualRecord,
                                                iconContainerColor = Color(0xFFE53935),
                                                trailingIcon = Icons.Default.ChevronRight,
                                                modifier = Modifier.settingsSearchHighlight("call_recording", highlightedSettingKey) { highlightedSettingKey = null },
                                                onClick = {
                                                    NavBarVisibilityState.hideForSettingsEntry = true
                                                    navigator.navigate(com.ramcosta.composedestinations.generated.destinations.CallRecordingSettingsScreenDestination())
                                                }
                                            )
                                        }
                                    }
                                }
                            )
                            }
                        } else {
                        RivoExpressiveCard(modifier = Modifier.postUpdateCategoryGlow("cat_calling")) {
                            RivoListItem(
                                headline = "SIM & Call Placement",
                                supporting = "Default SIM, confirm call, SIM buttons, colors & accounts",
                                leadingIcon = Icons.Outlined.SimCard,
                                iconContainerColor = ColorGreen,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("sim_and_call_placement", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(SimAndCallPlacementScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Call Logs & History",
                                supporting = "Call Overview, grouping, SIM icons, WhatsApp calls & duration",
                                leadingIcon = Icons.Outlined.History,
                                iconContainerColor = ColorBlue,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("call_logs_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(CallLogsSettingsScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Call Insights",
                                supporting = "Call usage analytics, WA/SIM stats & goals",
                                leadingIcon = Icons.Outlined.BarChart,
                                iconContainerColor = ColorTeal,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("call_insights", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(CallInsightsScreenDestination) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Kadi",
                                supporting = "3D relationship orbit, links & AI memory",
                                leadingIcon = Icons.Outlined.BubbleChart,
                                iconContainerColor = ColorPurple,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("kadi", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(KadiScreenDestination) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Dialpad",
                                supporting = "Container height, spacing, button shapes, speed dial & USSD",
                                leadingIcon = Icons.Outlined.Dialpad,
                                iconContainerColor = ColorPurple,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("dialpad_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(DialpadSettingsScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Call Sensors & Gestures",
                                supporting = "Raise to Answer, Rain Mode, proximity, auto speaker & buttons",
                                leadingIcon = Icons.Outlined.Sensors,
                                iconContainerColor = ColorTeal,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("app_settings", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(AppSettingsScreenDestination()) }
                            )
                            if (AppFeatures.isCallRecorderAvailable) {
                                CardDivider()
                                RivoListItem(
                                    headline = "Call Recording",
                                    supporting = "Auto-record rules, audio format, auto-delete, Shizuku & WhatsApp",
                                    leadingIcon = Icons.Default.FiberManualRecord,
                                    iconContainerColor = Color(0xFFE53935),
                                    trailingIcon = Icons.Default.ChevronRight,
                                    modifier = Modifier.settingsSearchHighlight("call_recording", highlightedSettingKey) { highlightedSettingKey = null },
                                    onClick = {
                                        NavBarVisibilityState.hideForSettingsEntry = true
                                        navigator.navigate(com.ramcosta.composedestinations.generated.destinations.CallRecordingSettingsScreenDestination())
                                    }
                                )
                            }
                        }
                        }
                    }
                }
            }

            // ── 3. Call Screens & Floating UI ──────────────────────────────────
            item {
                RivoAnimatedSection(delayMs = 70L) {
                    Column {
                        SectionLabel("Call Screens & Floating UI")
                        if (isMaterialExpressiveLook) {
                            Box(modifier = Modifier.postUpdateCategoryGlow("cat_call_screens", cornerRadiusDp = 24f)) {
                            MaterialExpressiveGroupedSection(
                                rows = listOf(
                                    {
                                        RivoListItem(
                                            headline = "Incoming Call UI",
                                            supporting = "Full-screen display, mute button, answer style & Contact PFP",
                                            leadingIcon = Icons.Outlined.CallReceived,
                                            iconContainerColor = ColorGreen,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("incoming_call_ui_link", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(IncomingCallUIScreenDestination()) }
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "Ongoing Call UI",
                                            supporting = "Unlocked & lockscreen call UI, background, PFP & action buttons",
                                            leadingIcon = Icons.Outlined.PhoneInTalk,
                                            iconContainerColor = ColorBlue,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("caller_ui_link", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(CallerUIScreenDestination()) }
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "Floating Call & Popups",
                                            supporting = "Floating Ongoing Call bubble & interactive Call Popup Card",
                                            leadingIcon = Icons.Outlined.PictureInPicture,
                                            iconContainerColor = ColorAmber,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier
                                                .settingsSearchHighlight("floating_ongoing_call", highlightedSettingKey) { highlightedSettingKey = null }
                                                .settingsSearchHighlight("missed_call_popup", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(AppSettingsScreenDestination(highlightKey = "floating_ongoing_call")) }
                                        )
                                    }
                                )
                            )
                            }
                        } else {
                        RivoExpressiveCard(modifier = Modifier.postUpdateCategoryGlow("cat_call_screens")) {
                            RivoListItem(
                                headline = "Incoming Call UI",
                                supporting = "Full-screen display, mute button, answer style & Contact PFP",
                                leadingIcon = Icons.Outlined.CallReceived,
                                iconContainerColor = ColorGreen,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("incoming_call_ui_link", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(IncomingCallUIScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Ongoing Call UI",
                                supporting = "Unlocked & lockscreen call UI, background, PFP & action buttons",
                                leadingIcon = Icons.Outlined.PhoneInTalk,
                                iconContainerColor = ColorBlue,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("caller_ui_link", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(CallerUIScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Floating Call & Popups",
                                supporting = "Floating Ongoing Call bubble & interactive Call Popup Card",
                                leadingIcon = Icons.Outlined.PictureInPicture,
                                iconContainerColor = ColorAmber,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier
                                    .settingsSearchHighlight("floating_ongoing_call", highlightedSettingKey) { highlightedSettingKey = null }
                                    .settingsSearchHighlight("missed_call_popup", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(AppSettingsScreenDestination(highlightKey = "floating_ongoing_call")) }
                            )
                        }
                        }
                    }
                }
            }

            // ── 4. Privacy, Stealth & Spam ─────────────────────────────────────
            item {
                RivoAnimatedSection(delayMs = 105L) {
                    Column {
                        SectionLabel("Privacy, Stealth & Spam")
                        val ghostGraph = remember(context) { GhostEngine.get(context) }
                        val isGhostOn by ghostGraph.state.isOn.collectAsState()
                        val ghostPresets by ghostGraph.presets.presets.collectAsState()
                        val ghostPresetId by ghostGraph.state.activePresetId.collectAsState()
                        val ghostSnapshot by ghostGraph.state.appliedSnapshot.collectAsState()
                        val ghostSimMode by ghostGraph.state.simSlotMode.collectAsState()
                        val ghostActivePreset = ghostPresets.firstOrNull {
                            it.id == (if (isGhostOn) ghostSnapshot?.presetId ?: ghostPresetId else ghostPresetId)
                        }
                        val ghostSimLabel = when (ghostSimMode) {
                            SimSlotMode.ALL -> "All SIMs"
                            SimSlotMode.SIM_1 -> "SIM 1"
                            SimSlotMode.SIM_2 -> "SIM 2"
                        }
                        val ghostSupporting = if (isGhostOn) {
                            val presetLabel = ghostActivePreset?.let { GhostFormat.presetTitle(context, it) } ?: "Universal"
                            "Active • $presetLabel • $ghostSimLabel"
                        } else {
                            "Make incoming calls appear unavailable via Shizuku"
                        }
                        val hiderMenuHidden = remember(prefs.settingsChanged.collectAsState().value) {
                            prefs.getBoolean(PreferenceManager.KEY_CONTACTS_HIDER_HIDE_MENU, false)
                        }
                        val spamSettingsVer = prefs.settingsChanged.collectAsState().value
                        val spamStateVer = com.modiprincekr.thedialer.controller.util.GlobalSpamEngine.stateVersion.collectAsState().value
                        val spamEnabledQuick = remember(spamSettingsVer) {
                            prefs.getBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, true)
                        }
                        val spamCountryQuick = remember(spamSettingsVer) {
                            com.modiprincekr.thedialer.controller.util.CountrySpamHeuristics.resolveActiveCountry(context, prefs)
                        }
                        val spamModeQuick = remember(spamSettingsVer) {
                            if (prefs.getString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_WARN) == PreferenceManager.SPAM_ACTION_BLOCK) {
                                "Auto-Block"
                            } else {
                                "Warn & Label"
                            }
                        }
                        val spamRuleCountQuick = remember(spamSettingsVer, spamStateVer) {
                            com.modiprincekr.thedialer.controller.util.GlobalSpamEngine.getTotalActiveRuleCount(context, prefs)
                        }
                        val biometricsType = remember(prefs.settingsChanged.collectAsState().value) {
                            prefs.getString(PreferenceManager.KEY_BIOMETRICS_TYPE, "") ?: ""
                        }
                        val biometricsLabel = when (biometricsType) {
                            "system" -> "System Biometrics"
                            "pin" -> "PIN"
                            "password" -> "Password"
                            "pattern" -> "Pattern"
                            else -> "Not configured"
                        }
                        if (isMaterialExpressiveLook) {
                            MaterialExpressiveGroupedSection(
                                rows = buildList {
                                    add {
                                        RivoListItem(
                                            headline = "Ghost Mode",
                                            supporting = ghostSupporting,
                                            leadingPainter = painterResource(R.drawable.ic_ghost),
                                            iconContainerColor = if (isGhostOn) Color(0xFFE53935) else Color(0xFF7B5CFF),
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("ghost_mode", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(GhostModeScreenDestination) }
                                        )
                                    }
                                    if (!hiderMenuHidden) {
                                        add {
                                            RivoListItem(
                                                headline = "Contacts Hider",
                                                supporting = "Hide contacts behind a secret code",
                                                leadingIcon = Icons.Outlined.Lock,
                                                iconContainerColor = Color(0xFF5E35B1),
                                                trailingIcon = Icons.Default.ChevronRight,
                                                modifier = Modifier.settingsSearchHighlight("contacts_hider", highlightedSettingKey) { highlightedSettingKey = null },
                                                onClick = { navigator.navigate(ContactsHiderScreenDestination) }
                                            )
                                        }
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "Alternate Numbers",
                                            supporting = "Save numbers in-app without syncing to device contacts",
                                            leadingIcon = Icons.Outlined.ContactPhone,
                                            iconContainerColor = Color(0xFF00897B),
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("alternate_numbers", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(com.ramcosta.composedestinations.generated.destinations.AlternateNumbersScreenDestination()) }
                                        )
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "Fake Call",
                                            supporting = "Schedule fake incoming call profiles",
                                            leadingIcon = Icons.Outlined.PhoneCallback,
                                            iconContainerColor = ColorRed,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("fake_call", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(FakeCallScreenDestination) }
                                        )
                                    }
                                    add {
                                        RivoSwitchListItem(
                                            headline = "Silence Unknown Callers",
                                            supporting = "Automatically decline calls from unknown numbers",
                                            leadingIcon = Icons.Outlined.PhoneDisabled,
                                            iconContainerColor = ColorRed,
                                            checked = silenceUnknown,
                                            modifier = Modifier.settingsSearchHighlight("silence_unknown", highlightedSettingKey) { highlightedSettingKey = null },
                                            onCheckedChange = {
                                                silenceUnknown = it
                                                prefs.setBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, it)
                                            }
                                        )
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "Blocked Numbers",
                                            supporting = if (blockedContactsList.isEmpty()) "No numbers blocked"
                                            else "${blockedContactsList.size} number(s) blocked",
                                            leadingIcon = Icons.Outlined.PersonOff,
                                            iconContainerColor = ColorBluGrey,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("blocked_numbers", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(BlockedNumbersScreenDestination()) }
                                        )
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "Global Spam Protection",
                                            supporting = if (spamEnabledQuick) {
                                                "${spamCountryQuick.name} (${spamCountryQuick.iso}) • $spamModeQuick • $spamRuleCountQuick rules"
                                            } else {
                                                "Off · Offline country rules, Wangiri & custom lists"
                                            },
                                            leadingIcon = Icons.Outlined.Shield,
                                            iconContainerColor = ColorRed,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("global_spam_protection", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(GlobalSpamProtectionScreenDestination()) }
                                        )
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "Passwords & Security",
                                            supporting = biometricsLabel,
                                            leadingIcon = Icons.Default.Security,
                                            iconContainerColor = Color(0xFF6750A4),
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier
                                                .settingsSearchHighlight("passwords_and_security", highlightedSettingKey) { highlightedSettingKey = null }
                                                .settingsSearchHighlight("authentication", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(BiometricScreenDestination()) }
                                        )
                                    }
                                }
                            )
                        } else {
                        RivoExpressiveCard {
                            RivoListItem(
                                headline = "Ghost Mode",
                                supporting = ghostSupporting,
                                leadingPainter = painterResource(R.drawable.ic_ghost),
                                iconContainerColor = if (isGhostOn) Color(0xFFE53935) else Color(0xFF7B5CFF),
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("ghost_mode", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(GhostModeScreenDestination) }
                            )
                            CardDivider()
                            AnimatedVisibility(visible = !hiderMenuHidden) {
                                Column {
                                    RivoListItem(
                                        headline = "Contacts Hider",
                                        supporting = "Hide contacts behind a secret code",
                                        leadingIcon = Icons.Outlined.Lock,
                                        iconContainerColor = Color(0xFF5E35B1),
                                        trailingIcon = Icons.Default.ChevronRight,
                                        modifier = Modifier.settingsSearchHighlight("contacts_hider", highlightedSettingKey) { highlightedSettingKey = null },
                                        onClick = { navigator.navigate(ContactsHiderScreenDestination) }
                                    )
                                    CardDivider()
                                }
                            }
                            RivoListItem(
                                headline = "Alternate Numbers",
                                supporting = "Save numbers in-app without syncing to device contacts",
                                leadingIcon = Icons.Outlined.ContactPhone,
                                iconContainerColor = Color(0xFF00897B),
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("alternate_numbers", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(com.ramcosta.composedestinations.generated.destinations.AlternateNumbersScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Fake Call",
                                supporting = "Schedule fake incoming call profiles",
                                leadingIcon = Icons.Outlined.PhoneCallback,
                                iconContainerColor = ColorRed,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("fake_call", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(FakeCallScreenDestination) }
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Silence Unknown Callers",
                                supporting = "Automatically decline calls from unknown numbers",
                                leadingIcon = Icons.Outlined.PhoneDisabled,
                                iconContainerColor = ColorRed,
                                checked = silenceUnknown,
                                modifier = Modifier.settingsSearchHighlight("silence_unknown", highlightedSettingKey) { highlightedSettingKey = null },
                                onCheckedChange = {
                                    silenceUnknown = it
                                    prefs.setBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, it)
                                }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Blocked Numbers",
                                supporting = if (blockedContactsList.isEmpty()) "No numbers blocked"
                                else "${blockedContactsList.size} number(s) blocked",
                                leadingIcon = Icons.Outlined.PersonOff,
                                iconContainerColor = ColorBluGrey,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("blocked_numbers", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(BlockedNumbersScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Global Spam Protection",
                                supporting = if (spamEnabledQuick) {
                                    "${spamCountryQuick.name} (${spamCountryQuick.iso}) • $spamModeQuick • $spamRuleCountQuick rules"
                                } else {
                                    "Off · Offline country rules, Wangiri & custom lists"
                                },
                                leadingIcon = Icons.Outlined.Shield,
                                iconContainerColor = ColorRed,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("global_spam_protection", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(GlobalSpamProtectionScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Passwords & Security",
                                supporting = biometricsLabel,
                                leadingIcon = Icons.Default.Security,
                                iconContainerColor = Color(0xFF6750A4),
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier
                                    .settingsSearchHighlight("passwords_and_security", highlightedSettingKey) { highlightedSettingKey = null }
                                    .settingsSearchHighlight("authentication", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(BiometricScreenDestination()) }
                            )
                        }
                        }
                    }
                }
            }

            // ── 5. Messages, Contacts & Notes ──────────────────────────────────
            item {
                RivoAnimatedSection(delayMs = 140L) {
                    Column {
                        SectionLabel("Messages, Contacts & Notes")
                        val aiStatesQuick = com.modiprincekr.thedialer.ai.OfflineModelManager.states.collectAsState().value
                        val aiProfileQuick = remember(prefs.settingsChanged.collectAsState().value) {
                            com.modiprincekr.thedialer.ai.OfflineModelManager.initialize(context)
                            com.modiprincekr.thedialer.ai.DeviceCapabilityDetector.detect(context)
                        }
                        val aiReadyPair = remember(aiStatesQuick) {
                            com.modiprincekr.thedialer.ai.OfflineModelManager.downloadedDownloadableCount(context)
                        }
                        val aiTierShort = when (aiProfileQuick.tier) {
                            com.modiprincekr.thedialer.ai.RamTier.FLAGSHIP_12GB -> "Flagship 12GB+"
                            com.modiprincekr.thedialer.ai.RamTier.MID_8GB -> "Mid-Range 8GB"
                            com.modiprincekr.thedialer.ai.RamTier.BUDGET_4GB -> "Budget 4GB"
                        }
                        if (isMaterialExpressiveLook) {
                            MaterialExpressiveGroupedSection(
                                rows = listOf(
                                    {
                                        RivoListItem(
                                            headline = "SMS & Messages",
                                            supporting = "SMS Appearance, chat customisation, MMS, archive & blocked SMS",
                                            leadingIcon = Icons.Outlined.Sms,
                                            iconContainerColor = ColorPurple,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("sms_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(SmsSettingsScreenDestination()) }
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "Contacts",
                                            supporting = "Accounts to display, contacts list & alphabet scrollbar",
                                            leadingIcon = Icons.Outlined.Contacts,
                                            iconContainerColor = ColorTeal,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("contacts_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(ContactsSettingsScreenDestination()) }
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "Contact Info",
                                            supporting = "Hide duplicates, info elements, PFP size & custom header",
                                            leadingIcon = Icons.Outlined.Person,
                                            iconContainerColor = ColorBlue,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("contact_info_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(ContactInfoSettingsScreenDestination()) }
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "Favourites",
                                            supporting = "List/Grid layout, Recents bar startup state & auto-scroll",
                                            leadingIcon = Icons.Outlined.Star,
                                            iconContainerColor = ColorRed,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("favourites_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(FavouritesSettingsScreenDestination()) }
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "Notes",
                                            supporting = "Notes integration toggle & Notes swipe actions",
                                            leadingIcon = Icons.Outlined.Description,
                                            iconContainerColor = ColorOrange,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("notes_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(NotesSettingsScreenDestination()) }
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "Oie Ai Assistant",
                                            supporting = "RAM-adaptive Hinglish/English on-device assistant, orb toggle & custom .gguf models",
                                            leadingIcon = Icons.Outlined.AutoAwesome,
                                            iconContainerColor = Color(0xFF2B32FF),
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("oie_ai_hub", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(OieAiHubScreenDestination()) }
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "Offline AI & Models",
                                            supporting = "$aiTierShort • ${aiReadyPair.first}/${aiReadyPair.second} models downloaded",
                                            leadingIcon = Icons.Outlined.Memory,
                                            iconContainerColor = Color(0xFF6750A4),
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("offline_ai_models", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(OfflineAiSettingsScreenDestination()) }
                                        )
                                    }
                                )
                            )
                        } else {
                        RivoExpressiveCard {
                            RivoListItem(
                                headline = "SMS & Messages",
                                supporting = "SMS Appearance, chat customisation, MMS, archive & blocked SMS",
                                leadingIcon = Icons.Outlined.Sms,
                                iconContainerColor = ColorPurple,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("sms_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(SmsSettingsScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Contacts",
                                supporting = "Accounts to display, contacts list & alphabet scrollbar",
                                leadingIcon = Icons.Outlined.Contacts,
                                iconContainerColor = ColorTeal,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("contacts_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(ContactsSettingsScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Contact Info",
                                supporting = "Hide duplicates, info elements, PFP size & custom header",
                                leadingIcon = Icons.Outlined.Person,
                                iconContainerColor = ColorBlue,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("contact_info_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(ContactInfoSettingsScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Favourites",
                                supporting = "List/Grid layout, Recents bar startup state & auto-scroll",
                                leadingIcon = Icons.Outlined.Star,
                                iconContainerColor = ColorRed,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("favourites_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(FavouritesSettingsScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Notes",
                                supporting = "Notes integration toggle & Notes swipe actions",
                                leadingIcon = Icons.Outlined.Description,
                                iconContainerColor = ColorOrange,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("notes_settings_link", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(NotesSettingsScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Oie Ai Assistant",
                                supporting = "RAM-adaptive Hinglish/English on-device assistant, orb toggle & custom .gguf models",
                                leadingIcon = Icons.Outlined.AutoAwesome,
                                iconContainerColor = Color(0xFF2B32FF),
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("oie_ai_hub", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(OieAiHubScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Offline AI & Models",
                                supporting = "$aiTierShort • ${aiReadyPair.first}/${aiReadyPair.second} models downloaded",
                                leadingIcon = Icons.Outlined.Memory,
                                iconContainerColor = Color(0xFF6750A4),
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("offline_ai_models", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(OfflineAiSettingsScreenDestination()) }
                            )
                        }
                        }
                    }
                }
            }

            // ── 6. Sounds, Haptics & Alerts ────────────────────────────────────
            item {
                RivoAnimatedSection(delayMs = 175L) {
                    Column {
                        SectionLabel("Sounds, Haptics & Alerts")
                        val ringSupporting = when {
                            !ringHapticEnabled -> "Off"
                            isRingAuto -> "On · Auto"
                            hasCustomSeq -> "On · Custom"
                            else -> "On · ${ringPattern.lowercase().replaceFirstChar { it.uppercase() }.replace("_", " ")}"
                        }
                        if (isMaterialExpressiveLook) {
                            MaterialExpressiveGroupedSection(
                                rows = listOf(
                                    {
                                        RivoListItem(
                                            headline = "Sounds & Vibration",
                                            supporting = "Ringtones, DTMF & dialpad tones, and DND access",
                                            leadingIcon = Icons.Outlined.VolumeUp,
                                            iconContainerColor = ColorBlue,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("sound_vibration_link", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(SoundVibrationScreenDestination()) }
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "Tap Haptics",
                                            supporting = if (tapHapticsEnabled) "On · ${hapticsStrength.replaceFirstChar { it.uppercase() }}" else "Off",
                                            leadingIcon = Icons.Outlined.Vibration,
                                            iconContainerColor = ColorPurple,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("tap_haptics", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { showHapticsDialog = true }
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "Ring Haptic",
                                            supporting = ringSupporting,
                                            leadingIcon = Icons.Rounded.RingVolume,
                                            iconContainerColor = ColorPurple,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("ring_haptic", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = {
                                                navigator.navigate(com.ramcosta.composedestinations.generated.destinations.RingHapticScreenDestination)
                                            }
                                        )
                                    },
                                    {
                                        RivoCollapsibleSwitchItem(
                                            headline = "Scroll Haptics",
                                            supporting = "Vibrate on scroll gestures across the app",
                                            leadingIcon = Icons.Outlined.SwipeVertical,
                                            iconContainerColor = ColorIndigo,
                                            checked = scrollHapticsEnabled,
                                            modifier = Modifier.settingsSearchHighlight("scroll_haptics", highlightedSettingKey) { highlightedSettingKey = null },
                                            onCheckedChange = {
                                                scrollHapticsEnabled = it
                                                prefs.setBoolean(PreferenceManager.KEY_SCROLL_HAPTICS, it)
                                            },
                                            subContent = if (scrollHapticsEnabled) {
                                                {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        val cmLabel = "1 per %.1f cm".format(scrollCmPerHaptic)
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                text = "Haptic Interval",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            Surface(
                                                                shape = RoundedCornerShape(50),
                                                                color = MaterialTheme.colorScheme.primaryContainer
                                                            ) {
                                                                Text(
                                                                    text = cmLabel,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                                )
                                                            }
                                                        }
                                                        Slider(
                                                            value = scrollCmPerHaptic,
                                                            onValueChange = { v ->
                                                                val snapped = (v * 10f).roundToInt() / 10f
                                                                scrollCmPerHaptic = snapped
                                                                prefs.setFloat(PreferenceManager.KEY_SCROLL_CM_PER_HAPTIC, snapped)
                                                            },
                                                            valueRange = 0.5f..5.0f,
                                                            steps = 44,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )

                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                text = "Haptic Strength",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            Surface(
                                                                shape = RoundedCornerShape(50),
                                                                color = MaterialTheme.colorScheme.primaryContainer
                                                            ) {
                                                                Text(
                                                                    text = scrollHapticStrength.toString(),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                                )
                                                            }
                                                        }
                                                        Slider(
                                                            value = scrollHapticStrength.toFloat(),
                                                            onValueChange = { v ->
                                                                val snapped = v.roundToInt().coerceIn(1, 255)
                                                                scrollHapticStrength = snapped
                                                                prefs.setInt(PreferenceManager.KEY_SCROLL_HAPTIC_STRENGTH, snapped)
                                                            },
                                                            valueRange = 1f..255f,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    }
                                                }
                                            } else null
                                        )
                                    },
                                    {
                                        RivoListItem(
                                            headline = "Notifications",
                                            supporting = "Missed Call, PC Connect, Call Recording & Automation alerts",
                                            leadingIcon = Icons.Outlined.Notifications,
                                            iconContainerColor = ColorOrange,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("notifications", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(NotificationsSettingsScreenDestination()) }
                                        )
                                    }
                                )
                            )
                        } else {
                        RivoExpressiveCard {
                            RivoListItem(
                                headline = "Sounds & Vibration",
                                supporting = "Ringtones, DTMF & dialpad tones, and DND access",
                                leadingIcon = Icons.Outlined.VolumeUp,
                                iconContainerColor = ColorBlue,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("sound_vibration_link", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(SoundVibrationScreenDestination()) }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Tap Haptics",
                                supporting = if (tapHapticsEnabled) "On · ${hapticsStrength.replaceFirstChar { it.uppercase() }}" else "Off",
                                leadingIcon = Icons.Outlined.Vibration,
                                iconContainerColor = ColorPurple,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("tap_haptics", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { showHapticsDialog = true }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Ring Haptic",
                                supporting = ringSupporting,
                                leadingIcon = Icons.Rounded.RingVolume,
                                iconContainerColor = ColorPurple,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("ring_haptic", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = {
                                    navigator.navigate(com.ramcosta.composedestinations.generated.destinations.RingHapticScreenDestination)
                                }
                            )
                            CardDivider()
                            RivoCollapsibleSwitchItem(
                                headline = "Scroll Haptics",
                                supporting = "Vibrate on scroll gestures across the app",
                                leadingIcon = Icons.Outlined.SwipeVertical,
                                iconContainerColor = ColorIndigo,
                                checked = scrollHapticsEnabled,
                                modifier = Modifier.settingsSearchHighlight("scroll_haptics", highlightedSettingKey) { highlightedSettingKey = null },
                                onCheckedChange = {
                                    scrollHapticsEnabled = it
                                    prefs.setBoolean(PreferenceManager.KEY_SCROLL_HAPTICS, it)
                                },
                                subContent = if (scrollHapticsEnabled) {
                                    {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            // ── Slider: Haptic Interval ──
                                            val cmLabel = "1 per %.1f cm".format(scrollCmPerHaptic)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Haptic Interval",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = cmLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Slider(
                                                value = scrollCmPerHaptic,
                                                onValueChange = { v ->
                                                    val snapped = (v * 10f).roundToInt() / 10f
                                                    scrollCmPerHaptic = snapped
                                                    prefs.setFloat(PreferenceManager.KEY_SCROLL_CM_PER_HAPTIC, snapped)
                                                },
                                                valueRange = 0.5f..5.0f,
                                                steps = 44,
                                                modifier = Modifier.fillMaxWidth()
                                            )

                                            // ── Slider: Haptic Strength ──
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Haptic Strength",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = scrollHapticStrength.toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Slider(
                                                value = scrollHapticStrength.toFloat(),
                                                onValueChange = { v ->
                                                    val snapped = v.roundToInt().coerceIn(1, 255)
                                                    scrollHapticStrength = snapped
                                                    prefs.setInt(PreferenceManager.KEY_SCROLL_HAPTIC_STRENGTH, snapped)
                                                },
                                                valueRange = 1f..255f,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                } else null
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Notifications",
                                supporting = "Missed Call, PC Connect, Call Recording & Automation alerts",
                                leadingIcon = Icons.Outlined.Notifications,
                                iconContainerColor = ColorOrange,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("notifications", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(NotificationsSettingsScreenDestination()) }
                            )
                        }
                        }
                    }
                }
            }

            // ── 7. Connected Tools, Backup & App ───────────────────────────────
            item {
                val currentLangCode = prefs.getAppLanguage()
                val currentLang = com.modiprincekr.thedialer.controller.util.AppLanguageManager.getLanguageByCode(currentLangCode)
                val langSupporting = if (currentLang.code == PreferenceManager.LANGUAGE_SYSTEM || currentLang.code == PreferenceManager.LANGUAGE_ENGLISH) {
                    currentLang.nativeTitle
                } else {
                    "${currentLang.nativeTitle} (${currentLang.title})"
                }
                RivoAnimatedSection(delayMs = 210L) {
                    Column {
                        SectionLabel("Connected Tools, Backup & App")
                        if (isMaterialExpressiveLook) {
                            Box(modifier = Modifier.postUpdateCategoryGlow("cat_connected", cornerRadiusDp = 24f)) {
                                MaterialExpressiveGroupedSection(
                                rows = buildList {
                                    add {
                                        RivoListItem(
                                            headline = "PC Connect",
                                            supporting = "Bluetooth sync with The Dialer PC",
                                            leadingIcon = Icons.Outlined.Devices,
                                            iconContainerColor = Color(0xFF1E88E5),
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("pc_connect", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(com.ramcosta.composedestinations.generated.destinations.PcConnectScreenDestination()) }
                                        )
                                    }
                                    if (AppFeatures.isNetworkSwitchAvailable) {
                                        add {
                                            RivoListItem(
                                                headline = "4G/5G Switcher",
                                                supporting = "Quickly switch preferred network mode",
                                                leadingIcon = Icons.Outlined.SignalCellularAlt,
                                                iconContainerColor = Color(0xFF00897B),
                                                trailingIcon = Icons.Default.ChevronRight,
                                                modifier = Modifier.settingsSearchHighlight("network_switcher", highlightedSettingKey) { highlightedSettingKey = null },
                                                onClick = { AppFeatures.openNetworkSwitch(context) }
                                            )
                                        }
                                    }
                                    if (AppFeatures.isVolumeDndAvailable) {
                                        add {
                                            RivoListItem(
                                                headline = "Volume DND",
                                                supporting = "Toggle Do Not Disturb via volume button sequence",
                                                leadingIcon = Icons.Outlined.DoNotDisturbOn,
                                                iconContainerColor = Color(0xFF7C4DFF),
                                                trailingIcon = Icons.Default.ChevronRight,
                                                modifier = Modifier.settingsSearchHighlight("volume_dnd", highlightedSettingKey) { highlightedSettingKey = null },
                                                onClick = { navigator.navigate(VolumeDndScreenDestination()) }
                                            )
                                        }
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "Backup & Restore",
                                            supporting = "Manual and auto backup of settings, calling cards & data",
                                            leadingIcon = Icons.Default.Backup,
                                            iconContainerColor = ColorGreen,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier
                                                .settingsSearchHighlight("backup_and_restore", highlightedSettingKey) { highlightedSettingKey = null }
                                                .settingsSearchHighlight("create_backup", highlightedSettingKey) { highlightedSettingKey = null }
                                                .settingsSearchHighlight("restore_backup", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = {
                                                navigator.navigate(BackupSettingsScreenDestination(initialTab = 0))
                                            }
                                        )
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "Languages",
                                            supporting = langSupporting,
                                            leadingIcon = Icons.Default.Translate,
                                            iconContainerColor = ColorTeal,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("app_language", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(LanguageSettingsScreenDestination()) }
                                        )
                                    }
                                    if (AppFeatures.isUpdaterAvailable) {
                                        add {
                                            RivoListItem(
                                                headline = "Check For Updates",
                                                supporting = "Current version: v$APP_VERSION",
                                                leadingIcon = Icons.Default.SystemUpdate,
                                                iconContainerColor = ColorAmber,
                                                trailingIcon = Icons.Default.ChevronRight,
                                                modifier = Modifier.settingsSearchHighlight("check_for_updates", highlightedSettingKey) { highlightedSettingKey = null },
                                                onClick = {
                                                    navigator.navigate(com.ramcosta.composedestinations.generated.destinations.UpdatesScreenDestination)
                                                }
                                            )
                                        }
                                    }
                                    add {
                                        RivoListItem(
                                            headline = "About The Dialer",
                                            supporting = "Version $APP_VERSION · Developer info",
                                            leadingIcon = Icons.Outlined.Info,
                                            iconContainerColor = ColorBluGrey,
                                            trailingIcon = Icons.Default.ChevronRight,
                                            modifier = Modifier.settingsSearchHighlight("about_app", highlightedSettingKey) { highlightedSettingKey = null },
                                            onClick = { navigator.navigate(AboutAppScreenDestination()) }
                                        )
                                    }
                                }
                            )
                            }
                        } else {
                        RivoExpressiveCard(modifier = Modifier.postUpdateCategoryGlow("cat_connected")) {
                            RivoListItem(
                                headline = "PC Connect",
                                supporting = "Bluetooth sync with The Dialer PC",
                                leadingIcon = Icons.Outlined.Devices,
                                iconContainerColor = Color(0xFF1E88E5),
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("pc_connect", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(com.ramcosta.composedestinations.generated.destinations.PcConnectScreenDestination()) }
                            )
                            if (AppFeatures.isNetworkSwitchAvailable) {
                                CardDivider()
                                RivoListItem(
                                    headline = "4G/5G Switcher",
                                    supporting = "Quickly switch preferred network mode",
                                    leadingIcon = Icons.Outlined.SignalCellularAlt,
                                    iconContainerColor = Color(0xFF00897B),
                                    trailingIcon = Icons.Default.ChevronRight,
                                    modifier = Modifier.settingsSearchHighlight("network_switcher", highlightedSettingKey) { highlightedSettingKey = null },
                                    onClick = { AppFeatures.openNetworkSwitch(context) }
                                )
                            }
                            if (AppFeatures.isVolumeDndAvailable) {
                                CardDivider()
                                RivoListItem(
                                    headline = "Volume DND",
                                    supporting = "Toggle Do Not Disturb via volume button sequence",
                                    leadingIcon = Icons.Outlined.DoNotDisturbOn,
                                    iconContainerColor = Color(0xFF7C4DFF),
                                    trailingIcon = Icons.Default.ChevronRight,
                                    modifier = Modifier.settingsSearchHighlight("volume_dnd", highlightedSettingKey) { highlightedSettingKey = null },
                                    onClick = { navigator.navigate(VolumeDndScreenDestination()) }
                                )
                            }
                            CardDivider()
                            RivoListItem(
                                headline = "Backup & Restore",
                                supporting = "Manual and auto backup of settings, calling cards & data",
                                leadingIcon = Icons.Default.Backup,
                                iconContainerColor = ColorGreen,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier
                                    .settingsSearchHighlight("backup_and_restore", highlightedSettingKey) { highlightedSettingKey = null }
                                    .settingsSearchHighlight("create_backup", highlightedSettingKey) { highlightedSettingKey = null }
                                    .settingsSearchHighlight("restore_backup", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = {
                                    navigator.navigate(BackupSettingsScreenDestination(initialTab = 0))
                                }
                            )
                            CardDivider()
                            RivoListItem(
                                headline = "Languages",
                                supporting = langSupporting,
                                leadingIcon = Icons.Default.Translate,
                                iconContainerColor = ColorTeal,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("app_language", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(LanguageSettingsScreenDestination()) }
                            )
                            if (AppFeatures.isUpdaterAvailable) {
                                CardDivider()
                                RivoListItem(
                                    headline = "Check For Updates",
                                    supporting = "Current version: v$APP_VERSION",
                                    leadingIcon = Icons.Default.SystemUpdate,
                                    iconContainerColor = ColorAmber,
                                    trailingIcon = Icons.Default.ChevronRight,
                                    modifier = Modifier.settingsSearchHighlight("check_for_updates", highlightedSettingKey) { highlightedSettingKey = null },
                                    onClick = {
                                        navigator.navigate(com.ramcosta.composedestinations.generated.destinations.UpdatesScreenDestination)
                                    }
                                )
                            }
                            CardDivider()
                            RivoListItem(
                                headline = "About The Dialer",
                                supporting = "Version $APP_VERSION · Developer info",
                                leadingIcon = Icons.Outlined.Info,
                                iconContainerColor = ColorBluGrey,
                                trailingIcon = Icons.Default.ChevronRight,
                                modifier = Modifier.settingsSearchHighlight("about_app", highlightedSettingKey) { highlightedSettingKey = null },
                                onClick = { navigator.navigate(AboutAppScreenDestination()) }
                            )
                        }
                        }
                    }
                }
            }


            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
        }
    }
    }
}

private sealed class BackupDialogState {
    object Idle : BackupDialogState()
    object Creating : BackupDialogState()
    object Restoring : BackupDialogState()
    data class BackupSuccess(val path: String) : BackupDialogState()
    object RestoreSuccess : BackupDialogState()
    data class Error(val message: String) : BackupDialogState()
}

@Composable
internal fun SectionLabel(text: String) {
    Text(
        com.modiprincekr.thedialer.controller.util.tr(text),
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
        color = rivoHeadingColor()
    )
}

@Composable
internal fun CardDivider() {
    val isOxygenOs = LocalAppLook.current == AppLook.OXYGEN_OS
    val isOxygenDark = oxygenOsIsDark()
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = if (isOxygenOs) 1.dp else 1.dp,
        color = if (isOxygenOs) OxygenOsColors.dividerColor(isOxygenDark)
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

/**
 * Corner shape for a row inside a visually-grouped "card" of lazily rendered settings-search
 * results — rounded only on the outer edge of the first/last row in the group so consecutive
 * rows still read as one continuous card, just like [RivoExpressiveCard], while each row is its
 * own LazyColumn item (see the settings-search results in [SettingsScreen]).
 */
private fun groupedRowShape(index: Int, count: Int, corner: androidx.compose.ui.unit.Dp = 28.dp): androidx.compose.ui.graphics.Shape {
    val top = if (index == 0) corner else 0.dp
    val bottom = if (index == count - 1) corner else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
private fun CreateBackupDialog(
    onDismiss: () -> Unit,
    onShare: (backupSettings: Boolean, backupCallingCards: Boolean, backupNotes: Boolean, backupContactGroups: Boolean, backupRecordings: Boolean, backupContacts: Boolean, backupCallLogs: Boolean, backupSms: Boolean) -> Unit,
    onSave: (backupSettings: Boolean, backupCallingCards: Boolean, backupNotes: Boolean, backupContactGroups: Boolean, backupRecordings: Boolean, backupContacts: Boolean, backupCallLogs: Boolean, backupSms: Boolean) -> Unit
) {
    var backupSettings by remember { mutableStateOf(true) }
    var backupCallingCards by remember { mutableStateOf(true) }
    var backupNotes by remember { mutableStateOf(true) }
    var backupContactGroups by remember { mutableStateOf(false) }
    var backupRecordings by remember { mutableStateOf(true) }
    var backupContacts by remember { mutableStateOf(false) }
    var backupCallLogs by remember { mutableStateOf(false) }
    var backupSms by remember { mutableStateOf(false) }

    val hasAnySelected = backupSettings || backupCallingCards || backupNotes || backupContactGroups || backupRecordings || backupContacts || backupCallLogs || backupSms
    val maxContainerHeight = (LocalConfiguration.current.screenHeightDp * 0.45f).dp

    val prefs = koinInject<PreferenceManager>()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        com.modiprincekr.thedialer.view.theme.ProvideScaledDensity(prefs = prefs) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Backup,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Create Backup",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Select items to include in your backup",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxContainerHeight)
                            .verticalScroll(rememberScrollState())
                    ) {
                        RivoExpressiveCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            RivoSwitchListItem(
                                headline = "Backup settings",
                                supporting = "All app preferences, widgets, Call Recorder & Network Switcher settings",
                                leadingIcon = Icons.Outlined.Settings,
                                iconContainerColor = Color(0xFF4CAF50),
                                checked = backupSettings,
                                onCheckedChange = { backupSettings = it }
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Backup calling cards",
                                supporting = "Saved calling cards, contact backgrounds, caller UI & PFP customization",
                                leadingIcon = Icons.Outlined.ContactPhone,
                                iconContainerColor = Color(0xFF2196F3),
                                checked = backupCallingCards,
                                onCheckedChange = { backupCallingCards = it }
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Backup notes",
                                supporting = "Contact notes and general standalone notes",
                                leadingIcon = Icons.Outlined.Notes,
                                iconContainerColor = Color(0xFF9C27B0),
                                checked = backupNotes,
                                onCheckedChange = { backupNotes = it }
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Backup contact groups",
                                supporting = "Custom contact groups and shown contact references",
                                leadingIcon = Icons.Outlined.Groups,
                                iconContainerColor = Color(0xFF3F51B5),
                                checked = backupContactGroups,
                                onCheckedChange = { backupContactGroups = it }
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Backup call recordings",
                                supporting = "Audio recordings, favourites and recording notes",
                                leadingIcon = Icons.Outlined.Mic,
                                iconContainerColor = Color(0xFFE53935),
                                checked = backupRecordings,
                                onCheckedChange = { backupRecordings = it }
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Backup contacts",
                                supporting = "Device & local contacts list and details",
                                leadingIcon = Icons.Outlined.Contacts,
                                iconContainerColor = Color(0xFFFF9800),
                                checked = backupContacts,
                                onCheckedChange = { backupContacts = it }
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Backup call logs",
                                supporting = "Device call history and logs",
                                leadingIcon = Icons.Outlined.History,
                                iconContainerColor = Color(0xFF009688),
                                checked = backupCallLogs,
                                onCheckedChange = { backupCallLogs = it }
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Backup SMS",
                                supporting = "Device SMS messages and chats",
                                leadingIcon = Icons.Outlined.Chat,
                                iconContainerColor = Color(0xFF0288D1),
                                checked = backupSms,
                                onCheckedChange = { backupSms = it }
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onShare(backupSettings, backupCallingCards, backupNotes, backupContactGroups, backupRecordings, backupContacts, backupCallLogs, backupSms) },
                            enabled = hasAnySelected,
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }

                        Button(
                            onClick = { onSave(backupSettings, backupCallingCards, backupNotes, backupContactGroups, backupRecordings, backupContacts, backupCallLogs, backupSms) },
                            enabled = hasAnySelected,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    TextButton(
                        onClick = onDismiss
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun RestoreBackupDialog(
    contents: BackupManager.BackupContents,
    onDismiss: () -> Unit,
    onRestore: (restoreSettings: Boolean, restoreCallingCards: Boolean, restoreNotes: Boolean, restoreContactGroups: Boolean, restoreRecordings: Boolean, restoreContacts: Boolean, restoreCallLogs: Boolean, restoreSms: Boolean) -> Unit
) {
    var restoreSettings by remember { mutableStateOf(contents.hasSettings) }
    var restoreCallingCards by remember { mutableStateOf(contents.hasCallingCards) }
    var restoreNotes by remember { mutableStateOf(contents.hasNotes) }
    var restoreContactGroups by remember { mutableStateOf(contents.hasContactGroups) }
    var restoreRecordings by remember { mutableStateOf(contents.hasRecordings) }
    var restoreContacts by remember { mutableStateOf(contents.hasContacts) }
    var restoreCallLogs by remember { mutableStateOf(contents.hasCallLogs) }
    var restoreSms by remember { mutableStateOf(contents.hasSms) }

    val hasAnySelected = (restoreSettings && contents.hasSettings) ||
            (restoreCallingCards && contents.hasCallingCards) ||
            (restoreNotes && contents.hasNotes) ||
            (restoreContactGroups && contents.hasContactGroups) ||
            (restoreRecordings && contents.hasRecordings) ||
            (restoreContacts && contents.hasContacts) ||
            (restoreCallLogs && contents.hasCallLogs) ||
            (restoreSms && contents.hasSms)

    val maxContainerHeight = (LocalConfiguration.current.screenHeightDp * 0.45f).dp

    val prefs = koinInject<PreferenceManager>()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        com.modiprincekr.thedialer.view.theme.ProvideScaledDensity(prefs = prefs) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Restore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Restore Backup",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Select items to restore from this backup",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxContainerHeight)
                            .verticalScroll(rememberScrollState())
                    ) {
                        RivoExpressiveCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            RivoSwitchListItem(
                                headline = "Restore settings",
                                supporting = if (contents.hasSettings) "All app preferences, widgets, Call Recorder & Network Switcher settings" else "Not present in this backup",
                                leadingIcon = Icons.Outlined.Settings,
                                iconContainerColor = Color(0xFF4CAF50),
                                checked = restoreSettings,
                                onCheckedChange = { restoreSettings = it },
                                enabled = contents.hasSettings
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Restore calling cards",
                                supporting = if (contents.hasCallingCards) "Saved calling cards, contact backgrounds, caller UI & PFP customization" else "Not present in this backup",
                                leadingIcon = Icons.Outlined.ContactPhone,
                                iconContainerColor = Color(0xFF2196F3),
                                checked = restoreCallingCards,
                                onCheckedChange = { restoreCallingCards = it },
                                enabled = contents.hasCallingCards
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Restore notes",
                                supporting = if (contents.hasNotes) "Contact notes and general standalone notes" else "Not present in this backup",
                                leadingIcon = Icons.Outlined.Notes,
                                iconContainerColor = Color(0xFF9C27B0),
                                checked = restoreNotes,
                                onCheckedChange = { restoreNotes = it },
                                enabled = contents.hasNotes
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Restore contact groups",
                                supporting = if (contents.hasContactGroups) "Custom contact groups and shown contact references" else "Not present in this backup",
                                leadingIcon = Icons.Outlined.Groups,
                                iconContainerColor = Color(0xFF3F51B5),
                                checked = restoreContactGroups,
                                onCheckedChange = { restoreContactGroups = it },
                                enabled = contents.hasContactGroups
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Restore call recordings",
                                supporting = if (contents.hasRecordings) "Audio recordings, favourites and recording notes" else "Not present in this backup",
                                leadingIcon = Icons.Outlined.Mic,
                                iconContainerColor = Color(0xFFE53935),
                                checked = restoreRecordings,
                                onCheckedChange = { restoreRecordings = it },
                                enabled = contents.hasRecordings
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Restore contacts",
                                supporting = if (contents.hasContacts) "Device & local contacts list and details" else "Not present in this backup",
                                leadingIcon = Icons.Outlined.Contacts,
                                iconContainerColor = Color(0xFFFF9800),
                                checked = restoreContacts,
                                onCheckedChange = { restoreContacts = it },
                                enabled = contents.hasContacts
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Restore call logs",
                                supporting = if (contents.hasCallLogs) "Device call history and logs" else "Not present in this backup",
                                leadingIcon = Icons.Outlined.History,
                                iconContainerColor = Color(0xFF009688),
                                checked = restoreCallLogs,
                                onCheckedChange = { restoreCallLogs = it },
                                enabled = contents.hasCallLogs
                            )
                            CardDivider()
                            RivoSwitchListItem(
                                headline = "Restore SMS",
                                supporting = if (contents.hasSms) "Device SMS messages and chats" else "Not present in this backup",
                                leadingIcon = Icons.Outlined.Chat,
                                iconContainerColor = Color(0xFF0288D1),
                                checked = restoreSms,
                                onCheckedChange = { restoreSms = it },
                                enabled = contents.hasSms
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onRestore(
                                    restoreSettings,
                                    restoreCallingCards,
                                    restoreNotes,
                                    restoreContactGroups,
                                    restoreRecordings,
                                    restoreContacts,
                                    restoreCallLogs,
                                    restoreSms
                                )
                            },
                            enabled = hasAnySelected,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    TextButton(
                        onClick = onDismiss
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
