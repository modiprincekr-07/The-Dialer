package com.modiprincekr.thedialer.view.screen.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoListItem
import com.modiprincekr.thedialer.view.components.RivoSwitchListItem
import com.modiprincekr.thedialer.view.components.rivoHeadingColor
import com.modiprincekr.thedialer.view.components.settingsSearchHighlight
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ActionButtonsSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.CustomBackgroundPickerScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun CallerUIScreen(navigator: DestinationsNavigator, highlightKey: String? = null) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()
    var highlightedKey by remember { mutableStateOf(highlightKey) }
    var showResetDialog by remember { mutableStateOf(false) }

    var showOngoingCallUIWhenAnswered by remember {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_SHOW_ONGOING_CALL_UI_WHEN_ANSWERED, true))
    }
    var showOngoingCallUIOnLockscreenWhenAnswered by remember {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_SHOW_ONGOING_CALL_UI_ON_LOCKSCREEN_WHEN_ANSWERED, true))
    }

    val ongoingBgType = remember(settingsVersion) {
        prefs.getString(PreferenceManager.KEY_ONGOING_BG_TYPE, "none") ?: "none"
    }
    var showContactPfp by remember {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_ONGOING_SHOW_CONTACT_PFP, true))
    }
    var showForNoPfp by remember(settingsVersion) {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_ONGOING_CUSTOM_PFP_SHOW_FOR_NO_PFP, true))
    }
    var showPhoneNumber by remember {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_ONGOING_SHOW_PHONE_NUMBER, true))
    }

    val bgLabel = when (ongoingBgType) {
        "wallpaper" -> "Device Wallpaper"
        "picture"   -> "Custom Picture"
        "video"     -> "Custom Video"
        else        -> "None (Default)"
    }

    com.modiprincekr.thedialer.view.components.RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar(
                title = "Ongoing Call UI",
                onBackClick = { navigator.navigateUp() },
                endActions = {
                    IconButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            Icons.Outlined.RestartAlt,
                            contentDescription = "Reset Ongoing Call UI"
                        )
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { padding ->
        val navBarBottom = maxOf(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(), padding.calculateBottomPadding())
        val listState = rememberLazyListState()
        val scope = rememberCoroutineScope()
        val searchController = com.modiprincekr.thedialer.view.components.LocalSettingsSearchController.current
        DisposableEffect(searchController) {
            searchController?.scrollToTopAction = {
                scope.launch {
                    searchController.resetScroll(smoothHero = true)
                    listState.animateScrollToItem(0)
                    searchController.focusSearchAction?.invoke()
                }
            }
            onDispose { searchController?.scrollToTopAction = null }
        }
        LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
            if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                searchController?.bodyScrollPx = 0f
            }
        }
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = padding.calculateTopPadding() + 16.dp, end = 16.dp, bottom = 16.dp + navBarBottom),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item {
                    com.modiprincekr.thedialer.view.components.SettingsSearchEntryPoint(navigator = navigator)
                }

                // ── Show ongoing call UI when the call is answered ───────
                item {
                    RivoAnimatedSection(delayMs = 0L) {
                        Column {
                            Text(
                                "Full Screen Display",
                                style = MaterialTheme.typography.labelLarge,
                                color = rivoHeadingColor(),
                                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                            )
                            RivoExpressiveCard {
                                RivoSwitchListItem(
                                    headline = "Unlocked Full-Screen Call",
                                    supporting = "Show ongoing call UI when the call is answered while unlocked",
                                    leadingIcon = Icons.Outlined.Call,
                                    iconContainerColor = Color(0xFF2196F3),
                                    checked = showOngoingCallUIWhenAnswered,
                                    modifier = Modifier.settingsSearchHighlight("show_ongoing_call_ui_when_answered", highlightedKey) { highlightedKey = null },
                                    onCheckedChange = {
                                        showOngoingCallUIWhenAnswered = it
                                        prefs.setBoolean(PreferenceManager.KEY_SHOW_ONGOING_CALL_UI_WHEN_ANSWERED, it)
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                RivoSwitchListItem(
                                    headline = "Lockscreen Full-Screen Call",
                                    supporting = "Show ongoing call UI on the lock screen when a call is answered",
                                    leadingIcon = Icons.Outlined.Lock,
                                    iconContainerColor = Color(0xFF3F51B5),
                                    checked = showOngoingCallUIOnLockscreenWhenAnswered,
                                    modifier = Modifier.settingsSearchHighlight("show_ongoing_call_ui_on_lockscreen_when_answered", highlightedKey) { highlightedKey = null },
                                    onCheckedChange = {
                                        showOngoingCallUIOnLockscreenWhenAnswered = it
                                        prefs.setBoolean(PreferenceManager.KEY_SHOW_ONGOING_CALL_UI_ON_LOCKSCREEN_WHEN_ANSWERED, it)
                                    }
                                )
                            }
                        }
                    }
                }

                // ── Display ───────────────────────────────────────────────
                item {
                    RivoAnimatedSection(delayMs = 20L) {
                        Column {
                            Text(
                                "Display",
                                style = MaterialTheme.typography.labelLarge,
                                color = rivoHeadingColor(),
                                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                            )
                            RivoExpressiveCard {
                                RivoListItem(
                                    headline = "Background & Contact PFP",
                                    supporting = "Currently: $bgLabel",
                                    leadingIcon = Icons.Outlined.Wallpaper,
                                    iconContainerColor = Color(0xFF9C27B0),
                                    trailingIcon = Icons.Default.ChevronRight,
                                    modifier = Modifier.settingsSearchHighlight("ongoing_custom_background", highlightedKey) { highlightedKey = null },
                                    onClick = {
                                        navigator.navigate(CustomBackgroundPickerScreenDestination(isIncoming = false))
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                RivoSwitchListItem(
                                    headline = "Show Contact PFP",
                                    supporting = "Display the caller's avatar or profile picture on the ongoing call screen",
                                    leadingIcon = Icons.Outlined.AccountCircle,
                                    iconContainerColor = Color(0xFF00BCD4),
                                    checked = showContactPfp,
                                    onCheckedChange = {
                                        showContactPfp = it
                                        prefs.setBoolean(PreferenceManager.KEY_ONGOING_SHOW_CONTACT_PFP, it)
                                    },
                                    modifier = Modifier.settingsSearchHighlight("ongoing_show_contact_pfp", highlightedKey) { highlightedKey = null }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                com.modiprincekr.thedialer.view.components.RivoCheckboxListItem(
                                    headline = "Fallback Contact Photo",
                                    supporting = "Show PFP for non-contacts or contacts without a profile picture",
                                    leadingIcon = Icons.Outlined.Face,
                                    iconContainerColor = Color(0xFF4CAF50),
                                    checked = showForNoPfp,
                                    onCheckedChange = {
                                        showForNoPfp = it
                                        prefs.setBoolean(PreferenceManager.KEY_ONGOING_CUSTOM_PFP_SHOW_FOR_NO_PFP, it)
                                    },
                                    modifier = Modifier.settingsSearchHighlight("ongoing_custom_pfp_show_for_no_pfp", highlightedKey) { highlightedKey = null }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                RivoSwitchListItem(
                                    headline = "Show Phone Number",
                                    supporting = "Display the phone number on the ongoing call screen",
                                    leadingIcon = Icons.Outlined.Call,
                                    iconContainerColor = Color(0xFF4CAF50),
                                    checked = showPhoneNumber,
                                    onCheckedChange = {
                                        showPhoneNumber = it
                                        prefs.setBoolean(PreferenceManager.KEY_ONGOING_SHOW_PHONE_NUMBER, it)
                                    },
                                    modifier = Modifier.settingsSearchHighlight("ongoing_show_phone_number", highlightedKey) { highlightedKey = null }
                                )
                            }
                        }
                    }
                }

                // ── Action Buttons ─────────────────────────────────────────────
                item {
                    RivoAnimatedSection(delayMs = 40L) {
                        Column {
                            Text(
                                "Action Buttons",
                                style = MaterialTheme.typography.labelLarge,
                                color = rivoHeadingColor(),
                                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                            )
                            RivoExpressiveCard {
                                RivoListItem(
                                    headline = "Action Buttons",
                                    supporting = "Customize ongoing call button layout, order, sizing, and visibility",
                                    leadingIcon = Icons.Default.Widgets,
                                    iconContainerColor = Color(0xFF673AB7),
                                    trailingIcon = Icons.Default.ChevronRight,
                                    modifier = Modifier.settingsSearchHighlight("action_buttons", highlightedKey) { highlightedKey = null },
                                    onClick = {
                                        navigator.navigate(ActionButtonsSettingsScreenDestination())
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = { Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Reset Ongoing Call UI?") },
            text = { Text("Restore all Ongoing Call UI display, background, and contact photo settings to defaults.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOngoingCallUIWhenAnswered = true
                        prefs.setBoolean(PreferenceManager.KEY_SHOW_ONGOING_CALL_UI_WHEN_ANSWERED, true)
                        showOngoingCallUIOnLockscreenWhenAnswered = true
                        prefs.setBoolean(PreferenceManager.KEY_SHOW_ONGOING_CALL_UI_ON_LOCKSCREEN_WHEN_ANSWERED, true)
                        prefs.setString(PreferenceManager.KEY_ONGOING_BG_TYPE, "none")
                        prefs.setString(PreferenceManager.KEY_ONGOING_BG_PATH, "")
                        prefs.setFloat(PreferenceManager.KEY_ONGOING_BG_ZOOM, 1f)
                        prefs.setFloat(PreferenceManager.KEY_ONGOING_BG_PAN_X, 0f)
                        prefs.setFloat(PreferenceManager.KEY_ONGOING_BG_PAN_Y, 0f)
                        prefs.setFloat(PreferenceManager.KEY_ONGOING_BG_DIM, 0.25f)
                        prefs.setFloat(PreferenceManager.KEY_ONGOING_BG_BLUR, 0f)
                        prefs.setFloat(PreferenceManager.KEY_ONGOING_BG_VIDEO_SPEED, 1f)
                        prefs.setBoolean(PreferenceManager.KEY_ONGOING_AUTO_REFRESH_WALLPAPER, false)
                        prefs.setString(PreferenceManager.KEY_ONGOING_FONT_COLOR_MODE, "default")
                        prefs.setBoolean(PreferenceManager.KEY_ONGOING_FONT_SHADOW, false)
                        prefs.setFloat(PreferenceManager.KEY_ONGOING_FONT_SIZE_SCALE, 1.0f)
                        showContactPfp = true
                        prefs.setBoolean(PreferenceManager.KEY_ONGOING_SHOW_CONTACT_PFP, true)
                        showForNoPfp = true
                        prefs.setBoolean(PreferenceManager.KEY_ONGOING_CUSTOM_PFP_SHOW_FOR_NO_PFP, true)
                        prefs.setBoolean(PreferenceManager.KEY_ONGOING_CUSTOM_PFP_OVERRIDE_EXISTING, true)
                        prefs.setBoolean(PreferenceManager.KEY_ONGOING_CUSTOM_PFP_EXCEPT_PFP, false)
                        prefs.setString(PreferenceManager.KEY_ONGOING_CUSTOM_PFP_TYPE, "none")
                        prefs.setString(PreferenceManager.KEY_ONGOING_CUSTOM_PFP_PATH, "")
                        prefs.setFloat(PreferenceManager.KEY_ONGOING_CUSTOM_PFP_SIZE, 0.5f)
                        prefs.setString(PreferenceManager.KEY_ONGOING_CUSTOM_PFP_SHAPE, "circle")
                        prefs.setBoolean(PreferenceManager.KEY_ONGOING_CUSTOM_PFP_SHAPE_ANIMATE, false)
                        showPhoneNumber = true
                        prefs.setBoolean(PreferenceManager.KEY_ONGOING_SHOW_PHONE_NUMBER, true)
                        showResetDialog = false
                        Toast.makeText(context, "Ongoing Call UI reset to defaults", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
