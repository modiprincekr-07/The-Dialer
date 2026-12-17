package com.modiprincekr.thedialer.view.screen

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.ai.OieAiEngine
import com.modiprincekr.thedialer.ai.memory.MemoryCategory
import com.modiprincekr.thedialer.ai.memory.MemoryCertainty
import com.modiprincekr.thedialer.ai.memory.MemoryRecordEntity
import com.modiprincekr.thedialer.ai.memory.MemoryRepository
import com.modiprincekr.thedialer.ai.memory.MemoryRetriever
import com.modiprincekr.thedialer.ai.memory.MemorySourceType
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoListItem
import com.modiprincekr.thedialer.view.components.RivoSectionHeader
import com.modiprincekr.thedialer.view.components.RivoSettingsScaffold
import com.modiprincekr.thedialer.view.components.RivoSwitchListItem
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.components.performAppHaptic
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MemoryFilterTab(val label: String) {
    ALL("All"),
    CONFIRMED("Confirmed"),
    UNCONFIRMED("Unconfirmed"),
    PERSONAL("Personal"),
    BIRTHDAYS("Birthdays"),
    DECISIONS("Decisions"),
    CONVERSATIONS("Conversations"),
    OPERATIONAL("Operational")
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun OieAiMemoryScreen(
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        MemoryRepository.initializeAsync(context.applicationContext)
    }

    val memPrefs by MemoryRepository.preferences.collectAsState()
    val allMemories by MemoryRepository.memories.collectAsState()
    val fts5Active by MemoryRepository.isFts5Active.collectAsState()
    val migrationDone by MemoryRepository.migrationDone.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var searchHits by remember { mutableStateOf<List<MemoryRecordEntity>?>(null) }
    var selectedFilter by remember { mutableStateOf(MemoryFilterTab.ALL) }
    var showClearChatDialog by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<MemoryRecordEntity?>(null) }

    LaunchedEffect(searchQuery, allMemories) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            searchHits = null
        } else {
            val res = MemoryRetriever.retrieve(context.applicationContext, q, limit = 30)
            searchHits = (res.confirmedMemories + res.sessionSummaries + res.unconfirmedInferences)
                .distinctBy { it.id }
        }
    }

    val baseList = searchHits ?: allMemories
    val filteredList = remember(baseList, selectedFilter) {
        when (selectedFilter) {
            MemoryFilterTab.ALL -> baseList
            MemoryFilterTab.CONFIRMED -> baseList.filter { it.certainty == MemoryCertainty.CONFIRMED_FACT }
            MemoryFilterTab.UNCONFIRMED -> baseList.filter {
                it.certainty == MemoryCertainty.UNCERTAIN_INFERENCE || it.certainty == MemoryCertainty.ASSUMPTION
            }
            MemoryFilterTab.PERSONAL -> baseList.filter {
                it.category == MemoryCategory.PERSONAL || it.category == MemoryCategory.RELATIONSHIP || it.category == MemoryCategory.PREFERENCE
            }
            MemoryFilterTab.BIRTHDAYS -> baseList.filter { it.category == MemoryCategory.BIRTHDAY }
            MemoryFilterTab.DECISIONS -> baseList.filter { it.category == MemoryCategory.PROJECT_DECISION }
            MemoryFilterTab.CONVERSATIONS -> baseList.filter { it.category == MemoryCategory.LONG_TERM_CONVERSATION }
            MemoryFilterTab.OPERATIONAL -> baseList.filter { it.category == MemoryCategory.OPERATIONAL }
        }
    }

    if (showClearChatDialog) {
        AlertDialog(
            onDismissRequest = { showClearChatDialog = false },
            title = { Text("Clear Conversation History") },
            text = {
                Text("Clear all saved Oie Ai chat messages? Your confirmed long-term memories (birthdays, preferences, and decisions) will stay safely stored unless you delete them individually.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearChatDialog = false
                        performAppHaptic(context, "tick")
                        OieAiEngine.clearConversation(context)
                        Toast.makeText(context, "Conversation cleared • Long-term memories kept", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Clear Chat", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddDialog) {
        AddOrEditMemoryDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { cat, subj, content ->
                scope.launch {
                    MemoryRepository.upsertMemory(
                        context = context.applicationContext,
                        category = cat,
                        subject = subj,
                        content = content,
                        sourceType = MemorySourceType.USER_EXPLICIT,
                        certainty = MemoryCertainty.CONFIRMED_FACT,
                        importanceScore = 88
                    )
                    Toast.makeText(context, "Memory saved as Confirmed Fact", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    editingMemory?.let { current ->
        AddOrEditMemoryDialog(
            initial = current,
            onDismiss = { editingMemory = null },
            onSave = { cat, subj, content ->
                scope.launch {
                    MemoryRepository.editMemory(
                        context = context.applicationContext,
                        memoryId = current.id,
                        newCategory = cat,
                        newSubject = subj,
                        newContent = content
                    )
                    Toast.makeText(context, "Memory updated", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "Long-Term Memory",
                onBackClick = { navigator.navigateUp() },
                actions = {
                    IconButton(
                        onClick = {
                            performAppHaptic(context, "tick")
                            showAddDialog = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add Memory"
                        )
                    }
                }
            )
        }
    ) { padding ->
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            padding.calculateBottomPadding()
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Privacy & Memory Controls Card
            item {
                RivoAnimatedSection(delayMs = 0L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RivoSectionHeader("Privacy & Memory Controls")
                        RivoExpressiveCard {
                            RivoSwitchListItem(
                                headline = "Enable AI Memory",
                                supporting = "Store verified facts, preferences, and conversation context in Room on this device",
                                leadingIcon = Icons.Outlined.Psychology,
                                iconContainerColor = Color(0xFF2B32FF),
                                checked = memPrefs.memoryEnabled,
                                onCheckedChange = { enabled ->
                                    MemoryRepository.updatePreferences(context) { it.copy(memoryEnabled = enabled) }
                                }
                            )
                            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            RivoSwitchListItem(
                                headline = "Personal Facts & Birthdays",
                                supporting = "Remember birthdays, relationship aliases, and personal decisions (never OTPs/PINs)",
                                leadingIcon = Icons.Outlined.Cake,
                                iconContainerColor = Color(0xFFE91E63),
                                checked = memPrefs.rememberPersonalFacts,
                                onCheckedChange = { enabled ->
                                    MemoryRepository.updatePreferences(context) { it.copy(rememberPersonalFacts = enabled) }
                                }
                            )
                            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            RivoSwitchListItem(
                                headline = "Long-Term Conversation Summaries",
                                supporting = "Compact older multi-turn discussions into searchable summaries",
                                leadingIcon = Icons.Outlined.Forum,
                                iconContainerColor = Color(0xFF6750A4),
                                checked = memPrefs.rememberConversationSummaries,
                                onCheckedChange = { enabled ->
                                    MemoryRepository.updatePreferences(context) { it.copy(rememberConversationSummaries = enabled) }
                                }
                            )
                            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            RivoSwitchListItem(
                                headline = "Preferences",
                                supporting = "Remember your preferred name and reply style",
                                leadingIcon = Icons.Outlined.Tune,
                                iconContainerColor = Color(0xFF00897B),
                                checked = memPrefs.rememberPreferences,
                                onCheckedChange = { enabled ->
                                    MemoryRepository.updatePreferences(context) { it.copy(rememberPreferences = enabled) }
                                }
                            )
                            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            RivoListItem(
                                headline = "Clear Conversation History",
                                supporting = "Wipes chat history only — long-term memories stay safe",
                                leadingIcon = Icons.Outlined.DeleteSweep,
                                iconContainerColor = MaterialTheme.colorScheme.error,
                                onClick = {
                                    performAppHaptic(context, "tick")
                                    showClearChatDialog = true
                                }
                            )
                            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            val confirmedCount = remember(allMemories) {
                                allMemories.count { it.certainty == MemoryCertainty.CONFIRMED_FACT }
                            }
                            val searchEngineLabel = if (fts5Active) "SQLite FTS5 (BM25)" else "Room FTS4"
                            val migLabel = if (migrationDone) " • Migrated" else ""
                            val storageSummary = "${allMemories.size} records ($confirmedCount confirmed) • $searchEngineLabel$migLabel"
                            RivoListItem(
                                headline = "Storage & Search Index",
                                supporting = storageSummary,
                                leadingIcon = Icons.Outlined.Storage,
                                iconContainerColor = Color(0xFF455A64),
                                onClick = {
                                    Toast.makeText(context, storageSummary, Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }
            }

            // 2. Search Bar & + Add Memory Action
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search memories (FTS5/FTS4)…") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            performAppHaptic(context, "tick")
                            showAddDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            // 3. Category Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MemoryFilterTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedFilter == tab,
                            onClick = {
                                performAppHaptic(context, "tick")
                                selectedFilter = tab
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }

            // 4. Memory List or Empty State
            if (filteredList.isEmpty()) {
                item {
                    RivoExpressiveCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Psychology,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = if (searchQuery.isNotBlank()) "No Matching Memories Found" else "No Memories in ${selectedFilter.label}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Oie Ai stores confirmed facts, birthdays, project decisions, and session summaries here cleanly without raw OTPs or PINs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                item {
                    RivoSectionHeader("STORED MEMORIES (${filteredList.size})")
                }
                items(
                    items = filteredList,
                    key = { it.id }
                ) { record ->
                    MemoryRecordCard(
                        record = record,
                        onConfirm = {
                            performAppHaptic(context, "tick")
                            scope.launch {
                                MemoryRepository.confirmMemory(context.applicationContext, record.id)
                                Toast.makeText(context, "Promoted to Confirmed Fact", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onEdit = {
                            performAppHaptic(context, "tick")
                            editingMemory = record
                        },
                        onDelete = {
                            performAppHaptic(context, "tick")
                            scope.launch {
                                MemoryRepository.deleteMemory(context.applicationContext, record.id)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MemoryRecordCard(
    record: MemoryRecordEntity,
    onConfirm: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (catIcon, catColor) = remember(record.category) { visualForCategory(record.category) }
    val timeText = remember(record.updatedAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(record.updatedAt))
    }
    val (certColor, certBg) = when (record.certainty) {
        MemoryCertainty.CONFIRMED_FACT -> Color(0xFF2E7D32) to Color(0xFF1B5E20).copy(alpha = 0.14f)
        MemoryCertainty.TEMPORARY_STATEMENT -> Color(0xFF00838F) to Color(0xFF00838F).copy(alpha = 0.14f)
        MemoryCertainty.ASSUMPTION, MemoryCertainty.UNCERTAIN_INFERENCE ->
            Color(0xFFE65100) to Color(0xFFE65100).copy(alpha = 0.14f)
    }

    RivoExpressiveCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(catColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = catIcon,
                        contentDescription = null,
                        tint = catColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.subject,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${record.category.label} • ${record.sourceType.label} • $timeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = certBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (record.certainty == MemoryCertainty.CONFIRMED_FACT) {
                            Icon(Icons.Outlined.Verified, contentDescription = null, tint = certColor, modifier = Modifier.size(12.dp))
                        }
                        Text(
                            text = record.certainty.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = certColor
                        )
                    }
                }
            }

            Text(
                text = record.content,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (record.certainty != MemoryCertainty.CONFIRMED_FACT) {
                    FilledTonalButton(
                        onClick = onConfirm,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF1B5E20).copy(alpha = 0.14f),
                            contentColor = Color(0xFF2E7D32)
                        )
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Confirm", style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.width(6.dp))
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit memory",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete memory",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddOrEditMemoryDialog(
    initial: MemoryRecordEntity?,
    onDismiss: () -> Unit,
    onSave: (category: MemoryCategory, subject: String, content: String) -> Unit
) {
    var category by remember(initial) { mutableStateOf(initial?.category ?: MemoryCategory.PERSONAL) }
    var subject by remember(initial) { mutableStateOf(initial?.subject ?: "") }
    var content by remember(initial) { mutableStateOf(initial?.content ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Long-Term Memory" else "Edit Memory",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MemoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject (e.g. Maa, Model Choice, Office)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Details to remember") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(
                enabled = subject.isNotBlank() && content.isNotBlank(),
                onClick = {
                    onSave(category, subject.trim(), content.trim())
                    onDismiss()
                }
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun visualForCategory(category: MemoryCategory): Pair<ImageVector, Color> = when (category) {
    MemoryCategory.BIRTHDAY -> Icons.Outlined.Cake to Color(0xFFE91E63)
    MemoryCategory.RELATIONSHIP -> Icons.Outlined.Group to Color(0xFF3F51B5)
    MemoryCategory.PREFERENCE -> Icons.Outlined.Tune to Color(0xFF00897B)
    MemoryCategory.PROJECT_DECISION -> Icons.Outlined.AutoAwesome to Color(0xFF6750A4)
    MemoryCategory.LONG_TERM_CONVERSATION -> Icons.Outlined.Forum to Color(0xFF1565C0)
    MemoryCategory.OPERATIONAL -> Icons.Outlined.EventNote to Color(0xFFF57C00)
    MemoryCategory.PERSONAL -> Icons.Outlined.EditNote to Color(0xFF2B32FF)
}
