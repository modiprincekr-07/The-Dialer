package com.modiprincekr.thedialer.view.screen

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.components.RivoGlassDropdownMenu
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.modiprincekr.thedialer.controller.util.CallInsightsRepository
import com.modiprincekr.thedialer.controller.util.CallInsightsSnapshot
import com.modiprincekr.thedialer.controller.util.ContactCallInsight
import com.modiprincekr.thedialer.controller.util.InsightsBucket
import com.modiprincekr.thedialer.controller.util.InsightsMonthOption
import com.modiprincekr.thedialer.controller.util.InsightsPeriod
import com.modiprincekr.thedialer.controller.util.InsightsSourceCapsule
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.theme.TabTransitionStyle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ContactUsageScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject
import kotlin.math.ceil

@Destination<RootGraph>(style = TabTransitionStyle::class)
@Composable
fun CallInsightsScreen(
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()

    val isMaterialExpressiveLook = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
    val useAppTheme = remember(settingsVersion) {
        prefs.getBoolean(PreferenceManager.KEY_INSIGHTS_USE_APP_THEME, false)
    }
    val filters = remember(settingsVersion) {
        CallInsightsRepository.readFilterConfig(prefs)
    }
    val palette = rememberInsightsPalette(
        useAppTheme = useAppTheme,
        useMaterialScheme = isMaterialExpressiveLook
    )

    var selectedPeriod by remember { mutableStateOf(InsightsPeriod.MONTH) }
    var selectedMonth by remember { mutableStateOf<InsightsMonthOption?>(null) }
    var activeSources by remember { mutableStateOf(InsightsSourceCapsule.entries.toSet()) }
    var selectedBucketIndex by remember { mutableStateOf<Int?>(null) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedContact by remember { mutableStateOf<ContactCallInsight?>(null) }
    var refreshTrigger by remember { mutableStateOf(0) }
    var snapshot by remember { mutableStateOf<CallInsightsSnapshot?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        CallInsightsRepository.invalidate()
        refreshTrigger++
    }

    LaunchedEffect(selectedPeriod, selectedMonth, activeSources, settingsVersion, refreshTrigger) {
        selectedBucketIndex = null
        snapshot = CallInsightsRepository.loadOverview(
            context = context,
            prefs = prefs,
            period = selectedPeriod,
            selectedMonth = selectedMonth,
            activeSources = activeSources,
            forceRefresh = refreshTrigger > 0
        )
    }

    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val currentSnapshot = snapshot
    val openContactUsage: () -> Unit = {
        val rangeArg = when (selectedPeriod) {
            InsightsPeriod.DAY -> "TODAY"
            InsightsPeriod.WEEK -> "THIS_WEEK"
            InsightsPeriod.MONTH -> if (selectedMonth?.isCurrentMonth == false) "CUSTOM_MONTH" else "THIS_MONTH"
        }
        navigator.navigate(
            ContactUsageScreenDestination(
                initialRange = rangeArg,
                initialYear = if (rangeArg == "CUSTOM_MONTH") (selectedMonth?.year ?: 0) else 0,
                initialMonth = if (rangeArg == "CUSTOM_MONTH") (selectedMonth?.monthZeroBased ?: -1) else -1,
                initialSources = activeSources.joinToString(",") { it.name }
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = navBottomPad + if (isMaterialExpressiveLook) 144.dp else 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Minimal Top Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Call Insights",
                        style = if (isMaterialExpressiveLook) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
                        fontSize = if (isMaterialExpressiveLook) 26.sp else 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    if (isMaterialExpressiveLook) {
                        Surface(
                            onClick = { showFilterSheet = true },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Insights filters",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        IconButton(onClick = { showFilterSheet = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Insights filters",
                                tint = palette.textPrimary
                            )
                        }
                    }
                }
            }

            // Permission notice (honest, never fabricates stats)
            if (currentSnapshot != null && !currentSnapshot.hasCallLogPermission) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.card,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Call log access needed",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Grant call log permission to compute real SIM and WhatsApp call statistics locally on this device.",
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CALL_LOG,
                                            Manifest.permission.READ_CONTACTS,
                                            Manifest.permission.READ_PHONE_STATE
                                        )
                                    )
                                },
                                shape = CircleShape,
                                color = palette.bar
                            ) {
                                Text(
                                    text = "Grant Permission",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.onBar,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Summary Card
            item {
                val monthOptions = currentSnapshot?.availableMonths.orEmpty()
                val headerLabel = when (selectedPeriod) {
                    InsightsPeriod.DAY -> "Today"
                    InsightsPeriod.WEEK -> "This Week"
                    InsightsPeriod.MONTH -> selectedMonth?.label
                        ?: monthOptions.firstOrNull { it.isCurrentMonth }?.label
                        ?: "This Month"
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.card)
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Period selector row
                    Box(modifier = Modifier.align(Alignment.Start)) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = monthOptions.isNotEmpty()) {
                                    showMonthMenu = true
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = headerLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Select month",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        RivoGlassDropdownMenu(
                            expanded = showMonthMenu,
                            onDismissRequest = { showMonthMenu = false }
                        ) {
                            monthOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (selectedMonth?.year == option.year && selectedMonth?.monthZeroBased == option.monthZeroBased) {
                                                FontWeight.SemiBold
                                            } else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        selectedMonth = option
                                        selectedPeriod = InsightsPeriod.MONTH
                                        showMonthMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Hero stat
                    Text(
                        text = formatInsightsDuration(currentSnapshot?.totalDurationSec ?: 0L),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 40.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Total Call Time",
                        fontSize = 13.sp,
                        color = palette.textSecondary
                    )
                    val missingWa = currentSnapshot?.waCallsWithoutDurationCount ?: 0
                    if (missingWa > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "• $missingWa WA ${if (missingWa == 1) "call" else "calls"} without duration",
                            fontSize = 11.sp,
                            color = palette.textSecondary
                        )
                    }

                    if (filters.monthlyGoalHours > 0 && currentSnapshot != null) {
                        val goalSec = filters.monthlyGoalHours * 3600L
                        val prog = (currentSnapshot.monthlyGoalProgressSec.toFloat() / goalSec.toFloat()).coerceIn(0f, 1f)
                        Spacer(Modifier.height(14.dp))
                        InsightsProgressBar(
                            fraction = prog,
                            palette = palette,
                            modifier = Modifier.fillMaxWidth(),
                            height = 3.dp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${formatInsightsDuration(currentSnapshot.monthlyGoalProgressSec)} / ${filters.monthlyGoalHours}h goal",
                            fontSize = 11.sp,
                            color = palette.textSecondary
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = palette.divider, thickness = 1.dp)
                    Spacer(Modifier.height(14.dp))

                    // 2-column bottom row: Calls | Messages
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Call,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${currentSnapshot?.totalCallCount ?: 0} Calls",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary
                            )
                        }
                        VerticalDivider(
                            modifier = Modifier.height(18.dp),
                            thickness = 1.dp,
                            color = palette.divider
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            val smsValue = when {
                                !filters.showSmsCount -> "—"
                                currentSnapshot?.hasSmsPermission == false -> "—"
                                currentSnapshot?.smsCount != null -> "${currentSnapshot.smsCount} Messages"
                                else -> "—"
                            }
                            Text(
                                text = smsValue,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            // 3. Activity Graph Card
            item {
                val buckets = currentSnapshot?.buckets.orEmpty()
                val activeBucket = selectedBucketIndex?.let { idx -> buckets.getOrNull(idx) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.card)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header + subtle readout when a bar is tapped
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.BarChart,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = selectedPeriod.chartTitle,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (activeBucket != null) {
                                        "${activeBucket.fullLabel} • ${formatInsightsDuration(activeBucket.durationSec)} • ${activeBucket.callCount} ${if (activeBucket.callCount == 1) "call" else "calls"}"
                                    } else {
                                        describeActiveSources(activeSources)
                                    },
                                    fontSize = 11.sp,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Rounded vertical bar chart
                    if (buckets.isEmpty() || buckets.all { it.durationSec == 0L && it.callCount == 0 }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No call records for this period",
                                fontSize = 13.sp,
                                color = palette.textSecondary
                            )
                        }
                    } else {
                        InsightsBarChart(
                            buckets = buckets,
                            selectedIndex = selectedBucketIndex,
                            palette = palette,
                            onBarClick = { idx ->
                                selectedBucketIndex = if (selectedBucketIndex == idx) null else idx
                            }
                        )
                    }

                    if (isMaterialExpressiveLook) {
                        val orderedPeriods = listOf(InsightsPeriod.DAY, InsightsPeriod.WEEK, InsightsPeriod.MONTH)
                        val segColors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            activeBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            orderedPeriods.forEachIndexed { idx, period ->
                                val selected = selectedPeriod == period
                                SegmentedButton(
                                    selected = selected,
                                    onClick = { selectedPeriod = period },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = orderedPeriods.size),
                                    colors = segColors,
                                    icon = {}
                                ) {
                                    Text(
                                        text = period.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        val sources = InsightsSourceCapsule.entries
                        MultiChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            sources.forEachIndexed { idx, capsule ->
                                val selected = capsule in activeSources
                                SegmentedButton(
                                    checked = selected,
                                    onCheckedChange = { activeSources = toggleInsightsSource(activeSources, capsule) },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = sources.size),
                                    colors = segColors
                                ) {
                                    Text(
                                        text = capsule.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        // Segmented Pill Controls: Week | Month | Day
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InsightsPeriod.entries.forEach { period ->
                                val selected = selectedPeriod == period
                                Surface(
                                    onClick = { selectedPeriod = period },
                                    shape = CircleShape,
                                    color = if (selected) palette.bar else palette.pillUnselectedBg,
                                    border = if (selected) null else BorderStroke(1.dp, palette.pillUnselectedBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = period.label,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) palette.onBar else palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        // 3 Source Capsule Selectors: WA Calls | SIM 1 | SIM 2
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InsightsSourceCapsule.entries.forEach { capsule ->
                                val selected = capsule in activeSources
                                Surface(
                                    onClick = { activeSources = toggleInsightsSource(activeSources, capsule) },
                                    shape = CircleShape,
                                    color = if (selected) palette.todayPillBg else palette.pillUnselectedBg,
                                    border = if (selected) null else BorderStroke(1.dp, palette.pillUnselectedBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = capsule.label,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (selected) palette.textPrimary else palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Top Contact Card
            item {
                val topContacts = currentSnapshot?.contacts.orEmpty().take(4)
                val maxDuration = topContacts.maxOfOrNull { it.totalDurationSec }?.coerceAtLeast(1L) ?: 1L
                val maxCalls = topContacts.maxOfOrNull { it.totalCallCount }?.coerceAtLeast(1) ?: 1

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.card)
                        .padding(vertical = 14.dp, horizontal = 18.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = openContactUsage)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.PersonOutline,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Top Contact",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "See all contacts",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    if (topContacts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No call records for this period",
                                fontSize = 13.sp,
                                color = palette.textSecondary
                            )
                        }
                    } else {
                        topContacts.forEachIndexed { index, contact ->
                            val ratio = if (contact.hasReliableDuration && maxDuration > 1L) {
                                contact.totalDurationSec.toFloat() / maxDuration.toFloat()
                            } else {
                                contact.totalCallCount.toFloat() / maxCalls.toFloat()
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedContact = contact }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InsightsAvatar(
                                    name = contact.displayName,
                                    photoUri = contact.photoUri,
                                    palette = palette,
                                    size = 38.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.displayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subText = if (contact.hasReliableDuration) {
                                        "${formatInsightsDuration(contact.totalDurationSec)} • ${contact.totalCallCount} ${if (contact.totalCallCount == 1) "Call" else "Calls"}"
                                    } else {
                                        "${contact.totalCallCount} ${if (contact.totalCallCount == 1) "Call" else "Calls"} • Duration N/A"
                                    }
                                    Text(
                                        text = subText,
                                        fontSize = 12.sp,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                InsightsProgressBar(
                                    fraction = ratio,
                                    palette = palette,
                                    modifier = Modifier.width(68.dp),
                                    height = 5.dp
                                )
                            }
                            if (index < topContacts.lastIndex) {
                                HorizontalDivider(
                                    color = palette.divider,
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(start = 50.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        InsightsPreferencesSheet(
            filters = filters,
            useAppTheme = useAppTheme,
            palette = palette,
            onToggleIncludeMissed = { prefs.setBoolean(PreferenceManager.KEY_INSIGHTS_INCLUDE_MISSED, it) },
            onToggleIncludeUnknown = { prefs.setBoolean(PreferenceManager.KEY_INSIGHTS_INCLUDE_UNKNOWN, it) },
            onToggleShowSms = { prefs.setBoolean(PreferenceManager.KEY_INSIGHTS_SHOW_SMS, it) },
            onToggleHideHidden = { prefs.setBoolean(PreferenceManager.KEY_INSIGHTS_HIDE_HIDDEN, it) },
            onToggleUseAppTheme = { prefs.setBoolean(PreferenceManager.KEY_INSIGHTS_USE_APP_THEME, it) },
            onGoalHoursChange = { prefs.setInt(PreferenceManager.KEY_INSIGHTS_MONTHLY_GOAL_HOURS, it) },
            onOpenContactUsage = openContactUsage,
            onDismiss = { showFilterSheet = false }
        )
    }

    selectedContact?.let { contact ->
        ContactInsightDetailSheet(
            contact = contact,
            periodLabel = currentSnapshot?.periodLabel ?: "Selected Period",
            sim1Label = currentSnapshot?.sim1Label ?: "SIM 1",
            sim2Label = currentSnapshot?.sim2Label ?: "SIM 2",
            palette = palette,
            context = context,
            onDismiss = { selectedContact = null }
        )
    }
}

@Composable
private fun InsightsBarChart(
    buckets: List<InsightsBucket>,
    selectedIndex: Int?,
    palette: InsightsPalette,
    onBarClick: (Int) -> Unit
) {
    val rawMax = buckets.maxOfOrNull { it.durationSec } ?: 0L
    val useCallCountFallback = rawMax == 0L
    val scaleMax: Long = if (useCallCountFallback) {
        val maxCalls = buckets.maxOfOrNull { it.callCount }?.coerceAtLeast(1) ?: 1
        maxCalls.toLong()
    } else {
        // Round up cleanly to nice intervals (15m, 30m, 1h, 2h, 4h, etc.)
        when {
            rawMax <= 1800L -> ((ceil(rawMax / 600.0)).toLong().coerceAtLeast(1L)) * 600L
            rawMax <= 3600L -> 3600L
            rawMax <= 7200L -> ((ceil(rawMax / 1800.0)).toLong()) * 1800L
            else -> ((ceil(rawMax / 3600.0)).toLong()) * 3600L
        }
    }

    val yLabels = listOf(
        scaleMax,
        scaleMax / 2L,
        0L
    ).map { value ->
        if (useCallCountFallback) "$value" else formatAxisDuration(value)
    }

    val chartHeight = 148.dp
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(buckets) {
        reveal.snapTo(0.15f)
        reveal.animateTo(
            targetValue = 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy)
        )
    }
    val revealFactor = reveal.value
    val targetFractions = remember(buckets, scaleMax, useCallCountFallback) {
        buckets.map { bucket ->
            val raw = if (useCallCountFallback) {
                bucket.callCount.toFloat() / scaleMax.toFloat()
            } else {
                bucket.durationSec.toFloat() / scaleMax.toFloat()
            }
            raw.coerceIn(0f, 1f)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            verticalAlignment = Alignment.Bottom
        ) {
            // Left Y-axis labels
            Column(
                modifier = Modifier
                    .width(34.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                yLabels.forEach { label ->
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        color = palette.textSecondary,
                        textAlign = TextAlign.End
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Gridlines + rounded vertical bars + tap hit zones
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val lineStroke = 1.dp.toPx()
                    // 3 crisp faint horizontal gridlines (top, mid, baseline)
                    listOf(0f, h * 0.5f, h - lineStroke / 2f).forEach { y ->
                        drawLine(
                            color = palette.divider,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = lineStroke
                        )
                    }

                    val count = buckets.size
                    if (count > 0) {
                        val slotW = w / count
                        val barW = (slotW * 0.52f).coerceAtMost(28.dp.toPx()).coerceAtLeast(10.dp.toPx())
                        val radius = barW / 2f
                        targetFractions.forEachIndexed { idx, targetFrac ->
                            val frac = targetFrac * revealFactor
                            val centerX = slotW * idx + slotW / 2f
                            val barH = (h * frac).coerceAtLeast(if (frac > 0f) radius else 0f)
                            if (barH > 0f) {
                                val isHighlighted = selectedIndex == null || selectedIndex == idx
                                val barColor = if (isHighlighted) palette.bar else palette.barMuted
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(centerX - barW / 2f, h - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(radius, radius)
                                )
                            }
                        }
                    }
                }

                // Exact-width tap targets matching each bar column
                Row(modifier = Modifier.fillMaxSize()) {
                    buckets.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onBarClick(idx) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // X-axis labels row aligned strictly with the bar area
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            buckets.forEachIndexed { idx, bucket ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onBarClick(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    if (bucket.isCurrentBucket) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.todayPillBg)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = bucket.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    } else {
                        Text(
                            text = bucket.label,
                            fontSize = 10.sp,
                            fontWeight = if (selectedIndex == idx) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selectedIndex == idx) palette.textPrimary else palette.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
