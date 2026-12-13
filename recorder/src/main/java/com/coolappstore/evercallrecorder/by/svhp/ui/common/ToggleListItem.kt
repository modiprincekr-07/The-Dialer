/*
 * ShizuCallRecorder: FOSS Call recording powered through ADB/Shizuku!
 *  Copyright (C) 2026-present kitsumed (Med)
 *  This software is licensed under the GNU General Public License v3 or later, with additional terms as permitted under Section 7.
 *  The full license text is available in the LICENSE file at the root of this project.
 *  This software is distributed WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 */

package com.coolappstore.evercallrecorder.by.svhp.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.coolappstore.evercallrecorder.by.svhp.ui.theme.ShizucallrecorderTheme

/** A list row with a switch. Tapping anywhere on the row toggles the switch,
 *  or toggles the collapsible child section when [subContent] is provided.
 *
 * @param label           The text shown as the headline of the row.
 * @param checked         The current on/off state of the switch.
 * @param onCheckedChange Called with the new boolean when the user toggles.
 * @param modifier        Optional [Modifier] forwarded to the root [ListItem].
 * @param description     Optional text shown below the label.
 * @param enabled         Whether the switch and row are interactable.
 * @param initiallyExpanded Initial collapsed/expanded state when [subContent] is provided.
 * @param subContent      Optional collapsible accordion content rendered underneath when expanded.
 */
@Composable
fun ToggleListItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    initiallyExpanded: Boolean = false,
    subContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    val contentAlpha = if (enabled) 1f else 0.38f
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
        label = "RecorderToggleChevron"
    )
    Column(modifier = modifier) {
        ListItem(
            modifier = Modifier.clickable(enabled = enabled || subContent != null) {
                if (subContent != null) {
                    expanded = !expanded
                } else {
                    onCheckedChange(!checked)
                }
            },
            headlineContent = { Text(label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)) },
            supportingContent = if (description != null) {
                {
                    Text(
                        description,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else null,
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (subContent != null) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(20.dp)
                                .rotate(chevronRotation)
                        )
                    }
                    Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
        AnimatedVisibility(
            visible = expanded && subContent != null,
            enter = expandVertically(animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeIn(),
            exit = shrinkVertically(animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeOut()
        ) {
            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                subContent?.invoke(this)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewToggleListItem() {
    ShizucallrecorderTheme(darkTheme = false) {
        Column() {
            ToggleListItem(
                label = "Example Checked Toggle",
                checked = true,
                onCheckedChange = {},
                description = "This is what a toggle list item looks like"
            )

            ToggleListItem(
                label = "Example Unchecked Toggle",
                checked = false,
                onCheckedChange = {},
                description = "This is what a toggle list item looks like"
            )

            ToggleListItem(
                label = "Example Disabled Toggle",
                checked = false,
                enabled = false,
                onCheckedChange = {},
                description = "This is what a toggle list item looks like"
            )
        }
    }
}
