package com.modiprincekr.thedialer.view.screen.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.UiSoundEvent
import com.modiprincekr.thedialer.controller.util.UiSoundManager
import com.modiprincekr.thedialer.view.components.LocalCardCornerRadius
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoIconBox
import com.modiprincekr.thedialer.view.components.RivoSectionHeader
import com.modiprincekr.thedialer.view.components.RivoSettingsScaffold
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.components.SettingsSearchEntryPoint
import com.modiprincekr.thedialer.view.components.performAppHaptic
import com.modiprincekr.thedialer.view.components.settingsSearchHighlight
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject
import kotlin.math.roundToInt

private val SfxColorTeal   = Color(0xFF009688)
private val SfxColorBlue   = Color(0xFF2196F3)
private val SfxColorPurple = Color(0xFF9C27B0)
private val SfxColorIndigo = Color(0xFF3F51B5)
private val SfxColorOrange = Color(0xFFFF9800)
private val SfxColorPink   = Color(0xFFE91E63)
private val SfxColorGreen  = Color(0xFF4CAF50)
private val SfxColorCyan   = Color(0xFF00BCD4)

private data class UiSoundCueSpec(
    val key: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val iconColor: Color,
    val event: UiSoundEvent,
    val prefKey: String
)

private val uiSoundCues = listOf(
    UiSoundCueSpec(
        key = "ui_sfx_click_tap",
        title = "Click & tap",
        description = "Subtle click on buttons, cards, dialpad tiles, and interactive rows",
        icon = Icons.Outlined.TouchApp,
        iconColor = SfxColorBlue,
        event = UiSoundEvent.CLICK_TAP,
        prefKey = PreferenceManager.KEY_UI_SOUND_CLICK_TAP
    ),
    UiSoundCueSpec(
        key = "ui_sfx_tab_pill_switch",
        title = "Tabs, pills & switches",
        description = "Crisp detent tick when switching tabs, filter chips, or toggles",
        icon = Icons.Outlined.Tune,
        iconColor = SfxColorIndigo,
        event = UiSoundEvent.TAB_PILL_SWITCH,
        prefKey = PreferenceManager.KEY_UI_SOUND_TAB_PILL_SWITCH
    ),
    UiSoundCueSpec(
        key = "ui_sfx_carousel_swipe",
        title = "Swipes & carousels",
        description = "Soft whoosh on horizontal tab swipes, carousels, and call/SMS row swipes",
        icon = Icons.Outlined.Swipe,
        iconColor = SfxColorCyan,
        event = UiSoundEvent.CAROUSEL_SWIPE,
        prefKey = PreferenceManager.KEY_UI_SOUND_CAROUSEL_SWIPE
    ),
    UiSoundCueSpec(
        key = "ui_sfx_pull_refresh",
        title = "Pull to refresh",
        description = "Splash pop when refreshing lists",
        icon = Icons.Outlined.Refresh,
        iconColor = SfxColorTeal,
        event = UiSoundEvent.PULL_TO_REFRESH,
        prefKey = PreferenceManager.KEY_UI_SOUND_PULL_TO_REFRESH
    ),
    UiSoundCueSpec(
        key = "ui_sfx_search_focus",
        title = "Search activation",
        description = "Soft chime when focusing the search bar",
        icon = Icons.Outlined.Search,
        iconColor = SfxColorPurple,
        event = UiSoundEvent.SEARCH_FOCUS,
        prefKey = PreferenceManager.KEY_UI_SOUND_SEARCH_FOCUS
    ),
    UiSoundCueSpec(
        key = "ui_sfx_sheet_dialog_pop",
        title = "Sheets & dialogs",
        description = "Soft pop when bottom sheets, quick-cards, or modals appear",
        icon = Icons.Outlined.Layers,
        iconColor = SfxColorOrange,
        event = UiSoundEvent.SHEET_DIALOG_POP,
        prefKey = PreferenceManager.KEY_UI_SOUND_SHEET_DIALOG_POP
    ),
    UiSoundCueSpec(
        key = "ui_sfx_favorite_star",
        title = "Favourite star",
        description = "Warm chime when starring or favouriting a contact",
        icon = Icons.Outlined.StarOutline,
        iconColor = SfxColorPink,
        event = UiSoundEvent.FAVORITE_STAR,
        prefKey = PreferenceManager.KEY_UI_SOUND_FAVORITE_STAR
    ),
    UiSoundCueSpec(
        key = "ui_sfx_action_feedback",
        title = "Action confirmation",
        description = "Confirmation tone on copy, saving a contact or note, or recording toggle",
        icon = Icons.Outlined.CheckCircle,
        iconColor = SfxColorGreen,
        event = UiSoundEvent.ACTION_FEEDBACK,
        prefKey = PreferenceManager.KEY_UI_SOUND_ACTION_FEEDBACK
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun UiSoundsScreen(navigator: DestinationsNavigator, highlightKey: String? = null) {
    val prefs = koinInject<PreferenceManager>()
    val context = LocalContext.current
    val settingsVer by prefs.settingsChanged.collectAsState()

    var highlightedKey by remember { mutableStateOf(highlightKey) }

    var soundEffectsEnabled by remember(settingsVer) {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_UI_SOUND_ENABLED, true))
    }
    var respectSilentAndDnd by remember(settingsVer) {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_UI_SOUND_RESPECT_SILENT_DND, true))
    }
    var soundVolume by remember(settingsVer) {
        mutableFloatStateOf(
            prefs.getFloat(
                PreferenceManager.KEY_UI_SOUND_VOLUME,
                PreferenceManager.DEFAULT_UI_SOUND_VOLUME
            ).coerceIn(0f, 1f)
        )
    }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "UI Sound Effects",
                onBackClick = { navigator.navigateUp() }
            )
        }
    ) { padding ->
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            padding.calculateBottomPadding()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SettingsSearchEntryPoint(navigator = navigator)

            // ── Sound Effects Card (Master, Silent/DND Guard, Volume) ─────────
            RivoAnimatedSection(delayMs = 0L) {
                Column {
                    RivoSectionHeader("Sound Effects")
                    RivoExpressiveCard {
                        UiSoundMasterSwitchRow(
                            headline = "Sound effects",
                            supporting = "Subtle Orion-style audio cues across The Dialer",
                            leadingIcon = Icons.Outlined.MusicNote,
                            iconContainerColor = SfxColorTeal,
                            checked = soundEffectsEnabled,
                            modifier = Modifier.settingsSearchHighlight("ui_sound_master", highlightedKey) {
                                highlightedKey = null
                            },
                            onCheckedChange = { next ->
                                soundEffectsEnabled = next
                                prefs.setBoolean(PreferenceManager.KEY_UI_SOUND_ENABLED, next)
                                if (next) {
                                    UiSoundManager.play(context, UiSoundEvent.ACTION_FEEDBACK, preview = true)
                                }
                            }
                        )

                        HorizontalDivider(
                            Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        UiSoundMasterSwitchRow(
                            headline = "Mute in Silent and Do Not Disturb",
                            supporting = "Stay quiet while the phone is on silent, vibrate, or Do Not Disturb",
                            leadingIcon = Icons.Outlined.NotificationsOff,
                            iconContainerColor = SfxColorBlue,
                            checked = respectSilentAndDnd,
                            enabled = soundEffectsEnabled,
                            modifier = Modifier.settingsSearchHighlight("ui_sound_silent_dnd", highlightedKey) {
                                highlightedKey = null
                            },
                            onCheckedChange = { next ->
                                respectSilentAndDnd = next
                                prefs.setBoolean(PreferenceManager.KEY_UI_SOUND_RESPECT_SILENT_DND, next)
                            }
                        )

                        HorizontalDivider(
                            Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsSearchHighlight("ui_sound_volume", highlightedKey) {
                                    highlightedKey = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .alpha(if (soundEffectsEnabled) 1f else 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RivoIconBox(
                                    icon = Icons.Outlined.VolumeUp,
                                    iconContainerColor = SfxColorPurple
                                )
                                Spacer(Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Volume",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Adjust sound effect loudness independently",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${(soundVolume.coerceIn(0f, 1f) * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Slider(
                                value = soundVolume.coerceIn(0f, 1f),
                                onValueChange = { raw ->
                                    val step = (raw * 20f).roundToInt() / 20f
                                    if (step != soundVolume) {
                                        soundVolume = step
                                        prefs.setFloat(PreferenceManager.KEY_UI_SOUND_VOLUME, step)
                                        UiSoundManager.play(
                                            context = context,
                                            event = UiSoundEvent.VOLUME_TICK,
                                            preview = true,
                                            volumeOverride = step
                                        )
                                    }
                                },
                                onValueChangeFinished = {
                                    UiSoundManager.play(
                                        context = context,
                                        event = UiSoundEvent.VOLUME_TICK,
                                        preview = true,
                                        volumeOverride = soundVolume
                                    )
                                },
                                valueRange = 0f..1f,
                                steps = 19,
                                enabled = soundEffectsEnabled,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Muted",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Loud",
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // ── Actions & Events Card (All 8 Sound Channels) ──────────────────
            RivoAnimatedSection(delayMs = 80L) {
                Column {
                    RivoSectionHeader("Actions & Events")
                    RivoExpressiveCard {
                        uiSoundCues.forEachIndexed { idx, cue ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }
                            val checked = remember(settingsVer, cue.prefKey) {
                                prefs.getBoolean(cue.prefKey, true)
                            }
                            UiSoundCueRow(
                                cue = cue,
                                checked = checked,
                                masterEnabled = soundEffectsEnabled,
                                modifier = Modifier.settingsSearchHighlight(cue.key, highlightedKey) {
                                    highlightedKey = null
                                },
                                onToggleAndPreview = { next ->
                                    prefs.setBoolean(cue.prefKey, next)
                                    UiSoundManager.play(context, cue.event, preview = true)
                                },
                                onPreviewOnly = {
                                    UiSoundManager.play(context, cue.event, preview = true)
                                }
                            )
                        }
                    }
                }
            }

            // ── Active Call Safety Info ───────────────────────────────────────
            RivoAnimatedSection(delayMs = 140L) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhoneInTalk,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Tap any row or toggle to hear a live preview. UI sound effects automatically pause during active voice and VoIP calls.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
private fun UiSoundMasterSwitchRow(
    headline: String,
    supporting: String,
    leadingIcon: ImageVector,
    iconContainerColor: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "SoundMasterSwitchScale"
    )

    val triggerHaptic = {
        if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
            performAppHaptic(
                context,
                prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
            )
        }
    }

    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(settingsVersion, isDark) { prefs.isSaturatedForTheme(isDark) }
    val solidIcons = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
    val solidStyle = remember(settingsVersion, isDark) { prefs.getSolidIconsStyle(isDark) }
    val isSaturatedSolidBrightDark = isDark && isSaturatedActive && solidIcons && (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT)
    val isTrackBright = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.primary.toArgb()) > 0.40

    Surface(
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .then(if (!enabled) Modifier.alpha(0.38f) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    triggerHaptic()
                    onCheckedChange(!checked)
                }
            ),
        shape = RoundedCornerShape((LocalCardCornerRadius.current.value.coerceAtLeast(0f) * (16f / 28f)).dp),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RivoIconBox(icon = leadingIcon, iconContainerColor = iconContainerColor)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked && enabled,
                onCheckedChange = {
                    triggerHaptic()
                    onCheckedChange(it)
                },
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = if (isSaturatedSolidBrightDark) Color.Black else if (isTrackBright) Color(0xFF1C1B1F) else Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = if (isDark) Color(0xFFB0B0B5) else Color(0xFF6B7280),
                    uncheckedTrackColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E7EB),
                    uncheckedBorderColor = if (isDark) Color(0xFF48484A) else Color(0xFF9CA3AF)
                )
            )
        }
    }
}

@Composable
private fun UiSoundCueRow(
    cue: UiSoundCueSpec,
    checked: Boolean,
    masterEnabled: Boolean,
    onToggleAndPreview: (Boolean) -> Unit,
    onPreviewOnly: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "SoundCueRowScale"
    )

    val triggerHaptic = {
        if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
            performAppHaptic(
                context,
                prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
            )
        }
    }

    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(settingsVersion, isDark) { prefs.isSaturatedForTheme(isDark) }
    val solidIcons = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
    val solidStyle = remember(settingsVersion, isDark) { prefs.getSolidIconsStyle(isDark) }
    val isSaturatedSolidBrightDark = isDark && isSaturatedActive && solidIcons && (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT)
    val isTrackBright = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.primary.toArgb()) > 0.40

    Surface(
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .alpha(if (masterEnabled) 1f else 0.55f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    triggerHaptic()
                    onToggleAndPreview(!checked)
                }
            ),
        shape = RoundedCornerShape((LocalCardCornerRadius.current.value.coerceAtLeast(0f) * (16f / 28f)).dp),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RivoIconBox(
                icon = cue.icon,
                iconContainerColor = cue.iconColor
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cue.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = cue.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            FilledTonalIconButton(
                onClick = {
                    triggerHaptic()
                    onPreviewOnly()
                },
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PlayArrow,
                    contentDescription = "Preview ${cue.title}",
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Switch(
                checked = checked && masterEnabled,
                onCheckedChange = { next ->
                    triggerHaptic()
                    onToggleAndPreview(next)
                },
                enabled = masterEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = if (isSaturatedSolidBrightDark) Color.Black else if (isTrackBright) Color(0xFF1C1B1F) else Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = if (isDark) Color(0xFFB0B0B5) else Color(0xFF6B7280),
                    uncheckedTrackColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E7EB),
                    uncheckedBorderColor = if (isDark) Color(0xFF48484A) else Color(0xFF9CA3AF)
                )
            )
        }
    }
}
