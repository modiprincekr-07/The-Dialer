package com.modiprincekr.thedialer.view.screen.settings

import android.content.ClipData
import android.content.Context
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import com.modiprincekr.thedialer.view.components.RivoGlassDropdownMenu
import com.modiprincekr.thedialer.view.components.rememberBottomSheetGlassState
import com.modiprincekr.thedialer.view.components.rivoGlassSheetSurface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.ghost.GhostFormat
import com.modiprincekr.thedialer.ghost.GhostViewModel
import com.modiprincekr.thedialer.ghost.MobileDataStatus
import com.modiprincekr.thedialer.ghost.data.CommandLogEntry
import com.modiprincekr.thedialer.ghost.data.GhostSession
import com.modiprincekr.thedialer.ghost.data.Preset
import com.modiprincekr.thedialer.ghost.data.ScheduleEntry
import com.modiprincekr.thedialer.ghost.data.SessionStats
import com.modiprincekr.thedialer.ghost.domain.GhostModeController
import com.modiprincekr.thedialer.ghost.domain.NetworkMask
import com.modiprincekr.thedialer.ghost.domain.SlotDiagnostics
import com.modiprincekr.thedialer.ghost.scheduling.ScheduleWindow
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoIconBox
import kotlinx.coroutines.delay
import java.text.DateFormatSymbols

@Composable
internal fun GhostCodeBlock(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                SelectionContainer {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            textDirection = TextDirection.Ltr
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
internal fun GhostPresetsSubView(
    vm: GhostViewModel,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onImport: () -> Unit,
    onExport: () -> Unit
) {
    val context = LocalContext.current
    val presets by vm.presets.collectAsState()
    val activeId by vm.activePresetId.collectAsState()
    val isOn by vm.isOn.collectAsState()
    val snapshot by vm.appliedSnapshot.collectAsState()
    val pendingImport by vm.pendingImport.collectAsState()

    var editing by rememberSaveable(stateSaver = GhostPresetSaver) { mutableStateOf<Preset?>(null) }
    var deleting by rememberSaveable(stateSaver = GhostPresetSaver) { mutableStateOf<Preset?>(null) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val selectedId = if (isOn) snapshot?.presetId ?: activeId else activeId
    val duplicateSuffix = stringResource(R.string.ghost_preset_copy_suffix)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = topPadding + 12.dp,
                bottom = bottomPadding + 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.ghost_presets_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.ghost_action_more))
                        }
                        RivoGlassDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.ghost_presets_import)) },
                                leadingIcon = { Icon(Icons.Outlined.FileDownload, null) },
                                onClick = { menuOpen = false; onImport() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.ghost_presets_export)) },
                                leadingIcon = { Icon(Icons.Outlined.FileUpload, null) },
                                enabled = presets.any { !it.isBuiltIn },
                                onClick = { menuOpen = false; onExport() }
                            )
                        }
                    }
                }
            }
            if (isOn) {
                item {
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Outlined.Lock, null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    stringResource(R.string.ghost_presets_locked_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    stringResource(R.string.ghost_presets_locked_text),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            items(presets, key = { it.id }) { preset ->
                GhostPresetCard(
                    preset = preset,
                    selected = preset.id == selectedId,
                    locked = isOn,
                    onSelect = { vm.selectPreset(preset.id) },
                    onDuplicate = { title ->
                        vm.savePreset(
                            preset.copy(
                                id = "",
                                title = "$title $duplicateSuffix",
                                isBuiltIn = false,
                                titleRes = 0,
                                descriptionRes = 0
                            )
                        )
                    },
                    onEdit = { editing = preset },
                    onDelete = { deleting = preset }
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = { editing = Preset("", "", "", emptyList(), emptyList(), null, isBuiltIn = false) },
            icon = { Icon(Icons.Filled.Add, null) },
            text = { Text(stringResource(R.string.ghost_presets_new)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = bottomPadding + 16.dp)
        )
    }

    editing?.let { preset ->
        GhostPresetEditorDialog(
            initial = preset,
            onSave = { saved ->
                vm.savePreset(saved)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }

    deleting?.let { preset ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.ghost_preset_delete_title)) },
            text = { Text(stringResource(R.string.ghost_preset_delete_text, GhostFormat.presetTitle(context, preset))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deletePreset(preset.id)
                        deleting = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.ghost_action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.ghost_action_cancel)) }
            }
        )
    }

    pendingImport?.let { parsed ->
        GhostImportConfirmDialog(presets = parsed, onConfirm = vm::confirmImport, onDismiss = vm::cancelImport)
    }
}

@Composable
private fun GhostPresetCard(
    preset: Preset,
    selected: Boolean,
    locked: Boolean,
    onSelect: () -> Unit,
    onDuplicate: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var expanded by rememberSaveable(preset.id) { mutableStateOf(false) }
    val title = GhostFormat.presetTitle(context, preset)
    val description = GhostFormat.presetDescription(context, preset)
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onSelect,
        enabled = !locked || selected,
        shape = RoundedCornerShape(22.dp),
        color = if (selected) scheme.primaryContainer.copy(alpha = 0.45f) else scheme.surfaceContainerLow,
        border = if (selected) BorderStroke(1.5.dp, scheme.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(Modifier.padding(start = 8.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                RadioButton(
                    selected = selected,
                    onClick = null,
                    enabled = !locked || selected,
                    modifier = Modifier.padding(10.dp)
                )
                Column(Modifier.weight(1f).padding(top = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (preset.isBuiltIn) scheme.secondaryContainer else scheme.tertiaryContainer
                        ) {
                            Text(
                                text = stringResource(if (preset.isBuiltIn) R.string.ghost_preset_builtin else R.string.ghost_preset_custom),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            description,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = if (expanded) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (expanded) {
                Column(Modifier.padding(start = 12.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.ghost_preset_on_commands), style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                    GhostCodeBlock(preset.onCommands.joinToString("\n"))
                    Text(stringResource(R.string.ghost_preset_off_commands), style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                    GhostCodeBlock(preset.offCommands.joinToString("\n"))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { expanded = !expanded }) {
                    Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (expanded) R.string.ghost_preset_hide_commands else R.string.ghost_preset_show_commands))
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { onDuplicate(title) }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.ghost_action_duplicate))
                }
                if (!preset.isBuiltIn) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.ghost_action_edit))
                    }
                    IconButton(onClick = onDelete, enabled = !(locked && selected)) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.ghost_action_delete))
                    }
                }
            }
        }
    }
}

private const val PRESET_SEP = "\u0000"

private val GhostPresetSaver: Saver<Preset?, String> = Saver(
    save = { preset ->
        preset?.let {
            listOf(
                it.id, it.title, it.description,
                it.onCommands.joinToString("\n"), it.offCommands.joinToString("\n"),
                it.networkMaskCaptureCommand.orEmpty(), it.isBuiltIn.toString(),
                it.titleRes.toString(), it.descriptionRes.toString()
            ).joinToString(PRESET_SEP)
        } ?: ""
    },
    restore = { raw ->
        if (raw.isEmpty()) null else raw.split(PRESET_SEP).let { parts ->
            Preset(
                id = parts[0],
                title = parts[1],
                description = parts[2],
                onCommands = parts[3].lines().filter { it.isNotBlank() },
                offCommands = parts[4].lines().filter { it.isNotBlank() },
                networkMaskCaptureCommand = parts[5].ifEmpty { null },
                isBuiltIn = parts[6].toBoolean(),
                titleRes = parts[7].toInt(),
                descriptionRes = parts[8].toInt()
            )
        }
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GhostPresetEditorDialog(initial: Preset, onSave: (Preset) -> Unit, onDismiss: () -> Unit) {
    var title by rememberSaveable { mutableStateOf(initial.title) }
    var description by rememberSaveable { mutableStateOf(initial.description) }
    var onText by rememberSaveable { mutableStateOf(initial.onCommands.joinToString("\n")) }
    var offText by rememberSaveable { mutableStateOf(initial.offCommands.joinToString("\n")) }
    var capture by rememberSaveable { mutableStateOf(initial.networkMaskCaptureCommand.orEmpty()) }

    val onCommands = onText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val offCommands = offText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val canSave = title.isNotBlank() && onCommands.isNotEmpty() && offCommands.isNotEmpty()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(if (initial.id.isEmpty()) R.string.ghost_editor_title_new else R.string.ghost_editor_title_edit)) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, stringResource(R.string.ghost_action_cancel)) }
                    },
                    actions = {
                        TextButton(
                            enabled = canSave,
                            onClick = {
                                onSave(
                                    initial.copy(
                                        title = title.trim(),
                                        description = description.trim(),
                                        onCommands = onCommands,
                                        offCommands = offCommands,
                                        networkMaskCaptureCommand = capture.trim().ifEmpty { null },
                                        isBuiltIn = false,
                                        titleRes = 0,
                                        descriptionRes = 0
                                    )
                                )
                            }
                        ) { Text(stringResource(R.string.ghost_action_save)) }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.ghost_editor_field_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.ghost_editor_field_description)) },
                    modifier = Modifier.fillMaxWidth()
                )
                val commandStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    textDirection = TextDirection.Ltr,
                    textAlign = TextAlign.Left
                )
                OutlinedTextField(
                    value = onText,
                    onValueChange = { onText = it },
                    label = { Text(stringResource(R.string.ghost_editor_field_on)) },
                    supportingText = { Text(stringResource(R.string.ghost_editor_one_per_line)) },
                    textStyle = commandStyle,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp)
                )
                OutlinedTextField(
                    value = offText,
                    onValueChange = { offText = it },
                    label = { Text(stringResource(R.string.ghost_editor_field_off)) },
                    supportingText = { Text(stringResource(R.string.ghost_editor_one_per_line)) },
                    textStyle = commandStyle,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp)
                )
                OutlinedTextField(
                    value = capture,
                    onValueChange = { capture = it },
                    label = { Text(stringResource(R.string.ghost_editor_field_capture)) },
                    supportingText = { Text(stringResource(R.string.ghost_editor_capture_hint)) },
                    singleLine = true,
                    textStyle = commandStyle,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.ghost_editor_placeholders_title), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.ghost_editor_placeholders_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GhostImportConfirmDialog(presets: List<Preset>, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.WarningAmber, null) },
        title = { Text(pluralStringResource(R.plurals.ghost_import_title, presets.size, presets.size)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.ghost_import_warning), style = MaterialTheme.typography.bodyMedium)
                presets.forEach { preset ->
                    Text(preset.title, style = MaterialTheme.typography.titleSmall)
                    GhostCodeBlock(
                        (preset.onCommands.map { "ON  $it" } + preset.offCommands.map { "OFF $it" }).joinToString("\n")
                    )
                }
            }
        },
        confirmButton = { Button(onClick = onConfirm) { Text(stringResource(R.string.ghost_action_import)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ghost_action_cancel)) } }
    )
}

private val NEW_SCHEDULE_WINDOW = ScheduleEntry(ScheduleEntry.NEW_ID, 23 * 60, 8 * 60, ScheduleWindow.ALL_DAYS)

private val GhostScheduleEntrySaver = listSaver<ScheduleEntry?, Int>(
    save = { entry -> entry?.let { listOf(it.id, it.startMinute, it.endMinute, it.days, if (it.enabled) 1 else 0) } ?: emptyList() },
    restore = { values -> if (values.size < 5) null else ScheduleEntry(values[0], values[1], values[2], values[3], values[4] == 1) }
)

@Composable
internal fun GhostScheduleSubView(
    vm: GhostViewModel,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val context = LocalContext.current
    val schedules by vm.schedules.collectAsState()
    var editing by rememberSaveable(stateSaver = GhostScheduleEntrySaver) { mutableStateOf<ScheduleEntry?>(null) }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = topPadding + 12.dp,
                    bottom = bottomPadding + 88.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(R.string.ghost_schedule_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (schedules.isEmpty()) {
                RivoExpressiveCard {
                    Text(
                        stringResource(R.string.ghost_schedule_list_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            schedules.forEach { entry ->
                val content = if (entry.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                RivoExpressiveCard(modifier = Modifier.clickable { editing = entry }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                GhostFormat.window(context, entry.startMinute, entry.endMinute),
                                style = MaterialTheme.typography.headlineSmall,
                                color = content
                            )
                            Text(
                                GhostFormat.scheduleDays(context, entry.days),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = entry.enabled, onCheckedChange = { enabled -> vm.saveSchedule(entry.copy(enabled = enabled)) })
                    }
                }
            }
            if (schedules.size > 1) {
                Text(
                    stringResource(R.string.ghost_schedule_overlap_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                stringResource(R.string.ghost_schedule_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ExtendedFloatingActionButton(
            onClick = { editing = NEW_SCHEDULE_WINDOW },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.ghost_schedule_add)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = bottomPadding + 16.dp)
        )
    }

    editing?.let { entry ->
        GhostScheduleSheet(
            entry = entry,
            onSave = vm::saveSchedule,
            onDelete = if (entry.id == ScheduleEntry.NEW_ID) null else ({ vm.deleteSchedule(entry.id) }),
            onDismiss = { editing = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GhostScheduleSheet(
    entry: ScheduleEntry,
    onSave: (ScheduleEntry) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var start by rememberSaveable { mutableIntStateOf(entry.startMinute) }
    var end by rememberSaveable { mutableIntStateOf(entry.endMinute) }
    var selectedDays by rememberSaveable { mutableIntStateOf(entry.days) }
    var picking by rememberSaveable { mutableStateOf<String?>(null) }

    val sheetGlass = rememberBottomSheetGlassState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (sheetGlass.isFeatureToggledOn) Color.Transparent else BottomSheetDefaults.ContainerColor
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .rivoGlassSheetSurface(sheetGlass)
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                stringResource(if (onDelete == null) R.string.ghost_schedule_new_window else R.string.ghost_schedule_edit_window),
                style = MaterialTheme.typography.titleLarge
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedCard(modifier = Modifier.weight(1f).clickable { picking = "start" }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.ghost_schedule_from), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(GhostFormat.minuteOfDay(context, start), style = MaterialTheme.typography.headlineMedium)
                    }
                }
                OutlinedCard(modifier = Modifier.weight(1f).clickable { picking = "end" }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.ghost_schedule_to), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(GhostFormat.minuteOfDay(context, end), style = MaterialTheme.typography.headlineMedium)
                    }
                }
            }

            val locale = LocalConfiguration.current.locales[0]
            val compact = remember(locale) { GhostFormat.compactWeekdays(locale) }
            val week = remember(locale) { ScheduleWindow.week(GhostFormat.firstDayOfWeek(locale)) }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                week.forEach { day ->
                    val bit = ScheduleWindow.dayBit(day)
                    val selected = selectedDays and bit != 0
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .toggleable(value = selected, role = Role.Checkbox) { selectedDays = selectedDays xor bit }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(compact[day], style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }

            val length = ScheduleWindow.durationMinutes(start, end)
            val noDays = selectedDays and ScheduleWindow.ALL_DAYS == 0
            val everyDay = selectedDays and ScheduleWindow.ALL_DAYS == ScheduleWindow.ALL_DAYS
            val duration = GhostFormat.duration(context, length * 60_000L)
            Text(
                when {
                    start == end -> stringResource(R.string.ghost_schedule_empty_window)
                    noDays -> stringResource(R.string.ghost_schedule_no_days)
                    everyDay -> stringResource(R.string.ghost_schedule_summary, duration)
                    else -> stringResource(R.string.ghost_schedule_summary_days, duration, GhostFormat.scheduleDays(context, selectedDays))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (start == end || noDays) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (start > end && !everyDay) {
                Text(
                    stringResource(R.string.ghost_schedule_overnight_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) {
                    TextButton(
                        onClick = { onDelete(); onDismiss() },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text(stringResource(R.string.ghost_action_delete)) }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.ghost_action_cancel)) }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = start != end && !noDays,
                    onClick = {
                        onSave(entry.copy(startMinute = start, endMinute = end, days = selectedDays, enabled = true))
                        onDismiss()
                    }
                ) { Text(stringResource(R.string.ghost_action_save)) }
            }
        }
    }

    picking?.let { which ->
        val initial = if (which == "start") start else end
        val pickerState = rememberTimePickerState(
            initialHour = initial / 60,
            initialMinute = initial % 60,
            is24Hour = DateFormat.is24HourFormat(context)
        )
        AlertDialog(
            onDismissRequest = { picking = null },
            title = { Text(stringResource(if (which == "start") R.string.ghost_schedule_from else R.string.ghost_schedule_to)) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    val minute = pickerState.hour * 60 + pickerState.minute
                    if (which == "start") start = minute else end = minute
                    picking = null
                }) { Text(stringResource(R.string.ghost_action_ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = null }) { Text(stringResource(R.string.ghost_action_cancel)) } }
        )
    }
}

@Composable
internal fun GhostStatsSubView(
    vm: GhostViewModel,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val sessions by vm.sessions.collectAsState()
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val context = LocalContext.current
    val daily = SessionStats.dailyTotals(sessions, now)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = topPadding + 12.dp,
                bottom = bottomPadding + 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTileCard(stringResource(R.string.ghost_stats_today), GhostFormat.duration(context, daily.last()), Modifier.weight(1f))
            StatTileCard(stringResource(R.string.ghost_stats_week), GhostFormat.duration(context, daily.sum()), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTileCard(
                stringResource(R.string.ghost_stats_all),
                GhostFormat.duration(context, SessionStats.durationInWindow(sessions, 0L, now)),
                Modifier.weight(1f)
            )
            val locale = LocalConfiguration.current.locales[0]
            StatTileCard(
                stringResource(R.string.ghost_stats_sessions),
                String.format(locale, "%d", sessions.size),
                Modifier.weight(1f)
            )
        }

        Text(
            text = stringResource(R.string.ghost_stats_last_7_days).uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, top = 6.dp)
        )
        RivoExpressiveCard {
            val barColor = MaterialTheme.colorScheme.primary
            val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            val max = daily.maxOrNull()?.coerceAtLeast(60 * 60_000L) ?: 1L
            Canvas(Modifier.fillMaxWidth().height(124.dp)) {
                val count = daily.size
                val gap = 12.dp.toPx()
                val barWidth = (size.width - gap * (count - 1)) / count
                daily.forEachIndexed { index, value ->
                    val slot = if (layoutDirection == LayoutDirection.Rtl) count - 1 - index else index
                    val x = slot * (barWidth + gap)
                    drawRoundRect(trackColor, Offset(x, 0f), Size(barWidth, size.height), CornerRadius(10.dp.toPx()))
                    val barHeight = size.height * (value.toFloat() / max)
                    if (barHeight > 0f) {
                        drawRoundRect(
                            barColor,
                            Offset(x, size.height - barHeight),
                            Size(barWidth, barHeight),
                            CornerRadius(10.dp.toPx())
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row {
                daily.indices.forEach { index ->
                    Text(
                        GhostFormat.weekdayShort(context, SessionStats.startOfDay(now, index - (daily.size - 1))),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (sessions.isNotEmpty()) {
            Text(
                text = stringResource(R.string.ghost_stats_recent).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )
            RivoExpressiveCard {
                sessions.takeLast(15).asReversed().forEachIndexed { index, session ->
                    if (index > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    val end = if (session.isOpen) now else session.endMs
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(GhostFormat.date(context, session.startMs), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${GhostFormat.clock(context, session.startMs)} – " +
                                    if (session.isOpen) stringResource(R.string.ghost_stats_now) else GhostFormat.clock(context, session.endMs),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(GhostFormat.duration(context, end - session.startMs), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTileCard(label: String, value: String, modifier: Modifier) {
    RivoExpressiveCard(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun GhostDiagnosticsSubView(
    vm: GhostViewModel,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onOpenLog: () -> Unit
) {
    val state by vm.diagnostics.collectAsState()
    val isOn by vm.isOn.collectAsState()
    var confirmRepair by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isOn) { vm.runDiagnostics() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = topPadding + 12.dp,
                bottom = bottomPadding + 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val report = state.report
        when {
            state.isRunning && report == null -> Row(
                Modifier.fillMaxWidth().padding(vertical = 32.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.ghost_diagnostics_running))
            }
            state.failed -> RivoExpressiveCard {
                Text(stringResource(R.string.ghost_diagnostics_failed), style = MaterialTheme.typography.bodyLarge)
            }
            report != null -> {
                val scheme = MaterialTheme.colorScheme
                RivoExpressiveCard(
                    containerColor = if (report.callsLikelyBlocked) scheme.primaryContainer else scheme.surfaceContainerLow
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RivoIconBox(
                            icon = if (report.callsLikelyBlocked) Icons.Outlined.CallEnd else Icons.Outlined.Call,
                            iconContainerColor = if (report.callsLikelyBlocked) scheme.primary else Color(0xFF4CAF50),
                            size = 48.dp,
                            iconSize = 24.dp
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(stringResource(R.string.ghost_diag_calls_label), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                            Text(
                                stringResource(if (report.callsLikelyBlocked) R.string.ghost_diag_calls_blocked else R.string.ghost_diag_calls_allowed),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(if (report.callsLikelyBlocked) R.string.ghost_diag_summary_blocked else R.string.ghost_diag_summary_allowed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                }

                Text(
                    stringResource(R.string.ghost_diagnostics_details).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
                RivoExpressiveCard {
                    report.slots.forEachIndexed { index, slot ->
                        if (index > 0) HorizontalDivider(Modifier.padding(vertical = 10.dp), color = scheme.outlineVariant.copy(alpha = 0.4f))
                        DiagSlotRows(slot, showSlotTitle = report.slots.size > 1)
                    }
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = scheme.outlineVariant.copy(alpha = 0.4f))
                    DiagKeyValueRow(
                        label = stringResource(R.string.ghost_diag_mobile_data),
                        value = stringResource(
                            when (state.mobileData) {
                                MobileDataStatus.ACTIVE -> R.string.ghost_diag_mobile_data_active
                                MobileDataStatus.STANDBY_WIFI -> R.string.ghost_diag_mobile_data_wifi
                                MobileDataStatus.SWITCHED_ON_WIFI -> R.string.ghost_diag_mobile_data_switched_on
                                else -> R.string.ghost_diag_mobile_data_none
                            }
                        ),
                        good = when (state.mobileData) {
                            MobileDataStatus.UNAVAILABLE -> false
                            MobileDataStatus.SWITCHED_ON_WIFI -> null
                            else -> true
                        }
                    )
                }
                if (report.disabledImsPackages.isNotEmpty()) {
                    RivoExpressiveCard {
                        Text(
                            stringResource(R.string.ghost_diag_disabled_packages),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            stringResource(R.string.ghost_diag_disabled_packages_text),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                        GhostCodeBlock(report.disabledImsPackages.joinToString("\n"))
                        FilledTonalButton(onClick = { confirmRepair = true }) {
                            Icon(Icons.Outlined.Build, null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.ghost_diag_enable_packages))
                        }
                    }
                }
                Text(
                    stringResource(R.string.ghost_diagnostics_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = vm::runDiagnostics, enabled = !state.isRunning, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.ghost_diagnostics_run))
            }
            OutlinedButton(onClick = onOpenLog, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Terminal, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.ghost_log_title))
            }
        }
    }

    if (confirmRepair) {
        val packages = state.report?.disabledImsPackages.orEmpty()
        AlertDialog(
            onDismissRequest = { confirmRepair = false },
            title = { Text(stringResource(R.string.ghost_diag_enable_packages)) },
            text = { Text(stringResource(R.string.ghost_diag_enable_packages_confirm, packages.joinToString(", "))) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRepair = false
                    vm.enablePackages(packages)
                }) { Text(stringResource(R.string.ghost_action_enable)) }
            },
            dismissButton = { TextButton(onClick = { confirmRepair = false }) { Text(stringResource(R.string.ghost_action_cancel)) } }
        )
    }
}

@Composable
private fun DiagSlotRows(slot: SlotDiagnostics, showSlotTitle: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showSlotTitle) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.PhoneInTalk, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.ghost_diag_slot, slot.slot + 1), style = MaterialTheme.typography.titleSmall)
            }
        }
        DiagKeyValueRow(
            label = stringResource(R.string.ghost_diag_network_label),
            value = when (slot.blocksLegacyVoice) {
                true -> stringResource(R.string.ghost_diag_network_lte_only)
                false -> stringResource(R.string.ghost_diag_network_all)
                null -> stringResource(R.string.ghost_diag_unknown)
            },
            good = slot.blocksLegacyVoice,
            detail = slot.networkMask?.let { mask ->
                NetworkMask.toTypes(mask).mapNotNull { TYPE_NAMES[it] }.joinToString(" · ")
            }
        )
        DiagKeyValueRow(
            label = stringResource(R.string.ghost_diag_ims_label),
            value = if (slot.boundImsPackages.isEmpty()) stringResource(R.string.ghost_diag_ims_not_bound) else stringResource(R.string.ghost_diag_ims_bound),
            good = slot.boundImsPackages.isEmpty(),
            detail = slot.boundImsPackages.joinToString(", ").ifEmpty { null }
        )
    }
}

@Composable
private fun DiagKeyValueRow(label: String, value: String, good: Boolean?, detail: String? = null) {
    Row(verticalAlignment = Alignment.Top) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1.2f)) {
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge,
                color = when (good) {
                    true -> Color(0xFF4CAF50)
                    false -> MaterialTheme.colorScheme.onSurface
                    null -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            if (!detail.isNullOrBlank()) {
                val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                    textAlign = if (isRtl) TextAlign.Left else TextAlign.Unspecified,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private val TYPE_NAMES = mapOf(
    1 to "GPRS", 2 to "EDGE", 3 to "UMTS", 4 to "CDMA", 5 to "EvDo0", 6 to "EvDoA", 7 to "1xRTT",
    8 to "HSDPA", 9 to "HSUPA", 10 to "HSPA", 11 to "iDEN", 12 to "EvDoB", 13 to "LTE", 14 to "eHRPD",
    15 to "HSPA+", 16 to "GSM", 17 to "TD-SCDMA", 18 to "IWLAN", 19 to "LTE-CA", 20 to "NR"
)

@Composable
internal fun GhostLogSubView(
    vm: GhostViewModel,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val entries by vm.logEntries.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = {
                    clipboard.setText(AnnotatedString(vm.logAsText()))
                    Toast.makeText(context, "Command log copied", Toast.LENGTH_SHORT).show()
                },
                enabled = entries.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.ghost_log_copy_all))
            }
            OutlinedButton(
                onClick = vm::clearLog,
                enabled = entries.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.DeleteSweep, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.ghost_log_clear))
            }
        }

        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.Terminal, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.size(12.dp))
                    Text(stringResource(R.string.ghost_log_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding + 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        stringResource(R.string.ghost_log_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(4.dp)
                    )
                }
                items(entries.asReversed()) { entry ->
                    GhostLogEntryCard(entry)
                }
            }
        }
    }
}

@Composable
private fun GhostLogEntryCard(entry: CommandLogEntry) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val statusColor = when {
        entry.exitCode == GhostModeController.EXIT_NOTE -> MaterialTheme.colorScheme.outline
        entry.isSuccess -> Color(0xFF4CAF50)
        else -> MaterialTheme.colorScheme.error
    }
    val hasOutput = entry.stdout.isNotBlank() || entry.stderr.isNotBlank()
    Surface(
        onClick = { expanded = !expanded },
        enabled = hasOutput,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                Spacer(Modifier.width(10.dp))
                val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                Text(
                    entry.command,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        textDirection = TextDirection.Ltr,
                        textAlign = if (isRtl) TextAlign.Right else TextAlign.Start
                    ),
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(Modifier.padding(start = 18.dp, top = 6.dp)) {
                Text(
                    GhostFormat.clock(context, entry.timestampMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    if (entry.exitCode == GhostModeController.EXIT_NOTE) stringResource(R.string.ghost_log_note)
                    else stringResource(R.string.ghost_log_exit_code, entry.exitCode),
                    style = MaterialTheme.typography.labelMedium,
                    color = statusColor
                )
            }
            if (expanded && hasOutput) {
                Spacer(Modifier.size(10.dp))
                GhostCodeBlock(listOf(entry.stdout.trimEnd(), entry.stderr.trimEnd()).filter { it.isNotEmpty() }.joinToString("\n"))
            }
        }
    }
}
