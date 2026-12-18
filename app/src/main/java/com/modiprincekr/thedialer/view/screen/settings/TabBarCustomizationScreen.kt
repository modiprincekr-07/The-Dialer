package com.modiprincekr.thedialer.view.screen.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoSectionHeader
import com.modiprincekr.thedialer.view.components.RivoSettingsScaffold
import com.modiprincekr.thedialer.view.components.RivoSwitchListItem
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.components.settingsSearchHighlight
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.NavBarStyle
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject

private val NavStyleIndigo = Color(0xFF3F51B5)
private val NavStyleTeal = Color(0xFF009688)

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun TabBarCustomizationScreen(
    navigator: DestinationsNavigator,
    highlightKey: String? = null
) {
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    var highlightedKey by remember { mutableStateOf(highlightKey) }
    val activeLook = LocalAppLook.current

    val selectedStyle = remember(settingsVer) {
        NavBarStyle.fromId(
            prefs.getString(
                PreferenceManager.KEY_NAV_BAR_STYLE,
                PreferenceManager.NAV_BAR_STYLE_EXPRESSIVE_SPLIT
            )
        )
    }
    val navBarGlass = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_NAV_BAR_LIQUID_GLASS, false)
    }
    val iconOnly = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_ICON_ONLY_NAV, false)
    }
    val horizontalScrollNavbar = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_NAV_BAR_HORIZONTAL_SCROLL, false)
    }
    val scrollIndication = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SCROLL_INDICATION, true)
    }
    val slideToOpen = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SLIDE_TO_OPEN, true)
    }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "Tab Bar Customization",
                onBackClick = { navigator.navigateUp() }
            )
        }
    ) { padding ->
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            padding.calculateBottomPadding()
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                RivoAnimatedSection(delayMs = 0L) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RivoSectionHeader(title = "Navigation Bar Style (${activeLook.title})")
                        NavBarStyle.entries.forEach { style ->
                            NavBarStyleOptionCard(
                                style = style,
                                isSelected = selectedStyle == style,
                                isGlassEnabled = navBarGlass,
                                onSelect = {
                                    prefs.setString(PreferenceManager.KEY_NAV_BAR_STYLE, style.id)
                                    if (style == NavBarStyle.EXPRESSIVE_SPLIT) {
                                        prefs.setBoolean(PreferenceManager.KEY_PILL_NAV, true)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            item {
                RivoAnimatedSection(delayMs = 45L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RivoSectionHeader(title = "Surface & Behavior")
                        RivoExpressiveCard {
                            RivoSwitchListItem(
                                headline = "Liquid Glass / Frosted Blur Navbar",
                                supporting = "Apply translucent frosted glass to the navbar on every skin while preserving active accent colors",
                                leadingIcon = Icons.Outlined.BlurOn,
                                iconContainerColor = NavStyleIndigo,
                                checked = navBarGlass,
                                modifier = Modifier.settingsSearchHighlight("nav_bar_liquid_glass", highlightedKey) {
                                    highlightedKey = null
                                },
                                onCheckedChange = {
                                    prefs.setBoolean(PreferenceManager.KEY_NAV_BAR_LIQUID_GLASS, it)
                                }
                            )
                            HorizontalDivider(
                                Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                            RivoSwitchListItem(
                                headline = "Horizontal Scroll Navbar",
                                supporting = "Scroll horizontally past 6 tabs; OFF shows max 6 tabs with swipe-up drawer",
                                leadingIcon = Icons.Outlined.SwapHoriz,
                                iconContainerColor = NavStyleIndigo,
                                checked = horizontalScrollNavbar,
                                modifier = Modifier.settingsSearchHighlight("nav_bar_horizontal_scroll", highlightedKey) {
                                    highlightedKey = null
                                },
                                onCheckedChange = {
                                    prefs.setBoolean(PreferenceManager.KEY_NAV_BAR_HORIZONTAL_SCROLL, it)
                                }
                            )
                            HorizontalDivider(
                                Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                            RivoSwitchListItem(
                                headline = "Icon-Only Bottom Bar",
                                supporting = "Hide text labels for a sleeker floating dock",
                                leadingIcon = Icons.Outlined.ViewStream,
                                iconContainerColor = NavStyleTeal,
                                checked = iconOnly,
                                onCheckedChange = {
                                    prefs.setBoolean(PreferenceManager.KEY_ICON_ONLY_NAV, it)
                                }
                            )
                            HorizontalDivider(
                                Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                            RivoSwitchListItem(
                                headline = "Scroll Indication",
                                supporting = if (horizontalScrollNavbar) {
                                    "Show a floating line indicator below tabs when scrollable"
                                } else {
                                    "Inactive while Horizontal Scroll Navbar is OFF (Swipe-up drawer mode)"
                                },
                                leadingIcon = Icons.Outlined.LinearScale,
                                iconContainerColor = NavStyleIndigo,
                                checked = scrollIndication,
                                enabled = horizontalScrollNavbar,
                                onCheckedChange = {
                                    prefs.setBoolean(PreferenceManager.KEY_SCROLL_INDICATION, it)
                                }
                            )
                            HorizontalDivider(
                                Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                            RivoSwitchListItem(
                                headline = "Slide to Open",
                                supporting = "Drag across the highlighted pill to switch tabs on release",
                                leadingIcon = Icons.Outlined.Swipe,
                                iconContainerColor = NavStyleTeal,
                                checked = slideToOpen,
                                onCheckedChange = {
                                    prefs.setBoolean(PreferenceManager.KEY_SLIDE_TO_OPEN, it)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavBarStyleOptionCard(
    style: NavBarStyle,
    isSelected: Boolean,
    isGlassEnabled: Boolean,
    onSelect: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        animationSpec = tween(220),
        label = "navStyleBorder"
    )
    val cardColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(220),
        label = "navStyleContainer"
    )

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(22.dp),
        color = cardColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 0.75.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NavBarStylePreview(style = style, isGlassEnabled = isGlassEnabled)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = style.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = style.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Icon(
                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun NavBarStylePreview(
    style: NavBarStyle,
    isGlassEnabled: Boolean
) {
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val dockColor = if (isGlassEnabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val dockBorder = if (isGlassEnabled) {
        BorderStroke(0.75.dp, Color.White.copy(alpha = 0.35f))
    } else {
        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.14f),
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = dockColor,
                border = dockBorder,
                shadowElevation = if (isGlassEnabled) 1.dp else 4.dp,
                modifier = Modifier
                    .then(if (style.hasSplitDialpad) Modifier.weight(1f) else Modifier.fillMaxWidth(0.86f))
                    .height(44.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val previewIcons = listOf(
                        Icons.Default.History,
                        Icons.Default.Person,
                        Icons.Default.Chat,
                        Icons.Default.Call
                    )
                    previewIcons.forEachIndexed { idx, icon ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .then(
                                    if (idx == 0) {
                                        Modifier.background(accent.copy(alpha = 0.18f))
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (idx == 0) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (style.hasSplitDialpad) {
                Surface(
                    shape = CircleShape,
                    color = if (isGlassEnabled) accent.copy(alpha = 0.78f) else accent,
                    border = if (isGlassEnabled) BorderStroke(0.75.dp, Color.White.copy(alpha = 0.4f)) else null,
                    shadowElevation = if (isGlassEnabled) 2.dp else 5.dp,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Dialpad,
                            contentDescription = null,
                            tint = onAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
