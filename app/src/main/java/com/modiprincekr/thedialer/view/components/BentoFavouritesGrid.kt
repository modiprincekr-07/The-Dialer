package com.modiprincekr.thedialer.view.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.modiprincekr.thedialer.modal.data.Contact
import kotlin.math.abs

private val BENTO_GRADIENTS = listOf(
    listOf(Color(0xFF3949AB), Color(0xFF1A237E)),
    listOf(Color(0xFF00897B), Color(0xFF004D40)),
    listOf(Color(0xFFD81B60), Color(0xFF880E4F)),
    listOf(Color(0xFFE65100), Color(0xFFBF360C)),
    listOf(Color(0xFF6A1B9A), Color(0xFF4A148C)),
    listOf(Color(0xFF0277BD), Color(0xFF01579B)),
    listOf(Color(0xFF2E7D32), Color(0xFF1B5E20)),
    listOf(Color(0xFFC62828), Color(0xFF8E0000))
)

/**
 * Asymmetric organic Bento Collage favourites mosaic:
 * Cycles cleanly across:
 * - Block A (3 items): Left stacked [CircleShape, Rounded(22.dp)] + Right 2x2 hero [Rounded(26.dp)]
 * - Block B (3 items): Full-width 3-column row [CircleShape, Rounded(22.dp), Rounded(22.dp)]
 * - Block C (3 items): Left 2x2 hero [Rounded(26.dp)] + Right stacked [CircleShape, Rounded(22.dp)]
 */
@Composable
fun BentoFavouritesGrid(
    contacts: List<Contact>,
    selectedIds: Set<String>,
    selectionMode: Boolean,
    onContactClick: (Contact) -> Unit,
    onCallClick: (Contact) -> Unit,
    onContactDetailsClick: (Contact) -> Unit,
    onSelectToggle: (Contact) -> Unit,
    onSelectMode: (Contact) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    headerContent: (@Composable () -> Unit)? = null
) {
    // Compute chunks directly (do not cache by list reference, since SnapshotStateList mutates in place)
    val chunks = contacts.chunked(3)
    val spacing = 10.dp

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val horizontalPadding = 14.dp
        val availableWidth = (maxWidth - horizontalPadding * 2).coerceAtLeast(180.dp)
        val unitSize = (availableWidth - spacing * 2) / 3f
        val heroSize = unitSize * 2f + spacing

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 8.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            if (headerContent != null) {
                item(key = "bento_header") {
                    headerContent()
                }
            }

            itemsIndexed(
                items = chunks,
                key = { idx, chunk -> "bento_${idx}_${chunk.firstOrNull()?.id ?: ""}" }
            ) { blockIndex, chunk ->
                when (blockIndex % 3) {
                    0 -> BentoBlockA(
                        chunk = chunk,
                        unitSize = unitSize,
                        heroSize = heroSize,
                        spacing = spacing,
                        selectedIds = selectedIds,
                        selectionMode = selectionMode,
                        onContactClick = onContactClick,
                        onCallClick = onCallClick,
                        onContactDetailsClick = onContactDetailsClick,
                        onSelectToggle = onSelectToggle,
                        onSelectMode = onSelectMode
                    )
                    1 -> BentoBlockB(
                        chunk = chunk,
                        unitSize = unitSize,
                        spacing = spacing,
                        selectedIds = selectedIds,
                        selectionMode = selectionMode,
                        onContactClick = onContactClick,
                        onCallClick = onCallClick,
                        onContactDetailsClick = onContactDetailsClick,
                        onSelectToggle = onSelectToggle,
                        onSelectMode = onSelectMode
                    )
                    else -> BentoBlockC(
                        chunk = chunk,
                        unitSize = unitSize,
                        heroSize = heroSize,
                        spacing = spacing,
                        selectedIds = selectedIds,
                        selectionMode = selectionMode,
                        onContactClick = onContactClick,
                        onCallClick = onCallClick,
                        onContactDetailsClick = onContactDetailsClick,
                        onSelectToggle = onSelectToggle,
                        onSelectMode = onSelectMode
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoBlockA(
    chunk: List<Contact>,
    unitSize: Dp,
    heroSize: Dp,
    spacing: Dp,
    selectedIds: Set<String>,
    selectionMode: Boolean,
    onContactClick: (Contact) -> Unit,
    onCallClick: (Contact) -> Unit,
    onContactDetailsClick: (Contact) -> Unit,
    onSelectToggle: (Contact) -> Unit,
    onSelectMode: (Contact) -> Unit
) {
    when (chunk.size) {
        1 -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                BentoContactTile(
                    contact = chunk[0],
                    shape = CircleShape,
                    isHero = false,
                    isCircle = true,
                    modifier = Modifier.size(unitSize),
                    isSelected = chunk[0].id in selectedIds,
                    selectionMode = selectionMode,
                    onClick = { onContactClick(chunk[0]) },
                    onCallClick = { onCallClick(chunk[0]) },
                    onDetailsClick = { onContactDetailsClick(chunk[0]) },
                    onSelectToggle = { onSelectToggle(chunk[0]) },
                    onSelectMode = { onSelectMode(chunk[0]) }
                )
            }
        }
        2 -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                BentoContactTile(
                    contact = chunk[0],
                    shape = CircleShape,
                    isHero = false,
                    isCircle = true,
                    modifier = Modifier.size(unitSize),
                    isSelected = chunk[0].id in selectedIds,
                    selectionMode = selectionMode,
                    onClick = { onContactClick(chunk[0]) },
                    onCallClick = { onCallClick(chunk[0]) },
                    onDetailsClick = { onContactDetailsClick(chunk[0]) },
                    onSelectToggle = { onSelectToggle(chunk[0]) },
                    onSelectMode = { onSelectMode(chunk[0]) }
                )
                BentoContactTile(
                    contact = chunk[1],
                    shape = RoundedCornerShape(22.dp),
                    isHero = false,
                    isCircle = false,
                    modifier = Modifier.size(unitSize),
                    isSelected = chunk[1].id in selectedIds,
                    selectionMode = selectionMode,
                    onClick = { onContactClick(chunk[1]) },
                    onCallClick = { onCallClick(chunk[1]) },
                    onDetailsClick = { onContactDetailsClick(chunk[1]) },
                    onSelectToggle = { onSelectToggle(chunk[1]) },
                    onSelectMode = { onSelectMode(chunk[1]) }
                )
            }
        }
        else -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.width(unitSize),
                    verticalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    BentoContactTile(
                        contact = chunk[0],
                        shape = CircleShape,
                        isHero = false,
                        isCircle = true,
                        modifier = Modifier.size(unitSize),
                        isSelected = chunk[0].id in selectedIds,
                        selectionMode = selectionMode,
                        onClick = { onContactClick(chunk[0]) },
                        onCallClick = { onCallClick(chunk[0]) },
                        onDetailsClick = { onContactDetailsClick(chunk[0]) },
                        onSelectToggle = { onSelectToggle(chunk[0]) },
                        onSelectMode = { onSelectMode(chunk[0]) }
                    )
                    BentoContactTile(
                        contact = chunk[1],
                        shape = RoundedCornerShape(22.dp),
                        isHero = false,
                        isCircle = false,
                        modifier = Modifier.size(unitSize),
                        isSelected = chunk[1].id in selectedIds,
                        selectionMode = selectionMode,
                        onClick = { onContactClick(chunk[1]) },
                        onCallClick = { onCallClick(chunk[1]) },
                        onDetailsClick = { onContactDetailsClick(chunk[1]) },
                        onSelectToggle = { onSelectToggle(chunk[1]) },
                        onSelectMode = { onSelectMode(chunk[1]) }
                    )
                }
                BentoContactTile(
                    contact = chunk[2],
                    shape = RoundedCornerShape(26.dp),
                    isHero = true,
                    isCircle = false,
                    modifier = Modifier.size(heroSize),
                    isSelected = chunk[2].id in selectedIds,
                    selectionMode = selectionMode,
                    onClick = { onContactClick(chunk[2]) },
                    onCallClick = { onCallClick(chunk[2]) },
                    onDetailsClick = { onContactDetailsClick(chunk[2]) },
                    onSelectToggle = { onSelectToggle(chunk[2]) },
                    onSelectMode = { onSelectMode(chunk[2]) }
                )
            }
        }
    }
}

@Composable
private fun BentoBlockB(
    chunk: List<Contact>,
    unitSize: Dp,
    spacing: Dp,
    selectedIds: Set<String>,
    selectionMode: Boolean,
    onContactClick: (Contact) -> Unit,
    onCallClick: (Contact) -> Unit,
    onContactDetailsClick: (Contact) -> Unit,
    onSelectToggle: (Contact) -> Unit,
    onSelectMode: (Contact) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        chunk.forEachIndexed { idx, contact ->
            val isCircle = idx == 0
            BentoContactTile(
                contact = contact,
                shape = if (isCircle) CircleShape else RoundedCornerShape(22.dp),
                isHero = false,
                isCircle = isCircle,
                modifier = if (chunk.size == 3) {
                    Modifier.weight(1f).aspectRatio(1f)
                } else {
                    Modifier.size(unitSize)
                },
                isSelected = contact.id in selectedIds,
                selectionMode = selectionMode,
                onClick = { onContactClick(contact) },
                onCallClick = { onCallClick(contact) },
                onDetailsClick = { onContactDetailsClick(contact) },
                onSelectToggle = { onSelectToggle(contact) },
                onSelectMode = { onSelectMode(contact) }
            )
        }
    }
}

@Composable
private fun BentoBlockC(
    chunk: List<Contact>,
    unitSize: Dp,
    heroSize: Dp,
    spacing: Dp,
    selectedIds: Set<String>,
    selectionMode: Boolean,
    onContactClick: (Contact) -> Unit,
    onCallClick: (Contact) -> Unit,
    onContactDetailsClick: (Contact) -> Unit,
    onSelectToggle: (Contact) -> Unit,
    onSelectMode: (Contact) -> Unit
) {
    when (chunk.size) {
        1 -> {
            BentoContactTile(
                contact = chunk[0],
                shape = RoundedCornerShape(26.dp),
                isHero = true,
                isCircle = false,
                modifier = Modifier.size(heroSize),
                isSelected = chunk[0].id in selectedIds,
                selectionMode = selectionMode,
                onClick = { onContactClick(chunk[0]) },
                onCallClick = { onCallClick(chunk[0]) },
                onDetailsClick = { onContactDetailsClick(chunk[0]) },
                onSelectToggle = { onSelectToggle(chunk[0]) },
                onSelectMode = { onSelectMode(chunk[0]) }
            )
        }
        2 -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                BentoContactTile(
                    contact = chunk[0],
                    shape = RoundedCornerShape(22.dp),
                    isHero = false,
                    isCircle = false,
                    modifier = Modifier.size(unitSize),
                    isSelected = chunk[0].id in selectedIds,
                    selectionMode = selectionMode,
                    onClick = { onContactClick(chunk[0]) },
                    onCallClick = { onCallClick(chunk[0]) },
                    onDetailsClick = { onContactDetailsClick(chunk[0]) },
                    onSelectToggle = { onSelectToggle(chunk[0]) },
                    onSelectMode = { onSelectMode(chunk[0]) }
                )
                BentoContactTile(
                    contact = chunk[1],
                    shape = CircleShape,
                    isHero = false,
                    isCircle = true,
                    modifier = Modifier.size(unitSize),
                    isSelected = chunk[1].id in selectedIds,
                    selectionMode = selectionMode,
                    onClick = { onContactClick(chunk[1]) },
                    onCallClick = { onCallClick(chunk[1]) },
                    onDetailsClick = { onContactDetailsClick(chunk[1]) },
                    onSelectToggle = { onSelectToggle(chunk[1]) },
                    onSelectMode = { onSelectMode(chunk[1]) }
                )
            }
        }
        else -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.Top
            ) {
                BentoContactTile(
                    contact = chunk[0],
                    shape = RoundedCornerShape(26.dp),
                    isHero = true,
                    isCircle = false,
                    modifier = Modifier.size(heroSize),
                    isSelected = chunk[0].id in selectedIds,
                    selectionMode = selectionMode,
                    onClick = { onContactClick(chunk[0]) },
                    onCallClick = { onCallClick(chunk[0]) },
                    onDetailsClick = { onContactDetailsClick(chunk[0]) },
                    onSelectToggle = { onSelectToggle(chunk[0]) },
                    onSelectMode = { onSelectMode(chunk[0]) }
                )
                Column(
                    modifier = Modifier.width(unitSize),
                    verticalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    BentoContactTile(
                        contact = chunk[1],
                        shape = CircleShape,
                        isHero = false,
                        isCircle = true,
                        modifier = Modifier.size(unitSize),
                        isSelected = chunk[1].id in selectedIds,
                        selectionMode = selectionMode,
                        onClick = { onContactClick(chunk[1]) },
                        onCallClick = { onCallClick(chunk[1]) },
                        onDetailsClick = { onContactDetailsClick(chunk[1]) },
                        onSelectToggle = { onSelectToggle(chunk[1]) },
                        onSelectMode = { onSelectMode(chunk[1]) }
                    )
                    BentoContactTile(
                        contact = chunk[2],
                        shape = RoundedCornerShape(22.dp),
                        isHero = false,
                        isCircle = false,
                        modifier = Modifier.size(unitSize),
                        isSelected = chunk[2].id in selectedIds,
                        selectionMode = selectionMode,
                        onClick = { onContactClick(chunk[2]) },
                        onCallClick = { onCallClick(chunk[2]) },
                        onDetailsClick = { onContactDetailsClick(chunk[2]) },
                        onSelectToggle = { onSelectToggle(chunk[2]) },
                        onSelectMode = { onSelectMode(chunk[2]) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BentoContactTile(
    contact: Contact,
    shape: Shape,
    isHero: Boolean,
    isCircle: Boolean,
    isSelected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onCallClick: () -> Unit,
    onDetailsClick: () -> Unit,
    onSelectToggle: () -> Unit,
    onSelectMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else if (isSelected) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "bentoTileScale"
    )
    var showQuickSheet by remember { mutableStateOf(false) }

    val gradientColors = remember(contact.id, contact.name) {
        val idx = abs((contact.id + contact.name).hashCode()) % BENTO_GRADIENTS.size
        BENTO_GRADIENTS[idx]
    }
    val initials = remember(contact.name) {
        val parts = contact.name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "?"
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .then(
                if (isSelected) {
                    Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, shape)
                } else {
                    Modifier.border(0.75.dp, Color.White.copy(alpha = 0.12f), shape)
                }
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (selectionMode) onSelectToggle() else onClick()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (selectionMode) onSelectToggle() else showQuickSheet = true
                }
            )
    ) {
        if (!contact.photoUri.isNullOrBlank()) {
            AsyncImage(
                model = contact.photoUri,
                contentDescription = contact.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(gradientColors)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = if (isHero) 42.sp else 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Bottom gradient scrim for legible contact name + 1-tap call action
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.48f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.78f)
                        )
                    )
                )
        )

        if (isCircle) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = contact.name,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            if (contact.phoneNumbers.isNotEmpty() && !selectionMode) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(22.dp)
                        .clickable { onCallClick() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Call ${contact.name}",
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isHero) 12.dp else 9.dp,
                        vertical = if (isHero) 10.dp else 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = contact.name,
                    color = Color.White,
                    fontSize = if (isHero) 15.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (contact.phoneNumbers.isNotEmpty() && !selectionMode) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                        modifier = Modifier
                            .size(if (isHero) 30.dp else 22.dp)
                            .clickable { onCallClick() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "Call ${contact.name}",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(if (isHero) 15.dp else 11.dp)
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = selectionMode,
            enter = fadeIn() + scaleIn(initialScale = 0.6f),
            exit = fadeOut() + scaleOut(targetScale = 0.6f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        RivoDropdownMenu(
            expanded = showQuickSheet,
            onDismissRequest = { showQuickSheet = false }
        ) {
            if (contact.phoneNumbers.isNotEmpty()) {
                RivoDropdownMenuItem(
                    text = "Call",
                    icon = Icons.Default.Call,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = {
                        showQuickSheet = false
                        onCallClick()
                    }
                )
            }
            RivoDropdownMenuItem(
                text = "View Contact",
                icon = Icons.Default.Person,
                iconTint = MaterialTheme.colorScheme.secondary,
                onClick = {
                    showQuickSheet = false
                    onDetailsClick()
                }
            )
            RivoDropdownMenuItem(
                text = "Select",
                icon = Icons.Default.CheckBox,
                iconTint = Color(0xFF9C27B0),
                onClick = {
                    showQuickSheet = false
                    onSelectMode()
                }
            )
        }
    }
}
