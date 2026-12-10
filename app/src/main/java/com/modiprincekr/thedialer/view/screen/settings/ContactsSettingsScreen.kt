package com.modiprincekr.thedialer.view.screen.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.SwipeVertical
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.ContactsViewModel
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.*
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ContactsAppIconScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinActivityViewModel

private val ColorBlue   = Color(0xFF2196F3)
private val ColorPurple = Color(0xFF9C27B0)
private val ColorIndigo = Color(0xFF3F51B5)
private val ColorTeal   = Color(0xFF009688)

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun ContactsSettingsScreen(
    navigator: DestinationsNavigator,
    highlightKey: String? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    var highlightedKey by remember { mutableStateOf(highlightKey) }

    var showContactsToDisplayDialog by remember { mutableStateOf(false) }
    var showAppNameDialog by remember { mutableStateOf(false) }

    var contactsLauncherIconEnabled by remember(settingsVer) {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_CONTACTS_LAUNCHER_ICON_ENABLED, false))
    }
    var contactsAppName by remember(settingsVer) {
        mutableStateOf(prefs.getString(PreferenceManager.KEY_CONTACTS_LAUNCHER_APP_NAME, "Contacts") ?: "Contacts")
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
    var alphabetScrollbarEnabled by remember(settingsVer) {
        mutableStateOf(prefs.isAlphabetScrollbarEnabled())
    }
    var alphabetScrollbarStyle by remember(settingsVer) {
        mutableStateOf(prefs.getAlphabetScrollbarStyle())
    }

    if (showAppNameDialog) {
        val appNameOptions = listOf("Contacts", "Ever Contacts", "People")
        AlertDialog(
            onDismissRequest = { showAppNameDialog = false },
            title = { Text("Contacts App Name", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    appNameOptions.forEach { nameOption ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (contactsAppName == nameOption) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    contactsAppName = nameOption
                                    prefs.setString(PreferenceManager.KEY_CONTACTS_LAUNCHER_APP_NAME, nameOption)
                                    updateContactsLauncherAlias(context, contactsLauncherIconEnabled, nameOption, contactsAppIcon)
                                    showAppNameDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = contactsAppName == nameOption,
                                    onClick = null
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(nameOption, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showContactsToDisplayDialog) {
        val contactsVM: ContactsViewModel = koinActivityViewModel()
        val accounts by contactsVM.availableAccounts.collectAsState()
        val groups by contactsVM.contactGroups.collectAsState()
        val selectedAccountKey by contactsVM.selectedAccountKey.collectAsState()
        val selectedGroupId by contactsVM.selectedGroupId.collectAsState()
        val contacts by contactsVM.allContacts.collectAsState()

        LaunchedEffect(Unit) {
            contactsVM.fetchAvailableAccounts()
            contactsVM.fetchContactGroups()
        }

        ContactsToDisplaySheet(
            accounts = accounts,
            groups = groups,
            selectedAccountKey = selectedAccountKey,
            selectedGroupId = selectedGroupId,
            totalCount = accounts.sumOf { it.contactCount }.takeIf { it > 0 } ?: contacts.size,
            onSelectAccount = { key ->
                contactsVM.setAccountFilter(key)
                showContactsToDisplayDialog = false
            },
            onSelectGroup = { groupId ->
                contactsVM.setGroupFilter(groupId)
                showContactsToDisplayDialog = false
            },
            onDismiss = { showContactsToDisplayDialog = false },
            contactsVM = contactsVM
        )
    }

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
                .padding(start = 16.dp, top = padding.calculateTopPadding() + 16.dp, end = 16.dp, bottom = 24.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            RivoAnimatedSection(delayMs = 0L) {
                Column {
                    Text(
                        "Display",
                        style = MaterialTheme.typography.labelLarge,
                        color = rivoHeadingColor(),
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                    )
                    RivoExpressiveCard {
                        RivoListItem(
                            headline = "Contacts to display",
                            supporting = "Choose which accounts' contacts are shown",
                            leadingIcon = Icons.Outlined.Contacts,
                            iconContainerColor = ColorBlue,
                            trailingIcon = Icons.Default.ChevronRight,
                            modifier = Modifier.settingsSearchHighlight("contacts_to_display", highlightedKey) { highlightedKey = null },
                            onClick = { showContactsToDisplayDialog = true }
                        )
                    }
                }
            }

            // Swipe Actions Section
            RivoAnimatedSection(delayMs = 30L) {
                SwipeActionConfigSection(
                    sectionKey = "contacts",
                    modifier = Modifier.settingsSearchHighlight("contacts_swipe_actions", highlightedKey) { highlightedKey = null },
                    extraContent = {
                        CardDivider()
                        val scrollbarSubtitle = when {
                            !alphabetScrollbarEnabled -> "Hidden"
                            alphabetScrollbarStyle == PreferenceManager.ALPHABET_SCROLLBAR_STYLE_SNAKEY -> "Snakey scroll bar"
                            else -> "Normal scroll bar"
                        }
                        RivoSwitchListItem(
                            headline = "Alphabet scroll bar style",
                            supporting = scrollbarSubtitle,
                            leadingIcon = Icons.Outlined.SwipeVertical,
                            iconContainerColor = ColorTeal,
                            checked = alphabetScrollbarEnabled,
                            modifier = Modifier.settingsSearchHighlight("alphabet_scrollbar_style", highlightedKey) { highlightedKey = null },
                            onCheckedChange = { enabled ->
                                alphabetScrollbarEnabled = enabled
                                prefs.setAlphabetScrollbarEnabled(enabled)
                            }
                        )
                        AnimatedVisibility(
                            visible = alphabetScrollbarEnabled,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                CardDivider()
                                AlphabetScrollbarStyleOptionRow(
                                    title = "Normal scroll bar",
                                    subtitle = "Classic straight alphabet index scrubber",
                                    selected = alphabetScrollbarStyle == PreferenceManager.ALPHABET_SCROLLBAR_STYLE_NORMAL,
                                    onClick = {
                                        alphabetScrollbarStyle = PreferenceManager.ALPHABET_SCROLLBAR_STYLE_NORMAL
                                        prefs.setAlphabetScrollbarStyle(PreferenceManager.ALPHABET_SCROLLBAR_STYLE_NORMAL)
                                    }
                                )
                                CardDivider()
                                AlphabetScrollbarStyleOptionRow(
                                    title = "Snakey scroll bar",
                                    subtitle = "Curved wave scrubber with live letter filter",
                                    selected = alphabetScrollbarStyle == PreferenceManager.ALPHABET_SCROLLBAR_STYLE_SNAKEY,
                                    onClick = {
                                        alphabetScrollbarStyle = PreferenceManager.ALPHABET_SCROLLBAR_STYLE_SNAKEY
                                        prefs.setAlphabetScrollbarStyle(PreferenceManager.ALPHABET_SCROLLBAR_STYLE_SNAKEY)
                                    }
                                )
                            }
                        }
                    }
                )
            }

            // Launcher / App Drawer Section
            RivoAnimatedSection(delayMs = 40L) {
                Column {
                    Text(
                        "App Drawer",
                        style = MaterialTheme.typography.labelLarge,
                        color = rivoHeadingColor(),
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                    )
                    RivoExpressiveCard {
                        RivoSwitchListItem(
                            headline = "Show in App drawer",
                            supporting = "Show a dedicated icon in your app drawer to launch Contacts directly",
                            leadingIcon = Icons.Outlined.Apps,
                            iconContainerColor = ColorIndigo,
                            checked = contactsLauncherIconEnabled,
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
                    }
                    Spacer(Modifier.height(12.dp))
                    RivoExpressiveCard {
                        RivoListItem(
                            headline = "App name",
                            supporting = contactsAppName,
                            leadingIcon = Icons.Outlined.Badge,
                            iconContainerColor = if (contactsLauncherIconEnabled) ColorTeal else MaterialTheme.colorScheme.surfaceVariant,
                            trailingIcon = Icons.Default.ChevronRight,
                            modifier = if (!contactsLauncherIconEnabled) Modifier.alpha(0.4f) else Modifier,
                            onClick = {
                                if (contactsLauncherIconEnabled) {
                                    showAppNameDialog = true
                                }
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        val contactsAppIconLabel = getContactsAppIconDisplayName(contactsAppIcon)
                        RivoListItem(
                            headline = "App icon",
                            supporting = contactsAppIconLabel,
                            leadingIcon = Icons.Outlined.Palette,
                            iconContainerColor = if (contactsLauncherIconEnabled) ColorPurple else MaterialTheme.colorScheme.surfaceVariant,
                            trailingIcon = Icons.Default.ChevronRight,
                            modifier = if (!contactsLauncherIconEnabled) Modifier.alpha(0.4f) else Modifier,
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
    }
}

@Composable
private fun AlphabetScrollbarStyleOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
