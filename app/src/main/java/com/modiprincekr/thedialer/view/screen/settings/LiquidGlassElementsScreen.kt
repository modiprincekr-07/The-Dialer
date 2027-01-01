package com.modiprincekr.thedialer.view.screen.settings

import android.os.Build
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.modiprincekr.thedialer.controller.util.BlurElementConfig
import com.modiprincekr.thedialer.controller.util.LiquidGlassElementConfig
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.liquidglass.Glass3dConfig
import com.modiprincekr.thedialer.liquidglass.Glass3dTextureCache
import com.modiprincekr.thedialer.liquidglass.Glass3dTextureStyle
import com.modiprincekr.thedialer.liquidglass.backdrops.layerBackdrop
import com.modiprincekr.thedialer.liquidglass.backdrops.rememberLayerBackdrop
import com.modiprincekr.thedialer.liquidglass.drawBackdrop
import com.modiprincekr.thedialer.liquidglass.effects.*
import com.modiprincekr.thedialer.liquidglass.glass3dBackdrop
import com.modiprincekr.thedialer.liquidglass.glass3dSurface
import com.modiprincekr.thedialer.liquidglass.highlight.Highlight
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoSwitchListItem
import com.modiprincekr.thedialer.view.components.performAppHaptic
import com.modiprincekr.thedialer.view.components.rivoHeadingColor
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import java.util.Locale
import kotlin.math.roundToInt
import org.koin.compose.koinInject

private data class EffectElement(
    val key: String,
    val headline: String,
    val supporting: String,
    val icon: ImageVector,
    val iconColor: Color
)

private val LG_ELEMENTS = listOf(
    EffectElement(
        key = PreferenceManager.KEY_LG_BOTTOM_NAV,
        headline = "Bottom Navigation Bar",
        supporting = "Apply liquid glass to the pill-style bottom navigation bar",
        icon = Icons.Outlined.ViewStream,
        iconColor = Color(0xFF00BCD4)
    ),
    EffectElement(
        key = PreferenceManager.KEY_LG_DROPDOWN_MENU,
        headline = "Dropdown Menu",
        supporting = "Apply liquid glass to context and overflow dropdown menus",
        icon = Icons.Outlined.MoreVert,
        iconColor = Color(0xFF9C27B0)
    ),
    EffectElement(
        key = PreferenceManager.KEY_LG_DIALPAD_CALL_BUTTON,
        headline = "Dialpad Number Button",
        supporting = "Apply liquid glass to the number buttons on the dialpad",
        icon = Icons.Outlined.Dialpad,
        iconColor = Color(0xFF4CAF50)
    ),
    EffectElement(
        key = PreferenceManager.KEY_LG_CONTACTS_FAB,
        headline = "Contacts Add Button",
        supporting = "Apply liquid glass to the add contact floating action button",
        icon = Icons.Outlined.PersonAdd,
        iconColor = Color(0xFF2196F3)
    ),
    EffectElement(
        key = PreferenceManager.KEY_LG_RECENTS_FAB,
        headline = "Recents Dialpad Button",
        supporting = "Apply liquid glass to the dialpad button on recents screen",
        icon = Icons.Outlined.History,
        iconColor = Color(0xFFFF9800)
    ),
)

private val BLUR_ELEMENTS = listOf(
    EffectElement(
        key = PreferenceManager.KEY_BLUR_BOTTOM_NAV,
        headline = "Bottom Navigation Bar",
        supporting = "Apply blur to the pill-style bottom navigation bar",
        icon = Icons.Outlined.ViewStream,
        iconColor = Color(0xFF00BCD4)
    ),
    EffectElement(
        key = PreferenceManager.KEY_BLUR_DROPDOWN_MENU,
        headline = "Dropdown Menu",
        supporting = "Apply blur to context and overflow dropdown menus",
        icon = Icons.Outlined.MoreVert,
        iconColor = Color(0xFF9C27B0)
    ),
    EffectElement(
        key = PreferenceManager.KEY_BLUR_DIALPAD_CALL_BUTTON,
        headline = "Dialpad Number Button",
        supporting = "Apply blur to the number buttons on the dialpad",
        icon = Icons.Outlined.Dialpad,
        iconColor = Color(0xFF4CAF50)
    ),
    EffectElement(
        key = PreferenceManager.KEY_BLUR_CONTACTS_FAB,
        headline = "Contacts Add Button",
        supporting = "Apply blur to the add contact floating action button",
        icon = Icons.Outlined.PersonAdd,
        iconColor = Color(0xFF2196F3)
    ),
    EffectElement(
        key = PreferenceManager.KEY_BLUR_RECENTS_FAB,
        headline = "Recents Dialpad Button",
        supporting = "Apply blur to the dialpad button on recents screen",
        icon = Icons.Outlined.History,
        iconColor = Color(0xFFFF9800)
    ),
)

private val LG_SETTINGS_ELEMENT = EffectElement(
    key = PreferenceManager.KEY_LG_SETTINGS_TOP_BAR,
    headline = "Top Heading Pill",
    supporting = "Apply liquid glass to the top heading pill in Settings instead of solid",
    icon = Icons.Outlined.Tune,
    iconColor = Color(0xFF607D8B)
)

private val BLUR_SETTINGS_ELEMENT = EffectElement(
    key = PreferenceManager.KEY_BLUR_SETTINGS_TOP_BAR,
    headline = "Top Heading Pill",
    supporting = "Apply blur to the top heading pill in Settings instead of solid",
    icon = Icons.Outlined.Tune,
    iconColor = Color(0xFF607D8B)
)

private val ALL_LG_PREVIEW_ELEMENT = EffectElement(
    key = "all_lg_elements",
    headline = "All Elements",
    supporting = "",
    icon = Icons.Outlined.Lens,
    iconColor = Color(0xFF00BCD4)
)

private val ALL_BLUR_PREVIEW_ELEMENT = EffectElement(
    key = "all_blur_elements",
    headline = "All Elements",
    supporting = "",
    icon = Icons.Outlined.BlurOn,
    iconColor = Color(0xFF5C6BC0)
)

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun LiquidGlassElementsScreen(
    navigator: DestinationsNavigator,
    initialTab: Int = 0
) {
    val prefs = koinInject<PreferenceManager>()
    val context = LocalContext.current
    val settingsVer by prefs.settingsChanged.collectAsState()

    var selectedTab by remember { mutableIntStateOf(initialTab) }

    var isLgMainEnabled by remember(settingsVer) {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_LIQUID_GLASS, false))
    }
    var isBlurMainEnabled by remember(settingsVer) {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_BLUR_EFFECTS, false))
    }

    val lgStates = remember(settingsVer) {
        LG_ELEMENTS.associate { el ->
            el.key to mutableStateOf(prefs.getBoolean(el.key, true))
        } + (LG_SETTINGS_ELEMENT.key to mutableStateOf(prefs.getBoolean(LG_SETTINGS_ELEMENT.key, false)))
    }
    val blurStates = remember(settingsVer) {
        BLUR_ELEMENTS.associate { el ->
            el.key to mutableStateOf(prefs.getBoolean(el.key, true))
        } + (BLUR_SETTINGS_ELEMENT.key to mutableStateOf(prefs.getBoolean(BLUR_SETTINGS_ELEMENT.key, false)))
    }

    var configuringLgElement by remember { mutableStateOf<EffectElement?>(null) }
    var configuringBlurElement by remember { mutableStateOf<EffectElement?>(null) }
    var configuringAllLg by remember { mutableStateOf(false) }
    var configuringAllBlur by remember { mutableStateOf(false) }

    var glass3dConfig by remember(settingsVer) {
        mutableStateOf(prefs.getGlass3dConfig())
    }
    var backdropExpanded by remember { mutableStateOf(true) }
    var colorExpanded by remember { mutableStateOf(true) }
    var textureExpanded by remember { mutableStateOf(true) }

    fun updateGlass3d(transform: (Glass3dConfig) -> Glass3dConfig) {
        val updated = transform(glass3dConfig)
        glass3dConfig = updated
        prefs.setGlass3dConfig(updated)
    }

    com.modiprincekr.thedialer.view.components.RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar(
                title = "Liquid & Blur Effects",
                onBackClick = { navigator.navigateUp() }
            )
        }
    ) { padding ->
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            padding.calculateBottomPadding()
        )
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = padding.calculateTopPadding() + 12.dp, bottom = 12.dp + navBarBottom)
        ) {

            // ── Pill tabs on top ──────────────────────────────────────────────
            item {
                RivoAnimatedSection(delayMs = 0L) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf(
                            "Material You Liquid Glass" to Icons.Outlined.Lens,
                            "Blur Effects" to Icons.Outlined.BlurOn
                        )
                        tabs.forEachIndexed { index, (label, icon) ->
                            val isSelected = selectedTab == index
                            val bgAnim by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "pillTabBg_$index"
                            )
                            val fgAnim by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "pillTabFg_$index"
                            )
                            Surface(
                                shape = RoundedCornerShape(percent = 50),
                                color = bgAnim,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(percent = 50))
                                    .clickable {
                                        if (selectedTab != index) {
                                            performAppHaptic(
                                                context,
                                                prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                                prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                            )
                                            selectedTab = index
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(icon, contentDescription = null, tint = fgAnim, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = fgAnim,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                // ── Liquid Glass Tab ──────────────────────────────────────────
                item(key = "lg_master") {
                    RivoAnimatedSection(delayMs = 20L) {
                        RivoExpressiveCard {
                            RivoSwitchListItem(
                                headline = "Material Liquid You Glass",
                                supporting = "Apply a liquid glass refraction effect across selected UI elements",
                                leadingIcon = Icons.Outlined.Lens,
                                iconContainerColor = Color(0xFF00BCD4),
                                checked = isLgMainEnabled,
                                onCheckedChange = { newValue ->
                                    isLgMainEnabled = newValue
                                    prefs.setBoolean(PreferenceManager.KEY_LIQUID_GLASS, newValue)
                                    if (newValue) {
                                        (LG_ELEMENTS + LG_SETTINGS_ELEMENT).forEach { el ->
                                            lgStates[el.key]!!.value = true
                                            prefs.setBoolean(el.key, true)
                                        }
                                    }
                                },
                                onArrowClick = {
                                    configuringAllLg = true
                                }
                            )
                        }
                    }
                }

                item(key = "lg_glass3d_generator") {
                    Glass3dGeneratorSection(
                        config = glass3dConfig,
                        backdropExpanded = backdropExpanded,
                        onToggleBackdropExpanded = { backdropExpanded = !backdropExpanded },
                        colorExpanded = colorExpanded,
                        onToggleColorExpanded = { colorExpanded = !colorExpanded },
                        textureExpanded = textureExpanded,
                        onToggleTextureExpanded = { textureExpanded = !textureExpanded },
                        onUpdateConfig = ::updateGlass3d,
                        onResetConfig = {
                            prefs.resetGlass3dConfig()
                            glass3dConfig = Glass3dConfig()
                        }
                    )
                }

                val lgCategories = listOf(
                    "Navigation & Menus" to LG_ELEMENTS.take(2),
                    "Dialpad & Screens" to LG_ELEMENTS.drop(2),
                    "Settings" to listOf(LG_SETTINGS_ELEMENT)
                )
                lgCategories.forEachIndexed { catIndex, (heading, elements) ->
                    item(key = "lg_header_$catIndex") {
                        RivoAnimatedSection(delayMs = 30L + catIndex * 15L) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.labelLarge,
                                color = rivoHeadingColor(),
                                modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 2.dp)
                            )
                        }
                    }

                    item(key = "lg_card_$catIndex") {
                        RivoAnimatedSection(delayMs = 40L + catIndex * 15L) {
                            RivoExpressiveCard {
                                elements.forEachIndexed { index, element ->
                                    val checked by lgStates[element.key]!!
                                    RivoSwitchListItem(
                                        headline = element.headline,
                                        supporting = element.supporting,
                                        leadingIcon = element.icon,
                                        iconContainerColor = element.iconColor,
                                        checked = checked,
                                        enabled = isLgMainEnabled,
                                        onCheckedChange = { newValue ->
                                            lgStates[element.key]!!.value = newValue
                                            prefs.setBoolean(element.key, newValue)
                                        },
                                        onArrowClick = {
                                            configuringLgElement = element
                                        }
                                    )
                                    if (index < elements.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isLgMainEnabled) 0.5f else 0.2f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // ── Blur Effects Tab ──────────────────────────────────────────
                item(key = "blur_master") {
                    RivoAnimatedSection(delayMs = 20L) {
                        RivoExpressiveCard {
                            RivoSwitchListItem(
                                headline = "Material Blur Effects",
                                supporting = "Apply frosted glass blur across selected UI elements",
                                leadingIcon = Icons.Outlined.BlurOn,
                                iconContainerColor = Color(0xFF5C6BC0),
                                checked = isBlurMainEnabled,
                                onCheckedChange = { newValue ->
                                    isBlurMainEnabled = newValue
                                    prefs.setBoolean(PreferenceManager.KEY_BLUR_EFFECTS, newValue)
                                    if (newValue) {
                                        (BLUR_ELEMENTS + BLUR_SETTINGS_ELEMENT).forEach { el ->
                                            blurStates[el.key]!!.value = true
                                            prefs.setBoolean(el.key, true)
                                        }
                                    }
                                },
                                onArrowClick = {
                                    configuringAllBlur = true
                                }
                            )
                        }
                    }
                }

                item(key = "blur_glass3d_generator") {
                    Glass3dGeneratorSection(
                        config = glass3dConfig,
                        backdropExpanded = backdropExpanded,
                        onToggleBackdropExpanded = { backdropExpanded = !backdropExpanded },
                        colorExpanded = colorExpanded,
                        onToggleColorExpanded = { colorExpanded = !colorExpanded },
                        textureExpanded = textureExpanded,
                        onToggleTextureExpanded = { textureExpanded = !textureExpanded },
                        onUpdateConfig = ::updateGlass3d,
                        onResetConfig = {
                            prefs.resetGlass3dConfig()
                            glass3dConfig = Glass3dConfig()
                        }
                    )
                }

                val blurCategories = listOf(
                    "Navigation & Menus" to BLUR_ELEMENTS.take(2),
                    "Dialpad & Screens" to BLUR_ELEMENTS.drop(2),
                    "Settings" to listOf(BLUR_SETTINGS_ELEMENT)
                )
                blurCategories.forEachIndexed { catIndex, (heading, elements) ->
                    item(key = "blur_header_$catIndex") {
                        RivoAnimatedSection(delayMs = 30L + catIndex * 15L) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.labelLarge,
                                color = rivoHeadingColor(),
                                modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 2.dp)
                            )
                        }
                    }

                    item(key = "blur_card_$catIndex") {
                        RivoAnimatedSection(delayMs = 40L + catIndex * 15L) {
                            RivoExpressiveCard {
                                elements.forEachIndexed { index, element ->
                                    val checked by blurStates[element.key]!!
                                    RivoSwitchListItem(
                                        headline = element.headline,
                                        supporting = element.supporting,
                                        leadingIcon = element.icon,
                                        iconContainerColor = element.iconColor,
                                        checked = checked,
                                        enabled = isBlurMainEnabled,
                                        onCheckedChange = { newValue ->
                                            blurStates[element.key]!!.value = newValue
                                            prefs.setBoolean(element.key, newValue)
                                        },
                                        onArrowClick = {
                                            configuringBlurElement = element
                                        }
                                    )
                                    if (index < elements.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isBlurMainEnabled) 0.5f else 0.2f)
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

    if (configuringLgElement != null) {
        LiquidGlassConfigDialog(
            element = configuringLgElement!!,
            prefs = prefs,
            onDismiss = { configuringLgElement = null }
        )
    }

    if (configuringAllLg) {
        LiquidGlassConfigDialog(
            element = ALL_LG_PREVIEW_ELEMENT,
            targetKeys = (LG_ELEMENTS + LG_SETTINGS_ELEMENT).map { it.key },
            dialogTitle = "All Liquid Glass Effects",
            prefs = prefs,
            onDismiss = { configuringAllLg = false }
        )
    }

    if (configuringBlurElement != null) {
        BlurConfigDialog(
            element = configuringBlurElement!!,
            prefs = prefs,
            onDismiss = { configuringBlurElement = null }
        )
    }

    if (configuringAllBlur) {
        BlurConfigDialog(
            element = ALL_BLUR_PREVIEW_ELEMENT,
            targetKeys = (BLUR_ELEMENTS + BLUR_SETTINGS_ELEMENT).map { it.key },
            dialogTitle = "All Blur Effects",
            prefs = prefs,
            onDismiss = { configuringAllBlur = false }
        )
    }
}

@Composable
private fun Glass3dGeneratorSection(
    config: Glass3dConfig,
    backdropExpanded: Boolean,
    onToggleBackdropExpanded: () -> Unit,
    colorExpanded: Boolean,
    onToggleColorExpanded: () -> Unit,
    textureExpanded: Boolean,
    onToggleTextureExpanded: () -> Unit,
    onUpdateConfig: ((Glass3dConfig) -> Glass3dConfig) -> Unit,
    onResetConfig: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RivoAnimatedSection(delayMs = 24L) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 6.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Glass 3D Engine",
                    style = MaterialTheme.typography.labelLarge,
                    color = rivoHeadingColor()
                )
                TextButton(
                    onClick = onResetConfig,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text(
                        text = "Reset defaults",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // Live 4-layer Glass3d Preview Card (no Dark/Video/Light environment buttons)
        RivoAnimatedSection(delayMs = 26L) {
            Glass3dLivePreviewCard(config = config)
        }

        // 1. Collapsible Backdrop Filter Section
        RivoAnimatedSection(delayMs = 28L) {
            CollapsibleGlass3dCard(
                title = "Backdrop Filter",
                subtitle = if (config.backdropFilterEnabled) {
                    "blur ${config.blurRadius.roundToInt()} • brightness ${String.format(Locale.US, "%.2f", config.brightness)} • saturate ${String.format(Locale.US, "%.2f", config.saturation)}"
                } else {
                    "Disabled"
                },
                icon = Icons.Outlined.BlurOn,
                iconContainerColor = Color(0xFF5C6BC0),
                checked = config.backdropFilterEnabled,
                onCheckedChange = { enabled ->
                    onUpdateConfig { it.copy(backdropFilterEnabled = enabled) }
                },
                expanded = backdropExpanded,
                onToggleExpand = onToggleBackdropExpanded
            ) {
                val filterActive = config.backdropFilterEnabled
                // Blur checkbox + slider (default 32)
                Glass3dCheckboxSliderRow(
                    label = "Blur",
                    valueText = "${config.blurRadius.roundToInt()} px",
                    checked = config.blurEnabled,
                    enabled = filterActive,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(blurEnabled = v) } },
                    value = config.blurRadius,
                    valueRange = 0f..64f,
                    onValueChange = { v -> onUpdateConfig { it.copy(blurRadius = v) } }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                // Brightness checkbox + slider (default 0.85)
                Glass3dCheckboxSliderRow(
                    label = "Brightness",
                    valueText = String.format(Locale.US, "%.2f", config.brightness),
                    checked = config.brightnessEnabled,
                    enabled = filterActive,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(brightnessEnabled = v) } },
                    value = config.brightness,
                    valueRange = 0f..2f,
                    onValueChange = { v -> onUpdateConfig { it.copy(brightness = v) } }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                // Saturation checkbox + slider (default 2.5)
                Glass3dCheckboxSliderRow(
                    label = "Saturation",
                    valueText = String.format(Locale.US, "%.2f", config.saturation),
                    checked = config.saturationEnabled,
                    enabled = filterActive,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(saturationEnabled = v) } },
                    value = config.saturation,
                    valueRange = 0f..4f,
                    onValueChange = { v -> onUpdateConfig { it.copy(saturation = v) } }
                )
            }
        }

        // 2. Collapsible Color Section
        RivoAnimatedSection(delayMs = 30L) {
            CollapsibleGlass3dCard(
                title = "Color",
                subtitle = if (config.colorEnabled) config.formatHslString() else "Disabled",
                icon = Icons.Outlined.Palette,
                iconContainerColor = Color(0xFF00BCD4),
                checked = config.colorEnabled,
                onCheckedChange = { enabled ->
                    onUpdateConfig { it.copy(colorEnabled = enabled) }
                },
                expanded = colorExpanded,
                onToggleExpand = onToggleColorExpanded
            ) {
                val colorActive = config.colorEnabled
                val previewTint = config.resolveTintColor()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Live preview swatch displaying hsl(H S% L% / A)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF1F2937), Color(0xFF94A3B8))
                                    )
                                )
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    RoundedCornerShape(10.dp)
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(if (colorActive) previewTint else Color.Transparent)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "HSL Tint Preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = config.formatHslString(),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (colorActive) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // A (Alpha 0..1)
                    Glass3dLabeledSlider(
                        label = "A",
                        valueText = String.format(Locale.US, "%.2f", config.colorAlpha),
                        enabled = colorActive,
                        value = config.colorAlpha,
                        valueRange = 0f..1f,
                        onValueChange = { v -> onUpdateConfig { it.copy(colorAlpha = v) } }
                    )

                    // H (Hue 0..360) rainbow gradient slider
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "H",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (colorActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                            )
                            Text(
                                text = "${config.colorHue.roundToInt()}°",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (colorActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        HueRainbowSlider(
                            hue = config.colorHue,
                            enabled = colorActive,
                            onHueChange = { h -> onUpdateConfig { it.copy(colorHue = h) } }
                        )
                    }

                    // S (Saturation 0..1)
                    Glass3dLabeledSlider(
                        label = "S",
                        valueText = "${(config.colorSaturation * 100f).roundToInt()}%",
                        enabled = colorActive,
                        value = config.colorSaturation,
                        valueRange = 0f..1f,
                        onValueChange = { v -> onUpdateConfig { it.copy(colorSaturation = v) } }
                    )

                    // L (Lightness 0..1)
                    Glass3dLabeledSlider(
                        label = "L",
                        valueText = "${(config.colorLightness * 100f).roundToInt()}%",
                        enabled = colorActive,
                        value = config.colorLightness,
                        valueRange = 0f..1f,
                        onValueChange = { v -> onUpdateConfig { it.copy(colorLightness = v) } }
                    )
                }
            }
        }

        // 3. Collapsible Texture Section
        RivoAnimatedSection(delayMs = 32L) {
            CollapsibleGlass3dCard(
                title = "Texture",
                subtitle = if (config.textureEnabled) config.textureStyle.label else "Disabled",
                icon = Icons.Outlined.Grain,
                iconContainerColor = Color(0xFF8E24AA),
                checked = config.textureEnabled,
                onCheckedChange = { enabled ->
                    onUpdateConfig { it.copy(textureEnabled = enabled) }
                },
                expanded = textureExpanded,
                onToggleExpand = onToggleTextureExpanded
            ) {
                val textureActive = config.textureEnabled
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Glass3dTextureStyle.entries.forEachIndexed { idx, style ->
                        val isSelected = config.textureStyle == style
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = textureActive) {
                                    onUpdateConfig { it.copy(textureStyle = style) }
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { if (textureActive) onUpdateConfig { it.copy(textureStyle = style) } },
                                enabled = textureActive
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF1F2937))
                                    .background(
                                        brush = Glass3dTextureCache.brushFor(style),
                                        alpha = 0.7f
                                    )
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        RoundedCornerShape(8.dp)
                                    )
                            )
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (textureActive) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (idx < Glass3dTextureStyle.entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Glass3dLivePreviewCard(config: Glass3dConfig) {
    val previewBackdrop = rememberLayerBackdrop()
    val isAndroidS = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val pillShape = RoundedCornerShape(22.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(134.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(previewBackdrop)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF2563EB),
                            Color(0xFF0D9488),
                            Color(0xFFF59E0B),
                            Color(0xFFDB2777)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "GLASS 3D • ${config.textureStyle.label.uppercase(Locale.US)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = "The Dialer • 012 345 6789",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = config.formatHslString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(0xFFFDE047)))
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF34D399)))
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF60A5FA)))
                    }
                }
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val glassModifier = if (isAndroidS) {
                Modifier.glass3dBackdrop(
                    backdrop = previewBackdrop,
                    shape = pillShape,
                    config = config,
                    isLiquidGlass = true,
                    showOuterShadow = true
                )
            } else {
                Modifier.glass3dSurface(
                    shape = pillShape,
                    config = config,
                    showOuterShadow = true
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(58.dp)
                    .then(glassModifier),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lens,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Glass 3D Live Preview",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsibleGlass3dCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconContainerColor: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glass3dChevron_$title"
    )
    RivoExpressiveCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconContainerColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconContainerColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(chevronRotation)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
                content()
            }
        }
    }
}

@Composable
private fun Glass3dCheckboxSliderRow(
    label: String,
    valueText: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val active = enabled && checked
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f),
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = enabled) { onCheckedChange(!checked) }
                    .padding(start = 4.dp)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            enabled = active,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun Glass3dLabeledSlider(
    label: String,
    valueText: String,
    enabled: Boolean,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            enabled = enabled,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun HueRainbowSlider(
    hue: Float,
    enabled: Boolean,
    onHueChange: (Float) -> Unit
) {
    val rainbowColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }
    val currentOnHueChange by rememberUpdatedState(onHueChange)
    val thumbColor = remember(hue, enabled) {
        if (enabled) Color.hsl(hue.coerceIn(0f, 360f), 1f, 0.5f)
        else Color.Gray
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val thumbSize = 22.dp
        val thumbPx = with(density) { thumbSize.toPx() }
        val widthPx = with(density) { maxWidth.toPx() }
        val usablePx = (widthPx - thumbPx).coerceAtLeast(1f)
        val fraction = (hue.coerceIn(0f, 360f) / 360f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.horizontalGradient(rainbowColors),
                    alpha = if (enabled) 1f else 0.4f
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    shape = CircleShape
                )
                .pointerInput(enabled, widthPx, thumbPx) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val frac = ((offset.x - thumbPx / 2f) / usablePx).coerceIn(0f, 1f)
                        currentOnHueChange(frac * 360f)
                    }
                }
                .pointerInput(enabled, widthPx, thumbPx) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = ((change.position.x - thumbPx / 2f) / usablePx).coerceIn(0f, 1f)
                        currentOnHueChange(frac * 360f)
                    }
                }
        )

        Box(
            modifier = Modifier
                .offset { IntOffset((fraction * usablePx).roundToInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor)
                .border(2.5.dp, Color.White, CircleShape)
        )
    }
}

@Composable
private fun EffectElementPreview(
    element: EffectElement,
    blurRadius: Float,
    refractionHeight: Float? = null,
    refractionAmount: Float? = null,
    chromaticAberration: Boolean = false,
    depthEffect: Boolean = false,
    saturation: Float,
    brightness: Float = 0f
) {
    val previewBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current.density
    val isAndroidS = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val prefs: PreferenceManager = koinInject()
    val isCircleButtons = remember {
        prefs.getBoolean(PreferenceManager.KEY_DIALPAD_CIRCLE_BUTTONS, false)
    }

    val previewShape = remember(element.key, isCircleButtons) {
        when {
            element.key.contains("call_button") -> if (isCircleButtons) CircleShape else RoundedCornerShape(20.dp)
            element.key.contains("fab") || element.key.contains("dialpad_button") -> CircleShape
            element.key.contains("settings_top_bar") -> RoundedCornerShape(percent = 50)
            element.key.contains("nav") || element.key.contains("action") -> RoundedCornerShape(22.dp)
            else -> RoundedCornerShape(16.dp)
        }
    }

    val previewSizeModifier = remember(element.key, isCircleButtons) {
        when {
            element.key.contains("call_button") -> if (isCircleButtons) Modifier.size(60.dp) else Modifier.size(width = 72.dp, height = 56.dp)
            element.key.contains("fab") || element.key.contains("dialpad_button") -> Modifier.size(56.dp)
            element.key.contains("settings_top_bar") -> Modifier.height(48.dp).fillMaxWidth(0.76f)
            element.key.contains("nav") || element.key.contains("action") -> Modifier.height(44.dp).fillMaxWidth(0.72f)
            else -> Modifier.height(48.dp).fillMaxWidth(0.82f)
        }
    }

    val effectModifier = if (isAndroidS) {
        Modifier.drawBackdrop(
            backdrop = previewBackdrop,
            shape = { previewShape },
            effects = {
                colorControls(brightness = brightness, saturation = saturation)
                if (blurRadius > 0f) blur(blurRadius * density)
                if (refractionHeight != null && refractionAmount != null) {
                    lens(
                        refractionHeight = refractionHeight * density,
                        refractionAmount = refractionAmount * density,
                        chromaticAberration = chromaticAberration,
                        depthEffect = depthEffect
                    )
                }
            },
            highlight = { Highlight.Default }
        )
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        // Background sample layer with rich text and shapes to show off distortion & blur
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(previewBackdrop)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF3F51B5),
                            Color(0xFF009688),
                            Color(0xFFFF9800),
                            Color(0xFFE91E63)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "THE DIALER • 123 456 7890",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = "Sample background text behind ${element.headline.lowercase()}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.95f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Real-time Live Preview",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(0xFFFFEB3B)))
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(0xFFE91E63)))
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF00E676)))
                    }
                }
            }
        }

        // Overlay element placed on top
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = previewShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f),
                tonalElevation = 2.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .then(previewSizeModifier)
                    .then(effectModifier)
            ) {
                if (element.key.contains("call_button")) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = "5",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "JKL",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            fontSize = 9.sp
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            element.icon,
                            contentDescription = null,
                            tint = element.iconColor,
                            modifier = Modifier.size(20.dp)
                        )
                        if (!element.key.contains("fab") && !element.key.contains("dialpad_button")) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = element.headline,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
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

@Composable
private fun LiquidGlassConfigDialog(
    element: EffectElement,
    prefs: PreferenceManager,
    onDismiss: () -> Unit,
    targetKeys: List<String> = listOf(element.key),
    dialogTitle: String = "${element.headline} Glass"
) {
    val seedKey = targetKeys.first()
    val initialConfig = remember(element.key, targetKeys) { prefs.getLiquidGlassConfig(seedKey) }
    var blurRadius by remember(element.key, targetKeys) { mutableFloatStateOf(initialConfig.blurRadiusDp) }
    var refractionHeight by remember(element.key, targetKeys) { mutableFloatStateOf(initialConfig.refractionHeightDp) }
    var refractionAmount by remember(element.key, targetKeys) { mutableFloatStateOf(initialConfig.refractionAmountDp) }
    var saturation by remember(element.key, targetKeys) { mutableFloatStateOf(initialConfig.saturation) }
    var brightness by remember(element.key, targetKeys) { mutableFloatStateOf(initialConfig.brightness) }
    var chromaticAberration by remember(element.key, targetKeys) { mutableStateOf(initialConfig.chromaticAberration) }
    var depthEffect by remember(element.key, targetKeys) { mutableStateOf(initialConfig.depthEffect) }

    fun updateConfigs(transform: (LiquidGlassElementConfig) -> LiquidGlassElementConfig) {
        targetKeys.forEach { key ->
            prefs.setLiquidGlassConfig(key, transform(prefs.getLiquidGlassConfig(key)))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    element.icon,
                    contentDescription = null,
                    tint = element.iconColor,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = dialogTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live visual preview with element on top of background text
                EffectElementPreview(
                    element = element,
                    blurRadius = blurRadius,
                    refractionHeight = refractionHeight,
                    refractionAmount = refractionAmount,
                    chromaticAberration = chromaticAberration,
                    depthEffect = depthEffect,
                    saturation = saturation,
                    brightness = brightness
                )

                // Blur Radius
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Blur Radius", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "${String.format("%.1f", blurRadius)} dp",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = blurRadius,
                        onValueChange = {
                            blurRadius = it
                            updateConfigs { cfg -> cfg.copy(blurRadiusDp = it) }
                        },
                        onValueChangeFinished = { updateConfigs { cfg -> cfg.copy(blurRadiusDp = blurRadius) } },
                        valueRange = 0f..32f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Refraction Height
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Refraction Height", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "${String.format("%.1f", refractionHeight)} dp",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = refractionHeight,
                        onValueChange = {
                            refractionHeight = it
                            updateConfigs { cfg -> cfg.copy(refractionHeightDp = it) }
                        },
                        onValueChangeFinished = { updateConfigs { cfg -> cfg.copy(refractionHeightDp = refractionHeight) } },
                        valueRange = 0f..60f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Refraction Amount
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Refraction Amount", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "${String.format("%.1f", refractionAmount)} dp",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = refractionAmount,
                        onValueChange = {
                            refractionAmount = it
                            updateConfigs { cfg -> cfg.copy(refractionAmountDp = it) }
                        },
                        onValueChangeFinished = { updateConfigs { cfg -> cfg.copy(refractionAmountDp = refractionAmount) } },
                        valueRange = 0f..300f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Saturation
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Color Saturation", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "${String.format("%.2f", saturation)}x",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = saturation,
                        onValueChange = {
                            saturation = it
                            updateConfigs { cfg -> cfg.copy(saturation = it) }
                        },
                        onValueChangeFinished = { updateConfigs { cfg -> cfg.copy(saturation = saturation) } },
                        valueRange = 0.5f..2.5f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Brightness
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Brightness", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            String.format("%.2f", brightness),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = brightness,
                        onValueChange = {
                            brightness = it
                            updateConfigs { cfg -> cfg.copy(brightness = it) }
                        },
                        onValueChangeFinished = { updateConfigs { cfg -> cfg.copy(brightness = brightness) } },
                        valueRange = -0.5f..0.5f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Chromatic Aberration
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Chromatic Aberration", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Color dispersion on refraction edges", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = chromaticAberration,
                        onCheckedChange = {
                            chromaticAberration = it
                            updateConfigs { cfg -> cfg.copy(chromaticAberration = it) }
                        }
                    )
                }

                // Depth Effect
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Depth Effect", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Simulates 3D curved lens refraction", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = depthEffect,
                        onCheckedChange = {
                            depthEffect = it
                            updateConfigs { cfg -> cfg.copy(depthEffect = it) }
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    targetKeys.forEach { prefs.resetLiquidGlassConfig(it) }
                    val def = prefs.getLiquidGlassDefaultConfig(seedKey)
                    blurRadius = def.blurRadiusDp
                    refractionHeight = def.refractionHeightDp
                    refractionAmount = def.refractionAmountDp
                    saturation = def.saturation
                    brightness = def.brightness
                    chromaticAberration = def.chromaticAberration
                    depthEffect = def.depthEffect
                }
            ) {
                Text("Reset")
            }
        }
    )
}

@Composable
private fun BlurConfigDialog(
    element: EffectElement,
    prefs: PreferenceManager,
    onDismiss: () -> Unit,
    targetKeys: List<String> = listOf(element.key),
    dialogTitle: String = "${element.headline} Blur"
) {
    val seedKey = targetKeys.first()
    val initialConfig = remember(element.key, targetKeys) { prefs.getBlurConfig(seedKey) }
    var blurRadius by remember(element.key, targetKeys) { mutableFloatStateOf(initialConfig.blurRadiusDp) }
    var saturation by remember(element.key, targetKeys) { mutableFloatStateOf(initialConfig.saturation) }

    fun updateConfigs(transform: (BlurElementConfig) -> BlurElementConfig) {
        targetKeys.forEach { key ->
            prefs.setBlurConfig(key, transform(prefs.getBlurConfig(key)))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    element.icon,
                    contentDescription = null,
                    tint = element.iconColor,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = dialogTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live visual preview with element on top of background text
                EffectElementPreview(
                    element = element,
                    blurRadius = blurRadius,
                    saturation = saturation
                )

                // Blur Radius
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Blur Radius", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "${String.format("%.1f", blurRadius)} dp",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = blurRadius,
                        onValueChange = {
                            blurRadius = it
                            updateConfigs { cfg -> cfg.copy(blurRadiusDp = it) }
                        },
                        onValueChangeFinished = { updateConfigs { cfg -> cfg.copy(blurRadiusDp = blurRadius) } },
                        valueRange = 0f..60f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Saturation
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Color Saturation", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "${String.format("%.2f", saturation)}x",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = saturation,
                        onValueChange = {
                            saturation = it
                            updateConfigs { cfg -> cfg.copy(saturation = it) }
                        },
                        onValueChangeFinished = { updateConfigs { cfg -> cfg.copy(saturation = saturation) } },
                        valueRange = 0.5f..2.5f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    targetKeys.forEach { prefs.resetBlurConfig(it) }
                    val def = prefs.getBlurDefaultConfig(seedKey)
                    blurRadius = def.blurRadiusDp
                    saturation = def.saturation
                }
            ) {
                Text("Reset")
            }
        }
    )
}
