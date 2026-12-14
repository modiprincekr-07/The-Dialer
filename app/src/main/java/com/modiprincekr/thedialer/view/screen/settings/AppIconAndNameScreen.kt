package com.modiprincekr.thedialer.view.screen.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoListItem
import com.modiprincekr.thedialer.view.components.RivoSettingsScaffold
import com.modiprincekr.thedialer.view.components.RivoSwitchListItem
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.components.SettingsSearchEntryPoint
import com.modiprincekr.thedialer.view.components.rivoHeadingColor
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

private val AppIconNameBlue   = Color(0xFF2196F3)
private val AppIconNameTeal   = Color(0xFF009688)
private val AppIconNameIndigo = Color(0xFF3F51B5)
private val AppIconNamePurple = Color(0xFF9C27B0)

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun AppIconAndNameScreen(
    navigator: DestinationsNavigator,
    highlightKey: String? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    var highlightedKey by remember { mutableStateOf(highlightKey) }

    // ── Phone state ───────────────────────────────────────────────────────────
    val phoneNamePresets = remember { buildAppNamePresets(context) }
    var selectedPhoneNameKey by remember(settingsVer) {
        mutableStateOf(prefs.getString(PreferenceManager.KEY_APP_NAME_PRESET, "default") ?: "default")
    }
    val phoneAppNameLabel = remember(selectedPhoneNameKey) {
        phoneNamePresets.firstOrNull { it.key == selectedPhoneNameKey }?.label ?: "The-Dialer (Default)"
    }
    val phoneAppIconLabel = remember(settingsVer) {
        resolveSelectedAppIconEntry(context, prefs).label
    }
    var showPhoneNameDialog by remember { mutableStateOf(false) }

    // ── SMS state ─────────────────────────────────────────────────────────────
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
    val smsAppIconLabel = remember(smsAppIcon) { getSmsAppIconDisplayName(smsAppIcon) }
    val smsNameOptions = remember { listOf("The SMS", "The Messages", "SMS", "Messages", "Chats") }
    var showSmsNameDialog by remember { mutableStateOf(false) }

    // ── Contacts state ────────────────────────────────────────────────────────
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
    val contactsAppIconLabel = remember(contactsAppIcon) { getContactsAppIconDisplayName(contactsAppIcon) }
    val contactsNameOptions = remember { listOf("Contacts", "The Contacts", "People") }
    var showContactsNameDialog by remember { mutableStateOf(false) }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "App Icon & Name",
                onBackClick = { navigator.navigateUp() }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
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
            SettingsSearchEntryPoint(navigator = navigator)

            // ── Phone ─────────────────────────────────────────────────────────
            RivoAnimatedSection(delayMs = 0L) {
                Column(
                    modifier = Modifier
                        .settingsSearchHighlight("app_icon_and_name", highlightedKey) { highlightedKey = null }
                        .settingsSearchHighlight("app_icon_name_phone", highlightedKey) { highlightedKey = null }
                ) {
                    Text(
                        text = "Phone",
                        style = MaterialTheme.typography.labelLarge,
                        color = rivoHeadingColor(),
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                    )
                    RivoExpressiveCard {
                        RivoListItem(
                            headline = "App name",
                            supporting = phoneAppNameLabel,
                            leadingIcon = Icons.Outlined.Badge,
                            iconContainerColor = AppIconNameTeal,
                            trailingIcon = Icons.Default.ChevronRight,
                            modifier = Modifier.settingsSearchHighlight("app_name_link", highlightedKey) { highlightedKey = null },
                            onClick = { showPhoneNameDialog = true }
                        )
                        CardDivider()
                        RivoListItem(
                            headline = "App icon",
                            supporting = phoneAppIconLabel,
                            leadingIcon = Icons.Outlined.Palette,
                            iconContainerColor = AppIconNameBlue,
                            trailingIcon = Icons.Default.ChevronRight,
                            modifier = Modifier.settingsSearchHighlight("app_icon_link", highlightedKey) { highlightedKey = null },
                            onClick = { navigator.navigate(AppIconScreenDestination) }
                        )
                    }
                }
            }

            // ── SMS ───────────────────────────────────────────────────────────
            RivoAnimatedSection(delayMs = 45L) {
                Column(
                    modifier = Modifier.settingsSearchHighlight("app_icon_name_sms", highlightedKey) { highlightedKey = null }
                ) {
                    Text(
                        text = "SMS",
                        style = MaterialTheme.typography.labelLarge,
                        color = rivoHeadingColor(),
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                    )
                    RivoExpressiveCard {
                        RivoSwitchListItem(
                            headline = "Add SMS icon on app drawer",
                            supporting = "Show a dedicated icon in your app drawer to launch SMS directly",
                            leadingIcon = Icons.Outlined.Apps,
                            iconContainerColor = AppIconNameIndigo,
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
                            supporting = if (smsLauncherIconEnabled) smsAppName else "Enable drawer icon to customize",
                            leadingIcon = Icons.Outlined.Badge,
                            iconContainerColor = if (smsLauncherIconEnabled) AppIconNameTeal else MaterialTheme.colorScheme.surfaceVariant,
                            trailingIcon = Icons.Default.ChevronRight,
                            modifier = (if (!smsLauncherIconEnabled) Modifier.alpha(0.4f) else Modifier)
                                .settingsSearchHighlight("sms_app_name", highlightedKey) { highlightedKey = null },
                            onClick = {
                                if (smsLauncherIconEnabled) {
                                    showSmsNameDialog = true
                                }
                            }
                        )
                        CardDivider()
                        RivoListItem(
                            headline = "App icon",
                            supporting = if (smsLauncherIconEnabled) smsAppIconLabel else "Enable drawer icon to customize",
                            leadingIcon = Icons.Outlined.Palette,
                            iconContainerColor = if (smsLauncherIconEnabled) AppIconNamePurple else MaterialTheme.colorScheme.surfaceVariant,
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

            // ── Contacts ──────────────────────────────────────────────────────
            RivoAnimatedSection(delayMs = 90L) {
                Column(
                    modifier = Modifier.settingsSearchHighlight("app_icon_name_contacts", highlightedKey) { highlightedKey = null }
                ) {
                    Text(
                        text = "Contacts",
                        style = MaterialTheme.typography.labelLarge,
                        color = rivoHeadingColor(),
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                    )
                    RivoExpressiveCard {
                        RivoSwitchListItem(
                            headline = "Add Contacts icon on app drawer",
                            supporting = "Show a dedicated icon in your app drawer to launch Contacts directly",
                            leadingIcon = Icons.Outlined.Apps,
                            iconContainerColor = AppIconNameIndigo,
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
                            supporting = if (contactsLauncherIconEnabled) contactsAppName else "Enable drawer icon to customize",
                            leadingIcon = Icons.Outlined.Badge,
                            iconContainerColor = if (contactsLauncherIconEnabled) AppIconNameTeal else MaterialTheme.colorScheme.surfaceVariant,
                            trailingIcon = Icons.Default.ChevronRight,
                            modifier = (if (!contactsLauncherIconEnabled) Modifier.alpha(0.4f) else Modifier)
                                .settingsSearchHighlight("contacts_app_name", highlightedKey) { highlightedKey = null },
                            onClick = {
                                if (contactsLauncherIconEnabled) {
                                    showContactsNameDialog = true
                                }
                            }
                        )
                        CardDivider()
                        RivoListItem(
                            headline = "App icon",
                            supporting = if (contactsLauncherIconEnabled) contactsAppIconLabel else "Enable drawer icon to customize",
                            leadingIcon = Icons.Outlined.Palette,
                            iconContainerColor = if (contactsLauncherIconEnabled) AppIconNamePurple else MaterialTheme.colorScheme.surfaceVariant,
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

            Spacer(modifier = Modifier.height(64.dp))
        }
    }

    if (showPhoneNameDialog) {
        PhoneAppNamePickerDialog(
            presets = phoneNamePresets,
            selectedKey = selectedPhoneNameKey,
            onSelect = { entry ->
                selectedPhoneNameKey = entry.key
                prefs.setString(PreferenceManager.KEY_APP_NAME_PRESET, entry.key)
                applyAppNamePreset(context, prefs, entry)
                showPhoneNameDialog = false
            },
            onDismiss = { showPhoneNameDialog = false }
        )
    }

    if (showSmsNameDialog) {
        LauncherAppNamePickerDialog(
            title = "App Name in App Drawer",
            options = smsNameOptions,
            selectedOption = smsAppName,
            onSelect = { nameOption ->
                prefs.setString(PreferenceManager.KEY_SMS_LAUNCHER_APP_NAME, nameOption)
                updateSmsLauncherAliasFull(context, smsLauncherIconEnabled, nameOption, smsAppIcon)
                showSmsNameDialog = false
            },
            onDismiss = { showSmsNameDialog = false }
        )
    }

    if (showContactsNameDialog) {
        LauncherAppNamePickerDialog(
            title = "Contacts App Name",
            options = contactsNameOptions,
            selectedOption = contactsAppName,
            onSelect = { nameOption ->
                contactsAppName = nameOption
                prefs.setString(PreferenceManager.KEY_CONTACTS_LAUNCHER_APP_NAME, nameOption)
                updateContactsLauncherAlias(context, contactsLauncherIconEnabled, nameOption, contactsAppIcon)
                showContactsNameDialog = false
            },
            onDismiss = { showContactsNameDialog = false }
        )
    }
}
