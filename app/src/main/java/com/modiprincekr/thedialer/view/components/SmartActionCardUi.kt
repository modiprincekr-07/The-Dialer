package com.modiprincekr.thedialer.view.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.ai.SmartActionCard
import com.modiprincekr.thedialer.ai.SmartCardType
import com.modiprincekr.thedialer.ai.SmartSmsFlowEngine
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.EyeOsColors
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.eyeOsIsDark

@Composable
fun SmartActionCardItem(
    card: SmartActionCard,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    onCardClick: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appLook = LocalAppLook.current
    val isEyeOs = appLook == AppLook.FROSTED_EYEOS_GLASS
    val isEyeOsDark = eyeOsIsDark()

    val (typeIcon, accentColor) = cardTypeVisual(card.type)
    val resolvedBg = containerColor ?: when {
        isEyeOs -> EyeOsColors.cardColor(isEyeOsDark)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Surface(
        onClick = { onCardClick?.invoke() },
        enabled = onCardClick != null,
        shape = RoundedCornerShape(18.dp),
        color = resolvedBg,
        border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.28f)),
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = typeIcon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = card.type.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor
                            )
                        }
                    }
                    if (card.generatedByAi) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Extracted with AI",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    card.amount?.let { amt ->
                        Text(
                            text = amt,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss action card",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Text(
                text = card.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = card.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                card.referenceCode?.let { code ->
                    ActionPillButton(
                        icon = Icons.Outlined.ContentCopy,
                        label = "Copy ${code.take(10)}",
                        tint = accentColor,
                        onClick = { SmartSmsFlowEngine.copyReferenceCode(context, code) }
                    )
                }
                ActionPillButton(
                    icon = Icons.Outlined.Event,
                    label = "Remind",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { SmartSmsFlowEngine.openCalendarReminder(context, card) }
                )
                card.actionUrl?.let { url ->
                    ActionPillButton(
                        icon = Icons.AutoMirrored.Outlined.OpenInNew,
                        label = if (card.type == SmartCardType.COURIER_DELIVERY) "Track" else "Open",
                        tint = accentColor,
                        onClick = { SmartSmsFlowEngine.openSafeActionUrl(context, url) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionPillButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1
            )
        }
    }
}

private fun cardTypeVisual(type: SmartCardType): Pair<ImageVector, Color> = when (type) {
    SmartCardType.BILL_DUE -> Icons.Outlined.ReceiptLong to Color(0xFFD84315)
    SmartCardType.TRAIN_PNR -> Icons.Outlined.Train to Color(0xFF1565C0)
    SmartCardType.FLIGHT_BOOKING -> Icons.Outlined.Flight to Color(0xFF00838F)
    SmartCardType.COURIER_DELIVERY -> Icons.Outlined.LocalShipping to Color(0xFF2E7D32)
    SmartCardType.RECHARGE_EXPIRY -> Icons.Outlined.PhoneAndroid to Color(0xFF6A1B9A)
    SmartCardType.RECHARGE_OFFER -> Icons.Outlined.LocalOffer to Color(0xFF00897B)
}
