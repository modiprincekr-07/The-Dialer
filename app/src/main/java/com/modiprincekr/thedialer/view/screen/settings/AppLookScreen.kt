package com.modiprincekr.thedialer.view.screen.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.modiprincekr.thedialer.controller.util.UiSoundEvent
import com.modiprincekr.thedialer.controller.util.UiSoundManager
import com.modiprincekr.thedialer.view.components.SheetDialogSoundEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.ExpressiveAvatar
import com.modiprincekr.thedialer.view.components.FeatureIcon
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoSettingsScaffold
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.components.rivoHeadingColor
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.EyeOsColors
import com.modiprincekr.thedialer.view.theme.OxygenOsColors
import com.modiprincekr.thedialer.view.theme.oxygenGlass
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.eyeOsIsDark
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun AppLookScreen(
    navigator: DestinationsNavigator,
    highlightKey: String? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val haptic = LocalHapticFeedback.current
    val settingsVer by prefs.settingsChanged.collectAsState()

    val selectedLook = remember(settingsVer) { AppLook.fromId(prefs.getAppLook()) }
    var pendingResetLook by remember { mutableStateOf<AppLook?>(null) }

    pendingResetLook?.let { resetLook ->
        SheetDialogSoundEffect()
        AlertDialog(
            onDismissRequest = { pendingResetLook = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Reset ${resetLook.title} to factory defaults?") },
            text = {
                Text(
                    "Restore ${resetLook.title}'s colors, layout, tabs, and visual options back to factory defaults. Your other skins' saved customizations will not be affected."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        prefs.resetSkinProfileToDefaults(resetLook)
                        pendingResetLook = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingResetLook = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "App Look",
                onBackClick = { navigator.navigateUp() }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { padding ->
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = 16.dp,
                    top = padding.calculateTopPadding() + 16.dp,
                    end = 16.dp,
                    bottom = 24.dp + navBarBottom
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // ── Live Interactive Preview ─────────────────────────────────────
            RivoAnimatedSection(delayMs = 0L) {
                Column {
                    Text(
                        text = "Live Preview",
                        style = MaterialTheme.typography.labelLarge,
                        color = rivoHeadingColor(),
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                    )
                    AppLookLivePreviewCard(
                        appLook = selectedLook
                    )
                }
            }

            // ── App Look Selector ────────────────────────────────────────────
            RivoAnimatedSection(delayMs = 40L) {
                Column {
                    Text(
                        text = "Choose Look",
                        style = MaterialTheme.typography.labelLarge,
                        color = rivoHeadingColor(),
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AppLook.entries.forEach { look ->
                            val isSelected = selectedLook == look
                            AppLookOptionCard(
                                look = look,
                                isSelected = isSelected,
                                onResetClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    pendingResetLook = look
                                },
                                onClick = {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    UiSoundManager.play(context, UiSoundEvent.TAB_PILL_SWITCH)
                                    prefs.switchAppLook(look)
                                }
                            )
                        }
                    }
                }
            }

            // ── Isolated Per-Skin Reset ──────────────────────────────────────
            RivoAnimatedSection(delayMs = 80L) {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        pendingResetLook = selectedLook
                    },
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        FeatureIcon(
                            icon = Icons.Outlined.RestartAlt,
                            tint = MaterialTheme.colorScheme.error,
                            size = 42.dp,
                            iconSize = 21.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reset ${selectedLook.title} preset to defaults",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Each skin keeps its own independent settings workspace",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLookLivePreviewCard(
    appLook: AppLook
) {
    val isEyeOsLook = appLook == AppLook.FROSTED_EYEOS_GLASS
    val isMaterialExpressive = appLook == AppLook.MATERIAL_EXPRESSIVE
    val isOxygenOsLook = appLook == AppLook.OXYGEN_OS
    val isDark = eyeOsIsDark()
    var previewSelectedTab by remember { mutableIntStateOf(0) }
    var activeDigit by remember { mutableStateOf("2") }

    val backdropBrush = when {
        isOxygenOsLook -> {
            val oxBg = OxygenOsColors.canvasColor(isDark)
            Brush.verticalGradient(colors = listOf(oxBg, oxBg))
        }
        isEyeOsLook -> {
            val solidBg = EyeOsColors.canvasColor(isDark)
            Brush.verticalGradient(colors = listOf(solidBg, solidBg))
        }
        isMaterialExpressive -> {
            Brush.verticalGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.surface,
                    MaterialTheme.colorScheme.surfaceContainerLowest
                )
            )
        }
        else -> {
            Brush.verticalGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.surfaceContainerLow,
                    MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    }

    val themeAccent = MaterialTheme.colorScheme.primary
    val cardBorderColor = when {
        isOxygenOsLook -> OxygenOsColors.dividerColor(isDark)
        isEyeOsLook -> EyeOsColors.dividerColor(isDark)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(width = if (isEyeOsLook || isOxygenOsLook) 0.5.dp else 1.dp, color = cardBorderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(backdropBrush)
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Header tag
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isOxygenOsLook -> "Calls"
                            isEyeOsLook -> "Recents"
                            isMaterialExpressive -> "Recents"
                            else -> "Material You"
                        },
                        style = if (isMaterialExpressive) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isOxygenOsLook) OxygenOsColors.primaryTextColor(isDark) else MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = when {
                            isOxygenOsLook -> OxygenOsColors.EmeraldGreen.copy(alpha = 0.16f)
                            isMaterialExpressive -> MaterialTheme.colorScheme.primaryContainer
                            else -> themeAccent.copy(alpha = 0.14f)
                        }
                    ) {
                        Text(
                            text = when {
                                isOxygenOsLook -> "OxygenOS"
                                isEyeOsLook -> "EyeOS UI"
                                isMaterialExpressive -> "Expressive"
                                else -> "Default"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isMaterialExpressive && !isOxygenOsLook) MaterialTheme.colorScheme.onPrimaryContainer else themeAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Mini contact row showcasing user's live PFP shape & rotation
                val rowMod = when {
                    isOxygenOsLook -> {
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(OxygenOsColors.cardColor(isDark))
                            .border(0.5.dp, OxygenOsColors.dividerColor(isDark), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    }
                    isEyeOsLook -> {
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(EyeOsColors.cardColor(isDark))
                            .border(0.5.dp, EyeOsColors.dividerColor(isDark), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    }
                    isMaterialExpressive -> {
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    }
                    else -> {
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = rowMod,
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExpressiveAvatar(
                            name = "Alex Morgan",
                            size = 40.dp,
                            pfpScreen = "contacts"
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Alex Morgan",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Mobile • Preserves PFP shape & motion",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isEyeOsLook) EyeOsColors.MutedGray else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isMaterialExpressive) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Call,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = null,
                                tint = if (isEyeOsLook) EyeOsColors.CallGreen else themeAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (isMaterialExpressive) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ExpressiveAvatar(
                                name = "Samira Patel",
                                size = 34.dp,
                                pfpScreen = "contacts"
                            )
                            Text(
                                text = "Samira Patel • Stacked tonal card",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Mini dialpad preview row + Call pill/circle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("1" to "", "2" to "ABC", "3" to "DEF").forEach { (digit, letters) ->
                        val isPressed = activeDigit == digit
                        val keyMod = when {
                            isOxygenOsLook -> Modifier
                                .size(width = 62.dp, height = 42.dp)
                                .oxygenGlass(
                                    shape = CircleShape,
                                    isDark = isDark,
                                    elevated = isPressed
                                )
                            isEyeOsLook -> Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isPressed) EyeOsColors.secondaryFillColor(isDark).copy(alpha = 0.72f)
                                    else EyeOsColors.secondaryFillColor(isDark)
                                )
                            isMaterialExpressive -> Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isPressed) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            else -> Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isPressed) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface
                                )
                        }
                        Box(
                            modifier = keyMod.clickable { activeDigit = digit },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = digit,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isMaterialExpressive && isPressed) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                if (letters.isNotEmpty()) {
                                    Text(
                                        text = letters,
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.8.sp,
                                        color = if (isEyeOsLook) EyeOsColors.MutedGray else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Call button preview
                    Surface(
                        shape = when {
                            isOxygenOsLook -> CircleShape
                            isEyeOsLook -> CircleShape
                            isMaterialExpressive -> RoundedCornerShape(50)
                            else -> RoundedCornerShape(16.dp)
                        },
                        color = when {
                            isEyeOsLook -> EyeOsColors.CallGreen
                            else -> themeAccent
                        },
                        modifier = if (isOxygenOsLook) Modifier.size(width = 64.dp, height = 42.dp) else if (isEyeOsLook) Modifier.size(50.dp) else Modifier.size(width = 62.dp, height = 46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = null,
                                tint = if (isEyeOsLook) Color.White else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Mini Bottom Tab Bar Preview
                if (isMaterialExpressive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 6.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                Triple(0, "Recents", Icons.Default.History),
                                Triple(1, "Contacts", Icons.Default.Person),
                                Triple(2, "Messages", Icons.Default.Call)
                            ).forEach { (idx, label, icon) ->
                                val selected = previewSelectedTab == idx
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                        .clickable { previewSelectedTab = idx }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        // Detached Expressive Dialpad FAB
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Dialpad,
                                    contentDescription = "Dialpad",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                } else {
                    val barShape = CircleShape
                    val barModifier = if (isEyeOsLook) {
                        Modifier
                            .fillMaxWidth(0.92f)
                            .clip(barShape)
                            .background(EyeOsColors.barBackgroundColor(isDark))
                            .border(0.5.dp, EyeOsColors.dividerColor(isDark), barShape)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    }

                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Row(
                            modifier = barModifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val previewTabs = listOf(
                                Triple(0, if (isEyeOsLook) "Recents" else "Calls", Icons.Default.History),
                                Triple(1, "Contacts", Icons.Default.Person),
                                Triple(2, if (isEyeOsLook) "Keypad" else "Dialpad", Icons.Default.Dialpad)
                            )
                            previewTabs.forEach { (idx, label, icon) ->
                                val selected = previewSelectedTab == idx
                                val capColor = when {
                                    !selected -> Color.Transparent
                                    isEyeOsLook -> themeAccent.copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                }
                                val fgColor = when {
                                    selected && isEyeOsLook -> themeAccent
                                    isEyeOsLook -> EyeOsColors.MutedGray
                                    selected -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                if (isEyeOsLook) {
                                    Column(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(capColor)
                                            .clickable { previewSelectedTab = idx }
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = fgColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = fgColor,
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(capColor)
                                            .clickable { previewSelectedTab = idx }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = fgColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = fgColor,
                                            maxLines = 1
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
}

@Composable
private fun AppLookOptionCard(
    look: AppLook,
    isSelected: Boolean,
    onResetClick: () -> Unit,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "lookCardScale"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.dp else 1.dp,
        animationSpec = tween(200),
        label = "lookCardBorderWidth"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        animationSpec = tween(200),
        label = "lookCardBorderColor"
    )
    val isEyeOsLook = look == AppLook.FROSTED_EYEOS_GLASS

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(24.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FeatureIcon(
                icon = when (look) {
                    AppLook.FROSTED_EYEOS_GLASS -> Icons.Outlined.AutoAwesome
                    AppLook.MATERIAL_EXPRESSIVE -> Icons.Outlined.Style
                    AppLook.OXYGEN_OS -> Icons.Outlined.Layers
                    else -> Icons.Outlined.Palette
                },
                tint = MaterialTheme.colorScheme.primary,
                size = 46.dp,
                iconSize = 23.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = look.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (look == AppLook.THE_DIALER) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = "Default",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = look.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                onClick = onResetClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset ${look.title} to defaults",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
