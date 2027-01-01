package com.modiprincekr.thedialer.view.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import com.modiprincekr.thedialer.view.components.rememberBottomSheetGlassState
import com.modiprincekr.thedialer.view.components.rivoGlassSheetSurface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.modiprincekr.thedialer.controller.util.makeCall
import com.modiprincekr.thedialer.kadi.KadiNodeEntity
import com.modiprincekr.thedialer.kadi.KadiNodeInfo
import com.modiprincekr.thedialer.kadi.KadiQaAnswer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
internal data class KadiPalette(
    val canvas: Color,
    val sphereHighlight: Color,
    val sphereMid: Color,
    val sphereShadow: Color,
    val sphereRim: Color,
    val sphereDot: Color,
    val pinColor: Color,
    val lineColor: Color,
    val secondaryLineColor: Color,
    val pillBg: Color,
    val pillBorder: Color,
    val cardBg: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val recentTint: Color,
    val isDark: Boolean
)

@Composable
internal fun rememberKadiPalette(): KadiPalette {
    val isDark = ColorUtils.calculateLuminance(MaterialTheme.colorScheme.background.toArgb()) < 0.5
    return if (isDark) {
        KadiPalette(
            canvas = Color(0xFF000000),
            sphereHighlight = Color(0xFF2D333D),
            sphereMid = Color(0xFF161A20),
            sphereShadow = Color(0xFF080A0D),
            sphereRim = Color(0xFF47505E),
            sphereDot = Color(0xFF5A6473),
            pinColor = Color(0xFFDDE3EC),
            lineColor = Color(0xFF6B7584),
            secondaryLineColor = Color(0xFF3E4652),
            pillBg = Color(0xFF000000),
            pillBorder = Color(0xFF363E4A),
            cardBg = Color(0xFF13161B),
            divider = Color(0xFF232830),
            textPrimary = Color(0xFFF2F4F7),
            textSecondary = Color(0xFF98A2B3),
            recentTint = Color(0xFF7FA6C9),
            isDark = true
        )
    } else {
        KadiPalette(
            canvas = Color(0xFFFAFAFA),
            sphereHighlight = Color(0xFFFFFFFF),
            sphereMid = Color(0xFFE4E7EC),
            sphereShadow = Color(0xFFBFC6CF),
            sphereRim = Color(0xFFA8B1BD),
            sphereDot = Color(0xFF8C96A3),
            pinColor = Color(0xFF2B3440),
            lineColor = Color(0xFF6B7685),
            secondaryLineColor = Color(0xFFB0B8C3),
            pillBg = Color(0xFFFFFFFF),
            pillBorder = Color(0xFFC8D0DA),
            cardBg = Color(0xFFF1F3F6),
            divider = Color(0xFFE3E7EC),
            textPrimary = Color(0xFF1F2933),
            textSecondary = Color(0xFF64707D),
            recentTint = Color(0xFF4A6FA5),
            isDark = false
        )
    }
}

internal val KADI_ACCENT_SWATCHES = listOf(
    "#7A8594",
    "#4A6FA5",
    "#5C8D7E",
    "#A67C52",
    "#9E6B8A",
    "#B85C5C"
)

internal fun parseHexColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
}

internal fun formatKadiDateTime(ts: Long): String {
    if (ts <= 0L) return "—"
    return runCatching {
        SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(ts))
    }.getOrDefault("—")
}

internal fun formatKadiDuration(sec: Long): String {
    val s = sec.coerceAtLeast(0L)
    val h = s / 3600L
    val m = (s % 3600L) / 60L
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        m > 0 -> "${m}m"
        s > 0 -> "${s}s"
        else -> "0m"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun KadiNodeActionSheet(
    info: KadiNodeInfo,
    palette: KadiPalette,
    context: Context,
    onDismiss: () -> Unit,
    onAddFromContacts: () -> Unit,
    onAddManually: () -> Unit,
    onFocus: () -> Unit,
    onEdit: () -> Unit,
    onAddSecondaryLink: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val node = info.node
    val isCenter = node.isCenter
    val sheetGlass = rememberBottomSheetGlassState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (sheetGlass.isFeatureToggledOn) Color.Transparent else palette.canvas,
        contentColor = palette.textPrimary,
        scrimColor = Color.Black.copy(alpha = 0.36f)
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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dotColor = parseHexColorOrNull(node.accentColorHex) ?: palette.pinColor
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.cardBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = node.displayLabel.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    if (!isCenter && node.accentColorHex != null) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(1.5.dp, palette.canvas, CircleShape)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isCenter) "Me (Center)" else node.displayLabel,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = buildList {
                        if (!isCenter && node.relationLabel.isNotBlank()) add(node.relationLabel)
                        if (!isCenter && node.contextTag.isNotBlank()) add(node.contextTag)
                        if (isCenter) add("Tap Add Person to grow your orbit")
                    }.joinToString(" • ")
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 13.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!isCenter) {
                // BFS Relation Path + Real Call Insights Summary
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.cardBg)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Path",
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                    Text(
                        text = info.pathBreadcrumb,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                    val cs = info.callSummary
                    if (cs != null && (cs.lastCallTimestamp > 0L || cs.monthCallCount > 0)) {
                        HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Last Call", fontSize = 11.sp, color = palette.textSecondary)
                                Text(
                                    text = if (cs.lastCallTimestamp > 0L) {
                                        val src = if (cs.lastCallSourceLabel.isNotBlank()) " · ${cs.lastCallSourceLabel}" else ""
                                        "${formatKadiDateTime(cs.lastCallTimestamp)}$src"
                                    } else "—",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("This Month", fontSize = 11.sp, color = palette.textSecondary)
                                Text(
                                    text = if (cs.hasReliableDuration) {
                                        "${formatKadiDuration(cs.monthDurationSec)} (${cs.monthCallCount})"
                                    } else {
                                        "${cs.monthCallCount} calls"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                    if (node.note.isNotBlank()) {
                        HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                        Text(node.note, fontSize = 12.sp, color = palette.textSecondary)
                    }
                }
            }

            // Add Person — two explicit choices (Contacts or Manual)
            Text(
                text = if (isCenter) "Add Direct Connection" else "Add Branch Under ${node.displayLabel}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onAddFromContacts,
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.Contacts, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("From Contacts", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                    }
                }
                Surface(
                    onClick = onAddManually,
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Manually", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                    }
                }
            }

            if (!isCenter) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!node.phoneNumber.isNullOrBlank()) {
                        ActionChip(Icons.Outlined.Call, "Call", palette) {
                            onDismiss()
                            makeCall(context, node.phoneNumber)
                        }
                        ActionChip(Icons.Outlined.ChatBubbleOutline, "Message", palette) {
                            onDismiss()
                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(node.phoneNumber)}")).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    }
                    ActionChip(Icons.Outlined.CenterFocusWeak, "Focus", palette, onFocus)
                    ActionChip(Icons.Outlined.Edit, "Edit", palette, onEdit)
                    ActionChip(Icons.Outlined.Link, "Link", palette, onAddSecondaryLink)
                    ActionChip(Icons.Outlined.Delete, "Delete", palette, onDelete)
                }
            }
        }
    }
}

@Composable
private fun ActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    palette: KadiPalette,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.cardBg,
        border = BorderStroke(0.5.dp, palette.pillBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = palette.textPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
        }
    }
}

@Composable
internal fun KadiPersonEditorDialog(
    title: String,
    initialLabel: String = "",
    initialRelation: String = "",
    initialContextTag: String = "",
    initialPhone: String = "",
    initialNote: String = "",
    initialAccentHex: String? = null,
    isPhoneEditable: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (
        displayLabel: String,
        relationLabel: String,
        contextTag: String,
        phone: String,
        note: String,
        accentHex: String?
    ) -> Unit
) {
    var displayLabel by remember { mutableStateOf(initialLabel) }
    var relationLabel by remember { mutableStateOf(initialRelation) }
    var contextTag by remember { mutableStateOf(initialContextTag) }
    var phone by remember { mutableStateOf(initialPhone) }
    var note by remember { mutableStateOf(initialNote) }
    var accentHex by remember { mutableStateOf(initialAccentHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = displayLabel,
                    onValueChange = { displayLabel = it },
                    label = { Text("Pill Label / Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = relationLabel,
                    onValueChange = { relationLabel = it },
                    label = { Text("Relation (e.g. Maa, Badi Buaa, Friend)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contextTag,
                    onValueChange = { contextTag = it },
                    label = { Text("Context Tag (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isPhoneEditable) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(2.dp))
                Text("Accent Dot (optional)", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KADI_ACCENT_SWATCHES.forEach { hex ->
                        val color = parseHexColorOrNull(hex) ?: Color.Gray
                        val selected = accentHex == hex
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 2.5.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { accentHex = if (selected) null else hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    val label = displayLabel.trim().ifBlank { relationLabel.trim() }
                    if (label.isNotBlank()) {
                        onSave(label, relationLabel.trim(), contextTag.trim(), phone.trim(), note.trim(), accentHex)
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun KadiSecondaryLinkDialog(
    sourceNode: KadiNodeEntity,
    candidateNodes: List<KadiNodeEntity>,
    onDismiss: () -> Unit,
    onCreateLink: (targetNodeId: String, relation: String) -> Unit
) {
    var relation by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Link ${sourceNode.displayLabel} to…") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = relation,
                    onValueChange = { relation = it },
                    label = { Text("Relation label (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (candidateNodes.isEmpty()) {
                        Text(
                            "Add more people first to create a secondary link.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        candidateNodes.forEach { target ->
                            Surface(
                                onClick = { onCreateLink(target.nodeId, relation.trim()) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(target.displayLabel, fontWeight = FontWeight.Medium)
                                    if (target.relationLabel.isNotBlank()) {
                                        Text(
                                            target.relationLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
internal fun KadiDeleteConfirmDialog(
    info: KadiNodeInfo,
    onDismiss: () -> Unit,
    onConfirm: (reparentChildren: Boolean) -> Unit
) {
    val hasChildren = info.directChildrenCount > 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete ${info.node.displayLabel}?") },
        text = {
            Text(
                if (hasChildren) {
                    "${info.node.displayLabel} has ${info.directChildrenCount} connected branch(es). Re-parent them up one level or delete the entire branch."
                } else {
                    "Remove ${info.node.displayLabel} from your Kadi orbit?"
                }
            )
        },
        confirmButton = {
            if (hasChildren) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { onConfirm(false) }) {
                        Text("Delete Branch", color = MaterialTheme.colorScheme.error)
                    }
                    FilledTonalButton(onClick = { onConfirm(true) }) {
                        Text("Re-parent")
                    }
                }
            } else {
                FilledTonalButton(onClick = { onConfirm(false) }) {
                    Text("Delete")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun KadiAskSheet(
    palette: KadiPalette,
    isLoading: Boolean,
    lastAnswer: KadiQaAnswer?,
    onAsk: (String) -> Unit,
    onFocusNode: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    val suggestions = listOf(
        "Maine apne cousin se last kab baat ki thi?",
        "Papa ke side sabse zyada baat kis-se hui?",
        "Bhai ke through kaun connected hai?"
    )

    fun submitQuery(text: String = query) {
        val trimmed = text.trim()
        if (trimmed.isNotEmpty() && !isLoading) {
            focusManager.clearFocus()
            keyboardController?.hide()
            onAsk(trimmed)
        }
    }

    LaunchedEffect(lastAnswer) {
        if (lastAnswer != null) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val sheetGlass = rememberBottomSheetGlassState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (sheetGlass.isFeatureToggledOn) Color.Transparent else palette.canvas,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .rivoGlassSheetSurface(sheetGlass)
                .verticalScroll(scrollState)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ask Kadi", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Ask about relations or call history…") },
                trailingIcon = {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(
                            onClick = { submitQuery() },
                            enabled = query.isNotBlank()
                        ) {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = "Search Kadi"
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { submitQuery() },
                    onDone = { submitQuery() }
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                suggestions.forEach { hint ->
                    Surface(
                        onClick = {
                            query = hint
                            submitQuery(hint)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = palette.cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = hint,
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }
            if (lastAnswer != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.cardBg)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (lastAnswer.usedLlm) "Grounded Answer • ${lastAnswer.llmLabel ?: "On-device LLM"}" else "Instant Graph Answer",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary
                    )
                    Text(
                        text = lastAnswer.answerText,
                        fontSize = 13.sp,
                        color = palette.textPrimary
                    )
                    if (lastAnswer.matchedNodes.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            lastAnswer.matchedNodes.take(5).forEach { info ->
                                Surface(
                                    onClick = {
                                        onDismiss()
                                        onFocusNode(info.node.nodeId)
                                    },
                                    shape = CircleShape,
                                    color = palette.pillBg,
                                    border = BorderStroke(0.5.dp, palette.pillBorder)
                                ) {
                                    Text(
                                        text = info.node.displayLabel,
                                        fontSize = 11.sp,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KadiSettingsSheet(
    palette: KadiPalette,
    hideHidden: Boolean,
    showRecencyTint: Boolean,
    inertiaEnabled: Boolean,
    context: Context,
    onToggleHideHidden: (Boolean) -> Unit,
    onToggleRecencyTint: (Boolean) -> Unit,
    onToggleInertia: (Boolean) -> Unit,
    onRelayout: () -> Unit,
    onExportJson: () -> Unit,
    onResetGraph: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showResetConfirm by remember { mutableStateOf(false) }
    val sheetGlass = rememberBottomSheetGlassState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (sheetGlass.isFeatureToggledOn) Color.Transparent else palette.canvas,
        contentColor = palette.textPrimary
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
            Text("Kadi Settings", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.cardBg)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                KadiSwitchRow("Hide hidden contacts", hideHidden, palette, onToggleHideHidden)
                HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                KadiSwitchRow("Show call recency tint", showRecencyTint, palette, onToggleRecencyTint)
                HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                KadiSwitchRow("Orb animation / inertia", inertiaEnabled, palette, onToggleInertia)
            }
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onRelayout()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Re-layout Orb Branches", color = palette.textPrimary)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExportJson,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Export JSON", color = palette.textPrimary)
                }
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reset Graph", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Kadi Graph?") },
            text = { Text("This removes all added people and links, leaving only the center Me sphere.") },
            confirmButton = {
                FilledTonalButton(onClick = {
                    showResetConfirm = false
                    onDismiss()
                    onResetGraph()
                }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun KadiSwitchRow(
    title: String,
    checked: Boolean,
    palette: KadiPalette,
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
        Text(title, fontSize = 14.sp, color = palette.textPrimary)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

internal fun copyJsonToClipboard(context: Context, json: String) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Kadi Graph JSON", json))
        Toast.makeText(context, "Kadi graph JSON copied to clipboard", Toast.LENGTH_SHORT).show()
    }
}
