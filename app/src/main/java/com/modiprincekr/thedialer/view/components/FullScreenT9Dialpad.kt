package com.modiprincekr.thedialer.view.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.telephony.SubscriptionManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.modiprincekr.thedialer.controller.util.DialpadTonePlayer
import com.modiprincekr.thedialer.controller.util.DialpadToneStyle
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.modal.data.CallLogEntry
import com.modiprincekr.thedialer.modal.data.Contact
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.eyeOsScreenCanvas

internal data class ActiveSimSummary(
    val count: Int,
    val slotLabels: List<String>
)

@SuppressLint("MissingPermission")
internal fun detectActiveSimsSafely(context: Context): ActiveSimSummary {
    return runCatching {
        val hasPhoneState = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPhoneState) {
            return@runCatching ActiveSimSummary(count = 1, slotLabels = listOf("SIM 1"))
        }
        val subMgr = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
        val activeList = subMgr?.activeSubscriptionInfoList
        if (activeList != null && activeList.size >= 2) {
            val sorted = activeList.sortedBy { it.simSlotIndex }
            val labels = sorted.mapIndexed { idx, info ->
                val carrier = info.displayName?.toString()?.trim().orEmpty()
                if (carrier.isNotEmpty()) carrier else "SIM ${idx + 1}"
            }
            ActiveSimSummary(count = 2, slotLabels = labels.take(2))
        } else {
            val label = activeList?.firstOrNull()?.displayName?.toString()?.trim().orEmpty()
                .ifEmpty { "SIM 1" }
            ActiveSimSummary(count = 1, slotLabels = listOf(label))
        }
    }.getOrDefault(ActiveSimSummary(count = 1, slotLabels = listOf("SIM 1")))
}

private data class T9MatchChipItem(
    val key: String,
    val displayName: String,
    val number: String,
    val photoUri: String?,
    val contactId: String?
)

/**
 * Full-screen circular T9 keypad layout (inspired by the minimalist dark/themed dialer)
 * featuring a top split Add-to-Contact bar, T9 match strip, backspace positioned above
 * column 3 (3 DEF), large circular keys, and auto-detected 1-SIM or 2-SIM call controls.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenT9Dialpad(
    number: String,
    prefs: PreferenceManager,
    sim1Color: Color,
    sim2Color: Color,
    showAlphabets: Boolean,
    hasCustomBg: Boolean,
    isBrightBg: Boolean,
    searchResults: List<Contact>,
    recentMatches: List<CallLogEntry>,
    onBackClick: () -> Unit,
    onOverflowClick: () -> Unit,
    onDigitPress: (String) -> Unit,
    onDigitLongPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearNumber: () -> Unit,
    onSpeedDial: (String) -> Unit,
    onCallSingleSim: () -> Unit,
    onCallWithSimSlot: (Int) -> Unit,
    onCallLongPress: () -> Unit,
    onMatchSelected: (contactId: String?, number: String) -> Unit,
    numberDisplayContent: @Composable (Modifier) -> Unit,
    overflowMenuContent: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val isDark = ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    val activeSims = remember(context) { detectActiveSimsSafely(context) }
    val settingsVersion by prefs.settingsChanged.collectAsState()

    val toneStyle = remember(prefs, settingsVersion) {
        DialpadToneStyle.fromKey(
            prefs.getString(PreferenceManager.KEY_DIALPAD_TONE_STYLE, DialpadToneStyle.STANDARD.key)
        )
    }

    val topMatchChips = remember(number, searchResults, recentMatches) {
        if (number.isBlank()) {
            emptyList()
        } else {
            val combined = ArrayList<T9MatchChipItem>(8)
            val seenNumbers = HashSet<String>()
            recentMatches.take(4).forEach { entry ->
                val clean = entry.number.trim()
                if (clean.isNotEmpty() && seenNumbers.add(clean)) {
                    combined.add(
                        T9MatchChipItem(
                            key = "r_${entry.date}_$clean",
                            displayName = entry.name?.takeIf { it.isNotBlank() } ?: clean,
                            number = clean,
                            photoUri = entry.photoUri,
                            contactId = entry.contactId
                        )
                    )
                }
            }
            searchResults.take(8).forEach { contact ->
                val primaryNum = contact.phoneNumbers.firstOrNull()?.trim().orEmpty()
                if (primaryNum.isNotEmpty() && seenNumbers.add(primaryNum)) {
                    combined.add(
                        T9MatchChipItem(
                            key = "c_${contact.id}_$primaryNum",
                            displayName = contact.name.ifBlank { primaryNum },
                            number = primaryNum,
                            photoUri = contact.photoUri,
                            contactId = contact.id
                        )
                    )
                }
            }
            combined.take(6)
        }
    }

    val primaryFg = when {
        hasCustomBg -> if (isBrightBg) Color(0xFF121316) else Color.White
        isDark -> MaterialTheme.colorScheme.onSurface
        else -> Color(0xFF14161A)
    }
    val secondaryFg = when {
        hasCustomBg -> if (isBrightBg) Color(0xFF2B2E34) else Color.White.copy(alpha = 0.74f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dividerColor = when {
        hasCustomBg -> if (isBrightBg) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }
    val keyContainerBg = when {
        hasCustomBg -> if (isBrightBg) Color.White.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.42f)
        isDark -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> Color(0xFFF1F3F6)
    }
    val keyPressedBg = when {
        hasCustomBg -> if (isBrightBg) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.24f)
        isDark -> MaterialTheme.colorScheme.surfaceContainerHighest
        else -> Color(0xFFE1E5EB)
    }

    val keyRows = remember {
        listOf(
            listOf("1" to "", "2" to "ABC", "3" to "DEF"),
            listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
            listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
            listOf("*" to "", "0" to "+", "#" to "")
        )
    }

    val launchAddNewContact = {
        performAppHaptic(context, "light")
        val intent = Intent(Intent.ACTION_INSERT).apply {
            type = ContactsContract.Contacts.CONTENT_TYPE
            if (number.isNotBlank()) {
                putExtra(ContactsContract.Intents.Insert.PHONE, number.trim())
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    val launchAddToExistingContact = {
        performAppHaptic(context, "light")
        val intent = Intent(Intent.ACTION_INSERT_OR_EDIT).apply {
            type = ContactsContract.Contacts.CONTENT_ITEM_TYPE
            if (number.isNotBlank()) {
                putExtra(ContactsContract.Intents.Insert.PHONE, number.trim())
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                when {
                    isEyeOsGlass -> Modifier.eyeOsScreenCanvas(hasCustomBackground = hasCustomBg)
                    hasCustomBg -> Modifier.background(Color.Transparent)
                    !isDark -> Modifier.background(Color(0xFFFFFFFF))
                    else -> Modifier.background(MaterialTheme.colorScheme.surface)
                }
            )
    ) {
        val availH = maxHeight
        val availW = maxWidth
        val isCompactH = availH < 640.dp

        val keyDiameter: Dp = remember(availW, availH) {
            val byWidth = ((availW.value - 96f) / 3f).coerceIn(52f, 84f)
            val byHeight = ((availH.value - if (isCompactH) 250f else 285f) / 5.4f).coerceIn(48f, 82f)
            minOf(byWidth, byHeight).dp
        }
        val rowGapV: Dp = if (isCompactH) 8.dp else 13.dp
        val keyGapH: Dp = ((availW.value - keyDiameter.value * 3f) / 4f).coerceIn(14f, 28f).dp
        val callBtnSize: Dp = (keyDiameter.value * 0.94f).coerceIn(54f, 74f).dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = if (isCompactH) 4.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Minimal Top Bar with Back arrow + subtle overflow actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        performAppHaptic(context, "light")
                        onBackClick()
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = primaryFg
                    )
                }

                Box {
                    IconButton(
                        onClick = {
                            performAppHaptic(context, "light")
                            onOverflowClick()
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Dialpad options",
                            tint = secondaryFg
                        )
                    }
                    overflowMenuContent()
                }
            }

            // 2. Two-Part Split Quick Contact Action Row separated by thin vertical divider
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .height(if (isCompactH) 42.dp else 46.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable { launchAddNewContact() }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Add new contact",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        ),
                        color = primaryFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                VerticalDivider(
                    modifier = Modifier.height(22.dp),
                    thickness = 1.dp,
                    color = dividerColor
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable { launchAddToExistingContact() }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GroupAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Add to existing contact",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        ),
                        color = primaryFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                thickness = 0.5.dp,
                color = dividerColor
            )

            // 3. Compact T9 Match Strip when digits are entered
            AnimatedVisibility(
                visible = topMatchChips.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(topMatchChips, key = { it.key }) { item ->
                        Surface(
                            onClick = {
                                performAppHaptic(context, "light")
                                onMatchSelected(item.contactId, item.number)
                            },
                            shape = CircleShape,
                            color = keyContainerBg,
                            border = BorderStroke(0.5.dp, dividerColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RivoAvatar(
                                    name = item.displayName,
                                    photoUri = item.photoUri,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Column {
                                    Text(
                                        text = item.displayName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        ),
                                        color = primaryFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.displayName != item.number) {
                                        Text(
                                            text = item.number,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = secondaryFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // 4. Entered Digits Display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                numberDisplayContent(Modifier.fillMaxWidth())
            }

            // 5. Backspace positioned above the right-side "3 DEF" column
            Row(
                modifier = Modifier
                    .width(keyDiameter * 3 + keyGapH * 2)
                    .padding(bottom = if (isCompactH) 4.dp else 6.dp),
                horizontalArrangement = Arrangement.spacedBy(keyGapH),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(keyDiameter))
                Spacer(modifier = Modifier.width(keyDiameter))
                Box(
                    modifier = Modifier
                        .width(keyDiameter)
                        .height(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val backspaceBg by animateColorAsState(
                        targetValue = if (number.isNotEmpty()) keyContainerBg else keyContainerBg.copy(alpha = 0.45f),
                        label = "fullT9BackspaceBg"
                    )
                    Surface(
                        shape = CircleShape,
                        color = backspaceBg,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                enabled = number.isNotEmpty(),
                                onClick = {
                                    performAppHaptic(context, "light")
                                    onBackspace()
                                },
                                onLongClick = {
                                    if (number.isNotEmpty()) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onClearNumber()
                                    }
                                }
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                contentDescription = "Delete digit",
                                tint = if (number.isNotEmpty()) primaryFg else secondaryFg.copy(alpha = 0.45f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 6. 4x3 Large Circular T9 Keypad
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(rowGapV)
            ) {
                keyRows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(keyGapH),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { (digit, letters) ->
                            FullScreenT9KeyButton(
                                digit = digit,
                                letters = if (showAlphabets) letters else "",
                                diameter = keyDiameter,
                                containerColor = keyContainerBg,
                                pressedColor = keyPressedBg,
                                primaryColor = primaryFg,
                                secondaryColor = secondaryFg,
                                onClick = {
                                    performAppHaptic(context, "dialpad")
                                    DialpadTonePlayer.play(context, digit, toneStyle)
                                    onDigitPress(digit)
                                },
                                onLongClick = {
                                    when (digit) {
                                        "0" -> {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onDigitLongPress("+")
                                        }
                                        "*" -> {
                                            runCatching {
                                                val clip = clipboard.getText()?.text.orEmpty()
                                                val sanitized = clip.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
                                                if (sanitized.isNotEmpty()) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onDigitLongPress(sanitized)
                                                }
                                            }
                                        }
                                        "1", "2", "3", "4", "5", "6", "7", "8", "9" -> {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onSpeedDial(digit)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactH) 12.dp else 18.dp))

            // 7. Auto-Detected Smart SIM Call Bar (1 SIM centered vs 2 SIMs side-by-side)
            if (activeSims.count >= 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FullScreenT9SimCallButton(
                        slotNumber = 1,
                        label = activeSims.slotLabels.getOrElse(0) { "SIM 1" },
                        color = sim1Color,
                        size = callBtnSize,
                        onClick = {
                            performAppHaptic(context, "medium")
                            onCallWithSimSlot(0)
                        },
                        onLongClick = {
                            if (number.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCallLongPress()
                            }
                        }
                    )
                    FullScreenT9SimCallButton(
                        slotNumber = 2,
                        label = activeSims.slotLabels.getOrElse(1) { "SIM 2" },
                        color = sim2Color,
                        size = callBtnSize,
                        onClick = {
                            performAppHaptic(context, "medium")
                            onCallWithSimSlot(1)
                        },
                        onLongClick = {
                            if (number.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCallLongPress()
                            }
                        }
                    )
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    FullScreenT9SingleCallButton(
                        color = sim1Color,
                        size = callBtnSize,
                        onClick = {
                            performAppHaptic(context, "medium")
                            onCallSingleSim()
                        },
                        onLongClick = {
                            if (number.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCallLongPress()
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactH) 8.dp else 14.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FullScreenT9KeyButton(
    digit: String,
    letters: String,
    diameter: Dp,
    containerColor: Color,
    pressedColor: Color,
    primaryColor: Color,
    secondaryColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "t9KeyScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (pressed) pressedColor else containerColor,
        label = "t9KeyBg"
    )

    val digitFontSize = (diameter.value * 0.40f).coerceIn(22f, 32f).sp
    val letterFontSize = (diameter.value * 0.145f).coerceIn(9f, 11.5f).sp

    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = Modifier
            .size(diameter)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = digit,
                fontSize = digitFontSize,
                fontWeight = if (digit == "*") FontWeight.Normal else FontWeight.Medium,
                color = primaryColor,
                lineHeight = digitFontSize
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = letters,
                    fontSize = letterFontSize,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.1.sp,
                    color = secondaryColor,
                    lineHeight = letterFontSize,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FullScreenT9SingleCallButton(
    color: Color,
    size: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "t9SingleCallScale"
    )
    Surface(
        shape = CircleShape,
        color = color,
        shadowElevation = 3.dp,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Call,
                contentDescription = "Call",
                tint = Color.White,
                modifier = Modifier.size((size.value * 0.42f).coerceIn(24f, 32f).dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FullScreenT9SimCallButton(
    slotNumber: Int,
    label: String,
    color: Color,
    size: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "t9DualCallScale"
    )
    Surface(
        shape = CircleShape,
        color = color,
        shadowElevation = 3.dp,
        modifier = Modifier
            .height(size * 0.88f)
            .width((size * 2.0f).coerceIn(116.dp, 148.dp))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Call,
                contentDescription = "Call with SIM $slotNumber",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = "SIM $slotNumber",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = Color.White,
                    maxLines = 1
                )
                if (label.isNotBlank() && !label.equals("SIM $slotNumber", ignoreCase = true)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
