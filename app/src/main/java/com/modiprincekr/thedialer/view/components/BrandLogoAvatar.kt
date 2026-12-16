package com.modiprincekr.thedialer.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.modiprincekr.thedialer.util.BrandGlyphType
import com.modiprincekr.thedialer.util.VerifiedBrandInfo

/**
 * Renders an official verified brand emblem (gradient monogram/vector circle + verified badge)
 * for verified DLT/business SMS senders and promotional/business call log entries.
 */
@Composable
fun BrandLogoAvatar(
    brand: VerifiedBrandInfo,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    showVerifiedBadge: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val primary = Color(brand.primaryColorHex)
    val secondary = Color(brand.secondaryColorHex)
    val fg = Color(brand.textColorHex)
    val fontSizeSp = when (brand.monogram.length) {
        1 -> (size.value * 0.44f)
        2 -> (size.value * 0.36f)
        else -> (size.value * 0.27f)
    }.coerceIn(10f, 24f).sp

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (onClick != null) Modifier.clickable { onClick() } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.linearGradient(colors = listOf(primary, secondary))),
            contentAlignment = Alignment.Center
        ) {
            if (brand.glyphType == BrandGlyphType.BANK && brand.monogram.length <= 2) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = fg.copy(alpha = 0.16f),
                    modifier = Modifier.size(size * 0.62f)
                )
            }
            Text(
                text = brand.monogram,
                color = fg,
                fontSize = fontSizeSp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp,
                maxLines = 1
            )
        }

        if (showVerifiedBadge && brand.isVerified) {
            val badgeSize = (size * 0.34f).coerceIn(13.dp, 18.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 1.dp, y = 1.dp)
                    .size(badgeSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = "Verified business",
                    tint = Color(0xFF1D9BF0),
                    modifier = Modifier.size(badgeSize - 1.dp)
                )
            }
        }
    }
}
