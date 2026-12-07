package com.modiprincekr.thedialer.view.screen.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.ExpressiveAvatar
import com.modiprincekr.thedialer.view.components.FeatureIcon
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoSettingsScaffold
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.components.rivoHeadingColor
import com.modiprincekr.thedialer.view.components.settingsSearchHighlight
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.EyeOsColors
import com.modiprincekr.thedialer.view.theme.EyeOsTabBarShape
import com.modiprincekr.thedialer.view.theme.EyeOsTabBarSurface
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.eyeOsGlassCircle
import com.modiprincekr.thedialer.view.theme.eyeOsGlassPill
import com.modiprincekr.thedialer.view.theme.eyeOsGlassSurface
import com.modiprincekr.thedialer.view.theme.rememberEyeOsGlassPalette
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
    val prefs = koinInject<PreferenceManager>()
    val haptic = LocalHapticFeedback.current
    val settingsVer by prefs.settingsChanged.collectAsState()
    var highlightedKey by remember { mutableStateOf(highlightKey) }

    val selectedLook = remember(settingsVer) { AppLook.fromId(prefs.getAppLook()) }
    val selectedTabSurface = remember(settingsVer) { EyeOsTabBarSurface.fromId(prefs.getEyeOsTabBarSurface()) }
    val selectedTabShape = remember(settingsVer) { EyeOsTabBarShape.fromId(prefs.getEyeOsTabBarShape()) }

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
                        appLook = selectedLook,
                        tabSurface = selectedTabSurface,
                        tabShape = selectedTabShape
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
                                onClick = {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    prefs.setAppLook(look.id)
                                }
                            )
                        }
                    }
                }
            }

            // ── Tab Bar Customization (Frosted EyeOS Glass) ──────────────────
            val showTabBarSection =
                selectedLook == AppLook.FROSTED_EYEOS_GLASS ||
                    highlightedKey == "eyeos_tab_bar_surface" ||
                    highlightedKey == "eyeos_tab_bar_shape"

            AnimatedVisibility(
                visible = showTabBarSection,
                enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
            ) {
                val isEyeOsActive = selectedLook == AppLook.FROSTED_EYEOS_GLASS
                RivoAnimatedSection(delayMs = 80L) {
                    Column {
                        Text(
                            text = "Tab Bar Customization",
                            style = MaterialTheme.typography.labelLarge,
                            color = rivoHeadingColor(),
                            modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                        )
                        RivoExpressiveCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (isEyeOsActive) 1f else 0.62f)
                            ) {
                                // Tab Bar Style: Glass vs Normal
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsSearchHighlight("eyeos_tab_bar_surface", highlightedKey) {
                                            highlightedKey = null
                                        }
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        FeatureIcon(
                                            icon = Icons.Outlined.AutoAwesome,
                                            tint = EyeOsColors.ActionBlue,
                                            size = 38.dp,
                                            iconSize = 20.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Tab Bar Style",
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Choose translucent frosted Glass or solid Normal bar surface",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    EyeOsSegmentedOptionRow(
                                        options = EyeOsTabBarSurface.entries.map { it to it.label },
                                        selected = selectedTabSurface,
                                        enabled = isEyeOsActive,
                                        onSelect = { surface ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            prefs.setEyeOsTabBarSurface(surface.id)
                                        }
                                    )
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )

                                // Tab Bar Shape: Pill Shaped vs Normal
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsSearchHighlight("eyeos_tab_bar_shape", highlightedKey) {
                                            highlightedKey = null
                                        }
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        FeatureIcon(
                                            icon = Icons.Outlined.ViewWeek,
                                            tint = EyeOsColors.ActionIndigo,
                                            size = 38.dp,
                                            iconSize = 20.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Tab Bar Shape",
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Floating Pill Shaped dock or full-width Normal dock",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    EyeOsSegmentedOptionRow(
                                        options = EyeOsTabBarShape.entries.map { it to it.label },
                                        selected = selectedTabShape,
                                        enabled = isEyeOsActive,
                                        onSelect = { shape ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            prefs.setEyeOsTabBarShape(shape.id)
                                        }
                                    )
                                }

                                if (!isEyeOsActive) {
                                    Text(
                                        text = "Switch App Look to Frosted EyeOS Glass above to enable Tab Bar Style & Shape.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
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

@Composable
private fun AppLookLivePreviewCard(
    appLook: AppLook,
    tabSurface: EyeOsTabBarSurface,
    tabShape: EyeOsTabBarShape
) {
    val isGlassLook = appLook == AppLook.FROSTED_EYEOS_GLASS
    val palette = rememberEyeOsGlassPalette(overWallpaper = isGlassLook, elevated = true)
    var previewSelectedTab by remember { mutableIntStateOf(0) }
    var activeDigit by remember { mutableStateOf("2") }

    val backdropBrush = if (isGlassLook) {
        if (palette.isDark) {
            Brush.linearGradient(
                colors = listOf(
                    lerp(Color(0xFF0A1628), MaterialTheme.colorScheme.primary, 0.25f),
                    lerp(Color(0xFF1A1033), MaterialTheme.colorScheme.tertiary, 0.22f),
                    Color(0xFF080A10)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    lerp(Color(0xFFDCEBFF), MaterialTheme.colorScheme.primaryContainer, 0.35f),
                    lerp(Color(0xFFEDE2FF), MaterialTheme.colorScheme.tertiaryContainer, 0.32f),
                    Color(0xFFF6F9FF)
                )
            )
        }
    } else {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surfaceContainerLow,
                MaterialTheme.colorScheme.surfaceContainer
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (isGlassLook) Color.White.copy(alpha = if (palette.isDark) 0.22f else 0.72f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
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
                        text = if (isGlassLook) "EyeOS Glass" else "Material You",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = (if (isGlassLook) EyeOsColors.ActionBlue else MaterialTheme.colorScheme.primary).copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (isGlassLook) "Frosted • Live PFP" else "Default",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isGlassLook) EyeOsColors.ActionBlue else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Mini contact row showcasing user's live PFP shape & rotation
                val rowMod = if (isGlassLook) {
                    Modifier
                        .fillMaxWidth()
                        .eyeOsGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            overWallpaper = true
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                }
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = null,
                        tint = if (isGlassLook) EyeOsColors.CallGreen else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Mini frosted dialpad preview row + iOS Call pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("1" to "", "2" to "ABC", "3" to "DEF").forEach { (digit, letters) ->
                        val isPressed = activeDigit == digit
                        val keyMod = if (isGlassLook) {
                            Modifier
                                .size(50.dp)
                                .eyeOsGlassCircle(
                                    overWallpaper = true,
                                    elevated = isPressed
                                )
                        } else {
                            Modifier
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
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (letters.isNotEmpty()) {
                                    Text(
                                        text = letters,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.6.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Call button preview
                    Surface(
                        shape = if (isGlassLook) CircleShape else RoundedCornerShape(16.dp),
                        color = if (isGlassLook) EyeOsColors.CallGreen else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(width = 62.dp, height = 46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = null,
                                tint = if (isGlassLook) Color.White else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Mini Bottom Tab Bar Preview
                val isPillShape = !isGlassLook || tabShape == EyeOsTabBarShape.PILL
                val isGlassSurface = isGlassLook && tabSurface == EyeOsTabBarSurface.GLASS
                val barShape = if (isPillShape) CircleShape else RoundedCornerShape(16.dp)
                val barModifier = when {
                    isGlassLook && isGlassSurface -> Modifier
                        .fillMaxWidth(if (isPillShape) 0.92f else 1f)
                        .eyeOsGlassSurface(
                            shape = barShape,
                            overWallpaper = true,
                            elevated = true
                        )
                    isGlassLook -> Modifier
                        .fillMaxWidth(if (isPillShape) 0.92f else 1f)
                        .clip(barShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            barShape
                        )
                    else -> Modifier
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
                            Triple(0, "Calls", Icons.Default.History),
                            Triple(1, "Contacts", Icons.Default.Person),
                            Triple(2, "Keypad", Icons.Default.Dialpad)
                        )
                        previewTabs.forEach { (idx, label, icon) ->
                            val selected = previewSelectedTab == idx
                            val capColor = when {
                                !selected -> Color.Transparent
                                isGlassLook && isGlassSurface -> palette.activeCapsuleColor
                                isGlassLook -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            }
                            val fgColor = when {
                                selected && isGlassLook && isGlassSurface -> EyeOsColors.ActionBlue
                                selected -> MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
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

@Composable
private fun AppLookOptionCard(
    look: AppLook,
    isSelected: Boolean,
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
    val isGlass = look == AppLook.FROSTED_EYEOS_GLASS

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
                icon = if (isGlass) Icons.Outlined.AutoAwesome else Icons.Outlined.Palette,
                tint = if (isGlass) EyeOsColors.ActionBlue else MaterialTheme.colorScheme.primary,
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

@Composable
private fun <T> EyeOsSegmentedOptionRow(
    options: List<Pair<T, String>>,
    selected: T,
    enabled: Boolean,
    onSelect: (T) -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = selected == value
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = tween(180),
                    label = "eyeOsSegBg"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "eyeOsSegFg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(bgColor)
                        .clickable(enabled = enabled) { onSelect(value) }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
