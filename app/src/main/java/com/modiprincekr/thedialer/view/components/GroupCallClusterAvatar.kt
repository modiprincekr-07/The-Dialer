package com.modiprincekr.thedialer.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.modiprincekr.thedialer.modal.data.CallParticipant
import kotlin.math.abs

private val CLUSTER_FALLBACK_COLORS = listOf(
    Color(0xFF1E88E5),
    Color(0xFF43A047),
    Color(0xFF8E24AA),
    Color(0xFFE53935),
    Color(0xFFFB8C00),
    Color(0xFF00897B),
    Color(0xFF3949AB),
    Color(0xFFD81B60)
)

/**
 * Renders WhatsApp-style clustered circular PFPs inside the avatar slot:
 * - 2 callers: 2 diagonal overlapping circles
 * - 3 callers: 3 triangle-arranged overlapping circles
 * - 4+ callers: 4-circle 2x2 grid
 *
 * Each mini circle displays the participant's photoUri when available or a distinct
 * colored initial circle.
 */
@Composable
fun GroupCallClusterAvatar(
    participants: List<CallParticipant>,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    borderColor: Color = MaterialTheme.colorScheme.surface
) {
    val visible = remember(participants) { participants.take(4) }
    val count = visible.size

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.TopStart
    ) {
        when {
            count <= 1 -> {
                val p = visible.firstOrNull()
                ParticipantMiniCircle(
                    participant = p ?: CallParticipant("?"),
                    circleSize = size,
                    borderWidth = 0.dp,
                    borderColor = borderColor,
                    colorIndexOffset = 0,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            count == 2 -> {
                // 2 diagonal circles (top-left and bottom-right)
                val circleSize = size * 0.64f
                ParticipantMiniCircle(
                    participant = visible[0],
                    circleSize = circleSize,
                    borderWidth = 1.5.dp,
                    borderColor = borderColor,
                    colorIndexOffset = 0,
                    modifier = Modifier.align(Alignment.TopStart)
                )
                ParticipantMiniCircle(
                    participant = visible[1],
                    circleSize = circleSize,
                    borderWidth = 1.5.dp,
                    borderColor = borderColor,
                    colorIndexOffset = 1,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }
            count == 3 -> {
                // 3 triangle-arranged circles (top center, bottom-left, bottom-right)
                val circleSize = size * 0.56f
                ParticipantMiniCircle(
                    participant = visible[0],
                    circleSize = circleSize,
                    borderWidth = 1.5.dp,
                    borderColor = borderColor,
                    colorIndexOffset = 0,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
                ParticipantMiniCircle(
                    participant = visible[1],
                    circleSize = circleSize,
                    borderWidth = 1.5.dp,
                    borderColor = borderColor,
                    colorIndexOffset = 1,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = 1.dp)
                )
                ParticipantMiniCircle(
                    participant = visible[2],
                    circleSize = circleSize,
                    borderWidth = 1.5.dp,
                    borderColor = borderColor,
                    colorIndexOffset = 2,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-1).dp)
                )
            }
            else -> {
                // 4-circle 2x2 grid for 4+ callers
                val circleSize = size * 0.51f
                ParticipantMiniCircle(
                    participant = visible[0],
                    circleSize = circleSize,
                    borderWidth = 1.25.dp,
                    borderColor = borderColor,
                    colorIndexOffset = 0,
                    modifier = Modifier.align(Alignment.TopStart)
                )
                ParticipantMiniCircle(
                    participant = visible[1],
                    circleSize = circleSize,
                    borderWidth = 1.25.dp,
                    borderColor = borderColor,
                    colorIndexOffset = 1,
                    modifier = Modifier.align(Alignment.TopEnd)
                )
                ParticipantMiniCircle(
                    participant = visible[2],
                    circleSize = circleSize,
                    borderWidth = 1.25.dp,
                    borderColor = borderColor,
                    colorIndexOffset = 2,
                    modifier = Modifier.align(Alignment.BottomStart)
                )
                ParticipantMiniCircle(
                    participant = visible[3],
                    circleSize = circleSize,
                    borderWidth = 1.25.dp,
                    borderColor = borderColor,
                    colorIndexOffset = 3,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }
        }
    }
}

@Composable
private fun ParticipantMiniCircle(
    participant: CallParticipant,
    circleSize: Dp,
    borderWidth: Dp,
    borderColor: Color,
    colorIndexOffset: Int,
    modifier: Modifier = Modifier
) {
    val label = participant.displayName.trim().ifBlank { participant.phoneNumber?.trim().orEmpty() }
    val initial = remember(label) {
        label.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "?"
    }
    val bgColor = remember(label, colorIndexOffset) {
        val seed = abs((label.ifBlank { "p$colorIndexOffset" }.hashCode()) + colorIndexOffset * 31)
        CLUSTER_FALLBACK_COLORS[seed % CLUSTER_FALLBACK_COLORS.size]
    }
    val fontSizeSp = (circleSize.value * 0.44f).coerceIn(8f, 16f).sp

    Box(
        modifier = modifier
            .size(circleSize)
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(borderWidth, borderColor, CircleShape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!participant.photoUri.isNullOrBlank()) {
            AsyncImage(
                model = participant.photoUri,
                contentDescription = participant.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                color = Color.White,
                fontSize = fontSizeSp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
