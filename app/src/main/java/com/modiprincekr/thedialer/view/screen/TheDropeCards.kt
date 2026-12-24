package com.modiprincekr.thedialer.view.screen

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.rotate
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.modiprincekr.thedialer.thedrope.TheDropeNfcManager
import com.modiprincekr.thedialer.thedrope.TheDropeProfile
import java.io.File
import java.util.Calendar

@Composable
internal fun rememberAvatarBitmap(avatarPath: String?): Bitmap? = remember(avatarPath) {
    if (avatarPath.isNullOrBlank()) null
    else runCatching {
        val f = File(avatarPath)
        if (f.exists() && f.isFile) BitmapFactory.decodeFile(f.absolutePath) else null
    }.getOrNull()
}

/**
 * Template 1 — Lanyard Identity Badge Card.
 * Warm matte off-white paper card (harmonized dark paper in AMOLED dark mode) with metallic
 * lanyard clip illusion, punched slot, barcode + photo split, checklist rows, and scannable footer.
 */
@Composable
internal fun TheDropeIdentityBadgeCard(
    profile: TheDropeProfile,
    onQrClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = ColorUtils.calculateLuminance(MaterialTheme.colorScheme.background.toArgb()) < 0.5
    val cardBg = if (isDark) Color(0xFF1A1B1F) else Color(0xFFF6F3EE)
    val ink = if (isDark) Color(0xFFF2F4F7) else Color(0xFF1A1D21)
    val inkMuted = if (isDark) Color(0xFFA0A7B4) else Color(0xFF5D6570)
    val borderCol = if (isDark) Color(0xFF343842) else Color(0xFFD5CFC4)
    val pastelTint = if (isDark) Color(0xFF2D2B3D) else Color(0xFFEAE5F5)
    val pastelAccent = if (isDark) Color(0xFFB5A9EC) else Color(0xFF5D4EA3)

    val avatarBmp = rememberAvatarBitmap(profile.avatarPath)
    val barcodeBmp = remember(profile.phoneNumber, profile.name, profile.socials) {
        TheDropeNfcManager.generateBarcodeBitmap(profile.barcodePayload(), 420, 72)
    }
    val qrBmp = remember(profile) {
        TheDropeNfcManager.generateQrBitmap(profile.toVCard(includePhoto = false), 220)
    }

    val displayName = profile.name.ifBlank { "Your Name" }
    val statusText = profile.nicknameOrStatus.trim()

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Metallic lanyard clip + strap illusion
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFC8CDD4), Color(0xFF8C949E), Color(0xFFDDE1E6))
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-6).dp)
                .clip(RoundedCornerShape(22.dp))
                .background(cardBg)
                .border(1.2.dp, borderCol, RoundedCornerShape(22.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Punched lanyard slot
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(56.dp)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF0A0B0E) else Color(0xFFDAD5CB))
                        .border(0.8.dp, borderCol, CircleShape)
                )

                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = null, tint = inkMuted, modifier = Modifier.size(16.dp))
                        Text(
                            text = "IDENTITY CARD",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.2.sp,
                            color = ink
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = profile.effectiveCardCode(),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = inkMuted
                        )
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = pastelAccent, modifier = Modifier.size(14.dp))
                    }
                }

                HorizontalDivider(color = borderCol, thickness = 0.8.dp)

                // Upper 2-column split: Photo + barcode | Name + Status pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.width(106.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(106.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(pastelTint)
                                .border(1.dp, borderCol, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarBmp != null) {
                                Image(
                                    bitmap = avatarBmp.asImageBitmap(),
                                    contentDescription = displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = pastelAccent,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.FavoriteBorder,
                                contentDescription = null,
                                tint = if (avatarBmp != null) Color.White else pastelAccent,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(14.dp)
                            )
                        }
                        if (barcodeBmp != null) {
                            Image(
                                bitmap = barcodeBmp.asImageBitmap(),
                                contentDescription = "Barcode",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = displayName.uppercase(),
                            fontSize = 22.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (statusText.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = pastelTint,
                                border = BorderStroke(0.6.dp, pastelAccent.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = statusText.uppercase(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = pastelAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (profile.shareNotes && profile.notes.isNotBlank()) {
                            Text(
                                text = "“${profile.notes.trim().take(72)}”",
                                fontSize = 11.sp,
                                fontStyle = FontStyle.Italic,
                                color = inkMuted,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .rotate(-1.5f)
                            )
                        }
                    }
                }

                // Middle checklist block: Phone, Email, Social Handles
                val rows = buildList {
                    if (profile.sharePhone && profile.phoneNumber.isNotBlank()) add("PHONE" to profile.phoneNumber)
                    if (profile.shareEmail && profile.email.isNotBlank()) add("EMAIL" to profile.email)
                    if (profile.shareSocials) {
                        profile.socials.filter { it.handle.isNotBlank() }.forEach { s ->
                            add(s.platform.uppercase() to s.handle)
                        }
                    }
                }
                if (rows.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(0.8.dp, borderCol, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rows.forEach { (label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckBox,
                                    contentDescription = null,
                                    tint = pastelAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = inkMuted,
                                    modifier = Modifier.width(68.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = value,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium,
                                    color = ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Lower 2-column split: Birthday | Address
                if ((profile.shareBirthday && profile.birthday.isNotBlank()) ||
                    (profile.shareAddress && profile.address.isNotBlank())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(0.44f)) {
                            Text("BIRTHDAY", fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = inkMuted)
                            Text(
                                text = if (profile.shareBirthday && profile.birthday.isNotBlank()) profile.birthday else "—",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(modifier = Modifier.weight(0.56f)) {
                            Text("ADDRESS", fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = inkMuted)
                            Text(
                                text = if (profile.shareAddress && profile.address.isNotBlank()) profile.address else "—",
                                fontSize = 12.sp,
                                color = ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Highlight strip + tap-to-view QR
                Surface(
                    onClick = onQrClick,
                    shape = RoundedCornerShape(12.dp),
                    color = pastelTint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val primaryHandle = profile.socials.firstOrNull { it.handle.isNotBlank() }?.handle
                                ?: profile.email.takeIf { it.isNotBlank() }
                                ?: "Tap for full-screen QR"
                            Text(
                                text = primaryHandle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = pastelAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tap to expand scannable QR code",
                                fontSize = 10.sp,
                                color = inkMuted
                            )
                        }
                        if (qrBmp != null) {
                            Image(
                                bitmap = qrBmp.asImageBitmap(),
                                contentDescription = "QR Code",
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White)
                                    .padding(3.dp)
                            )
                        } else {
                            Icon(Icons.Outlined.QrCode2, contentDescription = "QR", tint = pastelAccent, modifier = Modifier.size(32.dp))
                        }
                    }
                }

                // Micro footer motto
                Text(
                    text = profile.footerMotto.ifBlank { "SHARED VIA THE-DROPE" }.uppercase(),
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.4.sp,
                    color = inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Template 2 — Showcase Collectible Card.
 * Dark sleek vertical rounded card nestled inside a soft accent-gradient backdrop with hero
 * portrait frame, overlapping status pill, bottom phone overlay pill, metrics panel, and
 * smooth Y-axis flip animation to a full scannable QR back.
 */
@Composable
internal fun TheDropeShowcaseCard(
    profile: TheDropeProfile,
    onQrClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var flipped by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "showcaseFlip"
    )
    val avatarBmp = rememberAvatarBitmap(profile.avatarPath)
    val qrBmp = remember(profile) {
        TheDropeNfcManager.generateQrBitmap(profile.toVCard(includePhoto = false), 512)
    }

    val yearLabel = remember(profile.birthday) {
        Regex("(19|20)\\d{2}").find(profile.birthday)?.value
            ?: Calendar.getInstance().get(Calendar.YEAR).toString()
    }
    val displayName = profile.name.ifBlank { "Your Name" }
    val primarySub = profile.email.takeIf { profile.shareEmail && it.isNotBlank() }
        ?: profile.socials.firstOrNull { it.handle.isNotBlank() }?.handle
        ?: "The-Drope Member"

    val isMaterialExpressiveDrope = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
    val showcaseCardSurface = if (isMaterialExpressiveDrope) MaterialTheme.colorScheme.surfaceContainer else Color(0xFF121418)
    val showcasePanelSurface = if (isMaterialExpressiveDrope) MaterialTheme.colorScheme.surfaceContainerHigh else Color(0xFF1B1E25)
    val showcaseInk = if (isMaterialExpressiveDrope) MaterialTheme.colorScheme.onSurface else Color.White
    val showcaseMutedInk = if (isMaterialExpressiveDrope) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.68f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isMaterialExpressiveDrope) Modifier
                else Modifier
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1E2233), Color(0xFF2B233D), Color(0xFF17262B))
                        )
                    )
                    .padding(14.dp)
            )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!isMaterialExpressiveDrope) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "THE-DROPE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Text(
                        text = yearLabel,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }

            // Flippable Collectible Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        rotationY = rotation
                        cameraDistance = 12f * density
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .background(showcaseCardSurface)
                    .border(
                        1.dp,
                        if (isMaterialExpressiveDrope) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        else Color.White.copy(alpha = 0.12f),
                        RoundedCornerShape(24.dp)
                    )
                    .clickable { flipped = !flipped }
            ) {
                if (rotation <= 90f) {
                    // FRONT FACE
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isMaterialExpressiveDrope) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "The-Drope",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = showcaseMutedInk
                                )
                                Text(
                                    text = yearLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = showcaseMutedInk
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(if (isMaterialExpressiveDrope) 1.15f else 1.05f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (isMaterialExpressiveDrope) {
                                        Brush.verticalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF282D38), Color(0xFF191C24))
                                        )
                                    }
                                )
                        ) {
                            if (avatarBmp != null) {
                                Image(
                                    bitmap = avatarBmp.asImageBitmap(),
                                    contentDescription = displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = showcaseMutedInk,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(64.dp)
                                )
                            }

                            if (profile.nicknameOrStatus.isNotBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isMaterialExpressiveDrope) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.68f),
                                    border = if (isMaterialExpressiveDrope) null else BorderStroke(0.8.dp, Color.White.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 10.dp)
                                ) {
                                    Text(
                                        text = if (isMaterialExpressiveDrope) profile.nicknameOrStatus.trim() else profile.nicknameOrStatus.uppercase(),
                                        fontSize = if (isMaterialExpressiveDrope) 11.sp else 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = if (isMaterialExpressiveDrope) 0.2.sp else 0.8.sp,
                                        color = if (isMaterialExpressiveDrope) MaterialTheme.colorScheme.onSecondaryContainer else Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            // Floating QR flip mini circle badge
                            Surface(
                                onClick = { flipped = true },
                                shape = CircleShape,
                                color = if (isMaterialExpressiveDrope) MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.65f),
                                border = if (isMaterialExpressiveDrope) null else BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.QrCode2,
                                        contentDescription = "Flip to QR",
                                        tint = showcaseInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            val pillOverlay = when {
                                profile.sharePhone && profile.phoneNumber.isNotBlank() -> profile.phoneNumber
                                profile.shareSocials && profile.socials.any { it.handle.isNotBlank() } ->
                                    profile.socials.first { it.handle.isNotBlank() }.handle
                                else -> ""
                            }
                            if (pillOverlay.isNotBlank() && !isMaterialExpressiveDrope) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.72f),
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f)),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 10.dp)
                                ) {
                                    Text(
                                        text = pillOverlay,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Name + Monogram + Subtitle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isMaterialExpressiveDrope) MaterialTheme.colorScheme.secondaryContainer else Color.White.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "T",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMaterialExpressiveDrope) MaterialTheme.colorScheme.onSecondaryContainer else Color.White
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = showcaseInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = primarySub,
                                    fontSize = 12.sp,
                                    color = showcaseMutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (isMaterialExpressiveDrope) {
                            val pillOverlay = when {
                                profile.sharePhone && profile.phoneNumber.isNotBlank() -> profile.phoneNumber
                                profile.shareSocials && profile.socials.any { it.handle.isNotBlank() } ->
                                    profile.socials.first { it.handle.isNotBlank() }.handle
                                else -> ""
                            }
                            if (pillOverlay.isNotBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = pillOverlay,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Elevated inner rounded metrics/details panel
                        val showBday = profile.shareBirthday && profile.birthday.isNotBlank()
                        val showAddr = profile.shareAddress && profile.address.isNotBlank()
                        val visibleSocials = if (profile.shareSocials) profile.socials.filter { it.handle.isNotBlank() } else emptyList()
                        val showNotes = profile.shareNotes && profile.notes.isNotBlank()
                        if (showBday || showAddr || visibleSocials.isNotEmpty() || showNotes) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(showcasePanelSurface)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (showBday || showAddr) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (showBday) {
                                            ShowcaseMetaItem(Icons.Outlined.Cake, "Birthday", profile.birthday, Modifier.weight(1f), showcaseInk, showcaseMutedInk)
                                        }
                                        if (showAddr) {
                                            ShowcaseMetaItem(Icons.Outlined.LocationOn, "Address", profile.address, Modifier.weight(1f), showcaseInk, showcaseMutedInk, allowWrap = isMaterialExpressiveDrope)
                                        }
                                    }
                                }
                                if (visibleSocials.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        visibleSocials.take(2).forEach { s ->
                                            ShowcaseMetaItem(Icons.Outlined.Language, s.platform, s.handle, Modifier.weight(1f), showcaseInk, showcaseMutedInk)
                                        }
                                    }
                                }
                                if (showNotes) {
                                    Text(
                                        text = profile.notes.trim(),
                                        fontSize = 11.sp,
                                        color = showcaseMutedInk,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Flip, contentDescription = null, tint = showcaseMutedInk.copy(alpha = 0.7f), modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Tap card to flip for QR & full details",
                                fontSize = 10.sp,
                                color = showcaseMutedInk.copy(alpha = 0.75f)
                            )
                        }
                    }
                } else {
                    // BACK FACE (mirrored horizontally so text reads properly at 180 deg)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { rotationY = 180f }
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = displayName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = showcaseInk
                        )
                        if (qrBmp != null) {
                            Image(
                                bitmap = qrBmp.asImageBitmap(),
                                contentDescription = "Scannable QR Code",
                                modifier = Modifier
                                    .size(210.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White)
                                    .padding(10.dp)
                                    .clickable(onClick = onQrClick)
                            )
                        }
                        if (profile.sharePhone && profile.phoneNumber.isNotBlank()) {
                            Text(profile.phoneNumber, fontSize = 13.sp, color = showcaseInk.copy(alpha = 0.88f))
                        }
                        if (profile.shareEmail && profile.email.isNotBlank()) {
                            Text(profile.email, fontSize = 12.sp, color = showcaseMutedInk)
                        }
                        if (profile.shareAddress && profile.address.isNotBlank()) {
                            Text(profile.address, fontSize = 11.sp, color = showcaseMutedInk, textAlign = TextAlign.Center)
                        }
                        if (profile.shareSocials) {
                            profile.socials.filter { it.handle.isNotBlank() }.forEach { s ->
                                Text("${s.platform}: ${s.handle}", fontSize = 11.sp, color = showcaseMutedInk)
                            }
                        }
                        if (profile.shareNotes && profile.notes.isNotBlank()) {
                            Text(profile.notes, fontSize = 11.sp, color = showcaseMutedInk, textAlign = TextAlign.Center)
                        }
                        Text(
                            text = "Tap to flip back",
                            fontSize = 10.sp,
                            color = showcaseMutedInk.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShowcaseMetaItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Color.White,
    mutedColor: Color = Color.White.copy(alpha = 0.52f),
    allowWrap: Boolean = false
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = mutedColor, modifier = Modifier.size(12.dp))
            Text(label, fontSize = 10.sp, color = mutedColor, maxLines = 1)
        }
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            maxLines = if (allowWrap) 2 else 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
