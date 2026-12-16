package com.modiprincekr.thedialer.view.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.ai.LearnedMemoryItem
import com.modiprincekr.thedialer.ai.MemoryCategory

/**
 * Shared row displaying a single learned memory entry with category badge and delete icon.
 */
@Composable
fun LearnedMemoryRow(
    item: LearnedMemoryItem,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (catIcon, badgeColor) = when (item.category) {
        MemoryCategory.BIRTHDAY -> Icons.Outlined.Cake to Color(0xFFE91E63)
        MemoryCategory.RELATIONSHIP -> Icons.Outlined.Group to Color(0xFF3F51B5)
        MemoryCategory.PREFERENCE -> Icons.Outlined.Tune to Color(0xFF00897B)
        MemoryCategory.CORRECTION -> Icons.Outlined.EditNote to Color(0xFFF57C00)
        MemoryCategory.FACT -> Icons.Outlined.Psychology to Color(0xFF2B32FF)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RivoIconBox(
            icon = catIcon,
            iconContainerColor = badgeColor
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.subject,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = item.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = item.value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "Delete memory",
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

/**
 * Shared "+ Teach Oie Ai" dialog allowing users to add birthdays, relationships, preferences,
 * corrections, or personal facts directly into Oie Ai's persistent memory.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeachOieAiDialog(
    onDismiss: () -> Unit,
    onSave: (category: MemoryCategory, subject: String, value: String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(MemoryCategory.BIRTHDAY) }
    var subjectText by remember { mutableStateOf("") }
    var valueText by remember { mutableStateOf("") }

    val subjectPlaceholder = when (selectedCategory) {
        MemoryCategory.BIRTHDAY -> "Person (e.g. Maa, Papa, Shashi)"
        MemoryCategory.RELATIONSHIP -> "Alias (e.g. Mother, Boss)"
        MemoryCategory.PREFERENCE -> "Preference (e.g. User Name, Reply Style)"
        MemoryCategory.CORRECTION -> "Term or phrase"
        MemoryCategory.FACT -> "Topic (e.g. Office City)"
    }
    val valuePlaceholder = when (selectedCategory) {
        MemoryCategory.BIRTHDAY -> "Date (e.g. 15 August)"
        MemoryCategory.RELATIONSHIP -> "Contact name (e.g. Maa)"
        MemoryCategory.PREFERENCE -> "Value (e.g. Prince / Keep replies brief)"
        MemoryCategory.CORRECTION -> "Correct meaning"
        MemoryCategory.FACT -> "Details to remember"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = Color(0xFF2B32FF)
            )
        },
        title = {
            Text("Teach Oie Ai", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MemoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = subjectText,
                    onValueChange = { subjectText = it },
                    label = { Text(subjectPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text(valuePlaceholder) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(
                enabled = subjectText.isNotBlank() && valueText.isNotBlank(),
                onClick = {
                    onSave(selectedCategory, subjectText.trim(), valueText.trim())
                    onDismiss()
                }
            ) {
                Text("Save Memory", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
