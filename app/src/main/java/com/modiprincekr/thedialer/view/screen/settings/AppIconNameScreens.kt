package com.modiprincekr.thedialer.view.screen.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoListItem
import com.modiprincekr.thedialer.view.components.RivoSettingsScaffold
import com.modiprincekr.thedialer.view.components.RivoSwitchListItem
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.components.settingsSearchHighlight
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.AppIconScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ContactsAppIconScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsAppIconScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject

private val IconNameColorIndigo = Color(0xFF3F51B5)
private val IconNameColorTeal   = Color(0xFF009688)
private val IconNameColorPurple = Color(0xFF9C27B0)

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun PhoneAppIconNameScreen(
    navigator: DestinationsNavigator,
    highlightKey: String? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    var highlightedKey by remember { mutableStateOf(highlightKey) }

    val appNamePresets = remember { buildAppNamePresets(context) }
    var selectedAppNameKey by remember(settingsVer) {
        mutableStateOf(prefs.getString(PreferenceManager.KEY_APP_NAME_PRESET, "default") ?: "default")
    }
    val currentAppNameLabel = remember(selectedAppNameKey) {
        appNamePresets.firstOrNull { it.key == selectedAppNameKey }?.label ?: "The-Dialer (Default)"
    }
    val currentAppIconLabel = remember(settingsVer) {
        resolveSelectedAppIconEntry(context, prefs).label
    }
    var showAppNameDialog by remember { mutableStateOf(false) }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "Phone",
                onBackClick = { navigator.navigateUp() }
            )
        }
    ) { padding ->
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            padding.calculateBottomPadding()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    top = padding.calculateTopPadding() + 16.dp,
                    end = 16.dp,
                    bottom = 24.dp + navBarBottom
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            RivoAnimatedSection(delayMs = 0L) {
                RivoExpressiveCard {
                    RivoListItem(
                        headline = "App name",
                        supporting = currentAppNameLabel,
                        leadingIcon = Icons.Outlined.Badge,
                        iconContainerColor = IconNameColorTeal,
                        trailingIcon = Icons.Default.ChevronRight,
                        modifier = Modifier.settingsSearchHighlight("app_name_link", highlightedKey) { highlightedKey = null },
                        onClick = { showAppNameDialog = true }
                    )
                    CardDivider()
                    RivoListItem(
                        headline = "App icon",
                        supporting = currentAppIconLabel,
                        leadingIcon = Icons.Outlined.Palette,
                        iconContainerColor = IconNameColorIndigo,
                        trailingIcon = Icons.Default.ChevronRight,
                        modifier = Modifier.settingsSearchHighlight("app_icon_link", highlightedKey) { highlightedKey = null },
                        onClick = { navigator.navigate(AppIconScreenDestination) }
                    )
                }
            }
        }
    }

    if (showAppNameDialog) {
        Dialog(onDismissRequest = { showAppNameDialog = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Text(
                        text = "App Name",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Column(modifier = Modifier.fillMaxWidth()) {
                        appNamePresets.forEach { entry ->
                            val isSelected = selectedAppNameKey == entry.key
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        selectedAppNameKey = entry.key
                                        prefs.setString(PreferenceManager.KEY_APP_NAME_PRESET, entry.key)
                                        applyAppNamePreset(context, prefs, entry)
                                        showAppNameDialog = false
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = null,
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = MaterialTheme.colorScheme.primary,
                                            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = entry.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { showAppNameDialog = false },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("Cancel", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun SmsAppIconNameScreen(
    navigator: DestinationsNavigator,
    highlightKey: String? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    var highlightedKey by remember { mutableStateOf(highlightKey) }

    val smsLauncherIconEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SMS_LAUNCHER_ICON_ENABLED, false)
    }
    val smsAppName = remember(settingsVer) {
        val stored = prefs.getString(PreferenceManager.KEY_SMS_LAUNCHER_APP_NAME, "The SMS") ?: "The SMS"
        when (stored) {
            "Ever SMS" -> "The SMS"
            "Ever Messages" -> "The Messages"
            else -> stored
        }
    }
    val smsAppIcon = remember(settingsVer) {
        normalizeSmsAppIconKey(
            prefs.getString(PreferenceManager.KEY_SMS_SELECTED_APP_ICON, DEFAULT_SMS_APP_ICON_KEY)
        )
    }
    var showAppNameDialog by remember { mutableStateOf(false) }
    val appNameOptions = remember { listOf("The SMS", "The Messages", "SMS", "Messages", "Chats") }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "SMS",
                onBackClick = { navigator.navigateUp() }
            )
        }
    ) { padding ->
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            padding.calculateBottomPadding()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    top = padding.calculateTopPadding() + 16.dp,
                    end = 16.dp,
                    bottom = 24.dp + navBarBottom
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            RivoAnimatedSection(delayMs = 0L) {
                RivoExpressiveCard {
                    RivoSwitchListItem(
                        headline = "Add SMS icon on app drawer",
                        supporting = "Show a dedicated icon in your app drawer to launch SMS directly",
                        leadingIcon = Icons.Outlined.Apps,
                        iconContainerColor = IconNameColorIndigo,
                        checked = smsLauncherIconEnabled,
                        modifier = Modifier.settingsSearchHighlight("sms_app_icon_drawer", highlightedKey) { highlightedKey = null },
                        onCheckedChange = { enabled ->
                            val normalizedIcon = normalizeSmsAppIconKey(smsAppIcon)
                            if (enabled && prefs.getString(PreferenceManager.KEY_SMS_SELECTED_APP_ICON, null) != normalizedIcon) {
                                prefs.setString(PreferenceManager.KEY_SMS_SELECTED_APP_ICON, normalizedIcon)
                            }
                            prefs.setBoolean(PreferenceManager.KEY_SMS_LAUNCHER_ICON_ENABLED, enabled)
                            updateSmsLauncherAliasFull(context, enabled, smsAppName, normalizedIcon)
                        }
                    )
                    CardDivider()
                    RivoListItem(
                        headline = "App name",
                        supporting = smsAppName,
                        leadingIcon = Icons.Outlined.Badge,
                        iconContainerColor = if (smsLauncherIconEnabled) IconNameColorTeal else MaterialTheme.colorScheme.surfaceVariant,
                        trailingIcon = Icons.Default.ChevronRight,
                        modifier = (if (!smsLauncherIconEnabled) Modifier.alpha(0.4f) else Modifier)
                            .settingsSearchHighlight("sms_app_name", highlightedKey) { highlightedKey = null },
                        onClick = {
                            if (smsLauncherIconEnabled) {
                                showAppNameDialog = true
                            }
                        }
                    )
                    CardDivider()
                    val smsAppIconLabel = getSmsAppIconDisplayName(smsAppIcon)
                    RivoListItem(
                        headline = "App icon",
                        supporting = smsAppIconLabel,
                        leadingIcon = Icons.Outlined.Palette,
                        iconContainerColor = if (smsLauncherIconEnabled) IconNameColorPurple else MaterialTheme.colorScheme.surfaceVariant,
                        trailingIcon = Icons.Default.ChevronRight,
                        modifier = (if (!smsLauncherIconEnabled) Modifier.alpha(0.4f) else Modifier)
                            .settingsSearchHighlight("sms_app_icon_picker", highlightedKey) { highlightedKey = null },
                        onClick = {
                            if (smsLauncherIconEnabled) {
                                navigator.navigate(SmsAppIconScreenDestination)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAppNameDialog) {
        LauncherAppNamePickerDialog(
            title = "App Name in App Drawer",
            options = appNameOptions,
            selectedOption = smsAppName,
            onSelect = { nameOption ->
                prefs.setString(PreferenceManager.KEY_SMS_LAUNCHER_APP_NAME, nameOption)
                updateSmsLauncherAliasFull(context, smsLauncherIconEnabled, nameOption, smsAppIcon)
                showAppNameDialog = false
            },
            onDismiss = { showAppNameDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun ContactsAppIconNameScreen(
    navigator: DestinationsNavigator,
    highlightKey: String? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    var highlightedKey by remember { mutableStateOf(highlightKey) }

    var contactsLauncherIconEnabled by remember(settingsVer) {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_CONTACTS_LAUNCHER_ICON_ENABLED, false))
    }
    var contactsAppName by remember(settingsVer) {
        val stored = prefs.getString(PreferenceManager.KEY_CONTACTS_LAUNCHER_APP_NAME, "Contacts") ?: "Contacts"
        mutableStateOf(if (stored == "Ever Contacts") "The Contacts" else stored)
    }
    var contactsAppIcon by remember(settingsVer) {
        mutableStateOf(
            normalizeContactsAppIconKey(
                prefs.getString(
                    PreferenceManager.KEY_CONTACTS_LAUNCHER_SELECTED_APP_ICON,
                    DEFAULT_CONTACTS_APP_ICON_KEY
                )
            )
        )
    }
    var showAppNameDialog by remember { mutableStateOf(false) }
    val appNameOptions = remember { listOf("Contacts", "The Contacts", "People") }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "Contacts",
                onBackClick = { navigator.navigateUp() }
            )
        }
    ) { padding ->
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            padding.calculateBottomPadding()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    top = padding.calculateTopPadding() + 16.dp,
                    end = 16.dp,
                    bottom = 24.dp + navBarBottom
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            RivoAnimatedSection(delayMs = 0L) {
                RivoExpressiveCard {
                    RivoSwitchListItem(
                        headline = "Add Contacts icon on app drawer",
                        supporting = "Show a dedicated icon in your app drawer to launch Contacts directly",
                        leadingIcon = Icons.Outlined.Apps,
                        iconContainerColor = IconNameColorIndigo,
                        checked = contactsLauncherIconEnabled,
                        modifier = Modifier.settingsSearchHighlight("contacts_app_icon", highlightedKey) { highlightedKey = null },
                        onCheckedChange = { enabled ->
                            val normalizedIcon = normalizeContactsAppIconKey(contactsAppIcon)
                            contactsAppIcon = normalizedIcon
                            if (enabled && prefs.getString(PreferenceManager.KEY_CONTACTS_LAUNCHER_SELECTED_APP_ICON, null) != normalizedIcon) {
                                prefs.setString(PreferenceManager.KEY_CONTACTS_LAUNCHER_SELECTED_APP_ICON, normalizedIcon)
                            }
                            contactsLauncherIconEnabled = enabled
                            prefs.setBoolean(PreferenceManager.KEY_CONTACTS_LAUNCHER_ICON_ENABLED, enabled)
                            updateContactsLauncherAlias(context, enabled, contactsAppName, normalizedIcon)
                        }
                    )
                    CardDivider()
                    RivoListItem(
                        headline = "App name",
                        supporting = contactsAppName,
                        leadingIcon = Icons.Outlined.Badge,
                        iconContainerColor = if (contactsLauncherIconEnabled) IconNameColorTeal else MaterialTheme.colorScheme.surfaceVariant,
                        trailingIcon = Icons.Default.ChevronRight,
                        modifier = (if (!contactsLauncherIconEnabled) Modifier.alpha(0.4f) else Modifier)
                            .settingsSearchHighlight("contacts_app_name", highlightedKey) { highlightedKey = null },
                        onClick = {
                            if (contactsLauncherIconEnabled) {
                                showAppNameDialog = true
                            }
                        }
                    )
                    CardDivider()
                    val contactsAppIconLabel = getContactsAppIconDisplayName(contactsAppIcon)
                    RivoListItem(
                        headline = "App icon",
                        supporting = contactsAppIconLabel,
                        leadingIcon = Icons.Outlined.Palette,
                        iconContainerColor = if (contactsLauncherIconEnabled) IconNameColorPurple else MaterialTheme.colorScheme.surfaceVariant,
                        trailingIcon = Icons.Default.ChevronRight,
                        modifier = (if (!contactsLauncherIconEnabled) Modifier.alpha(0.4f) else Modifier)
                            .settingsSearchHighlight("contacts_app_icon_picker", highlightedKey) { highlightedKey = null },
                        onClick = {
                            if (contactsLauncherIconEnabled) {
                                navigator.navigate(ContactsAppIconScreenDestination)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAppNameDialog) {
        LauncherAppNamePickerDialog(
            title = "Contacts App Name",
            options = appNameOptions,
            selectedOption = contactsAppName,
            onSelect = { nameOption ->
                contactsAppName = nameOption
                prefs.setString(PreferenceManager.KEY_CONTACTS_LAUNCHER_APP_NAME, nameOption)
                updateContactsLauncherAlias(context, contactsLauncherIconEnabled, nameOption, contactsAppIcon)
                showAppNameDialog = false
            },
            onDismiss = { showAppNameDialog = false }
        )
    }
}

@Composable
private fun LauncherAppNamePickerDialog(
    title: String,
    options: List<String>,
    selectedOption: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { nameOption ->
                    val isSelected = selectedOption == nameOption
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(nameOption) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelect(nameOption) }
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(nameOption, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
