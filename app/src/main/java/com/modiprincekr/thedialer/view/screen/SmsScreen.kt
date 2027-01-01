package com.modiprincekr.thedialer.view.screen

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.modiprincekr.thedialer.view.theme.scrollMotionBlur
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.SpeakerNotes
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.modiprincekr.thedialer.controller.sms.SmsEventBus
import com.modiprincekr.thedialer.ai.SmartSmsFlowEngine
import com.modiprincekr.thedialer.view.components.SmartActionCardItem
import com.modiprincekr.thedialer.view.components.applyElementLiquidBlur
import com.modiprincekr.thedialer.view.components.rememberMasterGlass3dState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.graphics.Color
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import android.widget.Toast
import com.modiprincekr.thedialer.controller.ContactsViewModel
import com.modiprincekr.thedialer.controller.SmsViewModel
import com.modiprincekr.thedialer.controller.util.BlockedNumbersManager
import com.modiprincekr.thedialer.controller.util.DefaultSmsManager
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.theme.AppBarMode
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.EyeOsColors
import com.modiprincekr.thedialer.view.theme.LocalAppBarMode
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.LocalEyeOsLiquidGlass
import com.modiprincekr.thedialer.view.theme.eyeOsGlassPill
import com.modiprincekr.thedialer.view.theme.eyeOsGlassSurface
import com.modiprincekr.thedialer.view.theme.eyeOsIsDark
import com.modiprincekr.thedialer.view.theme.eyeOsScreenCanvas
import com.modiprincekr.thedialer.view.theme.rememberEyeOsGlassPalette
import com.modiprincekr.thedialer.view.theme.expressive.expressiveGroupedItemShape
import android.telecom.TelecomManager
import com.modiprincekr.thedialer.controller.util.getPhoneAccountForSimSlot
import com.modiprincekr.thedialer.view.components.SimSlotBadge
import com.modiprincekr.thedialer.controller.util.makeCall
import com.modiprincekr.thedialer.view.components.SwipeableItemContainer
import com.modiprincekr.thedialer.view.components.SwipeActionItem
import com.modiprincekr.thedialer.controller.FloatingSmsService
import com.modiprincekr.thedialer.controller.util.SwipeActionHelper
import com.modiprincekr.thedialer.modal.data.Contact
import com.modiprincekr.thedialer.modal.data.SmsConversation
import com.modiprincekr.thedialer.util.BrandLogoResolver
import com.modiprincekr.thedialer.view.components.BrandLogoAvatar
import com.modiprincekr.thedialer.view.components.ExpressiveAvatar
import com.modiprincekr.thedialer.view.components.RivoAvatar
import com.modiprincekr.thedialer.view.components.RivoDropdownMenu
import com.modiprincekr.thedialer.view.components.RivoDropdownMenuItem
import com.modiprincekr.thedialer.view.components.RivoScrollAnimatedItem
import com.modiprincekr.thedialer.view.components.ScrollHapticsEffect
import com.modiprincekr.thedialer.view.components.TopBar
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.EaseInOutCubic
import com.modiprincekr.thedialer.view.theme.TabTransitionStyle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ContactDetailsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.NewMessageScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ScheduledMessagesScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsArchiveListScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsBinScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsChatScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsDraftsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsTrashListScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinActivityViewModel
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.EditNote
import com.modiprincekr.thedialer.controller.util.ScheduledSmsManager
import com.modiprincekr.thedialer.controller.util.SmsBinRepository
import com.modiprincekr.thedialer.controller.util.SmsChatCustomizationManager
import com.modiprincekr.thedialer.controller.util.formatDate
import com.modiprincekr.thedialer.controller.util.formatDateHeader
import androidx.compose.material.icons.outlined.DeleteOutline
import com.modiprincekr.thedialer.controller.util.formatTimeOnly
import com.modiprincekr.thedialer.controller.util.numbersLikelyMatch
import com.modiprincekr.thedialer.view.components.RivoSectionHeader
import java.text.SimpleDateFormat
import java.util.*

private val OTP_REGEX = Regex(
    """\b(otp|passcode|one[- ]time (?:password|passcode|code)|(?:verification|authentication|auth|security|secret|login|access|confirmation)[- ](?:code|pin|password)|your\s+(?:\w+\s+)?code\s+is|is\s+your\s+(?:\w+\s+)?(?:code|pin)|\d{4,8}\s+is\s+your|use\s+code\s+\d{4,8}|enter\s+(?:this\s+)?otp)\b|(?:\b(?:code|pin|otp)\s*[:=]\s*\d{4,8}\b)""",
    RegexOption.IGNORE_CASE
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Destination<RootGraph>(style = TabTransitionStyle::class)
@Composable
fun SmsScreen(
    navController: NavController,
    navigator: DestinationsNavigator,
    initialSharedText: String? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val smsVM: SmsViewModel = koinActivityViewModel()
    val contactsVM: ContactsViewModel = koinActivityViewModel()
    val allContacts by contactsVM.allContacts.collectAsState()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val isSmsEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SMS_ENABLED, false)
    }

    var isDefaultSms by remember { mutableStateOf(DefaultSmsManager.isDefaultSms(context)) }
    var hasSmsPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val defaultSmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultSms = DefaultSmsManager.isDefaultSms(context)
        hasSmsPermissions = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        smsVM.refreshConversations()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasSmsPermissions = permissions[Manifest.permission.READ_SMS] == true &&
                            permissions[Manifest.permission.SEND_SMS] == true
        if (hasSmsPermissions) {
            smsVM.refreshConversations()
        }
    }

    val rawConversations by smsVM.filteredConversations.collectAsState()
    val isLoading by smsVM.isLoading.collectAsState()
    val hasInitialLoaded by smsVM.hasInitialLoaded.collectAsState()
    val searchQuery by smsVM.searchQuery.collectAsState()
    val isScrollAnimEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SCROLL_ANIMATION, true)
    }

    // Show all unread messages in a dedicated section at the top (default: off -> pure time order)
    val showAllUnreadOnTop = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SMS_SHOW_ALL_UNREAD_ON_TOP, false)
    }
    var unreadOnly by remember(settingsVer) {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_SMS_UNREAD_ONLY, false))
    }
    val autoColor = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_COLORFUL_AVATARS, true)
    }
    val showAvatar = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SMS_SHOW_AVATAR, true)
    }
    val swipeRightAction = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_SMS_SWIPE_RIGHT_ACTION, "none") ?: "none"
    }
    val swipeLeftAction = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_SMS_SWIPE_LEFT_ACTION, "none") ?: "none"
    }

    val colorScheme = MaterialTheme.colorScheme
    val leftSwipeActionItem = remember(swipeLeftAction, colorScheme) {
        SwipeActionHelper.resolveActionItem(swipeLeftAction, colorScheme)
    }
    val rightSwipeActionItem = remember(swipeRightAction, colorScheme) {
        SwipeActionHelper.resolveActionItem(swipeRightAction, colorScheme)
    }

    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val listStates = remember { mutableMapOf<String, LazyListState>() }
    val chipRowState = rememberLazyListState()

    val allCategories = remember(settingsVer) { prefs.getAllSmsCategories() }
    val hiddenCategories = remember(settingsVer) { prefs.getHiddenSmsCategories() }
    val visibleCategories = remember(allCategories, hiddenCategories) {
        allCategories.filterNot { hiddenCategories.contains(it.id) }
    }
    val customCategories = remember(settingsVer) { prefs.getCustomSmsCategories() }

    var selectedFilter by remember {
        val def = prefs.getDefaultSmsCategory()
        mutableStateOf(if (def.isNotBlank()) def else (prefs.getString(PreferenceManager.KEY_SMS_SELECTED_FILTER, "all") ?: "all"))
    }

    LaunchedEffect(visibleCategories) {
        val def = prefs.getDefaultSmsCategory()
        if (visibleCategories.isNotEmpty() && visibleCategories.none { it.id == selectedFilter }) {
            val fallback = if (visibleCategories.any { it.id == def }) def else visibleCategories.first().id
            selectedFilter = fallback
            prefs.setString(PreferenceManager.KEY_SMS_SELECTED_FILTER, fallback)
        }
    }

    val favoriteNumbers = remember(allContacts) {
        allContacts.filter { it.isFavorite }.flatMap { it.phoneNumbers }.toSet()
    }
    val favoriteNames = remember(allContacts) {
        allContacts.filter { it.isFavorite }.map { it.name.trim().lowercase() }.toSet()
    }

    val pinnedThreads = remember(settingsVer) { prefs.getPinnedSmsThreads() }
    val archivedThreads = remember(settingsVer) { prefs.getSmsArchivedThreadIds() }
    val trashThreads = remember(settingsVer) { prefs.getSmsTrashThreadIds() }
    val locallyHiddenThreads = remember { mutableStateListOf<Long>() }
    val showArchiveDotPref = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_SMS_ARCHIVE_NOTIF_DOT, true) }
    val showSmartActionCards = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_SMS_SHOW_ACTION_CARDS, true) }
    val smartActionCards by SmartSmsFlowEngine.activeCards.collectAsState()
    val hasArchivedUnread = remember(rawConversations, archivedThreads, showArchiveDotPref) {
        showArchiveDotPref && rawConversations.any { archivedThreads.contains(it.threadId) && (!it.isRead || it.unreadCount > 0) }
    }
    val activeRawConversations = remember(rawConversations, archivedThreads, trashThreads, locallyHiddenThreads.toList(), settingsVer) {
        rawConversations.filterNot {
            SmsBinRepository.isBinned(context, it.threadId) ||
                archivedThreads.contains(it.threadId) ||
                trashThreads.contains(it.threadId) ||
                locallyHiddenThreads.contains(it.threadId)
        }
    }
    LaunchedEffect(activeRawConversations, showSmartActionCards) {
        SmartSmsFlowEngine.initialize(context)
        if (showSmartActionCards && activeRawConversations.isNotEmpty()) {
            SmartSmsFlowEngine.processConversationsBatch(context, activeRawConversations)
        }
    }
    val starredMessages by smsVM.starredMessages.collectAsState()

    val filterConversations: (String) -> List<SmsConversation> = remember(activeRawConversations, favoriteNumbers, favoriteNames, customCategories, unreadOnly) {
        { filter ->
            val unbinned = activeRawConversations
            val custom = customCategories.firstOrNull { it.id == filter }
            val byFilter = when {
                custom != null -> {
                    unbinned.filter { conv ->
                        custom.contactPhones.any { numbersLikelyMatch(conv.address, it) }
                    }
                }
                filter == "favourites" -> {
                    unbinned.filter { conv ->
                        favoriteNames.contains(conv.contactName?.trim()?.lowercase()) ||
                        favoriteNumbers.any { numbersLikelyMatch(conv.address, it) }
                    }
                }
                filter == "contacts" -> unbinned.filter { !it.contactName.isNullOrBlank() }
                filter == "unknown" -> unbinned.filter { it.contactName.isNullOrBlank() }
                filter == "otp" -> unbinned.filter { conv ->
                    OTP_REGEX.containsMatchIn(conv.snippet)
                }
                filter == "finance" -> unbinned.filter { conv ->
                    com.modiprincekr.thedialer.ai.SmartSmsAiProcessor.parseFinancialSms(
                        context = context,
                        sender = conv.address,
                        body = conv.snippet,
                        timestamp = conv.date
                    ) != null
                }
                filter == "promotions" -> unbinned.filter { conv ->
                    com.modiprincekr.thedialer.ai.SmartSmsAiProcessor.isPromotionalSms(
                        sender = conv.address,
                        body = conv.snippet
                    )
                }
                else -> unbinned
            }
            val finalFiltered = if (unreadOnly) {
                byFilter.filter { !it.isRead || it.unreadCount > 0 }
            } else {
                byFilter
            }
            finalFiltered.sortedByDescending { it.date }
        }
    }

    val groupConversations: (List<SmsConversation>) -> Map<String, List<SmsConversation>> = remember {
        { convList ->
            convList.groupBy { conv ->
                if (conv.date <= 0) "Older" else formatDateHeader(conv.date)
            }
        }
    }

    val conversations = remember(activeRawConversations, selectedFilter, favoriteNumbers, favoriteNames, pinnedThreads, unreadOnly) {
        filterConversations(selectedFilter)
    }

    val use24HourTime = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CALL_TIME_FORMAT_24H, false) }

    LaunchedEffect(selectedFilter) {
        if (selectedFilter == "starred") {
            smsVM.refreshStarredMessages(prefs.getStarredSmsMessages())
        }
        listStates[selectedFilter]?.scrollToItem(0)
    }

    // Consolidated Finance ledger refresh when on finance tab or when conversation count changes
    LaunchedEffect(selectedFilter, rawConversations.size) {
        if (selectedFilter == "finance") {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository.initialize(context)
                com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository.refresh(context, rawConversations)
            }
        }
    }

    // Midnight rollover ticker while on finance tab
    LaunchedEffect(selectedFilter) {
        if (selectedFilter == "finance") {
            while (isActive) {
                kotlinx.coroutines.delay(30_000L)
                val todayKey = com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository.getTodayDateKey()
                if (todayKey != com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository.dailyLedgerState.value.dateKey) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository.refresh(context, rawConversations)
                    }
                }
            }
        }
    }

    // Selection mode (Quik multi-select action mode + EyeOS Edit toggle)
    val selectedThreadIds = remember { mutableStateListOf<Long>() }
    var manualEditMode by remember { mutableStateOf(false) }
    val isSelectionMode = selectedThreadIds.isNotEmpty() || manualEditMode

    BackHandler(enabled = isSelectionMode) {
        selectedThreadIds.clear()
        manualEditMode = false
    }

    val cleanSharedText = remember(initialSharedText) {
        initialSharedText?.takeIf {
            it.isNotBlank() && it != "{initialSharedText}" && it != "null"
        }
    }
    var threadToDelete by remember { mutableStateOf<SmsConversation?>(null) }
    var showDeleteMultipleDialog by remember { mutableStateOf(false) }
    var showBlockMultipleDialog by remember { mutableStateOf(false) }
    var showDefaultSmsRequiredDialog by remember { mutableStateOf(false) }

    LaunchedEffect(cleanSharedText) {
        if (!cleanSharedText.isNullOrBlank()) {
            navigator.navigate(NewMessageScreenDestination(initialText = cleanSharedText))
        }
    }

    LaunchedEffect(Unit) {
        isDefaultSms = DefaultSmsManager.isDefaultSms(context)
        smsVM.refreshConversations()
    }

    LaunchedEffect(Unit) {
        SmsEventBus.newSmsEvent.collect {
            smsVM.refreshConversations()
            if (selectedFilter == "starred") {
                smsVM.refreshStarredMessages(prefs.getStarredSmsMessages())
            } else if (selectedFilter == "finance") {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository.refresh(context, rawConversations)
                }
            }
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                if (selectedFilter == "finance") {
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository.refresh(context, rawConversations)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    val isMaterialExpressiveLook = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
    val isOxygenOsSms = LocalAppLook.current == AppLook.OXYGEN_OS
    val isOneHandedMode = LocalAppBarMode.current == AppBarMode.ONE_HANDED
    val isEyeOsLiquidGlass = isEyeOsGlass && LocalEyeOsLiquidGlass.current
    val isEyeOsDark = eyeOsIsDark()
    val eyeOsPalette = rememberEyeOsGlassPalette()
    val isLandscapeConfig = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val activeSmsListState = listStates.getOrPut(selectedFilter) { LazyListState() }
    val (collapseFraction, heroNestedScroll) = com.modiprincekr.thedialer.view.components.rememberOneHandedCollapseState()
    Box(modifier = Modifier.fillMaxSize().eyeOsScreenCanvas()) {
    CompositionLocalProvider(
        com.modiprincekr.thedialer.view.components.LocalExpressiveCollapseFraction provides collapseFraction
    ) {
    Scaffold(
        modifier = Modifier.nestedScroll(heroNestedScroll),
        topBar = {
            AnimatedContent(
                targetState = isSelectionMode,
                transitionSpec = {
                    fadeIn(animationSpec = androidx.compose.animation.core.tween(400)) +
                    slideInVertically(animationSpec = androidx.compose.animation.core.tween(400)) { -it / 3 } togetherWith
                    fadeOut(animationSpec = androidx.compose.animation.core.tween(400)) +
                    slideOutVertically(animationSpec = androidx.compose.animation.core.tween(400)) { -it / 3 }
                },
                label = "SmsTopBarAnim"
            ) { selectionMode ->
                if (selectionMode) {
                    // Quik Multi-Select Top Bar
                    TopAppBar(
                        title = {
                            Text(
                                text = if (selectedThreadIds.isEmpty()) "Select messages" else "${selectedThreadIds.size} selected",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = {
                                selectedThreadIds.clear()
                                manualEditMode = false
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Cancel")
                            }
                        },
                        actions = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                SelectionActionButton(
                                    icon = Icons.Default.SelectAll,
                                    label = if (selectedThreadIds.size == conversations.size && conversations.isNotEmpty()) "Deselect" else "All",
                                    onClick = {
                                        if (selectedThreadIds.size == conversations.size) {
                                            selectedThreadIds.clear()
                                        } else {
                                            selectedThreadIds.clear()
                                            selectedThreadIds.addAll(conversations.map { it.threadId })
                                        }
                                    }
                                )
                                SelectionActionButton(
                                    icon = Icons.Outlined.MarkChatRead,
                                    label = "Read",
                                    onClick = {
                                        selectedThreadIds.forEach { tid ->
                                            smsVM.markThreadAsRead(tid)
                                        }
                                        selectedThreadIds.clear()
                                        manualEditMode = false
                                    }
                                )
                                SelectionActionButton(
                                    icon = Icons.Outlined.PictureInPicture,
                                    label = "Float",
                                    onClick = {
                                        if (!android.provider.Settings.canDrawOverlays(context)) {
                                            try {
                                                val intent = android.content.Intent(
                                                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                    android.net.Uri.parse("package:${context.packageName}")
                                                )
                                                context.startActivity(intent)
                                            } catch (_: Exception) {}
                                        } else {
                                            val itemsToFloat = selectedThreadIds.mapNotNull { tid ->
                                                conversations.find { it.threadId == tid }?.let { conv ->
                                                    com.modiprincekr.thedialer.controller.FloatingBubbleData(
                                                        threadId = conv.threadId,
                                                        address = conv.address,
                                                        contactName = conv.contactName,
                                                        photoUri = conv.photoUri
                                                    )
                                                }
                                            }
                                            if (itemsToFloat.isNotEmpty()) {
                                                FloatingSmsService.start(context, itemsToFloat)
                                            }
                                            selectedThreadIds.clear()
                                            manualEditMode = false
                                        }
                                    }
                                )
                                SelectionActionButton(
                                    icon = Icons.Outlined.Block,
                                    label = "Block",
                                    tint = MaterialTheme.colorScheme.error,
                                    onClick = {
                                        if (selectedThreadIds.isNotEmpty()) showBlockMultipleDialog = true
                                    }
                                )
                                SelectionActionButton(
                                    icon = Icons.Outlined.Delete,
                                    label = "Delete",
                                    tint = MaterialTheme.colorScheme.error,
                                    onClick = {
                                        if (selectedThreadIds.isNotEmpty()) showDeleteMultipleDialog = true
                                    }
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = if (isEyeOsGlass) EyeOsColors.barBackgroundColor(isEyeOsDark) else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    )
                } else {
                    var showTopMenu by remember { mutableStateOf(false) }
                    @Composable
                    fun SmsHeaderOverflowMenu(includeMarkAllRead: Boolean) {
                        RivoDropdownMenu(
                            expanded = showTopMenu,
                            onDismissRequest = { showTopMenu = false }
                        ) {
                            RivoDropdownMenuItem(
                                text = if (unreadOnly) "Unread only ✓" else "Unread only",
                                icon = if (unreadOnly) Icons.Outlined.MarkChatUnread else Icons.Outlined.FilterAlt,
                                iconTint = if (unreadOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = {
                                    showTopMenu = false
                                    unreadOnly = !unreadOnly
                                    prefs.setBoolean(PreferenceManager.KEY_SMS_UNREAD_ONLY, unreadOnly)
                                }
                            )
                            RivoDropdownMenuItem(
                                text = "Mark All As Read",
                                icon = Icons.Outlined.DoneAll,
                                iconTint = EyeOsColors.accentBlue(isEyeOsDark),
                                onClick = {
                                    showTopMenu = false
                                    smsVM.markAllAsRead()
                                }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                            RivoDropdownMenuItem(
                                text = "Drafts",
                                icon = Icons.Outlined.EditNote,
                                iconTint = Color(0xFFFF9800),
                                onClick = {
                                    showTopMenu = false
                                    navigator.navigate(SmsDraftsScreenDestination)
                                }
                            )
                            RivoDropdownMenuItem(
                                text = "Scheduled",
                                icon = Icons.Default.Schedule,
                                iconTint = Color(0xFF00ACC1),
                                onClick = {
                                    showTopMenu = false
                                    navigator.navigate(ScheduledMessagesScreenDestination())
                                }
                            )
                            RivoDropdownMenuItem(
                                text = "Archive",
                                icon = Icons.Outlined.Archive,
                                iconTint = Color(0xFF673AB7),
                                onClick = {
                                    showTopMenu = false
                                    navigator.navigate(SmsArchiveListScreenDestination)
                                }
                            )
                            RivoDropdownMenuItem(
                                text = "Trash",
                                icon = Icons.Outlined.Delete,
                                iconTint = MaterialTheme.colorScheme.error,
                                onClick = {
                                    showTopMenu = false
                                    navigator.navigate(SmsTrashListScreenDestination)
                                }
                            )
                            RivoDropdownMenuItem(
                                text = "Bin (30 days)",
                                icon = Icons.Outlined.DeleteOutline,
                                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = {
                                    showTopMenu = false
                                    navigator.navigate(SmsBinScreenDestination())
                                }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                            RivoDropdownMenuItem(
                                text = "SMS Settings",
                                icon = Icons.Outlined.Settings,
                                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = {
                                    showTopMenu = false
                                    com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordNormalized(0.92f, 0.06f)
                                    navigator.navigate(SmsSettingsScreenDestination())
                                }
                            )
                        }
                    }

                    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
                    val isSaturatedActive = remember(settingsVer, isDark) { prefs.isSaturatedForTheme(isDark) }
                    val isDynamic = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_DYNAMIC_COLORS, true) }
                    val usePrimary = isSaturatedActive || !isDynamic

                    if (isEyeOsGlass) {
                        val eyeOsAccent = EyeOsColors.accentBlue(isEyeOsDark)
                        val eyeOsSearchFill = EyeOsColors.secondaryFillColor(isEyeOsDark)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isOneHandedMode) Modifier else Modifier.statusBarsPadding())
                                .padding(bottom = 2.dp)
                        ) {
                            if (isOneHandedMode) {
                                TopBar(navController = navController, navigator = navigator)
                            } else {
                                // Clean iOS Top Action Row: Edit on left, More + Compose on right
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Edit",
                                        color = eyeOsAccent,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { manualEditMode = true }
                                            .padding(horizontal = 4.dp, vertical = 4.dp)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box {
                                            IconButton(onClick = { showTopMenu = true }) {
                                                Box {
                                                    Icon(
                                                        Icons.Default.MoreHoriz,
                                                        contentDescription = "More options",
                                                        tint = eyeOsAccent
                                                    )
                                                    if (hasArchivedUnread) {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .size(8.dp)
                                                                .background(eyeOsAccent, CircleShape)
                                                        )
                                                    }
                                                }
                                            }
                                            SmsHeaderOverflowMenu(includeMarkAllRead = true)
                                        }
                                        IconButton(
                                            onClick = {
                                                if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                                    com.modiprincekr.thedialer.view.components.performAppHaptic(
                                                        context,
                                                        prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                                        prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                                    )
                                                }
                                                com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordNormalized(0.92f, 0.06f)
                                                com.modiprincekr.thedialer.view.theme.SettingsClickTracker.isNewMessageClosing = false
                                                com.modiprincekr.thedialer.view.theme.SettingsClickTracker.isNewMessageOpening = true
                                                com.modiprincekr.thedialer.view.theme.SettingsClickTracker.isNewMessageOpen = true
                                                navigator.navigate(NewMessageScreenDestination(initialText = null))
                                            }
                                        ) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = "New Message",
                                                tint = eyeOsAccent
                                            )
                                        }
                                    }
                                }

                                // Compact iOS Title: Messages (kept tight above Search Bar)
                                Text(
                                    text = "Messages",
                                    fontSize = 26.sp,
                                    lineHeight = 30.sp,
                                    letterSpacing = (-0.5).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 0.dp)
                                )
                            }

                            if (!isOneHandedMode) {
                                // Rounded iOS Search Bar (hidden in One-Handed mode where TopBar already hosts Search)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .then(
                                                if (isEyeOsLiquidGlass) {
                                                    Modifier.eyeOsGlassPill(
                                                        useLiquidGlass = true,
                                                        borderWidth = 0.75.dp
                                                    )
                                                } else {
                                                    Modifier
                                                        .clip(RoundedCornerShape(50))
                                                        .background(eyeOsSearchFill)
                                                }
                                            )
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Search,
                                            contentDescription = "Search",
                                            tint = EyeOsColors.MutedGray,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = "Search",
                                                    color = EyeOsColors.MutedGray,
                                                    fontSize = 15.sp,
                                                    maxLines = 1
                                                )
                                            }
                                            BasicTextField(
                                                value = searchQuery,
                                                onValueChange = { smsVM.searchQuery.value = it },
                                                singleLine = true,
                                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 15.sp
                                                ),
                                                cursorBrush = SolidColor(eyeOsAccent),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        if (searchQuery.isNotEmpty()) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Clear search",
                                                tint = EyeOsColors.MutedGray,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable { smsVM.searchQuery.value = "" }
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Clean One-Handed SMS action strip (Edit / More / Compose) without duplicate Search bar
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Edit",
                                        color = eyeOsAccent,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { manualEditMode = true }
                                            .padding(horizontal = 4.dp, vertical = 4.dp)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box {
                                            IconButton(
                                                onClick = { showTopMenu = true },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box {
                                                    Icon(
                                                        Icons.Default.MoreHoriz,
                                                        contentDescription = "More options",
                                                        tint = eyeOsAccent
                                                    )
                                                    if (hasArchivedUnread) {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .size(7.dp)
                                                                .background(eyeOsAccent, CircleShape)
                                                        )
                                                    }
                                                }
                                            }
                                            SmsHeaderOverflowMenu(includeMarkAllRead = true)
                                        }
                                        IconButton(
                                            onClick = {
                                                if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                                    com.modiprincekr.thedialer.view.components.performAppHaptic(
                                                        context,
                                                        prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                                        prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                                    )
                                                }
                                                com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordNormalized(0.92f, 0.06f)
                                                com.modiprincekr.thedialer.view.theme.SettingsClickTracker.isNewMessageClosing = false
                                                com.modiprincekr.thedialer.view.theme.SettingsClickTracker.isNewMessageOpening = true
                                                com.modiprincekr.thedialer.view.theme.SettingsClickTracker.isNewMessageOpen = true
                                                navigator.navigate(NewMessageScreenDestination(initialText = null))
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = "New Message",
                                                tint = eyeOsAccent
                                            )
                                        }
                                    }
                                }
                            }

                            // Compact iOS Category Pills
                            LazyRow(
                                state = chipRowState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val filterOptions = visibleCategories.map { it.id to it.name }
                                itemsIndexed(filterOptions, key = { _, it -> it.first }) { index, (key, label) ->
                                    val isSelected = selectedFilter == key
                                    Box(
                                        modifier = Modifier
                                            .height(28.dp)
                                            .then(
                                                when {
                                                    isSelected -> Modifier
                                                        .clip(CircleShape)
                                                        .background(eyeOsAccent)
                                                    isEyeOsLiquidGlass -> Modifier.eyeOsGlassPill(
                                                        useLiquidGlass = true,
                                                        borderWidth = 0.75.dp
                                                    )
                                                    else -> Modifier
                                                        .clip(CircleShape)
                                                        .background(EyeOsColors.cardColor(isEyeOsDark))
                                                }
                                            )
                                            .clickable {
                                                if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                if (selectedFilter == key) {
                                                    coroutineScope.launch { listStates[key]?.animateScrollToItem(0) }
                                                } else {
                                                    selectedFilter = key
                                                    prefs.setString(PreferenceManager.KEY_SMS_SELECTED_FILTER, key)
                                                    com.modiprincekr.thedialer.view.components.LiquidRippleController.triggerCentered(
                                                        context,
                                                        com.modiprincekr.thedialer.view.components.RippleTrigger.SECTION_CHANGE,
                                                        prefs
                                                    )
                                                    coroutineScope.launch {
                                                        listStates.getOrPut(key) { LazyListState() }.scrollToItem(0)
                                                    }
                                                }
                                                coroutineScope.launch { chipRowState.animateScrollToItem(index) }
                                            }
                                            .padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                    Column {
                        TopBar(navController = navController, navigator = navigator)
                        // Quick Header with Settings shortcut (avoid duplicate title whenever TopBar already shows section title)
                        if (!isMaterialExpressiveLook && !isOxygenOsSms && !isOneHandedMode) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Messages",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    // Mark all as read
                                    IconButton(onClick = {
                                        conversations.filter { !it.isRead }.forEach { conv ->
                                            smsVM.markThreadAsRead(conv.threadId)
                                        }
                                    }) {
                                        Icon(
                                            Icons.Outlined.DoneAll,
                                            contentDescription = "Mark all as read",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    // 3-dot Menu (Drafts, Scheduled, Archive, Trash, Bin, SMS Settings)
                                    Box {
                                        IconButton(onClick = { showTopMenu = true }) {
                                            Box {
                                                Icon(
                                                    Icons.Default.MoreVert,
                                                    contentDescription = "More options",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (hasArchivedUnread) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .size(8.dp)
                                                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                                                    )
                                                }
                                            }
                                        }
                                        SmsHeaderOverflowMenu(includeMarkAllRead = false)
                                    }
                                }
                            }
                        }

                        // Filter Pills + compact actions in Material Expressive
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                        val showInlineSmsActions = isMaterialExpressiveLook || isOxygenOsSms || isOneHandedMode
                        LazyRow(
                            state = chipRowState,
                            modifier = Modifier
                                .weight(1f)
                                .clipToBounds()
                                .padding(vertical = 2.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = if (showInlineSmsActions) 8.dp else 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val filterOptions = visibleCategories.map { it.id to it.name }
                            itemsIndexed(filterOptions, key = { _, it -> it.first }) { index, (key, label) ->
                                val isSelected = selectedFilter == key
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        if (selectedFilter == key) {
                                            coroutineScope.launch {
                                                listStates[key]?.animateScrollToItem(0)
                                            }
                                        } else {
                                            selectedFilter = key
                                            prefs.setString(PreferenceManager.KEY_SMS_SELECTED_FILTER, key)
                                            com.modiprincekr.thedialer.view.components.LiquidRippleController.triggerCentered(
                                                context,
                                                com.modiprincekr.thedialer.view.components.RippleTrigger.SECTION_CHANGE,
                                                prefs
                                            )
                                            coroutineScope.launch {
                                                listStates.getOrPut(key) { LazyListState() }.scrollToItem(0)
                                            }
                                        }
                                        coroutineScope.launch {
                                            chipRowState.animateScrollToItem(index)
                                        }
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                                    shape = RoundedCornerShape(50.dp),
                                    border = null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = when {
                                            isMaterialExpressiveLook -> MaterialTheme.colorScheme.secondaryContainer
                                            usePrimary -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.primaryContainer
                                        },
                                        selectedLabelColor = when {
                                            isMaterialExpressiveLook -> MaterialTheme.colorScheme.onSecondaryContainer
                                            usePrimary -> MaterialTheme.colorScheme.onPrimary
                                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        containerColor = if (isMaterialExpressiveLook) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                        if (showInlineSmsActions) {
                            Surface(
                                color = if (isMaterialExpressiveLook) MaterialTheme.colorScheme.surface else Color.Transparent
                            ) {
                            Row(
                                modifier = Modifier.padding(start = if (isMaterialExpressiveLook) 6.dp else 0.dp, end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                com.modiprincekr.thedialer.view.components.ExpressiveTonalIconButton(
                                    onClick = {
                                        conversations.filter { !it.isRead }.forEach { conv ->
                                            smsVM.markThreadAsRead(conv.threadId)
                                        }
                                    },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    size = 36.dp
                                ) {
                                    Icon(
                                        Icons.Outlined.DoneAll,
                                        contentDescription = "Mark all as read",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box {
                                    com.modiprincekr.thedialer.view.components.ExpressiveTonalIconButton(
                                        onClick = { showTopMenu = true },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 36.dp
                                    ) {
                                        Box {
                                            Icon(
                                                Icons.Default.MoreVert,
                                                contentDescription = "More options",
                                                modifier = Modifier.size(18.dp)
                                            )
                                            if (hasArchivedUnread) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(7.dp)
                                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                                                )
                                            }
                                        }
                                    }
                                    SmsHeaderOverflowMenu(includeMarkAllRead = false)
                                }
                            }
                            }
                        }
                        }
                    }
                    }
                }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = (!isEyeOsGlass || isLandscapeConfig) && !isSelectionMode && isSmsEnabled,
                enter = fadeIn(androidx.compose.animation.core.tween(400)) + scaleIn(androidx.compose.animation.core.tween(400), initialScale = 0.8f),
                exit = fadeOut(androidx.compose.animation.core.tween(400)) + scaleOut(androidx.compose.animation.core.tween(400), targetScale = 0.8f)
            ) {
                val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
                val isSaturatedActive = remember(settingsVer, isDark) { prefs.isSaturatedForTheme(isDark) }
                val isDynamic = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_DYNAMIC_COLORS, true) }
                val usePrimary = isSaturatedActive || !isDynamic
                val fabBg = if (usePrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
                val fabFg = if (isSaturatedActive && isDark) Color.Black else if (usePrimary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                val fabShape = RoundedCornerShape(17.dp)
                val pillNav = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_PILL_NAV, true) }
                val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: ""
                val isNewMessageOpen = (currentRoute.contains("new_message", ignoreCase = true) || com.modiprincekr.thedialer.view.theme.SettingsClickTracker.isNewMessageOpening) && !com.modiprincekr.thedialer.view.theme.SettingsClickTracker.isNewMessageClosing
                val newMessageExpandScale by animateFloatAsState(
                    targetValue = if (isNewMessageOpen) 2.6f else 1f,
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = if (isNewMessageOpen) 600 else 800,
                        easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)
                    ),
                    label = "newMessageExpandScale"
                )
                val newMessageFabElevation by animateDpAsState(
                    targetValue = if (isNewMessageOpen) 12.dp else 6.dp,
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = if (isNewMessageOpen) 600 else 800,
                        easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)
                    ),
                    label = "newMessageFabElevation"
                )

                var fabCoordinates by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
                val baseModifier = Modifier
                    .onGloballyPositioned { coordinates ->
                        fabCoordinates = coordinates
                    }
                    .scale(newMessageExpandScale)
                    .then(
                        if (isLandscape) {
                            Modifier.navigationBarsPadding().padding(bottom = 12.dp, end = 8.dp)
                        } else if (pillNav) {
                            Modifier.navigationBarsPadding().padding(bottom = 92.dp)
                        } else {
                            Modifier.navigationBarsPadding().padding(bottom = 80.dp)
                        }
                    )

                val smsFabGlass = rememberMasterGlass3dState()
                val useSmsFabGlass = smsFabGlass.isFeatureToggledOn
                FloatingActionButton(
                    onClick = {
                        if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                            com.modiprincekr.thedialer.view.components.performAppHaptic(
                                context,
                                prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                            )
                        }
                        fabCoordinates?.let { coords ->
                            val center = coords.boundsInRoot().center
                            val rootSize = coords.findRootCoordinates().size
                            com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordTap(
                                center.x,
                                center.y,
                                rootSize.width.toFloat(),
                                rootSize.height.toFloat()
                            )
                        } ?: com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordNormalized(0.88f, 0.92f)
                        com.modiprincekr.thedialer.view.theme.SettingsClickTracker.isNewMessageClosing = false
                        com.modiprincekr.thedialer.view.theme.SettingsClickTracker.isNewMessageOpening = true
                        com.modiprincekr.thedialer.view.theme.SettingsClickTracker.isNewMessageOpen = true
                        navigator.navigate(NewMessageScreenDestination(initialText = null))
                    },
                    containerColor = if (useSmsFabGlass) Color.Transparent else fabBg,
                    contentColor = fabFg,
                    shape = fabShape,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = if (useSmsFabGlass) 0.dp else newMessageFabElevation,
                        pressedElevation = if (useSmsFabGlass) 0.dp else newMessageFabElevation,
                        focusedElevation = if (useSmsFabGlass) 0.dp else newMessageFabElevation,
                        hoveredElevation = if (useSmsFabGlass) 0.dp else newMessageFabElevation
                    ),
                    modifier = baseModifier.then(
                        if (useSmsFabGlass) {
                            Modifier.applyElementLiquidBlur(
                                state = smsFabGlass,
                                shape = fabShape,
                                showOuterShadow = true,
                                extraTint = fabBg.copy(alpha = 0.74f)
                            )
                        } else Modifier
                    )
                ) {
                    Icon(Icons.Default.AddComment, contentDescription = "New Message")
                }
            }
        },
        containerColor = if (isEyeOsGlass) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0)
    ) { paddingValues ->
        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        AnimatedContent(
            targetState = selectedFilter,
            transitionSpec = {
                val filterKeys = listOf("all", "otp", "finance", "promotions", "unknown", "starred", "scheduled", "contacts", "favourites")
                val fromIdx = filterKeys.indexOf(initialState).let { if (it == -1) 0 else it }
                val toIdx = filterKeys.indexOf(targetState).let { if (it == -1) 0 else it }
                val isForward = toIdx >= fromIdx
                val slideOffset = 240

                if (isForward) {
                    (slideInHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        initialOffsetX = { slideOffset.coerceAtMost(it / 3) }
                    ) + fadeIn(
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    )) togetherWith (slideOutHorizontally(
                        animationSpec = tween(180, easing = FastOutLinearInEasing),
                        targetOffsetX = { -slideOffset.coerceAtMost(it / 3) }
                    ) + fadeOut(
                        animationSpec = tween(180, easing = FastOutLinearInEasing)
                    ))
                } else {
                    (slideInHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        initialOffsetX = { -slideOffset.coerceAtMost(it / 3) }
                    ) + fadeIn(
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    )) togetherWith (slideOutHorizontally(
                        animationSpec = tween(180, easing = FastOutLinearInEasing),
                        targetOffsetX = { slideOffset.coerceAtMost(it / 3) }
                    ) + fadeOut(
                        animationSpec = tween(180, easing = FastOutLinearInEasing)
                    ))
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .clipToBounds(),
            label = "SmsTabAnimatedContent"
        ) { currentFilter ->
            val currentListState = listStates.getOrPut(currentFilter) { LazyListState() }
            ScrollHapticsEffect(currentListState)
            val isScrollingDown = com.modiprincekr.thedialer.view.components.rememberIsScrollingDown(currentListState)
            val currentConversations = remember(activeRawConversations, currentFilter, favoriteNumbers, favoriteNames, customCategories, unreadOnly) {
                filterConversations(currentFilter)
            }
            val (pinnedConvs, unpinnedConvs) = remember(currentConversations, pinnedThreads) {
                currentConversations.partition { pinnedThreads.contains(it.threadId) }
            }
            val (unreadSectionConvs, remainingUnpinnedConvs) = remember(unpinnedConvs, showAllUnreadOnTop) {
                if (showAllUnreadOnTop) {
                    unpinnedConvs.partition { !it.isRead }
                } else {
                    emptyList<SmsConversation>() to unpinnedConvs
                }
            }
            val currentGrouped = remember(remainingUnpinnedConvs) {
                groupConversations(remainingUnpinnedConvs)
            }
            val allScheduled = remember(settingsVer, currentFilter) {
                if (currentFilter == "scheduled") {
                    ScheduledSmsManager.loadEntries(prefs).sortedBy { it.scheduledTime }
                } else emptyList()
            }

            CompositionLocalProvider(
                com.modiprincekr.thedialer.view.components.LocalScrollDirectionIsDown provides isScrollingDown,
                com.modiprincekr.thedialer.view.components.LocalPfpScreen provides "messages"
            ) {
            LazyColumn(
                state = currentListState,
                modifier = Modifier.fillMaxSize().scrollMotionBlur(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (isMaterialExpressiveLook) 168.dp + navBarBottom else 120.dp + navBarBottom
                ),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // Default SMS App Warning Banner
                if (!isDefaultSms) {
                    item(key = "banner_default_sms") {
                        Surface(
                            onClick = {
                                DefaultSmsManager.requestDefaultSms(defaultSmsLauncher, context)
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.Sms,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Set as Default SMS App",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "Allow The Dialer to send, receive, and manage your text messages seamlessly.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                // Permissions prompt banner
                if (isSmsEnabled && !hasSmsPermissions) {
                    item(key = "banner_permissions") {
                        Surface(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_SMS,
                                        Manifest.permission.SEND_SMS,
                                        Manifest.permission.RECEIVE_SMS
                                    )
                                )
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "SMS Permission Required",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        "Tap to grant SMS permissions so The Dialer can display your conversations.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isSmsEnabled) {
                    item(key = "sms_disabled_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 60.dp, horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(72.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.Sms,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                                Text(
                                    "SMS is disabled",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Turn on SMS in settings to view and send messages",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = {
                                        navigator.navigate(SmsSettingsScreenDestination())
                                    },
                                    shape = RoundedCornerShape(100)
                                ) {
                                    Text("Open SMS Settings")
                                }
                            }
                        }
                    }
                } else if (currentFilter == "starred") {
                    // Starred Messages Subsection
                    if (starredMessages.isEmpty()) {
                        if (isLoading || !hasInitialLoaded) {
                            item(key = "loading_state_starred") {
                                SmsLoadingView()
                            }
                        } else {
                            item(key = "empty_state_starred") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 60.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.size(72.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Default.StarOutline,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFFB300),
                                                    modifier = Modifier.size(36.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            "No starred messages",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "Star important messages by long pressing them in any chat",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = starredMessages,
                            key = { _, it -> "starred_${it.message.id}" }
                        ) { index, item ->
                            val isFirst = index == 0
                            val isLast = index == starredMessages.size - 1
                            val cornerRadius = if (isMaterialExpressiveLook) 18.dp else if (isEyeOsGlass) 16.dp else 28.dp
                            val itemShape = if (isMaterialExpressiveLook) {
                                expressiveGroupedItemShape(index, starredMessages.size, 18.dp, 4.dp)
                            } else {
                                RoundedCornerShape(
                                    topStart = if (isFirst) cornerRadius else 0.dp,
                                    topEnd = if (isFirst) cornerRadius else 0.dp,
                                    bottomStart = if (isLast) cornerRadius else 0.dp,
                                    bottomEnd = if (isLast) cornerRadius else 0.dp
                                )
                            }
                            var showStarredMenu by remember { mutableStateOf(false) }
                            var starredCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
                            var starredAvatarCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
                            val recordStarredAvatarClick: () -> Unit = {
                                starredAvatarCoords?.takeIf { it.isAttached }?.let { coords ->
                                    val center = coords.boundsInRoot().center
                                    val rootSize = coords.findRootCoordinates().size
                                    com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordTap(
                                        center.x, center.y, rootSize.width.toFloat(), rootSize.height.toFloat()
                                    )
                                } ?: starredCoords?.takeIf { it.isAttached }?.let { coords ->
                                    val bounds = coords.boundsInRoot()
                                    val rootSize = coords.findRootCoordinates().size
                                    com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordTap(
                                        bounds.left + 38f, bounds.center.y, rootSize.width.toFloat(), rootSize.height.toFloat()
                                    )
                                } ?: com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordNormalized(0.12f, 0.5f)
                            }
                            RivoScrollAnimatedItem(enabled = isScrollAnimEnabled) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        shape = itemShape,
                                        color = if (isEyeOsGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isEyeOsGlass) Modifier.eyeOsGlassSurface(
                                                    shape = itemShape,
                                                    borderWidth = 0.dp
                                                ) else Modifier
                                            )
                                            .onGloballyPositioned { starredCoords = it }
                                            .combinedClickable(
                                                onClick = {
                                                    recordStarredAvatarClick()
                                                    navigator.navigate(
                                                        SmsChatScreenDestination(
                                                            threadId = item.message.threadId,
                                                            address = item.message.address,
                                                            contactName = item.contactName,
                                                            photoUri = item.photoUri
                                                        )
                                                    )
                                                },
                                                onLongClick = {
                                                    showStarredMenu = true
                                                }
                                            )
                                    ) {
                                        Column {
                                            if (!isFirst) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(
                                                        start = if (isEyeOsGlass) 74.dp else 16.dp,
                                                        end = 16.dp
                                                    ),
                                                    color = if (isEyeOsGlass) eyeOsPalette.dividerColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                    thickness = 0.5.dp
                                                )
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (showAvatar) {
                                                    val starredShapeKey = remember(item.message.address) {
                                                        SmsChatCustomizationManager.getPfpShape(prefs, item.message.address)
                                                    }
                                                    val starredBrand = remember(item.message.address, item.contactName, item.photoUri) {
                                                        if (item.photoUri.isNullOrBlank()) BrandLogoResolver.resolve(item.message.address, item.contactName) else null
                                                    }
                                                    Box(modifier = Modifier.onGloballyPositioned { starredAvatarCoords = it }) {
                                                        if (starredBrand != null) {
                                                            BrandLogoAvatar(
                                                                brand = starredBrand,
                                                                size = 48.dp
                                                            )
                                                        } else {
                                                            ExpressiveAvatar(
                                                                name = item.contactName ?: item.message.address,
                                                                photoUri = item.photoUri,
                                                                autoColorAvatars = autoColor,
                                                                obeySolidIcons = false,
                                                                size = 48.dp,
                                                                shapeKey = starredShapeKey
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.width(14.dp))
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = item.contactName ?: item.message.address,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(
                                                                Icons.Default.Star,
                                                                contentDescription = "Starred",
                                                                tint = Color(0xFFFFB300),
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(
                                                                text = if (item.message.date <= 0) "" else formatTimeOnly(item.message.date, use24HourTime),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        text = item.message.body.ifBlank { "MMS Message" },
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    RivoDropdownMenu(
                                        expanded = showStarredMenu,
                                        onDismissRequest = { showStarredMenu = false }
                                    ) {
                                        RivoDropdownMenuItem(
                                            text = "Unstar message",
                                            icon = Icons.Default.StarOutline,
                                            iconTint = Color(0xFFFFB300),
                                            onClick = {
                                                showStarredMenu = false
                                                prefs.setSmsMessageStarred(item.message.id, false)
                                                smsVM.refreshStarredMessages(prefs.getStarredSmsMessages())
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Open in chat",
                                            icon = Icons.AutoMirrored.Outlined.Chat,
                                            iconTint = Color(0xFF2196F3),
                                            onClick = {
                                                showStarredMenu = false
                                                recordStarredAvatarClick()
                                                navigator.navigate(
                                                    SmsChatScreenDestination(
                                                        threadId = item.message.threadId,
                                                        address = item.message.address,
                                                        contactName = item.contactName,
                                                        photoUri = item.photoUri
                                                    )
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                            if (isLast) Spacer(modifier = Modifier.height(12.dp))
                            else if (isMaterialExpressiveLook) Spacer(modifier = Modifier.height(2.dp))
                        }
                    }
                } else if (currentFilter == "scheduled") {
                    if (allScheduled.isEmpty()) {
                        item(key = "empty_state_scheduled") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 60.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(72.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.AccessTime,
                                                contentDescription = null,
                                                tint = Color(0xFF00ACC1),
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        "No scheduled messages",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "Scheduled messages from all chats will appear here",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = allScheduled,
                            key = { _, entry -> "all_sched_${entry.id}" }
                        ) { index, entry ->
                            val isFirst = index == 0
                            val isLast = index == allScheduled.size - 1
                            val cornerRadius = if (isMaterialExpressiveLook) 18.dp else if (isEyeOsGlass) 16.dp else 28.dp
                            val itemShape = if (isMaterialExpressiveLook) {
                                expressiveGroupedItemShape(index, allScheduled.size, 18.dp, 4.dp)
                            } else {
                                RoundedCornerShape(
                                    topStart = if (isFirst) cornerRadius else 0.dp,
                                    topEnd = if (isFirst) cornerRadius else 0.dp,
                                    bottomStart = if (isLast) cornerRadius else 0.dp,
                                    bottomEnd = if (isLast) cornerRadius else 0.dp
                                )
                            }
                            val resolvedContact = remember(entry.address, allContacts) {
                                allContacts.firstOrNull { c ->
                                    c.phoneNumbers.any { p ->
                                        android.telephony.PhoneNumberUtils.compare(context, p, entry.address)
                                    }
                                }
                            }
                            val targetName = resolvedContact?.name?.ifBlank { null } ?: entry.address
                            val targetPhoto = resolvedContact?.photoUri
                            val schedTimeStr = remember(entry.scheduledTime) {
                                val cal = Calendar.getInstance().apply { timeInMillis = entry.scheduledTime }
                                val today = Calendar.getInstance()
                                val isToday = cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                                    cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
                                val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
                                val isTomorrow = cal.get(Calendar.YEAR) == tomorrow.get(Calendar.YEAR) &&
                                    cal.get(Calendar.DAY_OF_YEAR) == tomorrow.get(Calendar.DAY_OF_YEAR)
                                val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(entry.scheduledTime))
                                when {
                                    isToday -> "Today at $timeStr"
                                    isTomorrow -> "Tomorrow at $timeStr"
                                    else -> SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault()).format(Date(entry.scheduledTime))
                                }
                            }
                            RivoScrollAnimatedItem(enabled = isScrollAnimEnabled) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        shape = itemShape,
                                        color = if (isEyeOsGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isEyeOsGlass) Modifier.eyeOsGlassSurface(
                                                    shape = itemShape,
                                                    borderWidth = 0.dp
                                                ) else Modifier
                                            )
                                            .clickable {
                                                navigator.navigate(
                                                    SmsChatScreenDestination(
                                                        threadId = entry.threadId,
                                                        address = entry.address,
                                                        contactName = targetName,
                                                        photoUri = targetPhoto
                                                    )
                                                )
                                            }
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (showAvatar) {
                                                    val schedBrand = remember(entry.address, targetName, targetPhoto) {
                                                        if (targetPhoto.isNullOrBlank()) BrandLogoResolver.resolve(entry.address, targetName) else null
                                                    }
                                                    if (schedBrand != null) {
                                                        BrandLogoAvatar(
                                                            brand = schedBrand,
                                                            size = 46.dp
                                                        )
                                                    } else {
                                                        RivoAvatar(
                                                            name = targetName,
                                                            photoUri = targetPhoto,
                                                            autoColorAvatars = autoColor,
                                                            obeySolidIcons = false,
                                                            size = 46.dp
                                                        )
                                                    }
                                                    Spacer(Modifier.width(12.dp))
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = targetName,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.AccessTime,
                                                                contentDescription = null,
                                                                tint = Color(0xFF00ACC1),
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = schedTimeStr,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color(0xFF00ACC1),
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        text = entry.body,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TextButton(
                                                    onClick = {
                                                        ScheduledSmsManager.removeEntry(context, prefs, entry.id)
                                                        Toast.makeText(context, "Cancelled scheduled message", Toast.LENGTH_SHORT).show()
                                                    },
                                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                                ) {
                                                    Text("Cancel", style = MaterialTheme.typography.labelMedium)
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Button(
                                                    onClick = {
                                                        ScheduledSmsManager.removeEntry(context, prefs, entry.id)
                                                        smsVM.sendMessage(entry.address, entry.body, entry.subId) { success ->
                                                            if (success) {
                                                                Toast.makeText(context, "Message sent", Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                Toast.makeText(context, "Failed to send message", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(50),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                                ) {
                                                    Text("Send now", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                    if (!isLast && !isMaterialExpressiveLook) {
                                        HorizontalDivider(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(horizontal = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                            thickness = 0.5.dp
                                        )
                                    }
                                }
                            }
                            if (isLast) Spacer(modifier = Modifier.height(12.dp))
                            else if (isMaterialExpressiveLook) Spacer(modifier = Modifier.height(2.dp))
                        }
                    }
                } else {
                    if (currentFilter == "finance") {
                        item(key = "finance_live_equation_card") {
                            com.modiprincekr.thedialer.view.components.FinanceEquationCard(
                                onTransactionClick = { tx ->
                                    val targetIdx = currentConversations.indexOfFirst { conv ->
                                        (tx.smsId != null && conv.threadId == tx.smsId) ||
                                        (conv.address.isNotBlank() && tx.accountLabel.contains(conv.address, ignoreCase = true)) ||
                                        conv.snippet.contains(com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository.formatDelta(tx.amount))
                                    }
                                    if (targetIdx >= 0) {
                                        coroutineScope.launch {
                                            currentListState.animateScrollToItem(targetIdx + 1)
                                        }
                                    }
                                }
                            )
                        }
                    }

                    if (showSmartActionCards && currentFilter == "all" && searchQuery.isBlank() && smartActionCards.isNotEmpty()) {
                        item(key = "smart_action_cards_carousel") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Smart Reminders & Actions",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(horizontal = 2.dp)
                                ) {
                                    items(
                                        items = smartActionCards,
                                        key = { it.id }
                                    ) { card ->
                                        val matchedConv = activeRawConversations.firstOrNull {
                                            it.threadId == card.threadId || it.address == card.address
                                        }
                                        SmartActionCardItem(
                                            card = card,
                                            modifier = Modifier.width(288.dp),
                                            onCardClick = {
                                                navigator.navigate(
                                                    SmsChatScreenDestination(
                                                        threadId = matchedConv?.threadId ?: card.threadId,
                                                        address = matchedConv?.address ?: card.address,
                                                        contactName = matchedConv?.contactName,
                                                        photoUri = matchedConv?.photoUri
                                                    )
                                                )
                                            },
                                            onDismiss = {
                                                coroutineScope.launch {
                                                    SmartSmsFlowEngine.dismissCard(context, card.id)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Empty or loading state for conversations
                    if (currentConversations.isEmpty()) {
                        if (isLoading || !hasInitialLoaded) {
                            item(key = "loading_state_$currentFilter") {
                                SmsLoadingView()
                            }
                        } else {
                            item(key = "empty_state_$currentFilter") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 60.dp)
                                        .animateItem(
                                            fadeInSpec = tween(260, easing = FastOutSlowInEasing),
                                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy),
                                            fadeOutSpec = tween(180, easing = FastOutLinearInEasing)
                                        ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(72.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.AutoMirrored.Outlined.Chat,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        if (currentFilter == "finance") "No financial transactions detected yet" else if (searchQuery.isNotBlank()) "No conversations match '$searchQuery'" else "No messages yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "Start a conversation by tapping the button below",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                    // Pinned conversations container (above all other containers)
                    if (pinnedConvs.isNotEmpty()) {
                        item(key = "header_${currentFilter}_pinned", contentType = "sectionHeader") {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .animateItem(
                                        fadeInSpec = null,
                                        placementSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy),
                                        fadeOutSpec = tween(450, easing = FastOutLinearInEasing)
                                    )
                            ) {
                                RivoSectionHeader(title = "Pinned")
                            }
                        }

                        itemsIndexed(
                            items = pinnedConvs,
                            key = { _, it -> "pinned_${it.threadId}" },
                            contentType = { _, _ -> "conversationItem" }
                        ) { index, conv ->
                            val isFirst = index == 0
                            val isLast = index == pinnedConvs.size - 1
                            val cornerRadius = if (isMaterialExpressiveLook) 18.dp else if (isEyeOsGlass) 16.dp else 28.dp
                            val itemShape = if (isMaterialExpressiveLook) {
                                expressiveGroupedItemShape(index, pinnedConvs.size, 18.dp, 4.dp)
                            } else {
                                RoundedCornerShape(
                                    topStart = if (isFirst) cornerRadius else 0.dp,
                                    topEnd = if (isFirst) cornerRadius else 0.dp,
                                    bottomStart = if (isLast) cornerRadius else 0.dp,
                                    bottomEnd = if (isLast) cornerRadius else 0.dp
                                )
                            }
                            val isSelected = selectedThreadIds.contains(conv.threadId)
                            val isPinned = true
                            val isMuted = prefs.isSmsMuted(conv.address)
                            var showConversationMenu by remember { mutableStateOf(false) }

                            val handleSwipeAction: (String) -> Unit = { actionKey ->
                                when (actionKey) {
                                    "call" -> makeCall(context, conv.address, null)
                                    "read" -> smsVM.markThreadAsRead(conv.threadId)
                                    "delete" -> threadToDelete = conv
                                }
                            }

                            RivoScrollAnimatedItem(enabled = isScrollAnimEnabled) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        shape = itemShape,
                                        color = if (isEyeOsGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isEyeOsGlass) Modifier.eyeOsGlassSurface(
                                                    shape = itemShape,
                                                    borderWidth = 0.dp
                                                ) else Modifier
                                            )
                                    ) {
                                        Column {
                                            if (!isFirst && !isMaterialExpressiveLook) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(
                                                        start = if (isEyeOsGlass) 74.dp else 16.dp,
                                                        end = 16.dp
                                                    ),
                                                    color = if (isEyeOsGlass) eyeOsPalette.dividerColor
                                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                    thickness = 0.5.dp
                                                )
                                            }
                                            SwipeableItemContainer(
                                                modifier = Modifier.animateItem(
                                                    fadeInSpec = tween(400, easing = FastOutSlowInEasing),
                                                    placementSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy),
                                                    fadeOutSpec = tween(450, easing = FastOutLinearInEasing)
                                                ),
                                                leftAction = leftSwipeActionItem,
                                                rightAction = rightSwipeActionItem,
                                                onSwipeLeft = { handleSwipeAction(swipeLeftAction) },
                                                onSwipeRight = { handleSwipeAction(swipeRightAction) },
                                                enabled = !isSelectionMode,
                                                shape = itemShape
                                            ) {
                                                ConversationItemRow(
                                                    conversation = conv,
                                                    timeStr = if (conv.date <= 0) "" else formatDate(conv.date, use24HourTime),
                                                    isSelected = isSelected,
                                                    isSelectionMode = isSelectionMode,
                                                    autoColor = autoColor,
                                                    showAvatar = showAvatar,
                                                    isPinned = isPinned,
                                                    isMuted = isMuted,
                                                    shape = itemShape,
                                                    onClick = {
                                                        if (isSelectionMode) {
                                                            if (isSelected) selectedThreadIds.remove(conv.threadId)
                                                            else selectedThreadIds.add(conv.threadId)
                                                        } else {
                                                            if (conv.threadId > 0) {
                                                                smsVM.loadThreadMessages(conv.threadId)
                                                            }
                                                            navigator.navigate(
                                                                SmsChatScreenDestination(
                                                                    threadId = conv.threadId,
                                                                    address = conv.address,
                                                                    contactName = conv.contactName,
                                                                    photoUri = conv.photoUri
                                                                )
                                                            )
                                                        }
                                                    },
                                                    onLongClick = {
                                                        if (isSelectionMode) {
                                                            if (isSelected) selectedThreadIds.remove(conv.threadId)
                                                            else selectedThreadIds.add(conv.threadId)
                                                        } else {
                                                            showConversationMenu = true
                                                        }
                                                    },
                                                    onAvatarClick = {
                                                        if (!isSelectionMode) {
                                                            navigator.navigate(
                                                                ContactDetailsScreenDestination(
                                                                    phoneNumber = conv.address
                                                                )
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    val tm = remember(context) { context.getSystemService(android.content.Context.TELECOM_SERVICE) as? TelecomManager }
                                    val accounts = try { tm?.callCapablePhoneAccounts } catch (_: Throwable) { null } ?: emptyList()
                                    val hasTwoSims = accounts.size >= 2
                                    val account1 = getPhoneAccountForSimSlot(context, accounts, 0)
                                    val account2 = getPhoneAccountForSimSlot(context, accounts, 1)

                                    RivoDropdownMenu(
                                        expanded = showConversationMenu,
                                        onDismissRequest = { showConversationMenu = false }
                                    ) {
                                        RivoDropdownMenuItem(
                                            text = "Call",
                                            icon = Icons.Default.Call,
                                            iconTint = Color(0xFF4CAF50),
                                            onClick = {
                                                showConversationMenu = false
                                                makeCall(context, conv.address, null)
                                            },
                                            trailingContent = if (hasTwoSims && conv.address.isNotBlank()) {
                                                {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Surface(
                                                            onClick = {
                                                                showConversationMenu = false
                                                                makeCall(context, conv.address, account1)
                                                            },
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                            modifier = Modifier.size(width = 36.dp, height = 32.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                SimSlotBadge(slot = 0)
                                                            }
                                                        }
                                                        Surface(
                                                            onClick = {
                                                                showConversationMenu = false
                                                                makeCall(context, conv.address, account2)
                                                            },
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                            modifier = Modifier.size(width = 36.dp, height = 32.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                SimSlotBadge(slot = 1)
                                                            }
                                                        }
                                                    }
                                                }
                                            } else null
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Float",
                                            icon = Icons.Outlined.PictureInPicture,
                                            iconTint = Color(0xFF00ACC1),
                                            onClick = {
                                                showConversationMenu = false
                                                if (!android.provider.Settings.canDrawOverlays(context)) {
                                                    try {
                                                        val intent = android.content.Intent(
                                                            android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                            android.net.Uri.parse("package:${context.packageName}")
                                                        )
                                                        context.startActivity(intent)
                                                    } catch (_: Exception) {}
                                                } else {
                                                    FloatingSmsService.start(
                                                        context = context,
                                                        threadId = conv.threadId,
                                                        address = conv.address,
                                                        contactName = conv.contactName,
                                                        photoUri = conv.photoUri
                                                    )
                                                }
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = if (isPinned) "Unpin chat" else "Pin chat",
                                            icon = Icons.Default.PushPin,
                                            iconTint = Color(0xFFFF9800),
                                            onClick = {
                                                showConversationMenu = false
                                                prefs.setSmsThreadPinned(conv.threadId, !isPinned)
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = if (isMuted) "Unmute notifications" else "Mute notifications",
                                            icon = if (isMuted) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                            iconTint = Color(0xFF9C27B0),
                                            onClick = {
                                                showConversationMenu = false
                                                prefs.setSmsMuted(conv.address, !isMuted)
                                                Toast.makeText(context, if (isMuted) "Unmuted ${conv.contactName ?: conv.address}" else "Muted notifications from ${conv.contactName ?: conv.address}", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = if (conv.isRead) "Mark as unread" else "Mark as read",
                                            icon = if (conv.isRead) Icons.Outlined.MarkChatUnread else Icons.Outlined.MarkChatRead,
                                            iconTint = Color(0xFF3F51B5),
                                            onClick = {
                                                showConversationMenu = false
                                                if (conv.isRead) {
                                                    smsVM.markThreadAsUnread(conv.threadId)
                                                } else {
                                                    smsVM.markThreadAsRead(conv.threadId)
                                                }
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Select",
                                            icon = Icons.Default.CheckBox,
                                            iconTint = Color(0xFF2196F3),
                                            onClick = {
                                                showConversationMenu = false
                                                selectedThreadIds.add(conv.threadId)
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Block number",
                                            icon = Icons.Outlined.Block,
                                            iconTint = Color(0xFFFF5722),
                                            isDestructive = true,
                                            onClick = {
                                                showConversationMenu = false
                                                com.modiprincekr.thedialer.controller.util.BlockedNumbersManager.block(context, prefs, conv.address)
                                                Toast.makeText(context, "Blocked ${conv.contactName ?: conv.address}", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = if (prefs.isSmsThreadArchived(conv.threadId)) "Unarchive" else "Archive",
                                            icon = Icons.Outlined.Archive,
                                            iconTint = Color(0xFF673AB7),
                                            onClick = {
                                                showConversationMenu = false
                                                val currentlyArchived = prefs.isSmsThreadArchived(conv.threadId)
                                                prefs.setSmsThreadArchived(conv.threadId, !currentlyArchived)
                                                Toast.makeText(
                                                    context,
                                                    if (currentlyArchived) "Unarchived chat" else "Chat archived",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        )
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Delete",
                                            icon = Icons.Outlined.Delete,
                                            iconTint = MaterialTheme.colorScheme.error,
                                            isDestructive = true,
                                            onClick = {
                                                showConversationMenu = false
                                                threadToDelete = conv
                                            }
                                        )
                                    }
                                }
                            }
                            if (isLast) Spacer(modifier = Modifier.height(12.dp))
                            else if (isMaterialExpressiveLook) Spacer(modifier = Modifier.height(2.dp))
                        }
                    }

                    // Dedicated Unread section when "Show all unread messages on top" is enabled
                    if (unreadSectionConvs.isNotEmpty()) {
                        item(key = "header_${currentFilter}_unread", contentType = "sectionHeader") {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .animateItem(
                                        fadeInSpec = null,
                                        placementSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy),
                                        fadeOutSpec = tween(450, easing = FastOutLinearInEasing)
                                    )
                            ) {
                                RivoSectionHeader(title = "Unread")
                            }
                        }

                        itemsIndexed(
                            items = unreadSectionConvs,
                            key = { _, it -> "unread_${it.threadId}" },
                            contentType = { _, _ -> "conversationItem" }
                        ) { index, conv ->
                            val isFirst = index == 0
                            val isLast = index == unreadSectionConvs.size - 1
                            val cornerRadius = if (isMaterialExpressiveLook) 18.dp else if (isEyeOsGlass) 16.dp else 28.dp
                            val itemShape = if (isMaterialExpressiveLook) {
                                expressiveGroupedItemShape(index, unreadSectionConvs.size, 18.dp, 4.dp)
                            } else {
                                RoundedCornerShape(
                                    topStart = if (isFirst) cornerRadius else 0.dp,
                                    topEnd = if (isFirst) cornerRadius else 0.dp,
                                    bottomStart = if (isLast) cornerRadius else 0.dp,
                                    bottomEnd = if (isLast) cornerRadius else 0.dp
                                )
                            }
                            val isSelected = selectedThreadIds.contains(conv.threadId)
                            val isMuted = prefs.isSmsMuted(conv.address)
                            var showConversationMenu by remember { mutableStateOf(false) }

                            val handleSwipeAction: (String) -> Unit = { actionKey ->
                                when (actionKey) {
                                    "call" -> makeCall(context, conv.address, null)
                                    "read" -> smsVM.markThreadAsRead(conv.threadId)
                                    "delete" -> threadToDelete = conv
                                }
                            }

                            RivoScrollAnimatedItem(enabled = isScrollAnimEnabled) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        shape = itemShape,
                                        color = if (isEyeOsGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isEyeOsGlass) Modifier.eyeOsGlassSurface(
                                                    shape = itemShape,
                                                    borderWidth = 0.dp
                                                ) else Modifier
                                            )
                                    ) {
                                        Column {
                                            if (!isFirst && !isMaterialExpressiveLook) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(
                                                        start = if (isEyeOsGlass) 74.dp else 16.dp,
                                                        end = 16.dp
                                                    ),
                                                    color = if (isEyeOsGlass) eyeOsPalette.dividerColor
                                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                    thickness = 0.5.dp
                                                )
                                            }
                                            SwipeableItemContainer(
                                                modifier = Modifier.animateItem(
                                                    fadeInSpec = tween(400, easing = FastOutSlowInEasing),
                                                    placementSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy),
                                                    fadeOutSpec = tween(450, easing = FastOutLinearInEasing)
                                                ),
                                                leftAction = leftSwipeActionItem,
                                                rightAction = rightSwipeActionItem,
                                                onSwipeLeft = { handleSwipeAction(swipeLeftAction) },
                                                onSwipeRight = { handleSwipeAction(swipeRightAction) },
                                                enabled = !isSelectionMode,
                                                shape = itemShape
                                            ) {
                                                ConversationItemRow(
                                                    conversation = conv,
                                                    timeStr = if (conv.date <= 0) "" else formatDate(conv.date, use24HourTime),
                                                    isSelected = isSelected,
                                                    isSelectionMode = isSelectionMode,
                                                    autoColor = autoColor,
                                                    showAvatar = showAvatar,
                                                    isPinned = false,
                                                    isMuted = isMuted,
                                                    shape = itemShape,
                                                    onClick = {
                                                        if (isSelectionMode) {
                                                            if (isSelected) selectedThreadIds.remove(conv.threadId)
                                                            else selectedThreadIds.add(conv.threadId)
                                                        } else {
                                                            if (conv.threadId > 0) {
                                                                smsVM.loadThreadMessages(conv.threadId)
                                                            }
                                                            navigator.navigate(
                                                                SmsChatScreenDestination(
                                                                    threadId = conv.threadId,
                                                                    address = conv.address,
                                                                    contactName = conv.contactName,
                                                                    photoUri = conv.photoUri
                                                                )
                                                            )
                                                        }
                                                    },
                                                    onLongClick = {
                                                        if (isSelectionMode) {
                                                            if (isSelected) selectedThreadIds.remove(conv.threadId)
                                                            else selectedThreadIds.add(conv.threadId)
                                                        } else {
                                                            showConversationMenu = true
                                                        }
                                                    },
                                                    onAvatarClick = {
                                                        navigator.navigate(
                                                            ContactDetailsScreenDestination(
                                                                phoneNumber = conv.address
                                                            )
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    RivoDropdownMenu(
                                        expanded = showConversationMenu,
                                        onDismissRequest = { showConversationMenu = false }
                                    ) {
                                        RivoDropdownMenuItem(
                                            text = "Pin chat",
                                            icon = Icons.Default.PushPin,
                                            iconTint = Color(0xFFFF9800),
                                            onClick = {
                                                showConversationMenu = false
                                                prefs.setSmsThreadPinned(conv.threadId, true)
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Mark as read",
                                            icon = Icons.Outlined.MarkChatRead,
                                            iconTint = Color(0xFF3F51B5),
                                            onClick = {
                                                showConversationMenu = false
                                                smsVM.markThreadAsRead(conv.threadId)
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Archive",
                                            icon = Icons.Outlined.Archive,
                                            iconTint = Color(0xFF673AB7),
                                            onClick = {
                                                showConversationMenu = false
                                                prefs.setSmsThreadArchived(conv.threadId, true)
                                                Toast.makeText(context, "Chat archived", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Delete",
                                            icon = Icons.Outlined.Delete,
                                            iconTint = MaterialTheme.colorScheme.error,
                                            isDestructive = true,
                                            onClick = {
                                                showConversationMenu = false
                                                threadToDelete = conv
                                            }
                                        )
                                    }
                                }
                            }
                            if (isLast) Spacer(modifier = Modifier.height(12.dp))
                            else if (isMaterialExpressiveLook) Spacer(modifier = Modifier.height(2.dp))
                        }
                    }

                    // Conversation items grouped by date header
                    currentGrouped.forEach { (header, convsInGroup) ->
                        if (header.isNotBlank()) {
                            item(key = "header_${currentFilter}_$header", contentType = "sectionHeader") {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .animateItem(
                                            fadeInSpec = null,
                                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy),
                                            fadeOutSpec = tween(450, easing = FastOutLinearInEasing)
                                        )
                                ) {
                                    RivoSectionHeader(title = header)
                                }
                            }
                        }

                        itemsIndexed(
                            items = convsInGroup,
                            key = { _, it -> it.threadId },
                            contentType = { _, _ -> "conversationItem" }
                        ) { index, conv ->
                            val isFirst = index == 0
                            val isLast = index == convsInGroup.size - 1
                            val cornerRadius = if (isMaterialExpressiveLook) 18.dp else if (isEyeOsGlass) 16.dp else 28.dp
                            val itemShape = if (isMaterialExpressiveLook) {
                                expressiveGroupedItemShape(index, convsInGroup.size, 18.dp, 4.dp)
                            } else {
                                RoundedCornerShape(
                                    topStart = if (isFirst) cornerRadius else 0.dp,
                                    topEnd = if (isFirst) cornerRadius else 0.dp,
                                    bottomStart = if (isLast) cornerRadius else 0.dp,
                                    bottomEnd = if (isLast) cornerRadius else 0.dp
                                )
                            }
                            val isSelected = selectedThreadIds.contains(conv.threadId)
                            val isPinned = pinnedThreads.contains(conv.threadId)
                            val isMuted = prefs.isSmsMuted(conv.address)
                            var showConversationMenu by remember { mutableStateOf(false) }

                            val handleSwipeAction: (String) -> Unit = { actionKey ->
                                when (actionKey) {
                                    "call" -> makeCall(context, conv.address, null)
                                    "read" -> smsVM.markThreadAsRead(conv.threadId)
                                    "delete" -> threadToDelete = conv
                                }
                            }

                            RivoScrollAnimatedItem(enabled = isScrollAnimEnabled) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        shape = itemShape,
                                        color = if (isEyeOsGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isEyeOsGlass) Modifier.eyeOsGlassSurface(
                                                    shape = itemShape,
                                                    borderWidth = 0.dp
                                                ) else Modifier
                                            )
                                    ) {
                                        Column {
                                            if (!isFirst && !isMaterialExpressiveLook) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(
                                                        start = if (isEyeOsGlass) 74.dp else 16.dp,
                                                        end = 16.dp
                                                    ),
                                                    color = if (isEyeOsGlass) eyeOsPalette.dividerColor
                                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                    thickness = 0.5.dp
                                                )
                                            }
                                            SwipeableItemContainer(
                                                modifier = Modifier.animateItem(
                                                    fadeInSpec = tween(400, easing = FastOutSlowInEasing),
                                                    placementSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy),
                                                    fadeOutSpec = tween(450, easing = FastOutLinearInEasing)
                                                ),
                                                leftAction = leftSwipeActionItem,
                                                rightAction = rightSwipeActionItem,
                                                onSwipeLeft = { handleSwipeAction(swipeLeftAction) },
                                                onSwipeRight = { handleSwipeAction(swipeRightAction) },
                                                enabled = !isSelectionMode,
                                                shape = itemShape
                                            ) {
                                                ConversationItemRow(
                                                    conversation = conv,
                                                    timeStr = if (conv.date <= 0) "" else formatTimeOnly(conv.date, use24HourTime),
                                                    isSelected = isSelected,
                                                    isSelectionMode = isSelectionMode,
                                                    autoColor = autoColor,
                                                    showAvatar = showAvatar,
                                                    isPinned = isPinned,
                                                    isMuted = isMuted,
                                                    shape = itemShape,
                                                    onClick = {
                                                        if (isSelectionMode) {
                                                            if (isSelected) selectedThreadIds.remove(conv.threadId)
                                                            else selectedThreadIds.add(conv.threadId)
                                                        } else {
                                                            if (conv.threadId > 0) {
                                                                smsVM.loadThreadMessages(conv.threadId)
                                                            }
                                                            navigator.navigate(
                                                                SmsChatScreenDestination(
                                                                    threadId = conv.threadId,
                                                                    address = conv.address,
                                                                    contactName = conv.contactName,
                                                                    photoUri = conv.photoUri
                                                                )
                                                            )
                                                        }
                                                    },
                                                    onLongClick = {
                                                        if (isSelectionMode) {
                                                            if (isSelected) selectedThreadIds.remove(conv.threadId)
                                                            else selectedThreadIds.add(conv.threadId)
                                                        } else {
                                                            showConversationMenu = true
                                                        }
                                                    },
                                                    onAvatarClick = {
                                                        if (!isSelectionMode) {
                                                            navigator.navigate(
                                                                ContactDetailsScreenDestination(
                                                                    phoneNumber = conv.address
                                                                )
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    val tm = remember(context) { context.getSystemService(android.content.Context.TELECOM_SERVICE) as? TelecomManager }
                                    val accounts = try { tm?.callCapablePhoneAccounts } catch (_: Throwable) { null } ?: emptyList()
                                    val hasTwoSims = accounts.size >= 2
                                    val account1 = getPhoneAccountForSimSlot(context, accounts, 0)
                                    val account2 = getPhoneAccountForSimSlot(context, accounts, 1)

                                    RivoDropdownMenu(
                                        expanded = showConversationMenu,
                                        onDismissRequest = { showConversationMenu = false }
                                    ) {
                                        RivoDropdownMenuItem(
                                            text = "Call",
                                            icon = Icons.Default.Call,
                                            iconTint = Color(0xFF4CAF50),
                                            onClick = {
                                                showConversationMenu = false
                                                makeCall(context, conv.address, null)
                                            },
                                            trailingContent = if (hasTwoSims && conv.address.isNotBlank()) {
                                                {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Surface(
                                                            onClick = {
                                                                showConversationMenu = false
                                                                makeCall(context, conv.address, account1)
                                                            },
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                            modifier = Modifier.size(width = 36.dp, height = 32.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                SimSlotBadge(slot = 0)
                                                            }
                                                        }
                                                        Surface(
                                                            onClick = {
                                                                showConversationMenu = false
                                                                makeCall(context, conv.address, account2)
                                                            },
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                            modifier = Modifier.size(width = 36.dp, height = 32.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                SimSlotBadge(slot = 1)
                                                            }
                                                        }
                                                    }
                                                }
                                            } else null
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Float",
                                            icon = Icons.Outlined.PictureInPicture,
                                            iconTint = Color(0xFF00ACC1),
                                            onClick = {
                                                showConversationMenu = false
                                                if (!android.provider.Settings.canDrawOverlays(context)) {
                                                    try {
                                                        val intent = android.content.Intent(
                                                            android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                            android.net.Uri.parse("package:${context.packageName}")
                                                        )
                                                        context.startActivity(intent)
                                                    } catch (_: Exception) {}
                                                } else {
                                                    FloatingSmsService.start(
                                                        context = context,
                                                        threadId = conv.threadId,
                                                        address = conv.address,
                                                        contactName = conv.contactName,
                                                        photoUri = conv.photoUri
                                                    )
                                                }
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = if (isPinned) "Unpin chat" else "Pin chat",
                                            icon = Icons.Default.PushPin,
                                            iconTint = Color(0xFFFF9800),
                                            onClick = {
                                                showConversationMenu = false
                                                prefs.setSmsThreadPinned(conv.threadId, !isPinned)
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = if (isMuted) "Unmute notifications" else "Mute notifications",
                                            icon = if (isMuted) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                            iconTint = Color(0xFF9C27B0),
                                            onClick = {
                                                showConversationMenu = false
                                                prefs.setSmsMuted(conv.address, !isMuted)
                                                Toast.makeText(context, if (isMuted) "Unmuted ${conv.contactName ?: conv.address}" else "Muted notifications from ${conv.contactName ?: conv.address}", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = if (conv.isRead) "Mark as unread" else "Mark as read",
                                            icon = if (conv.isRead) Icons.Outlined.MarkChatUnread else Icons.Outlined.MarkChatRead,
                                            iconTint = Color(0xFF3F51B5),
                                            onClick = {
                                                showConversationMenu = false
                                                if (conv.isRead) {
                                                    smsVM.markThreadAsUnread(conv.threadId)
                                                } else {
                                                    smsVM.markThreadAsRead(conv.threadId)
                                                }
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Select",
                                            icon = Icons.Default.CheckBox,
                                            iconTint = Color(0xFF2196F3),
                                            onClick = {
                                                showConversationMenu = false
                                                selectedThreadIds.add(conv.threadId)
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Block number",
                                            icon = Icons.Outlined.Block,
                                            iconTint = Color(0xFFFF5722),
                                            isDestructive = true,
                                            onClick = {
                                                showConversationMenu = false
                                                com.modiprincekr.thedialer.controller.util.BlockedNumbersManager.block(context, prefs, conv.address)
                                                Toast.makeText(context, "Blocked ${conv.contactName ?: conv.address}", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = if (prefs.isSmsThreadArchived(conv.threadId)) "Unarchive" else "Archive",
                                            icon = Icons.Outlined.Archive,
                                            iconTint = Color(0xFF673AB7),
                                            onClick = {
                                                showConversationMenu = false
                                                val currentlyArchived = prefs.isSmsThreadArchived(conv.threadId)
                                                prefs.setSmsThreadArchived(conv.threadId, !currentlyArchived)
                                                Toast.makeText(
                                                    context,
                                                    if (currentlyArchived) "Unarchived chat" else "Chat archived",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        )
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Delete",
                                            icon = Icons.Outlined.Delete,
                                            iconTint = MaterialTheme.colorScheme.error,
                                            isDestructive = true,
                                            onClick = {
                                                showConversationMenu = false
                                                threadToDelete = conv
                                            }
                                        )
                                    }
                                }
                            }
                            if (isLast) Spacer(modifier = Modifier.height(12.dp))
                            else if (isMaterialExpressiveLook) Spacer(modifier = Modifier.height(2.dp))
                        }
                    }
                }
            }
            }
        }
    }
    }
    }

    // Delete single thread confirmation (Trash vs permanent delete with Default SMS check)
    threadToDelete?.let { conv ->
        val moveToTrash = prefs.getBoolean(PreferenceManager.KEY_SMS_MOVE_TO_TRASH, true)
        AlertDialog(
            onDismissRequest = { threadToDelete = null },
            icon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(if (moveToTrash) "Move to trash?" else "Delete conversation?") },
            text = {
                Text(
                    if (moveToTrash) "Move conversation with ${conv.contactName ?: conv.address} to trash?"
                    else "Delete conversation with ${conv.contactName ?: conv.address}? All messages in this conversation will be permanently deleted."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val tid = conv.threadId
                        threadToDelete = null
                        if (moveToTrash) {
                            com.modiprincekr.thedialer.view.components.LiquidRippleController.triggerCentered(
                                context,
                                com.modiprincekr.thedialer.view.components.RippleTrigger.DELETE_ITEMS,
                                prefs
                            )
                            locallyHiddenThreads.add(tid)
                            prefs.setSmsThreadInTrash(tid, true)
                            Toast.makeText(context, "Moved to trash", Toast.LENGTH_SHORT).show()
                        } else if (!DefaultSmsManager.isDefaultSms(context)) {
                            showDefaultSmsRequiredDialog = true
                        } else {
                            com.modiprincekr.thedialer.view.components.LiquidRippleController.triggerCentered(
                                context,
                                com.modiprincekr.thedialer.view.components.RippleTrigger.DELETE_ITEMS,
                                prefs
                            )
                            locallyHiddenThreads.add(tid)
                            smsVM.deleteThread(tid) { success ->
                                if (!success) {
                                    locallyHiddenThreads.remove(tid)
                                    Toast.makeText(context, "Could not delete conversation", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (moveToTrash) "Move to trash" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { threadToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete multiple selected threads confirmation
    if (showDeleteMultipleDialog) {
        val moveToTrash = prefs.getBoolean(PreferenceManager.KEY_SMS_MOVE_TO_TRASH, true)
        AlertDialog(
            onDismissRequest = { showDeleteMultipleDialog = false },
            icon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(if (moveToTrash) "Move ${selectedThreadIds.size} conversations to trash?" else "Delete ${selectedThreadIds.size} conversations?") },
            text = {
                Text(
                    if (moveToTrash) "Selected conversations will be moved to trash."
                    else "All messages in the selected conversations will be permanently deleted."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toDelete = selectedThreadIds.toList()
                        selectedThreadIds.clear()
                        manualEditMode = false
                        showDeleteMultipleDialog = false
                        if (moveToTrash) {
                            locallyHiddenThreads.addAll(toDelete)
                            toDelete.forEach { prefs.setSmsThreadInTrash(it, true) }
                            Toast.makeText(context, "${toDelete.size} conversation(s) moved to trash", Toast.LENGTH_SHORT).show()
                        } else if (!DefaultSmsManager.isDefaultSms(context)) {
                            showDefaultSmsRequiredDialog = true
                        } else {
                            locallyHiddenThreads.addAll(toDelete)
                            smsVM.deleteMultipleThreads(toDelete) { success ->
                                if (!success) {
                                    locallyHiddenThreads.removeAll(toDelete.toSet())
                                    Toast.makeText(context, "Could not delete selected conversations", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (moveToTrash) "Move to trash" else "Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteMultipleDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Default SMS App Required Dialog
    if (showDefaultSmsRequiredDialog) {
        AlertDialog(
            onDismissRequest = { showDefaultSmsRequiredDialog = false },
            icon = { Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Default SMS app required") },
            text = { Text("Android requires The Dialer to be set as the default SMS app to permanently delete messages or conversations from your device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDefaultSmsRequiredDialog = false
                        DefaultSmsManager.requestDefaultSms(defaultSmsLauncher, context)
                    }
                ) {
                    Text("Set as default")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDefaultSmsRequiredDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Block multiple selected threads confirmation
    if (showBlockMultipleDialog) {
        AlertDialog(
            onDismissRequest = { showBlockMultipleDialog = false },
            icon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Block ${selectedThreadIds.size} conversations?") },
            text = { Text("Calls and messages from the selected numbers will be blocked.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toBlock = conversations.filter { it.threadId in selectedThreadIds }
                        toBlock.forEach { conv ->
                            if (conv.address.isNotBlank()) {
                                BlockedNumbersManager.block(context, prefs, conv.address)
                            }
                        }
                        selectedThreadIds.clear()
                        manualEditMode = false
                        showBlockMultipleDialog = false
                        Toast.makeText(context, "Blocked selected conversations", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Block")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockMultipleDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SelectionActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(20.dp),
            tint = if (enabled) tint else tint.copy(alpha = 0.38f)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (enabled) tint else tint.copy(alpha = 0.38f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ConversationItemRow(
    conversation: SmsConversation,
    timeStr: String,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    autoColor: Boolean,
    showAvatar: Boolean = true,
    isPinned: Boolean = false,
    isMuted: Boolean = false,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp),
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    val isEyeOsDark = eyeOsIsDark()
    val eyeOsAccent = EyeOsColors.accentBlue(isEyeOsDark)
    val draft = remember(conversation.threadId, conversation.address, settingsVer) {
        prefs.getSmsDraft(conversation.threadId, conversation.address)
    }
    val targetBgColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        !isEyeOsGlass && !conversation.isRead -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> Color.Transparent
    }
    val animatedBgColor by androidx.compose.animation.animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = androidx.compose.animation.core.tween(400),
        label = "ConversationRowBgAnim"
    )

    var rowCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var avatarCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }

    val recordAvatarClick: () -> Unit = {
        avatarCoords?.takeIf { it.isAttached }?.let { coords ->
            val center = coords.boundsInRoot().center
            val rootSize = coords.findRootCoordinates().size
            com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordTap(
                center.x, center.y, rootSize.width.toFloat(), rootSize.height.toFloat()
            )
        } ?: rowCoords?.takeIf { it.isAttached }?.let { coords ->
            val bounds = coords.boundsInRoot()
            val rootSize = coords.findRootCoordinates().size
            com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordTap(
                bounds.left + 38f, bounds.center.y, rootSize.width.toFloat(), rootSize.height.toFloat()
            )
        } ?: com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordNormalized(0.12f, 0.5f)
    }

    Surface(
        shape = shape,
        color = animatedBgColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { rowCoords = it }
            .combinedClickable(
                onClick = {
                    recordAvatarClick()
                    onClick()
                },
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (isEyeOsGlass) 8.dp else 14.dp,
                    end = 14.dp,
                    top = 12.dp,
                    bottom = 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = isSelectionMode,
                enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(300)) +
                        expandHorizontally(animationSpec = androidx.compose.animation.core.tween(300)),
                exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(300)) +
                        shrinkHorizontally(animationSpec = androidx.compose.animation.core.tween(300))
            ) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }

            if (isEyeOsGlass) {
                Box(
                    modifier = Modifier.width(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!conversation.isRead) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(eyeOsAccent)
                        )
                    }
                }
            }

            if (showAvatar) {
                val context = LocalContext.current
                val prefs = remember(context) { PreferenceManager(context) }
                val perChatShapeKey = remember(conversation.address) {
                    SmsChatCustomizationManager.getPfpShape(prefs, conversation.address)
                }
                val resolvedBrand = remember(conversation.address, conversation.contactName, conversation.photoUri) {
                    if (conversation.photoUri.isNullOrBlank()) BrandLogoResolver.resolve(conversation.address, conversation.contactName) else null
                }
                Box(
                    modifier = Modifier
                        .onGloballyPositioned { avatarCoords = it }
                ) {
                    if (resolvedBrand != null) {
                        BrandLogoAvatar(
                            brand = resolvedBrand,
                            size = 48.dp,
                            onClick = {
                                recordAvatarClick()
                                onAvatarClick()
                            }
                        )
                    } else {
                        ExpressiveAvatar(
                            name = conversation.contactName ?: conversation.address,
                            photoUri = conversation.photoUri,
                            autoColorAvatars = autoColor,
                            obeySolidIcons = false,
                            size = 48.dp,
                            shapeKey = perChatShapeKey,
                            onClick = {
                                recordAvatarClick()
                                onAvatarClick()
                            }
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = conversation.contactName ?: conversation.address,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (!conversation.isRead) FontWeight.Bold else FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isPinned) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        if (isMuted) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Default.NotificationsOff,
                                contentDescription = "Muted",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    if (timeStr.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = timeStr,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isEyeOsGlass) EyeOsColors.MutedGray else if (!conversation.isRead) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontWeight = if (!isEyeOsGlass && !conversation.isRead) FontWeight.Bold else FontWeight.Normal
                            )
                            if (isEyeOsGlass) {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = EyeOsColors.MutedGray.copy(alpha = 0.65f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (draft.isNotBlank()) {
                        val primaryColor = if (isEyeOsGlass) eyeOsAccent else MaterialTheme.colorScheme.primary
                        val draftAnnotated = remember(draft, primaryColor) {
                            buildAnnotatedString {
                                withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.SemiBold)) {
                                    append("Draft: ")
                                }
                                append(draft)
                            }
                        }
                        Text(
                            text = draftAnnotated,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isEyeOsGlass) EyeOsColors.MutedGray else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (isEyeOsGlass) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Text(
                            text = conversation.snippet.ifBlank { "No message text" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isEyeOsGlass) EyeOsColors.MutedGray else if (!conversation.isRead) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (!isEyeOsGlass && !conversation.isRead) FontWeight.Medium else FontWeight.Normal,
                            maxLines = if (isEyeOsGlass) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!isEyeOsGlass && !conversation.isRead) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(10.dp)
                        ) {}
                    }
                }
            }
        }
    }
}

@Composable
private fun SmsLoadingView() {
    val infiniteTransition = rememberInfiniteTransition(label = "smsLoading")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "smsLoadingScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "smsLoadingAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 60.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier
                    .size(76.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                        alpha = pulseAlpha
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Chat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { index ->
                    val dotScale by infiniteTransition.animateFloat(
                        initialValue = 0.5f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(900, delayMillis = index * 200, easing = EaseInOutCubic),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot$index"
                    )
                    val dotAlpha by infiniteTransition.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(900, delayMillis = index * 200, easing = EaseInOutCubic),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dotAlpha$index"
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(8.dp)
                            .graphicsLayer {
                                scaleX = dotScale
                                scaleY = dotScale
                                alpha = dotAlpha
                            }
                    ) {}
                }
            }

            Text(
                text = "Loading messages…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = pulseAlpha)
            )
        }
    }
}



