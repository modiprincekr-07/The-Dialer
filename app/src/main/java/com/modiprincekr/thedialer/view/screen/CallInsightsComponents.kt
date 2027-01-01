package com.modiprincekr.thedialer.view.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.BottomSheetDefaults
import com.modiprincekr.thedialer.view.components.rememberBottomSheetGlassState
import com.modiprincekr.thedialer.view.components.rivoGlassSheetSurface
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import coil.compose.AsyncImage
import com.modiprincekr.thedialer.controller.util.ContactCallInsight
import com.modiprincekr.thedialer.controller.util.InsightsFilterConfig
import com.modiprincekr.thedialer.controller.util.InsightsSourceCapsule
import com.modiprincekr.thedialer.controller.util.makeCall
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
internal data class InsightsPalette(
    val background: Color,
    val card: Color,
    val track: Color,
    val bar: Color,
    val barMuted: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val pillUnselectedBg: Color,
    val pillUnselectedBorder: Color,
    val todayPillBg: Color,
    val onBar: Color,
    val isDark: Boolean
)

@Composable
internal fun rememberInsightsPalette(
    useAppTheme: Boolean,
    useMaterialScheme: Boolean = false
): InsightsPalette {
    val isAppDark = ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    if (useMaterialScheme) {
        return InsightsPalette(
            background = MaterialTheme.colorScheme.surface,
            card = MaterialTheme.colorScheme.surfaceContainerLow,
            track = MaterialTheme.colorScheme.surfaceContainerHighest,
            bar = MaterialTheme.colorScheme.primary,
            barMuted = MaterialTheme.colorScheme.primary.copy(alpha = 0.36f),
            textPrimary = MaterialTheme.colorScheme.onSurface,
            textSecondary = MaterialTheme.colorScheme.onSurfaceVariant,
            divider = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            pillUnselectedBg = MaterialTheme.colorScheme.surfaceContainerHigh,
            pillUnselectedBorder = MaterialTheme.colorScheme.outlineVariant,
            todayPillBg = MaterialTheme.colorScheme.secondaryContainer,
            onBar = MaterialTheme.colorScheme.onPrimary,
            isDark = isAppDark
        )
    }
    return if (useAppTheme && isAppDark) {
        InsightsPalette(
            background = Color(0xFF000000),
            card = Color(0xFF141619),
            track = Color(0xFF2A2E35),
            bar = Color(0xFF8C96A3),
            barMuted = Color(0xFF454C56),
            textPrimary = Color(0xFFF2F4F7),
            textSecondary = Color(0xFF98A2B3),
            divider = Color(0xFF23272E),
            pillUnselectedBg = Color(0xFF141619),
            pillUnselectedBorder = Color(0xFF2F353D),
            todayPillBg = Color(0xFF2A2E35),
            onBar = Color(0xFF0D1014),
            isDark = true
        )
    } else {
        InsightsPalette(
            background = Color(0xFFFFFFFF),
            card = Color(0xFFF4F6F8),
            track = Color(0xFFE6EAEE),
            bar = Color(0xFF7A8594),
            barMuted = Color(0xFFBCC4CE),
            textPrimary = Color(0xFF1F2933),
            textSecondary = Color(0xFF687382),
            divider = Color(0xFFE5E9EE),
            pillUnselectedBg = Color(0xFFFFFFFF),
            pillUnselectedBorder = Color(0xFFD5DCE3),
            todayPillBg = Color(0xFFE6EAEE),
            onBar = Color(0xFFFFFFFF),
            isDark = false
        )
    }
}

internal fun formatInsightsDuration(seconds: Long): String {
    val s = seconds.coerceAtLeast(0L)
    val h = s / 3600L
    val m = (s % 3600L) / 60L
    val remSec = s % 60L
    return when {
        h > 0L && m > 0L -> "${h}h ${m}m"
        h > 0L -> "${h}h"
        m > 0L -> "${m}m"
        remSec > 0L -> "${remSec}s"
        else -> "0m"
    }
}

internal fun formatAxisDuration(seconds: Long): String {
    val s = seconds.coerceAtLeast(0L)
    return when {
        s == 0L -> "0h"
        s >= 3600L && s % 3600L == 0L -> "${s / 3600L}h"
        s >= 3600L -> String.format(Locale.getDefault(), "%.1fh", s / 3600f)
        s >= 60L -> "${s / 60L}m"
        else -> "${s}s"
    }
}

internal fun formatInsightsShortDate(timestampMs: Long): String {
    if (timestampMs <= 0L) return "—"
    return runCatching {
        SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(timestampMs))
    }.getOrDefault("—")
}

internal fun formatInsightsFullDateTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return "—"
    return runCatching {
        SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(Date(timestampMs))
    }.getOrDefault("—")
}

internal fun toggleInsightsSource(
    current: Set<InsightsSourceCapsule>,
    tapped: InsightsSourceCapsule
): Set<InsightsSourceCapsule> {
    val all = InsightsSourceCapsule.entries.toSet()
    return when {
        // When all 3 are active, tapping one solos it immediately
        current.size == all.size -> setOf(tapped)
        // Tapping the last remaining active capsule restores all 3 (never allow 0 sources)
        current.size == 1 && tapped in current -> all
        // Otherwise toggle the tapped capsule cleanly
        tapped in current -> current - tapped
        else -> current + tapped
    }
}

internal fun describeActiveSources(active: Set<InsightsSourceCapsule>): String {
    val all = InsightsSourceCapsule.entries
    return if (active.size == all.size || active.isEmpty()) {
        "Combined • All sources"
    } else {
        all.filter { it in active }.joinToString(" · ") { it.label }
    }
}

internal fun openSmsComposeSafely(context: Context, phoneNumber: String?) {
    val target = phoneNumber?.trim().orEmpty()
    if (target.isEmpty()) return
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(target)}")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

@Composable
internal fun InsightsAvatar(
    name: String,
    photoUri: String?,
    palette: InsightsPalette,
    size: Dp = 40.dp
) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.track),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUri.isNullOrBlank()) {
            AsyncImage(
                model = photoUri,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = initial,
                fontSize = (size.value * 0.40f).sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary
            )
        }
    }
}

@Composable
internal fun InsightsProgressBar(
    fraction: Float,
    palette: InsightsPalette,
    modifier: Modifier = Modifier,
    height: Dp = 5.dp
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(palette.track)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(height)
                    .clip(CircleShape)
                    .background(palette.bar)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContactInsightDetailSheet(
    contact: ContactCallInsight,
    periodLabel: String,
    sim1Label: String,
    sim2Label: String,
    palette: InsightsPalette,
    context: Context,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetGlass = rememberBottomSheetGlassState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (sheetGlass.isFeatureToggledOn) Color.Transparent else palette.background,
        contentColor = palette.textPrimary,
        scrimColor = Color.Black.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .rivoGlassSheetSurface(sheetGlass)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InsightsAvatar(
                    name = contact.displayName,
                    photoUri = contact.photoUri,
                    palette = palette,
                    size = 48.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contact.displayName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!contact.phoneNumber.isNullOrBlank() && contact.phoneNumber != contact.displayName) {
                        Text(
                            text = contact.phoneNumber,
                            fontSize = 13.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!contact.phoneNumber.isNullOrBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = {
                                onDismiss()
                                makeCall(context, contact.phoneNumber)
                            },
                            shape = CircleShape,
                            color = palette.card
                        ) {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Call,
                                    contentDescription = "Call",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                onDismiss()
                                openSmsComposeSafely(context, contact.phoneNumber)
                            },
                            shape = CircleShape,
                            color = palette.card
                        ) {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = "Message",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Total interaction summary card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Total interaction time ($periodLabel)",
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
                Text(
                    text = if (contact.hasReliableDuration) {
                        formatInsightsDuration(contact.selectedPeriodInteractionSec)
                    } else {
                        "Duration N/A"
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.textPrimary
                )
                Text(
                    text = "${contact.totalCallCount} ${if (contact.totalCallCount == 1) "call" else "calls"} total",
                    fontSize = 13.sp,
                    color = palette.textSecondary
                )
            }

            // Breakdown rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.card)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                DetailBreakdownRow(
                    label = if (sim1Label.equals("SIM 1", true)) "SIM 1" else "SIM 1 ($sim1Label)",
                    value = "${contact.sim1Count} • ${formatInsightsDuration(contact.sim1DurationSec)}",
                    palette = palette
                )
                HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                DetailBreakdownRow(
                    label = if (sim2Label.equals("SIM 2", true)) "SIM 2" else "SIM 2 ($sim2Label)",
                    value = "${contact.sim2Count} • ${formatInsightsDuration(contact.sim2DurationSec)}",
                    palette = palette
                )
                HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                DetailBreakdownRow(
                    label = "WA Voice",
                    value = if (contact.waVoiceCount > 0 && contact.waVoiceDurationSec == 0L) {
                        "${contact.waVoiceCount} • N/A"
                    } else {
                        "${contact.waVoiceCount} • ${formatInsightsDuration(contact.waVoiceDurationSec)}"
                    },
                    palette = palette
                )
                HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                DetailBreakdownRow(
                    label = "WA Video",
                    value = if (contact.waVideoCount > 0 && contact.waVideoDurationSec == 0L) {
                        "${contact.waVideoCount} • N/A"
                    } else {
                        "${contact.waVideoCount} • ${formatInsightsDuration(contact.waVideoDurationSec)}"
                    },
                    palette = palette
                )
                HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                DetailBreakdownRow(
                    label = "Incoming / Outgoing / Missed",
                    value = "${contact.incomingCount} / ${contact.outgoingCount} / ${contact.missedCount}",
                    palette = palette
                )
                if (!contact.peakHourWindow.isNullOrBlank()) {
                    HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                    DetailBreakdownRow(
                        label = "Peak talk time",
                        value = contact.peakHourWindow,
                        palette = palette
                    )
                }
                HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                DetailBreakdownRow(
                    label = "Last call",
                    value = formatInsightsFullDateTime(contact.lastCallTimestamp),
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun DetailBreakdownRow(
    label: String,
    value: String,
    palette: InsightsPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = palette.textSecondary
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InsightsPreferencesSheet(
    filters: InsightsFilterConfig,
    useAppTheme: Boolean,
    palette: InsightsPalette,
    onToggleIncludeMissed: (Boolean) -> Unit,
    onToggleIncludeUnknown: (Boolean) -> Unit,
    onToggleShowSms: (Boolean) -> Unit,
    onToggleHideHidden: (Boolean) -> Unit,
    onToggleUseAppTheme: (Boolean) -> Unit,
    onGoalHoursChange: (Int) -> Unit,
    onOpenContactUsage: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val goalPresets = listOf(0, 5, 10, 20, 30, 50)
    val sheetGlass = rememberBottomSheetGlassState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (sheetGlass.isFeatureToggledOn) Color.Transparent else palette.background,
        contentColor = palette.textPrimary,
        scrimColor = Color.Black.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .rivoGlassSheetSurface(sheetGlass)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Insights Settings",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.card)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                InsightsSwitchRow(
                    title = "Include missed calls",
                    checked = filters.includeMissedCalls,
                    palette = palette,
                    onCheckedChange = onToggleIncludeMissed
                )
                HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                InsightsSwitchRow(
                    title = "Include unknown numbers",
                    checked = filters.includeUnknownNumbers,
                    palette = palette,
                    onCheckedChange = onToggleIncludeUnknown
                )
                HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                InsightsSwitchRow(
                    title = "Show SMS count",
                    checked = filters.showSmsCount,
                    palette = palette,
                    onCheckedChange = onToggleShowSms
                )
                HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                InsightsSwitchRow(
                    title = "Hide hidden contacts",
                    checked = filters.hideHiddenContacts,
                    palette = palette,
                    onCheckedChange = onToggleHideHidden
                )
                HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                InsightsSwitchRow(
                    title = "Match app dark theme",
                    checked = useAppTheme,
                    palette = palette,
                    onCheckedChange = onToggleUseAppTheme
                )
            }

            // Monthly goal selector
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Monthly call goal",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary
                        )
                    }
                    Text(
                        text = if (filters.monthlyGoalHours == 0) "Off" else "${filters.monthlyGoalHours}h",
                        fontSize = 13.sp,
                        color = palette.textSecondary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    goalPresets.forEach { preset ->
                        val selected = filters.monthlyGoalHours == preset
                        Surface(
                            onClick = { onGoalHoursChange(preset) },
                            shape = CircleShape,
                            color = if (selected) palette.bar else palette.pillUnselectedBg,
                            border = if (selected) null else BorderStroke(1.dp, palette.pillUnselectedBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (preset == 0) "Off" else "${preset}h",
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) palette.onBar else palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                onClick = {
                    onDismiss()
                    onOpenContactUsage()
                },
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "View All Contact Usage",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightsSwitchRow(
    title: String,
    checked: Boolean,
    palette: InsightsPalette,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            color = palette.textPrimary
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onBar,
                checkedTrackColor = palette.bar,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.track,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
