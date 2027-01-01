package com.modiprincekr.thedialer.view.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.modiprincekr.thedialer.controller.util.CallInsightsRepository
import com.modiprincekr.thedialer.controller.util.CallInsightsSnapshot
import com.modiprincekr.thedialer.view.components.RivoGlassDropdownMenu
import com.modiprincekr.thedialer.controller.util.ContactCallInsight
import com.modiprincekr.thedialer.controller.util.ContactUsageDateRange
import com.modiprincekr.thedialer.controller.util.ContactUsageSort
import com.modiprincekr.thedialer.controller.util.InsightsSourceCapsule
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject

@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun ContactUsageScreen(
    navigator: DestinationsNavigator,
    initialRange: String = "THIS_MONTH",
    initialYear: Int = 0,
    initialMonth: Int = -1,
    initialSources: String = "WA_CALLS,SIM_1,SIM_2"
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()

    val useAppTheme = remember(settingsVersion) {
        prefs.getBoolean(PreferenceManager.KEY_INSIGHTS_USE_APP_THEME, false)
    }
    val palette = rememberInsightsPalette(
        useAppTheme = useAppTheme,
        useMaterialScheme = com.modiprincekr.thedialer.view.theme.LocalAppLook.current == com.modiprincekr.thedialer.view.theme.AppLook.MATERIAL_EXPRESSIVE
    )

    val parsedInitialRange = remember(initialRange) {
        runCatching { ContactUsageDateRange.valueOf(initialRange) }.getOrDefault(ContactUsageDateRange.THIS_MONTH)
    }
    val parsedInitialSources = remember(initialSources) {
        initialSources.split(",")
            .mapNotNull { name -> runCatching { InsightsSourceCapsule.valueOf(name.trim()) }.getOrNull() }
            .toSet()
            .ifEmpty { InsightsSourceCapsule.entries.toSet() }
    }

    var dateRange by remember { mutableStateOf(parsedInitialRange) }
    var useCustomMonth by remember { mutableStateOf(initialRange == "CUSTOM_MONTH" && initialYear > 0 && initialMonth in 0..11) }
    var activeSources by remember { mutableStateOf(parsedInitialSources) }
    var sortOption by remember { mutableStateOf(ContactUsageSort.DURATION) }

    var showRangeMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var selectedContact by remember { mutableStateOf<ContactCallInsight?>(null) }

    var contacts by remember { mutableStateOf<List<ContactCallInsight>>(emptyList()) }
    var summary by remember { mutableStateOf<CallInsightsSnapshot?>(null) }

    LaunchedEffect(dateRange, useCustomMonth, activeSources, sortOption, settingsVersion) {
        val (list, snap) = CallInsightsRepository.loadContactUsage(
            context = context,
            prefs = prefs,
            dateRange = dateRange,
            customYear = if (useCustomMonth) initialYear else null,
            customMonthZeroBased = if (useCustomMonth) initialMonth else null,
            activeSources = activeSources,
            sort = sortOption
        )
        contacts = list
        summary = snap
    }

    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val maxDuration = remember(contacts) { contacts.maxOfOrNull { it.totalDurationSec }?.coerceAtLeast(1L) ?: 1L }
    val maxCalls = remember(contacts) { contacts.maxOfOrNull { it.totalCallCount }?.coerceAtLeast(1) ?: 1 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        // Minimal Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navigator.navigateUp() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.textPrimary
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Contact Usage",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
        }

        // Minimal Sticky Filter Bar: Date Range | Source Chips | Sort
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Date Range Dropdown Pill
            Box {
                Surface(
                    onClick = { showRangeMenu = true },
                    shape = CircleShape,
                    color = palette.card
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (useCustomMonth) (summary?.periodLabel ?: dateRange.label) else dateRange.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Date range",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                RivoGlassDropdownMenu(
                    expanded = showRangeMenu,
                    onDismissRequest = { showRangeMenu = false }
                ) {
                    ContactUsageDateRange.entries.forEach { range ->
                        DropdownMenuItem(
                            text = { Text(range.label) },
                            onClick = {
                                useCustomMonth = false
                                dateRange = range
                                showRangeMenu = false
                            }
                        )
                    }
                }
            }

            // Sort Dropdown Pill
            Box {
                Surface(
                    onClick = { showSortMenu = true },
                    shape = CircleShape,
                    color = palette.card
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapVert,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = sortOption.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary
                        )
                    }
                }
                RivoGlassDropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    ContactUsageSort.entries.forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt.label) },
                            onClick = {
                                sortOption = opt
                                showSortMenu = false
                            }
                        )
                    }
                }
            }

            // Source chips: All | WA Calls | SIM 1 | SIM 2
            val allSelected = activeSources.size == InsightsSourceCapsule.entries.size
            Surface(
                onClick = { activeSources = InsightsSourceCapsule.entries.toSet() },
                shape = CircleShape,
                color = if (allSelected) palette.bar else palette.pillUnselectedBg,
                border = if (allSelected) null else BorderStroke(1.dp, palette.pillUnselectedBorder)
            ) {
                Text(
                    text = "All",
                    fontSize = 12.sp,
                    fontWeight = if (allSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (allSelected) palette.onBar else palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
            InsightsSourceCapsule.entries.forEach { capsule ->
                val isSolo = !allSelected && capsule in activeSources
                Surface(
                    onClick = {
                        activeSources = toggleInsightsSource(activeSources, capsule)
                    },
                    shape = CircleShape,
                    color = if (isSolo) palette.bar else palette.pillUnselectedBg,
                    border = if (isSolo) null else BorderStroke(1.dp, palette.pillUnselectedBorder)
                ) {
                    Text(
                        text = capsule.label,
                        fontSize = 12.sp,
                        fontWeight = if (isSolo) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSolo) palette.onBar else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = palette.divider, thickness = 0.5.dp)

        if (contacts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = navBottomPad + 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No call records for this period",
                    fontSize = 14.sp,
                    color = palette.textSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = navBottomPad + 32.dp)
            ) {
                itemsIndexed(
                    items = contacts,
                    key = { _, item -> item.contactKey }
                ) { index, contact ->
                    val ratio = if (sortOption == ContactUsageSort.CALLS || (!contact.hasReliableDuration && maxDuration <= 1L)) {
                        contact.totalCallCount.toFloat() / maxCalls.toFloat()
                    } else if (contact.hasReliableDuration) {
                        contact.totalDurationSec.toFloat() / maxDuration.toFloat()
                    } else {
                        contact.totalCallCount.toFloat() / maxCalls.toFloat()
                    }

                    val waTag = when {
                        contact.waVoiceCount > 0 && contact.waVideoCount > 0 ->
                            " · WA ${contact.waVoiceCount}v/${contact.waVideoCount}vid"
                        contact.waVoiceCount > 0 ->
                            " · WA ${contact.waVoiceCount}v"
                        contact.waVideoCount > 0 ->
                            " · WA ${contact.waVideoCount}vid"
                        else -> ""
                    }
                    val metaText = "${contact.totalCallCount} ${if (contact.totalCallCount == 1) "call" else "calls"} (${contact.incomingCount} in · ${contact.outgoingCount} out)$waTag · Last: ${formatInsightsShortDate(contact.lastCallTimestamp)}"

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedContact = contact }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InsightsAvatar(
                                name = contact.displayName,
                                photoUri = contact.photoUri,
                                palette = palette,
                                size = 40.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = contact.displayName,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (contact.hasReliableDuration) {
                                            formatInsightsDuration(contact.totalDurationSec)
                                        } else {
                                            "${contact.totalCallCount} calls"
                                        },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = metaText,
                                    fontSize = 12.sp,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                InsightsProgressBar(
                                    fraction = ratio,
                                    palette = palette,
                                    modifier = Modifier.fillMaxWidth(),
                                    height = 4.dp
                                )
                            }
                        }
                    }
                    if (index < contacts.lastIndex) {
                        HorizontalDivider(
                            color = palette.divider,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = 68.dp, end = 16.dp)
                        )
                    }
                }
            }
        }
    }

    selectedContact?.let { contact ->
        ContactInsightDetailSheet(
            contact = contact,
            periodLabel = summary?.periodLabel ?: dateRange.label,
            sim1Label = summary?.sim1Label ?: "SIM 1",
            sim2Label = summary?.sim2Label ?: "SIM 2",
            palette = palette,
            context = context,
            onDismiss = { selectedContact = null }
        )
    }
}
