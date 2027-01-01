package com.modiprincekr.thedialer.view.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.PhoneNumberUtils
import android.telephony.SubscriptionManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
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
import java.util.Locale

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

private fun formatFullScreenDialpadNumber(raw: String): String {
    if (raw.isEmpty()) return ""
    if (raw.any { it == '*' || it == '#' || it == ';' || it == ',' }) return raw
    val countryIso = runCatching { Locale.getDefault().country }.getOrDefault("").ifBlank { "US" }
    val formatted = runCatching { PhoneNumberUtils.formatNumber(raw, countryIso) }.getOrNull()
    return if (!formatted.isNullOrBlank()) formatted else raw
}

private fun highContrastOnColor(background: Color): Color {
    return if (ColorUtils.calculateLuminance(background.toArgb()) > 0.55) {
        Color(0xFF14161A)
    } else {
        Color.White
    }
}

/**
 * Full-screen circular T9 dialpad matching WhatsApp's exact dialpad proportions:
 * - Minimal single-row top bar (Back on left, Add Contact dropdown on right)
 * - Upper-middle centered digit display with inline primary-colored vertical cursor
 *   and a reserved compact T9 match strip so the keypad never jumps
 * - Large, tight 4x3 circular keypad spanning ~82-88% screen width with strict
 *   horizontal digit baseline alignment across each row
 * - Bottom 3-slot action row strictly aligned under columns 1, 2, 3:
 *   Message/SMS | 1-SIM or twin 2-SIM circular Call button(s) | Backspace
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
    onDigitPress: (String) -> Unit,
    onDigitLongPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearNumber: () -> Unit,
    onSpeedDial: (String) -> Unit,
    onCallSingleSim: () -> Unit,
    onCallWithSimSlot: (Int) -> Unit,
    onCallLongPress: () -> Unit,
    onMatchSelected: (contactId: String?, number: String) -> Unit,
    onMessageClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    val activeSims = remember(context) { detectActiveSimsSafely(context) }
    val settingsVersion by prefs.settingsChanged.collectAsState()

    var showAddContactMenu by remember { mutableStateOf(false) }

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
        else -> MaterialTheme.colorScheme.onSurface
    }
    val secondaryFg = when {
        hasCustomBg -> if (isBrightBg) Color(0xFF2B2E34) else Color.White.copy(alpha = 0.74f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dividerColor = when {
        hasCustomBg -> if (isBrightBg) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
    }
    val keyContainerBg = when {
        hasCustomBg -> if (isBrightBg) Color.White.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.42f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val keyPressedBg = when {
        hasCustomBg -> if (isBrightBg) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.24f)
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val cursorColor = MaterialTheme.colorScheme.primary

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

    val launchMessageFallback: () -> Unit = {
        performAppHaptic(context, "light")
        if (number.isNotBlank()) {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number.trim())}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        } else {
            onMessageClick()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                when {
                    isEyeOsGlass -> Modifier.eyeOsScreenCanvas(hasCustomBackground = hasCustomBg)
                    hasCustomBg -> Modifier.background(Color.Transparent)
                    else -> Modifier.background(MaterialTheme.colorScheme.background)
                }
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val availW = maxWidth
        val availH = maxHeight
        val isCompactH = availH < 680.dp
        val isShortH = availH < 750.dp

        val horizontalPad: Dp = if (availW < 360.dp) 20.dp else 24.dp
        val keyGapH: Dp = if (availW < 360.dp || isCompactH) 10.dp else 12.dp
        val keyGapV: Dp = when {
            isCompactH -> 8.dp
            isShortH -> 10.dp
            else -> 12.dp
        }
        val topBarHeight: Dp = 56.dp
        val bottomGapToActions: Dp = if (isCompactH) 14.dp else 18.dp
        val bottomPad: Dp = if (isCompactH) 12.dp else 18.dp
        val chipStripHeight: Dp = if (isCompactH) 48.dp else 54.dp

        // Reserve ~22% of available height for the upper-middle number zone + chip strip
        val minUpperZone: Dp = if (isCompactH) 110.dp else (availH * 0.21f).coerceIn(138.dp, 210.dp)
        val availableForKeypadBlock: Dp = (availH - topBarHeight - minUpperZone - bottomGapToActions - bottomPad)
            .coerceAtLeast(280.dp)

        val keyDiameter: Dp = remember(availW, availableForKeypadBlock, horizontalPad, keyGapH, keyGapV) {
            val byWidth = (availW - horizontalPad * 2 - keyGapH * 2) / 3f
            val byHeight = (availableForKeypadBlock - keyGapV * 3) / 4.92f
            minOf(byWidth, byHeight).coerceIn(60.dp, 96.dp)
        }
        val gridWidth: Dp = keyDiameter * 3 + keyGapH * 2
        val singleCallSize: Dp = (keyDiameter * 0.90f).coerceIn(64.dp, 82.dp)
        val sideTouchSize: Dp = 56.dp
        val twinGap: Dp = if (availW < 360.dp) 8.dp else 10.dp
        // Clear space between centered Message (col 1) and centered Backspace (col 3) touch targets
        val centerClearWidth: Dp = (gridWidth - keyDiameter - sideTouchSize).coerceAtLeast(108.dp)
        val twinCallSize: Dp = ((centerClearWidth - twinGap) / 2f).coerceIn(48.dp, 60.dp)
        val bottomRowHeight: Dp = maxOf(
            if (activeSims.count >= 2) twinCallSize else singleCallSize,
            sideTouchSize
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Minimal Single-Row Top Bar (~56.dp): Back on left, Add Contact menu on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topBarHeight)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        performAppHaptic(context, "light")
                        onBackClick()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = primaryFg,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = {
                            performAppHaptic(context, "light")
                            showAddContactMenu = true
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonAdd,
                            contentDescription = "Add contact",
                            tint = primaryFg,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    RivoGlassDropdownMenu(
                        expanded = showAddContactMenu,
                        onDismissRequest = { showAddContactMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Add new contact") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.PersonAdd,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                showAddContactMenu = false
                                launchAddNewContact()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add to existing contact") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.GroupAdd,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                showAddContactMenu = false
                                launchAddToExistingContact()
                            }
                        )
                    }
                }
            }

            // 2. Upper-Middle Number Display Zone + Reserved T9 Match Chip Strip
            // Using weight(1f) keeps the keypad completely pinned at the bottom without jumping.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Upper-middle band: position digits slightly above center inside this zone
                // so there is no giant empty void above them and they do not drop near the keypad.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FullScreenT9NumberDisplay(
                        number = number,
                        textColor = primaryFg,
                        cursorColor = cursorColor,
                        onPaste = { pasted ->
                            val sanitized = pasted.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
                            if (sanitized.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDigitLongPress(sanitized)
                            }
                        },
                        clipboardTextProvider = {
                            runCatching { clipboard.getText()?.text.orEmpty() }.getOrDefault("")
                        }
                    )
                }

                // Reserved compact horizontal strip directly below the digits (above row 1).
                // Always occupies the exact same height so typing never shifts or shrinks the keypad.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chipStripHeight),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = topMatchChips.isNotEmpty(),
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(120))
                    ) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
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
                                        modifier = Modifier.padding(
                                            start = 6.dp,
                                            end = 12.dp,
                                            top = 5.dp,
                                            bottom = 5.dp
                                        ),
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
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactH) 6.dp else 10.dp))

            // 3. Large, Tight 4x3 Circular T9 Keypad
            Column(
                modifier = Modifier.width(gridWidth),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(keyGapV)
            ) {
                keyRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(keyGapH),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { (digit, letters) ->
                            FullScreenT9KeyButton(
                                digit = digit,
                                letters = if (digit == "0") letters else if (showAlphabets) letters else "",
                                reserveSubLabelSpace = digit in "0".."9" && (showAlphabets || digit == "0"),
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

            Spacer(modifier = Modifier.height(bottomGapToActions))

            // 4. Bottom 3-Slot Action Row strictly aligned under columns 1 (*), 2 (0), and 3 (#)
            Box(
                modifier = Modifier
                    .width(gridWidth)
                    .height(bottomRowHeight)
            ) {
                // Left Slot (centered under '*') — Icon-only Message / SMS button
                Box(
                    modifier = Modifier
                        .width(keyDiameter)
                        .height(bottomRowHeight)
                        .align(Alignment.CenterStart),
                    contentAlignment = Alignment.Center
                ) {
                    val msgInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(sideTouchSize)
                            .clip(CircleShape)
                            .combinedClickable(
                                interactionSource = msgInteraction,
                                indication = ripple(bounded = true, radius = sideTouchSize / 2f),
                                onClick = launchMessageFallback
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = if (number.isNotBlank()) "Send message" else "Open messages",
                            tint = primaryFg,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Center Slot (centered under '0') — Auto-detected 1-SIM or twin 2-SIM circular call buttons
                Box(
                    modifier = Modifier.align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    if (activeSims.count >= 2) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(twinGap),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FullScreenT9SimCallButton(
                                slotNumber = 1,
                                label = activeSims.slotLabels.getOrElse(0) { "SIM 1" },
                                color = sim1Color,
                                size = twinCallSize,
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
                                size = twinCallSize,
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
                        FullScreenT9SingleCallButton(
                            color = sim1Color,
                            size = singleCallSize,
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

                // Right Slot (centered under '#') — Icon-only Backspace button (always reserves slot)
                Box(
                    modifier = Modifier
                        .width(keyDiameter)
                        .height(bottomRowHeight)
                        .align(Alignment.CenterEnd),
                    contentAlignment = Alignment.Center
                ) {
                    val backspaceInteraction = remember { MutableInteractionSource() }
                    val hasDigits = number.isNotEmpty()
                    val backspaceTint by animateColorAsState(
                        targetValue = if (hasDigits) primaryFg else primaryFg.copy(alpha = 0.35f),
                        label = "t9BackspaceTint"
                    )
                    Box(
                        modifier = Modifier
                            .size(sideTouchSize)
                            .clip(CircleShape)
                            .combinedClickable(
                                enabled = hasDigits,
                                interactionSource = backspaceInteraction,
                                indication = ripple(bounded = true, radius = sideTouchSize / 2f),
                                onClick = {
                                    performAppHaptic(context, "light")
                                    onBackspace()
                                },
                                onLongClick = {
                                    if (hasDigits) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onClearNumber()
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Backspace,
                            contentDescription = "Delete digit",
                            tint = backspaceTint,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(bottomPad))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FullScreenT9NumberDisplay(
    number: String,
    textColor: Color,
    cursorColor: Color,
    onPaste: (String) -> Unit,
    clipboardTextProvider: () -> String
) {
    val displayText = remember(number) { formatFullScreenDialpadNumber(number) }
    val scrollState = rememberScrollState()
    val blinkTransition = rememberInfiniteTransition(label = "t9CursorBlink")
    val cursorAlpha by blinkTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 530, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "t9CursorAlpha"
    )

    val fontSizeSp = when {
        displayText.length <= 10 -> 38f
        displayText.length <= 13 -> 34f
        displayText.length <= 16 -> 30f
        else -> 26f
    }
    val cursorHeightDp = (fontSizeSp * 1.05f).coerceIn(28f, 40f).dp

    LaunchedEffect(displayText) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {},
                onLongClick = {
                    val clip = clipboardTextProvider()
                    if (clip.isNotBlank()) onPaste(clip)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (displayText.isNotEmpty()) {
                Text(
                    text = displayText,
                    style = TextStyle(
                        fontSize = fontSizeSp.sp,
                        fontWeight = FontWeight.Normal,
                        color = textColor,
                        letterSpacing = 0.5.sp,
                        lineHeight = (fontSizeSp * 1.1f).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.width(2.dp))
            }
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(cursorHeightDp)
                    .graphicsLayer { alpha = cursorAlpha }
                    .background(cursorColor, RoundedCornerShape(1.dp))
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FullScreenT9KeyButton(
    digit: String,
    letters: String,
    reserveSubLabelSpace: Boolean,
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
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "t9KeyScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (pressed) pressedColor else containerColor,
        label = "t9KeyBg"
    )

    val isSymbol = digit == "*" || digit == "#"
    val digitFontSize = when (digit) {
        "*" -> (diameter.value * 0.44f).coerceIn(26f, 40f).sp
        "#" -> (diameter.value * 0.36f).coerceIn(22f, 32f).sp
        else -> (diameter.value * 0.38f).coerceIn(24f, 34f).sp
    }
    val letterFontSize = (diameter.value * 0.132f).coerceIn(10f, 12f).sp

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
                indication = ripple(bounded = true, radius = diameter / 2f),
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        if (isSymbol) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = digit,
                    style = TextStyle(
                        fontSize = digitFontSize,
                        fontWeight = FontWeight.Normal,
                        color = primaryColor,
                        lineHeight = digitFontSize,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    modifier = if (digit == "*") Modifier.offset(y = 4.dp) else Modifier,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = digit,
                    style = TextStyle(
                        fontSize = digitFontSize,
                        fontWeight = FontWeight.Normal,
                        color = primaryColor,
                        lineHeight = digitFontSize,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    textAlign = TextAlign.Center
                )
                if (reserveSubLabelSpace) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = if (letters.isNotEmpty()) letters else "A",
                        style = TextStyle(
                            fontSize = letterFontSize,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.2.sp,
                            color = secondaryColor,
                            lineHeight = letterFontSize,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        modifier = if (letters.isEmpty()) Modifier.alpha(0f) else Modifier,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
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
    val iconTint = highContrastOnColor(color)

    Surface(
        shape = CircleShape,
        color = color,
        shadowElevation = 2.dp,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, radius = size / 2f, color = iconTint),
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Call,
                contentDescription = "Call",
                tint = iconTint,
                modifier = Modifier.size((size.value * 0.40f).coerceIn(26f, 34f).dp)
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
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "t9DualCallScale"
    )
    val iconTint = highContrastOnColor(color)
    val badgeBg = iconTint
    val badgeFg = color

    Box(modifier = Modifier.size(size)) {
        Surface(
            shape = CircleShape,
            color = color,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, radius = size / 2f, color = iconTint),
                    onClick = onClick,
                    onLongClick = onLongClick
                )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Call with SIM $slotNumber ($label)",
                    tint = iconTint,
                    modifier = Modifier.size((size.value * 0.44f).coerceIn(22f, 27f).dp)
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = badgeBg,
            shadowElevation = 1.dp,
            modifier = Modifier
                .size(18.dp)
                .align(Alignment.TopEnd)
                .offset(x = 1.dp, y = (-1).dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = slotNumber.toString(),
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        lineHeight = 10.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
