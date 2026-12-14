package com.modiprincekr.thedialer.view.screen.settings

import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject

internal const val DEFAULT_CONTACTS_APP_ICON_KEY = "custom_7"

private val CONTACTS_ICON_ALIAS_SUFFIXES = linkedMapOf(
    "custom_7" to "_Custom7",
    "custom_6" to "_Custom6",
    "custom_5" to "_Custom5",
    "custom_4" to "_Custom4",
    "custom_3" to "_Custom3",
    "custom_2" to "_Custom2",
    "custom_1" to "_Custom1"
)

internal fun normalizeContactsAppIconKey(iconKey: String?): String =
    if (iconKey != null && iconKey in CONTACTS_ICON_ALIAS_SUFFIXES) iconKey else DEFAULT_CONTACTS_APP_ICON_KEY

internal fun getContactsAppIconDisplayName(iconKey: String?): String = when (normalizeContactsAppIconKey(iconKey)) {
    "custom_6" -> "Liquid Silver"
    "custom_5" -> "Obsidian Chrome"
    "custom_4" -> "Cobalt 3D"
    "custom_3" -> "Reflective Chrome"
    "custom_2" -> "Frosted Sky"
    "custom_1" -> "Monochrome 3D"
    else -> "Liquid Gold"
}

internal fun buildContactsIcons(): List<LauncherIconOption> = listOf(
    LauncherIconOption("custom_7", "Liquid Gold", R.drawable.ic_contact_custom_7),
    LauncherIconOption("custom_6", "Liquid Silver", R.drawable.ic_contact_custom_6),
    LauncherIconOption("custom_5", "Obsidian Chrome", R.drawable.ic_contact_custom_5),
    LauncherIconOption("custom_4", "Cobalt 3D", R.drawable.ic_contact_custom_4),
    LauncherIconOption("custom_3", "Reflective Chrome", R.drawable.ic_contact_custom_3),
    LauncherIconOption("custom_2", "Frosted Sky", R.drawable.ic_contact_custom_2),
    LauncherIconOption("custom_1", "Monochrome 3D", R.drawable.ic_contact_custom_1)
)

internal fun updateContactsLauncherAlias(
    context: Context,
    enabled: Boolean,
    appName: String,
    iconKey: String
) {
    val nameMap = mapOf(
        "Contacts" to "Contacts",
        "The Contacts" to "EverContacts",
        "Ever Contacts" to "EverContacts",
        "People" to "People"
    )
    val normalizedIcon = normalizeContactsAppIconKey(iconKey)
    val targetNameSuffix = nameMap[appName] ?: "Contacts"
    val targetIconSuffix = CONTACTS_ICON_ALIAS_SUFFIXES[normalizedIcon] ?: "_Custom7"
    val targetAlias = "${context.packageName}.ContactsLauncherAlias${targetNameSuffix}${targetIconSuffix}"

    val allCandidates = nameMap.values.distinct().flatMap { nameSuffix ->
        CONTACTS_ICON_ALIAS_SUFFIXES.values.map { iconSuffix ->
            "${context.packageName}.ContactsLauncherAlias${nameSuffix}${iconSuffix}"
        }
    }
    syncLauncherAliasComponents(context, allCandidates, targetAlias, enabled)
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun ContactsAppIconScreen(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()

    val icons = remember { buildContactsIcons() }
    var selectedKey by remember(settingsVer) {
        mutableStateOf(
            normalizeContactsAppIconKey(
                prefs.getString(
                    PreferenceManager.KEY_CONTACTS_LAUNCHER_SELECTED_APP_ICON,
                    DEFAULT_CONTACTS_APP_ICON_KEY
                )
            )
        )
    }

    LauncherIconGridScreen(
        title = "Contacts App Icon",
        icons = icons,
        selectedKey = selectedKey,
        onBackClick = { navigator.navigateUp() },
        onSelectIcon = { entry ->
            selectedKey = entry.key
            prefs.setString(PreferenceManager.KEY_CONTACTS_LAUNCHER_SELECTED_APP_ICON, entry.key)
            val contactsLauncherIconEnabled =
                prefs.getBoolean(PreferenceManager.KEY_CONTACTS_LAUNCHER_ICON_ENABLED, false)
            val contactsAppName =
                prefs.getString(PreferenceManager.KEY_CONTACTS_LAUNCHER_APP_NAME, "Contacts") ?: "Contacts"
            updateContactsLauncherAlias(context, contactsLauncherIconEnabled, contactsAppName, entry.key)
        }
    )
}
