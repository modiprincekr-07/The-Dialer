package com.modiprincekr.thedialer.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ExpandableNavTabEntry(
    val key: String,
    val route: String,
    val label: String,
    val selectedIcon: ImageVector?,
    val unselectedIcon: ImageVector?,
    val selected: Boolean,
    val isOieAi: Boolean = false
)

/**
 * Responsive grid of all app sections rendered inside the inline Swipeable Expandable
 * Bottom Navbar Drawer when the user swipes up or presses and holds the floating navbar.
 */
@Composable
fun ExpandableNavTabDrawerGrid(
    tabs: List<ExpandableNavTabEntry>,
    progress: Float,
    onSelectTab: (ExpandableNavTabEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val contentAlpha = ((progress - 0.14f) / 0.86f).coerceIn(0f, 1f)
    val rows = tabs.chunked(4)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = contentAlpha
                translationY = (1f - contentAlpha) * 28f
            }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { item ->
                    DrawerTabTile(
                        item = item,
                        onClick = { onSelectTab(item) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(4 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DrawerTabTile(
    item: ExpandableNavTabEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(18.dp)
    val activeBg = if (item.isOieAi) {
        Color(0xFF2B32FF).copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
    }
    val inactiveBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f)
    val activeTint = if (item.isOieAi) {
        Color(0xFF5E6BFF)
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .clip(tileShape)
            .background(if (item.selected) activeBg else inactiveBg)
            .then(
                if (item.selected) {
                    Modifier.border(
                        1.dp,
                        if (item.isOieAi) Color(0xFF5E6BFF).copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        tileShape
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            if (item.isOieAi) {
                OieAiOrbAvatar(size = 26.dp)
            } else {
                val icon = if (item.selected) {
                    item.selectedIcon ?: item.unselectedIcon
                } else {
                    item.unselectedIcon ?: item.selectedIcon
                }
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = item.label,
                        tint = if (item.selected) activeTint else inactiveTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        Text(
            text = item.label,
            color = if (item.selected) MaterialTheme.colorScheme.onSurface else inactiveTint,
            fontSize = 11.sp,
            fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .size(width = if (item.selected) 16.dp else 4.dp, height = 3.dp)
                .clip(CircleShape)
                .background(
                    if (item.selected) {
                        if (item.isOieAi) Color(0xFF5E6BFF) else MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    }
                )
        )
    }
}
