package com.modiprincekr.thedialer.view.screen.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.SmsViewModel
import com.modiprincekr.thedialer.controller.util.BlockedNumbersManager
import com.modiprincekr.thedialer.controller.util.DefaultSmsManager
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoListItem
import com.modiprincekr.thedialer.view.components.RivoSectionHeader
import com.modiprincekr.thedialer.view.components.RivoSwitchListItem
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.components.settingsSearchHighlight
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.BlockedSmsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsAppearanceSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsArchiveListScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsArchiveSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsChatCustomizationScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsSendingReceivingSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsTrashListScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinActivityViewModel

private val ColorBlue   = Color(0xFF2196F3)
private val ColorGreen  = Color(0xFF4CAF50)
private val ColorPurple = Color(0xFF9C27B0)
private val ColorTeal   = Color(0xFF009688)
private val ColorRed    = Color(0xFFE53935)

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun SmsSettingsScreen(navigator: DestinationsNavigator, highlightKey: String? = null) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val smsVM: SmsViewModel = koinActivityViewModel()
    val settingsVer by prefs.settingsChanged.collectAsState()
    var highlightedKey by remember { mutableStateOf(highlightKey) }

    var isDefaultSms by remember { mutableStateOf(DefaultSmsManager.isDefaultSms(context)) }
    val defaultSmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultSms = DefaultSmsManager.isDefaultSms(context)
        smsVM.refreshConversations()
    }

    val smsEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SMS_ENABLED, false)
    }
    val swipeRightAction = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_SMS_SWIPE_RIGHT_ACTION, "none") ?: "none"
    }
    val swipeLeftAction = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_SMS_SWIPE_LEFT_ACTION, "none") ?: "none"
    }
    val moveToTrash = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SMS_MOVE_TO_TRASH, true)
    }
    val autoDeleteOtpRule = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_SMS_AUTO_DELETE_OTP, "off") ?: "off"
    }
    val autoDeletePromoRule = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_SMS_AUTO_DELETE_PROMO, "off") ?: "off"
    }
    val showSmartActionCards = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SMS_SHOW_ACTION_CARDS, true)
    }
    var showAutoDeleteOtpDialog by remember { mutableStateOf(false) }
    var showAutoDeletePromoDialog by remember { mutableStateOf(false) }
    var isRunningCleanup by remember { mutableStateOf(false) }
    val settingsScope = rememberCoroutineScope()
    var blockedCount by remember { mutableStateOf(BlockedNumbersManager.getBlockedList(prefs).size) }
    LaunchedEffect(settingsVer) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val list = BlockedNumbersManager.getBlockedList(context, prefs)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                blockedCount = list.size
            }
        }
    }

    var showSwipeRightDialog by remember { mutableStateOf(false) }
    var showSwipeLeftDialog by remember { mutableStateOf(false) }

    com.modiprincekr.thedialer.view.theme.ExpandingScreenContainer(onClose = { navigator.navigateUp() }) { closeWithAnimation ->
        com.modiprincekr.thedialer.view.components.RivoSettingsScaffold(
            modifier = Modifier.settingsMotionBlur(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                SettingsPillTopAppBar(
                    title = "SMS & Messages Settings",
                    onBackClick = { closeWithAnimation() }
                )
            },
            containerColor = MaterialTheme.colorScheme.surface
        ) { paddingValues ->
            val navBarBottom = maxOf(
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                paddingValues.calculateBottomPadding()
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = paddingValues.calculateTopPadding() + 16.dp,
                    end = 16.dp,
                    bottom = 16.dp + navBarBottom
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Master Enable SMS Toggle Card
                item {
                    RivoAnimatedSection(delayMs = 0L) {
                        RivoExpressiveCard {
                            RivoSwitchListItem(
                                headline = "Enable SMS",
                                supporting = if (smsEnabled) "SMS and messaging features are active" else "Turn on to send and receive text messages",
                                leadingIcon = Icons.Outlined.Sms,
                                checked = smsEnabled,
                                onCheckedChange = { isChecked ->
                                    prefs.setBoolean(PreferenceManager.KEY_SMS_ENABLED, isChecked)
                                    if (isChecked) {
                                        smsVM.refreshConversations()
                                    } else {
                                        smsVM.clearConversations()
                                    }
                                }
                            )
                        }
                    }
                }

                // Default App Status Card (only shown when The Dialer is not default)
                if (!isDefaultSms) {
                    item {
                        RivoAnimatedSection(delayMs = 0L) {
                            RivoExpressiveCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Not Default SMS App",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Tap to set as default to send, receive, and delete messages",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { DefaultSmsManager.requestDefaultSms(defaultSmsLauncher, context) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Set Default")
                                    }
                                }
                            }
                        }
                    }
                }

                // Appearance & Chat customisation Section
                item {
                    RivoAnimatedSection(delayMs = 40L) {
                        Column {
                            RivoSectionHeader("SMS Appearance")
                            RivoExpressiveCard {
                                Column {
                                    RivoListItem(
                                        headline = "SMS Appearance",
                                        supporting = "Categories, SIM badge in chat, unread on top, avatars, Floating SMS & app drawer icon",
                                        leadingIcon = Icons.Outlined.Palette,
                                        iconContainerColor = ColorPurple,
                                        trailingIcon = Icons.Default.ChevronRight,
                                        modifier = Modifier.settingsSearchHighlight("sms_appearance", highlightedKey) { highlightedKey = null },
                                        onClick = {
                                            navigator.navigate(SmsAppearanceSettingsScreenDestination())
                                        }
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    RivoListItem(
                                        headline = "Chat customisation",
                                        supporting = "Background, bubble colors, text size & text animation",
                                        leadingIcon = Icons.Outlined.Wallpaper,
                                        iconContainerColor = ColorTeal,
                                        trailingIcon = Icons.Default.ChevronRight,
                                        modifier = Modifier.settingsSearchHighlight("sms_chat_customization", highlightedKey) { highlightedKey = null },
                                        onClick = {
                                            navigator.navigate(SmsChatCustomizationScreenDestination())
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Sending & Receiving Section
                item {
                    RivoAnimatedSection(delayMs = 80L) {
                        Column {
                            RivoSectionHeader("Sending & Receiving")
                            RivoExpressiveCard {
                                RivoListItem(
                                    headline = "Sending and receiving",
                                    supporting = "Delivery reports, delayed sending, signature, MMS, and filters",
                                    leadingIcon = Icons.Outlined.Send,
                                    iconContainerColor = ColorBlue,
                                    trailingIcon = Icons.Default.ChevronRight,
                                    onClick = {
                                        navigator.navigate(SmsSendingReceivingSettingsScreenDestination())
                                    }
                                )
                            }
                        }
                    }
                }

                // Gestures & Swipe Actions Section
                item {
                    RivoAnimatedSection(delayMs = 120L) {
                        Column {
                            RivoSectionHeader("Swipe Actions")
                            RivoExpressiveCard {
                                Column {
                                    RivoListItem(
                                        headline = "Swipe right action",
                                        supporting = when (swipeRightAction) {
                                            "call" -> "Direct Call"
                                            "read" -> "Mark as Read / Unread"
                                            "delete" -> "Delete Conversation"
                                            else -> "None"
                                        },
                                        leadingIcon = Icons.Outlined.SwipeRight,
                                        iconContainerColor = ColorGreen,
                                        trailingIcon = Icons.Default.ChevronRight,
                                        onClick = { showSwipeRightDialog = true }
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    RivoListItem(
                                        headline = "Swipe left action",
                                        supporting = when (swipeLeftAction) {
                                            "call" -> "Direct Call"
                                            "delete" -> "Delete Conversation"
                                            "read" -> "Mark as Read / Unread"
                                            else -> "None"
                                        },
                                        leadingIcon = Icons.Outlined.SwipeLeft,
                                        iconContainerColor = ColorRed,
                                        trailingIcon = Icons.Default.ChevronRight,
                                        onClick = { showSwipeLeftDialog = true }
                                    )
                                }
                            }
                        }
                    }
                }

                // Blocked SMS Section
                item {
                    RivoAnimatedSection(delayMs = 140L) {
                        Column {
                            RivoSectionHeader("Blocked SMS")
                            RivoExpressiveCard {
                                RivoListItem(
                                    headline = "Blocked senders & numbers",
                                    supporting = if (blockedCount == 0) "No blocked SMS senders"
                                    else "$blockedCount blocked sender${if (blockedCount > 1) "s" else ""}",
                                    leadingIcon = Icons.Outlined.Block,
                                    iconContainerColor = ColorRed,
                                    trailingIcon = Icons.Default.ChevronRight,
                                    onClick = {
                                        navigator.navigate(BlockedSmsScreenDestination())
                                    }
                                )
                            }
                        }
                    }
                }

                // Chats & Storage (Archive & Trash) Section
                item {
                    RivoAnimatedSection(delayMs = 150L) {
                        Column {
                            RivoSectionHeader("Chats & Storage")
                            RivoExpressiveCard {
                                Column {
                                    RivoListItem(
                                        headline = "Archive settings",
                                        supporting = "Notification behavior and indicators for archived chats",
                                        leadingIcon = Icons.Outlined.Archive,
                                        iconContainerColor = ColorPurple,
                                        trailingIcon = Icons.Default.ChevronRight,
                                        onClick = {
                                            navigator.navigate(SmsArchiveSettingsScreenDestination)
                                        }
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    RivoListItem(
                                        headline = "View archived chats",
                                        supporting = "Browse and unarchive hidden conversations",
                                        leadingIcon = Icons.Outlined.Inventory2,
                                        iconContainerColor = ColorTeal,
                                        trailingIcon = Icons.Default.ChevronRight,
                                        onClick = {
                                            navigator.navigate(SmsArchiveListScreenDestination)
                                        }
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    RivoSwitchListItem(
                                        headline = "Move to trash",
                                        supporting = "Move deleted conversations to trash instead of deleting permanently",
                                        leadingIcon = Icons.Outlined.Delete,
                                        iconContainerColor = ColorRed,
                                        checked = moveToTrash,
                                        onCheckedChange = { prefs.setBoolean(PreferenceManager.KEY_SMS_MOVE_TO_TRASH, it) }
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    RivoListItem(
                                        headline = "View trash",
                                        supporting = "Restore or permanently delete trashed conversations",
                                        leadingIcon = Icons.Outlined.DeleteOutline,
                                        iconContainerColor = ColorRed,
                                        trailingIcon = Icons.Default.ChevronRight,
                                        onClick = {
                                            navigator.navigate(SmsTrashListScreenDestination)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Smart SMS Auto-Cleanup Section
                item {
                    val otpLabel = when (autoDeleteOtpRule) {
                        "24h" -> "After 24 hours"
                        "7d" -> "After 7 days"
                        else -> "Off"
                    }
                    val promoLabel = when (autoDeletePromoRule) {
                        "7d" -> "After 7 days"
                        "30d" -> "After 30 days"
                        else -> "Off"
                    }
                    RivoAnimatedSection(delayMs = 140L) {
                        Column {
                            RivoSectionHeader(title = "Smart SMS Cleanup")
                            Spacer(Modifier.height(6.dp))
                            RivoExpressiveCard {
                                RivoListItem(
                                    headline = "Auto-delete old OTPs",
                                    supporting = "$otpLabel · Starred OTPs are always preserved",
                                    leadingIcon = Icons.Outlined.Password,
                                    iconContainerColor = ColorTeal,
                                    trailingIcon = Icons.Default.ChevronRight,
                                    onClick = { showAutoDeleteOtpDialog = true }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                RivoListItem(
                                    headline = "Auto-delete Promotions",
                                    supporting = "$promoLabel · Financial & bank alerts are excluded",
                                    leadingIcon = Icons.Outlined.LocalOffer,
                                    iconContainerColor = ColorPurple,
                                    trailingIcon = Icons.Default.ChevronRight,
                                    onClick = { showAutoDeletePromoDialog = true }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                RivoListItem(
                                    headline = if (isRunningCleanup) "Cleaning up expired messages..." else "Run Cleanup Now",
                                    supporting = if (isDefaultSms) {
                                        "Apply auto-cleanup rules right away"
                                    } else {
                                        "Set The Dialer as default SMS app to clean system messages"
                                    },
                                    leadingIcon = Icons.Outlined.AutoDelete,
                                    iconContainerColor = ColorBlue,
                                    onClick = {
                                        if (!isRunningCleanup) {
                                            isRunningCleanup = true
                                            settingsScope.launch {
                                                val cleaned = com.modiprincekr.thedialer.controller.sms.SmsAutoCleanupWorker.executeCleanup(context)
                                                isRunningCleanup = false
                                                if (cleaned > 0) smsVM.refreshConversations()
                                                android.widget.Toast.makeText(
                                                    context,
                                                    if (cleaned > 0) "Cleaned $cleaned expired message(s)" else "No expired messages to clean",
                                                    android.widget.Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                RivoSwitchListItem(
                                    headline = "Smart Action Cards",
                                    supporting = "Show Bill Due, Train PNR, Flight & Courier reminder cards in Inbox",
                                    leadingIcon = Icons.Outlined.AutoAwesome,
                                    iconContainerColor = ColorPurple,
                                    checked = showSmartActionCards,
                                    onCheckedChange = {
                                        prefs.setBoolean(PreferenceManager.KEY_SMS_SHOW_ACTION_CARDS, it)
                                    }
                                )
                            }
                        }
                    }
                }

                // Sync Section
                item {
                    RivoAnimatedSection(delayMs = 160L) {
                        RivoExpressiveCard {
                            RivoListItem(
                                headline = "Sync messages & threads",
                                supporting = "Force reload all SMS and MMS conversations from system telephony provider",
                                leadingIcon = Icons.Outlined.Sync,
                                iconContainerColor = ColorBlue,
                                trailingIcon = Icons.Default.ChevronRight,
                                onClick = {
                                    smsVM.refreshConversations()
                                    navigator.navigateUp()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSwipeRightDialog) {
        val options = listOf("call" to "Direct Call", "read" to "Mark as Read / Unread", "delete" to "Delete Conversation", "none" to "None")
        AlertDialog(
            onDismissRequest = { showSwipeRightDialog = false },
            title = { Text("Swipe Right Action") },
            text = {
                Column {
                    options.forEach { (action, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    prefs.setSwipeAction("sms", "right", action)
                                    showSwipeRightDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = swipeRightAction == action,
                                onClick = {
                                    prefs.setSwipeAction("sms", "right", action)
                                    showSwipeRightDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSwipeRightDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSwipeLeftDialog) {
        val options = listOf("call" to "Direct Call", "read" to "Mark as Read / Unread", "delete" to "Delete Conversation", "none" to "None")
        AlertDialog(
            onDismissRequest = { showSwipeLeftDialog = false },
            title = { Text("Swipe Left Action") },
            text = {
                Column {
                    options.forEach { (action, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    prefs.setSwipeAction("sms", "left", action)
                                    showSwipeLeftDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = swipeLeftAction == action,
                                onClick = {
                                    prefs.setSwipeAction("sms", "left", action)
                                    showSwipeLeftDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSwipeLeftDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAutoDeleteOtpDialog) {
        val otpOptions = listOf("off" to "Off", "24h" to "After 24 hours", "7d" to "After 7 days")
        AlertDialog(
            onDismissRequest = { showAutoDeleteOtpDialog = false },
            title = { Text("Auto-delete old OTPs") },
            text = {
                Column {
                    otpOptions.forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    prefs.setString(PreferenceManager.KEY_SMS_AUTO_DELETE_OTP, value)
                                    com.modiprincekr.thedialer.controller.sms.SmsAutoCleanupWorker.ensureScheduled(context)
                                    showAutoDeleteOtpDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = autoDeleteOtpRule == value,
                                onClick = {
                                    prefs.setString(PreferenceManager.KEY_SMS_AUTO_DELETE_OTP, value)
                                    com.modiprincekr.thedialer.controller.sms.SmsAutoCleanupWorker.ensureScheduled(context)
                                    showAutoDeleteOtpDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAutoDeleteOtpDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAutoDeletePromoDialog) {
        val promoOptions = listOf("off" to "Off", "7d" to "After 7 days", "30d" to "After 30 days")
        AlertDialog(
            onDismissRequest = { showAutoDeletePromoDialog = false },
            title = { Text("Auto-delete Promotions") },
            text = {
                Column {
                    promoOptions.forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    prefs.setString(PreferenceManager.KEY_SMS_AUTO_DELETE_PROMO, value)
                                    com.modiprincekr.thedialer.controller.sms.SmsAutoCleanupWorker.ensureScheduled(context)
                                    showAutoDeletePromoDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = autoDeletePromoRule == value,
                                onClick = {
                                    prefs.setString(PreferenceManager.KEY_SMS_AUTO_DELETE_PROMO, value)
                                    com.modiprincekr.thedialer.controller.sms.SmsAutoCleanupWorker.ensureScheduled(context)
                                    showAutoDeletePromoDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAutoDeletePromoDialog = false }) { Text("Cancel") }
            }
        )
    }
}
