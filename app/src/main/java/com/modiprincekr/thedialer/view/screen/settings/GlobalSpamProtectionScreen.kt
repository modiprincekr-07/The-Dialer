package com.modiprincekr.thedialer.view.screen.settings

import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.util.CountrySpamHeuristics
import com.modiprincekr.thedialer.controller.util.GlobalSpamEngine
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.SpamDbSyncWorker
import com.modiprincekr.thedialer.view.components.*
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

private val SpamColorRed = Color(0xFFD32F2F)
private val SpamColorBlue = Color(0xFF1976D2)
private val SpamColorTeal = Color(0xFF00796B)
private val SpamColorAmber = Color(0xFFEF6C00)
private val SpamColorIndigo = Color(0xFF3949AB)

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun GlobalSpamProtectionScreen(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val scope = rememberCoroutineScope()

    val settingsVer by prefs.settingsChanged.collectAsState()
    val spamStateVer by GlobalSpamEngine.stateVersion.collectAsState()

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            GlobalSpamEngine.ensureLoaded(context)
        }
    }

    val spamEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, true)
    }
    val actionMode = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_WARN)
            ?: PreferenceManager.SPAM_ACTION_WARN
    }
    val resolvedCountry = remember(settingsVer) {
        CountrySpamHeuristics.resolveActiveCountry(context, prefs)
    }
    val countryOverrideIso = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_SPAM_COUNTRY_OVERRIDE, "").orEmpty()
    }
    val wangiriEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SPAM_WANGIRI_ENABLED, true)
    }
    val foreignCallersEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SPAM_FOREIGN_CALLERS_ENABLED, false)
    }
    val weeklySyncEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SPAM_WEEKLY_SYNC_ENABLED, true)
    }
    val lastSyncTime = remember(settingsVer, spamStateVer) {
        prefs.getLong(PreferenceManager.KEY_SPAM_LAST_SYNC_TIME, 0L)
    }
    val totalRuleCount = remember(settingsVer, spamStateVer) {
        GlobalSpamEngine.getTotalActiveRuleCount(context, prefs)
    }
    val enabledPresets = remember(settingsVer, resolvedCountry.iso) {
        CountrySpamHeuristics.getEnabledPresets(prefs, resolvedCountry.iso)
    }
    val customLists = remember(settingsVer, spamStateVer) {
        GlobalSpamEngine.getCustomBlocklists(prefs)
    }

    var isSyncing by remember { mutableStateOf(false) }
    var refreshingCustomId by remember { mutableStateOf<String?>(null) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showAddUrlDialog by remember { mutableStateOf(false) }

    val lastSyncLabel = remember(lastSyncTime) {
        if (lastSyncTime <= 0L) "Never synced"
        else DateUtils.getRelativeTimeSpanString(
            lastSyncTime,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }

    com.modiprincekr.thedialer.view.components.RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "Global Spam Protection",
                onBackClick = { navigator.navigateUp() }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { paddingValues ->
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            paddingValues.calculateBottomPadding()
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding()),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Master Toggle + Action Mode Selector
            item {
                RivoAnimatedSection(delayMs = 0L) {
                    RivoExpressiveCard {
                        RivoSwitchListItem(
                            headline = "Global Spam & Scam Protection",
                            supporting = "100% offline-first & privacy-safe · Saved contacts are always whitelisted",
                            leadingIcon = Icons.Outlined.Shield,
                            iconContainerColor = SpamColorRed,
                            checked = spamEnabled,
                            onCheckedChange = { enabled ->
                                prefs.setBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, enabled)
                            }
                        )
                        CardDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "When Spam Is Detected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val isWarn = actionMode != PreferenceManager.SPAM_ACTION_BLOCK
                                val isBlock = actionMode == PreferenceManager.SPAM_ACTION_BLOCK
                                FilterChip(
                                    selected = isWarn,
                                    enabled = spamEnabled,
                                    onClick = {
                                        prefs.setString(
                                            PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE,
                                            PreferenceManager.SPAM_ACTION_WARN
                                        )
                                    },
                                    label = { Text("Warn & Label", fontWeight = FontWeight.Medium) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = isBlock,
                                    enabled = spamEnabled,
                                    onClick = {
                                        prefs.setString(
                                            PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE,
                                            PreferenceManager.SPAM_ACTION_BLOCK
                                        )
                                    },
                                    label = { Text("Auto-Block", fontWeight = FontWeight.Medium) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Block,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Offline Country Heuristics Card
            item {
                RivoAnimatedSection(delayMs = 40L) {
                    RivoExpressiveCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Offline Country Heuristics",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    val badgePrefix = if (resolvedCountry.isAutoDetected) "Auto" else "Manual"
                                    Text(
                                        text = "$badgePrefix • ${resolvedCountry.name} (${resolvedCountry.iso})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        RivoListItem(
                            headline = "Active Country Rules",
                            supporting = if (countryOverrideIso.isBlank()) {
                                "Using SIM / Network country (${resolvedCountry.name})"
                            } else {
                                "Manual override: ${resolvedCountry.name} (${resolvedCountry.iso})"
                            },
                            leadingIcon = Icons.Outlined.Public,
                            iconContainerColor = SpamColorBlue,
                            trailingIcon = Icons.Default.ChevronRight,
                            onClick = { showCountryPicker = true }
                        )
                        CardDivider()
                        RivoSwitchListItem(
                            headline = "Wangiri 1-Ring Scam Guard",
                            supporting = "Flag repeat calls from unknown numbers whose prior missed call rang under 3s",
                            leadingIcon = Icons.Outlined.PhoneMissed,
                            iconContainerColor = SpamColorAmber,
                            checked = wangiriEnabled,
                            onCheckedChange = {
                                prefs.setBoolean(PreferenceManager.KEY_SPAM_WANGIRI_ENABLED, it)
                            }
                        )
                        CardDivider()
                        RivoSwitchListItem(
                            headline = "Foreign Unknown Callers Guard",
                            supporting = "Flag or block unknown callers whose country code differs from ${resolvedCountry.iso}",
                            leadingIcon = Icons.Outlined.Language,
                            iconContainerColor = SpamColorIndigo,
                            checked = foreignCallersEnabled,
                            onCheckedChange = {
                                prefs.setBoolean(PreferenceManager.KEY_SPAM_FOREIGN_CALLERS_ENABLED, it)
                            }
                        )
                    }
                }
            }

            // 3. Weekly Community Database Card
            item {
                RivoAnimatedSection(delayMs = 80L) {
                    RivoExpressiveCard {
                        RivoSwitchListItem(
                            headline = "Weekly Community Spam DB",
                            supporting = "Silently sync compressed GitHub Release spam DB once a week via WorkManager",
                            leadingIcon = Icons.Outlined.CloudSync,
                            iconContainerColor = SpamColorTeal,
                            checked = weeklySyncEnabled,
                            onCheckedChange = { enabled ->
                                prefs.setBoolean(PreferenceManager.KEY_SPAM_WEEKLY_SYNC_ENABLED, enabled)
                                if (enabled) {
                                    SpamDbSyncWorker.ensurePeriodicScheduled(context)
                                } else {
                                    SpamDbSyncWorker.cancelPeriodic(context)
                                }
                            }
                        )
                        CardDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$totalRuleCount active spam rules",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Last synced: $lastSyncLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            FilledTonalButton(
                                enabled = !isSyncing,
                                onClick = {
                                    isSyncing = true
                                    scope.launch {
                                        val res = SpamDbSyncWorker.syncNow(context)
                                        isSyncing = false
                                        res.onSuccess { count ->
                                            Toast.makeText(
                                                context,
                                                "Spam DB synced ($count entries)",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }.onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                "Sync unavailable yet (${err.message ?: "offline"})",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(50)
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Syncing...")
                                } else {
                                    Icon(
                                        Icons.Outlined.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sync Now", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Country Presets Card
            item {
                RivoAnimatedSection(delayMs = 120L) {
                    RivoExpressiveCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Country Telemarketing Presets",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "One-tap official carrier & regulator prefix filters",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        CountrySpamHeuristics.PRESET_CARD_SPECS.forEach { preset ->
                            CardDivider()
                            val checked = enabledPresets.contains(preset.iso)
                            RivoSwitchListItem(
                                headline = preset.name,
                                supporting = preset.shortDescription,
                                leadingIcon = Icons.Outlined.OutlinedFlag,
                                iconContainerColor = if (checked) SpamColorRed else Color(0xFF607D8B),
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    CountrySpamHeuristics.setPresetEnabled(
                                        prefs = prefs,
                                        iso = preset.iso,
                                        enabled = isChecked,
                                        activeIso = resolvedCountry.iso
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // 5. Custom Blocklist URLs Card
            item {
                RivoAnimatedSection(delayMs = 160L) {
                    RivoExpressiveCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Custom Blocklist URLs",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Import any public .csv, .txt, or .json number list",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { showAddUrlDialog = true },
                                shape = RoundedCornerShape(50)
                            ) {
                                Icon(
                                    Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Add URL", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (customLists.isEmpty()) {
                            CardDivider()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No custom blocklist URLs added yet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            customLists.forEach { entry ->
                                CardDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = entry.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "${entry.entryCount} entries",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = entry.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        enabled = refreshingCustomId != entry.id,
                                        onClick = {
                                            refreshingCustomId = entry.id
                                            scope.launch {
                                                val res = withContext(Dispatchers.IO) {
                                                    GlobalSpamEngine.addOrRefreshCustomUrl(
                                                        context = context,
                                                        prefs = prefs,
                                                        rawUrl = entry.url,
                                                        existingId = entry.id
                                                    )
                                                }
                                                refreshingCustomId = null
                                                res.onSuccess { updated ->
                                                    Toast.makeText(
                                                        context,
                                                        "Updated ${updated.label} (${updated.entryCount} entries)",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }.onFailure { err ->
                                                    Toast.makeText(
                                                        context,
                                                        "Refresh failed: ${err.message ?: "error"}",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        }
                                    ) {
                                        if (refreshingCustomId == entry.id) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                Icons.Outlined.Refresh,
                                                contentDescription = "Refresh blocklist",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            GlobalSpamEngine.deleteCustomUrl(context, prefs, entry.id)
                                            Toast.makeText(context, "Removed ${entry.label}", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Delete blocklist",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCountryPicker) {
        val options = remember { CountrySpamHeuristics.selectableCountries() }
        AlertDialog(
            onDismissRequest = { showCountryPicker = false },
            title = { Text("Select Country Heuristics", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    options.forEach { (iso, label) ->
                        val selected = countryOverrideIso.equals(iso, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    prefs.setString(PreferenceManager.KEY_SPAM_COUNTRY_OVERRIDE, iso)
                                    showCountryPicker = false
                                }
                            )
                            TextButton(
                                onClick = {
                                    prefs.setString(PreferenceManager.KEY_SPAM_COUNTRY_OVERRIDE, iso)
                                    showCountryPicker = false
                                }
                            ) {
                                Text(label, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCountryPicker = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showAddUrlDialog) {
        var urlInput by remember { mutableStateOf("") }
        var isAdding by remember { mutableStateOf(false) }
        var errorText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!isAdding) showAddUrlDialog = false },
            title = { Text("Add Blocklist URL", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste any GitHub raw .csv, .txt, or .json spam list URL. Numbers are cached locally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = {
                            urlInput = it
                            errorText = null
                        },
                        label = { Text("https://raw.githubusercontent.com/...") },
                        singleLine = true,
                        isError = errorText != null,
                        supportingText = errorText?.let { msg -> { Text(msg) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isAdding && urlInput.isNotBlank(),
                    onClick = {
                        isAdding = true
                        errorText = null
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                GlobalSpamEngine.addOrRefreshCustomUrl(context, prefs, urlInput)
                            }
                            isAdding = false
                            res.onSuccess { entry ->
                                showAddUrlDialog = false
                                Toast.makeText(
                                    context,
                                    "Added ${entry.label} (${entry.entryCount} entries)",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }.onFailure { err ->
                                errorText = err.message ?: "Failed to fetch or parse URL"
                            }
                        }
                    }
                ) {
                    if (isAdding) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Fetching...")
                    } else {
                        Text("Import")
                    }
                }
            },
            dismissButton = {
                TextButton(enabled = !isAdding, onClick = { showAddUrlDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
