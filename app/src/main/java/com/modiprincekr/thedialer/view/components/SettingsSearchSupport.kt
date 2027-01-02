package com.modiprincekr.thedialer.view.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.lerp
import com.modiprincekr.thedialer.liquidglass.glass3dSurface
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.EyeOsColors
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.LocalEyeOsLiquidGlass
import com.modiprincekr.thedialer.view.theme.eyeOsGlassSurface
import com.modiprincekr.thedialer.view.theme.eyeOsIsDark
import com.modiprincekr.thedialer.view.theme.oxygenGlass
import com.modiprincekr.thedialer.view.theme.oxygenOsIsDark
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Reviews
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.NetworkCell
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.PhoneCallback
import androidx.compose.material.icons.outlined.PhoneDisabled
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.SwipeVertical
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.modiprincekr.thedialer.APP_VERSION
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.PhonePaused
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhonePaused
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material.icons.outlined.PictureInPicture
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.CallReceived
import androidx.compose.material.icons.outlined.CallMade
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Panorama
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.filled.PhotoSizeSelectLarge
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import com.modiprincekr.thedialer.view.screen.settings.CardDivider
import com.ramcosta.composedestinations.generated.destinations.AboutAppScreenDestination
import com.ramcosta.composedestinations.generated.destinations.BackupSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.LanguageSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.AnswerStyleScreenDestination
import com.ramcosta.composedestinations.generated.destinations.AppLookScreenDestination
import com.ramcosta.composedestinations.generated.destinations.AppSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.AppIconAndNameScreenDestination
import com.ramcosta.composedestinations.generated.destinations.BackgroundsSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.BiometricScreenDestination
import com.ramcosta.composedestinations.generated.destinations.CallInsightsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.CallLogsSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.KadiScreenDestination
import com.ramcosta.composedestinations.generated.destinations.CallerUIScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ContactInfoSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ContactsAppIconScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ContactsAppIconNameScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ContactsSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.CustomFontScreenDestination
import com.ramcosta.composedestinations.generated.destinations.IconShapesScreenDestination
import com.ramcosta.composedestinations.generated.destinations.PfpShapesSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.DialpadSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.DialpadCustomizationScreenDestination
import com.ramcosta.composedestinations.generated.destinations.DialpadButtonShapesScreenDestination
import com.ramcosta.composedestinations.generated.destinations.TextAnimationScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SpeedDialScreenDestination
import com.ramcosta.composedestinations.generated.destinations.UssdCodesScreenDestination
import com.ramcosta.composedestinations.generated.destinations.FavouritesSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.NavigationSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OnboardingGuideScreenDestination
import com.ramcosta.composedestinations.generated.destinations.DefaultMessageAppScreenDestination
import com.ramcosta.composedestinations.generated.destinations.GhostModeScreenDestination
import com.ramcosta.composedestinations.generated.destinations.IncomingCallUIScreenDestination
import com.ramcosta.composedestinations.generated.destinations.InterfaceScreenDestination
import com.ramcosta.composedestinations.generated.destinations.RaiseToAnswerScreenDestination
import com.ramcosta.composedestinations.generated.destinations.RainModeScreenDestination
import com.ramcosta.composedestinations.generated.destinations.RecordingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SimAndCallPlacementScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SoundVibrationScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SwipeActionsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.UpdatesScreenDestination
import com.ramcosta.composedestinations.generated.destinations.VolumeDndScreenDestination
import com.ramcosta.composedestinations.generated.destinations.PcConnectScreenDestination
import com.ramcosta.composedestinations.generated.destinations.PcSyncSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.PhoneAppIconNameScreenDestination
import com.ramcosta.composedestinations.generated.destinations.NotificationsSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsAppIconNameScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsAppIconScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsAppearanceSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsArchiveSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsChatCustomizationScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsSendingReceivingSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.CreateCallCategoryScreenDestination
import com.ramcosta.composedestinations.generated.destinations.CreateSmsCategoryScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.delay
import androidx.compose.runtime.collectAsState
import org.koin.compose.koinInject
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.SearchHistoryManager

/**
 * Applied to a settings row so that tapping a search result can reveal *where* that setting
 * lives (scrolling it into view and flashing it) instead of silently firing its action.
 *
 * Shared across SettingsScreen and every settings sub-screen so a search result that points
 * into a nested screen (e.g. "Auto Redial" inside Call Settings) can be scrolled to and
 * highlighted there too, after navigating with a `highlightKey` nav arg.
 */
/**
 * Lightweight post-update registry mapping updated/new/fixed leaf setting keys
 * to every parent category/screen ancestor key along their navigation path.
 */
object PostUpdateGuidanceRegistry {
    private val leafToAncestors: Map<String, List<String>> = mapOf(
        // Appearance -> Liquid & Blur Effects
        "glass_texture" to listOf("cat_appearance", "appearance", "interface", "blur_effects_elements_link", "liquid_glass_elements_link"),
        "lg_incoming_call_ui" to listOf("cat_appearance", "appearance", "interface", "blur_effects_elements_link", "liquid_glass_elements_link"),
        "lg_ongoing_call_ui" to listOf("cat_appearance", "appearance", "interface", "blur_effects_elements_link", "liquid_glass_elements_link"),
        "blur_incoming_call_ui" to listOf("cat_appearance", "appearance", "interface", "blur_effects_elements_link", "liquid_glass_elements_link"),
        "blur_ongoing_call_ui" to listOf("cat_appearance", "appearance", "interface", "blur_effects_elements_link", "liquid_glass_elements_link"),
        // Appearance -> Text Animation
        "text_anim_enabled" to listOf("cat_appearance", "appearance", "interface", "text_animation_link"),
        "text_anim_cursor_shape" to listOf("cat_appearance", "appearance", "interface", "text_animation_link"),
        // Dialpad -> Dialpad Button Shapes & customization
        "disable_glass_on_grid_dialpad" to listOf("cat_calling", "dialpad_settings_link"),
        "dialpad_button_shapes_animate" to listOf("cat_calling", "dialpad_settings_link", "dialpad_customization", "dialpad_button_shapes"),
        // Calling & SIM / Call Logs & History
        "missed_call_duration" to listOf("cat_calling", "call_logs_settings_link"),
        // Kadi
        "kadi" to listOf("cat_calling"),
        // Call Screens & Floating UI -> Incoming Call / Answer Style
        "incoming_answer_style" to listOf("cat_call_screens", "incoming_call_ui_link"),
        // Call Screens & Floating UI -> Ongoing Call UI -> Action Buttons
        "revo_layout" to listOf("cat_call_screens", "caller_ui_link", "action_buttons"),
        "hangup_width" to listOf("cat_call_screens", "caller_ui_link", "action_buttons"),
        // Backup & Restore
        "offline_contacts_backup" to listOf("cat_connected", "backup_and_restore"),
        // Check For Updates
        "check_for_updates" to listOf("cat_connected"),
        // About The Dialer (Community Telegram button)
        "about_community_telegram" to listOf("cat_connected", "about_app")
    )

    /** Leaves that live directly on the top-level Settings screen and should only clear when their target screen opens. */
    val rootScreenLeaves: Set<String> = setOf("check_for_updates", "kadi")

    val allLeafKeys: Set<String> get() = leafToAncestors.keys

    fun seedForUpdate(prefs: PreferenceManager) {
        prefs.setPostUpdateUnvisitedKeys(allLeafKeys)
    }

    fun isLeafKey(key: String): Boolean = leafToAncestors.containsKey(key)

    fun isLeafUnvisited(unvisited: Set<String>, key: String): Boolean = key in unvisited

    fun isAncestorActive(unvisited: Set<String>, ancestorKey: String): Boolean {
        return unvisited.any { leaf ->
            val path = leafToAncestors[leaf] ?: return@any false
            ancestorKey in path
        }
    }

    fun isKeyGlowing(unvisited: Set<String>, key: String): Boolean =
        isLeafUnvisited(unvisited, key) || isAncestorActive(unvisited, key)

    fun markVisited(prefs: PreferenceManager, key: String) {
        if (isLeafKey(key)) {
            prefs.markPostUpdateKeyVisited(key)
        }
    }

    fun markVisitedAll(prefs: PreferenceManager, keys: Iterable<String>) {
        val current = prefs.getPostUpdateUnvisitedKeys()
        val toRemove = keys.filter { it in current }.toSet()
        if (toRemove.isNotEmpty()) {
            prefs.setPostUpdateUnvisitedKeys(current - toRemove)
        }
    }
}

private fun DrawScope.drawPostUpdateShineGlow(
    cornerRadiusPx: Float,
    shineProgress: Float,
    isDark: Boolean,
    isLeafTarget: Boolean,
    highlightColor: Color,
    tertiaryColor: Color
) {
    if (size.width <= 0f || size.height <= 0f) return
    val pulse = 0.5f + 0.5f * sin(shineProgress * 2f * PI.toFloat())
    val sweepCenter = -0.35f + shineProgress * 1.70f
    val bandHalf = 0.32f
    val x0 = size.width * (sweepCenter - bandHalf)
    val x1 = size.width * (sweepCenter + bandHalf)
    val yEnd = size.height * 0.85f

    // 1. Soft clipped interior shimmer sweep & luminous halo
    val roundPath = Path().apply {
        addRoundRect(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
            )
        )
    }

    val sheenPeak = if (isDark) Color.White else highlightColor
    val sheenAlpha = if (isDark) (0.07f + 0.05f * pulse) else (0.06f + 0.04f * pulse)
    val edgeSoftAlpha = if (isDark) (0.14f + 0.10f * pulse) else (0.11f + 0.08f * pulse)
    val sweepBrush = Brush.linearGradient(
        colors = listOf(
            Color.Transparent,
            highlightColor.copy(alpha = sheenAlpha * 0.65f),
            sheenPeak.copy(alpha = sheenAlpha),
            tertiaryColor.copy(alpha = sheenAlpha * 0.70f),
            Color.Transparent
        ),
        start = Offset(x0, 0f),
        end = Offset(x1, yEnd)
    )

    clipPath(roundPath) {
        drawRect(brush = sweepBrush)
        // Wide soft inner halo (feathered, never a harsh hairline box)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    highlightColor.copy(alpha = edgeSoftAlpha * 0.45f),
                    tertiaryColor.copy(alpha = edgeSoftAlpha * 0.35f),
                    highlightColor.copy(alpha = edgeSoftAlpha * 0.45f)
                ),
                start = Offset(x0 * 0.5f, 0f),
                end = Offset(x1, size.height)
            ),
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
            style = Stroke(width = 7.dp.toPx())
        )
        // Traveling luminous rim shimmer
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    highlightColor.copy(alpha = edgeSoftAlpha * 0.40f),
                    (if (isDark) Color.White else highlightColor).copy(alpha = edgeSoftAlpha * 1.45f),
                    tertiaryColor.copy(alpha = edgeSoftAlpha * 1.10f),
                    highlightColor.copy(alpha = edgeSoftAlpha * 0.35f)
                ),
                start = Offset(x0, 0f),
                end = Offset(x1, yEnd)
            ),
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
            style = Stroke(width = 2.4.dp.toPx())
        )
    }

    // 2. Pulsing indicator dot on the exact updated leaf option
    if (isLeafTarget) {
        val dotCenter = Offset(size.width - 14.dp.toPx(), 14.dp.toPx())
        val haloRadius = (6.0f + 2.6f * pulse).dp.toPx()
        drawCircle(
            color = highlightColor.copy(alpha = if (isDark) (0.28f + 0.18f * pulse) else (0.22f + 0.16f * pulse)),
            radius = haloRadius,
            center = dotCenter
        )
        drawCircle(
            color = highlightColor,
            radius = 3.6.dp.toPx(),
            center = dotCenter
        )
        drawCircle(
            color = Color.White.copy(alpha = if (isDark) 0.70f else 0.55f),
            radius = 1.4.dp.toPx(),
            center = Offset(dotCenter.x - 0.8.dp.toPx(), dotCenter.y - 0.8.dp.toPx())
        )
    }
}

@Composable
fun Modifier.postUpdateCategoryGlow(
    categoryKey: String,
    cornerRadiusDp: Float = 24f
): Modifier {
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val unvisited = remember(settingsVer) { prefs.getPostUpdateUnvisitedKeys() }
    val isGlowing = remember(unvisited, categoryKey) {
        PostUpdateGuidanceRegistry.isKeyGlowing(unvisited, categoryKey)
    }
    if (!isGlowing) return this

    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val transition = rememberInfiniteTransition(label = "postUpdateCategoryShine_$categoryKey")
    val shineShift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shineShift"
    )
    return this.drawWithContent {
        drawContent()
        drawPostUpdateShineGlow(
            cornerRadiusPx = cornerRadiusDp.dp.toPx(),
            shineProgress = shineShift,
            isDark = isDark,
            isLeafTarget = false,
            highlightColor = primary,
            tertiaryColor = tertiary
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.settingsSearchHighlight(
    key: String,
    highlightedKey: String?,
    onConsumed: () -> Unit
): Modifier {
    val requester = remember(key) { BringIntoViewRequester() }
    val isHighlighted = highlightedKey == key
    val flash = remember(key) { Animatable(0f) }
    val highlightColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val unvisited = remember(settingsVer) { prefs.getPostUpdateUnvisitedKeys() }
    val isLeafTarget = remember(unvisited, key) { PostUpdateGuidanceRegistry.isLeafUnvisited(unvisited, key) }
    val isGuidanceActive = remember(unvisited, key) { PostUpdateGuidanceRegistry.isKeyGlowing(unvisited, key) }
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5

    LaunchedEffect(isHighlighted) {
        if (isHighlighted) {
            var attempt = 0
            var succeeded = false
            while (!succeeded && attempt < 6) {
                try {
                    requester.bringIntoView()
                    succeeded = true
                } catch (_: Exception) {
                    delay(if (attempt == 0) 120L else 60L)
                }
                attempt++
            }
            if (isLeafTarget) {
                PostUpdateGuidanceRegistry.markVisited(prefs, key)
            }
            flash.snapTo(1f)
            flash.animateTo(0f, animationSpec = tween(1200))
            onConsumed()
        }
    }

    // Auto-clear leaf dot after user inspects a nested target screen option (never auto-clear root SettingsScreen leaves)
    LaunchedEffect(isLeafTarget, key) {
        if (isLeafTarget && key !in PostUpdateGuidanceRegistry.rootScreenLeaves) {
            delay(2800L)
            PostUpdateGuidanceRegistry.markVisited(prefs, key)
        }
    }

    val shineProgress = if (isGuidanceActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "postUpdateShine_$key")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shine"
        ).value
    } else 0f

    return this
        .bringIntoViewRequester(requester)
        .drawWithContent {
            drawContent()
            if (isGuidanceActive) {
                drawPostUpdateShineGlow(
                    cornerRadiusPx = 18.dp.toPx(),
                    shineProgress = shineProgress,
                    isDark = isDark,
                    isLeafTarget = isLeafTarget,
                    highlightColor = highlightColor,
                    tertiaryColor = tertiaryColor
                )
            }
            if (flash.value > 0f) {
                drawRoundRect(
                    color = highlightColor.copy(alpha = 0.28f * flash.value),
                    cornerRadius = CornerRadius(18.dp.toPx())
                )
            }
        }
}

/**
 * A search result for the cross-page settings search box (see [SettingsSearchEntryPoint]).
 * Unlike the local search on the main Settings screen (which can just flash a row in place),
 * every entry here always navigates somewhere — either into the sub-screen that owns the
 * setting, or back to the main Settings screen with `highlightKey` set, so it works no matter
 * which settings page the search was performed from.
 */
data class GlobalSettingsSearchEntry(
    val title: String,
    val subtitle: String,
    val key: String,
    val icon: ImageVector,
    val iconContainerColor: Color,
    val titleLower: String = title.lowercase(),
    val subtitleLower: String = subtitle.lowercase(),
    val navigateTo: ((DestinationsNavigator) -> Unit)? = null
)

typealias SettingsSearchEntry = GlobalSettingsSearchEntry

private val GsColorPurple  = Color(0xFF9C27B0)
private val GsColorBlue    = Color(0xFF2196F3)
private val GsColorGreen   = Color(0xFF4CAF50)
private val GsColorTeal    = Color(0xFF009688)
private val GsColorIndigo  = Color(0xFF3F51B5)
private val GsColorBluGrey = Color(0xFF607D8B)
private val GsColorAmber   = Color(0xFFFFC107)
private val GsColorOrange  = Color(0xFFFF9800)
private val GsColorBrown   = Color(0xFF795548)
private val GsColorCyan    = Color(0xFF00BCD4)
private val GsColorRed     = Color(0xFFE53935)
private val GsColorPink    = Color(0xFFE91E63)

val globalSettingsSearchEntries: List<GlobalSettingsSearchEntry> by lazy {
    listOf(
        // ── Rows that live directly on the main Settings screen ─────────────────
        GlobalSettingsSearchEntry("Check For Updates", "Current version: v$APP_VERSION", "check_for_updates", Icons.Default.SystemUpdate, GsColorAmber),
        GlobalSettingsSearchEntry("Rate and Review", "Share your feedback about The Dialer", "rate_and_review", Icons.Default.Star, GsColorCyan),
        GlobalSettingsSearchEntry("Check Ratings and Reviews", "See what others are saying about The Dialer", "check_ratings", Icons.Default.Reviews, GsColorGreen),
        GlobalSettingsSearchEntry("More Apps", "Check out other apps from the developer", "more_apps", Icons.Default.Apps, GsColorIndigo),
        GlobalSettingsSearchEntry("Donate", "Support this open source project", "donate", Icons.Default.Favorite, GsColorRed),
        GlobalSettingsSearchEntry("Appearance", "Themes, colors, and layout", "appearance", Icons.Outlined.Palette, GsColorPurple),
        GlobalSettingsSearchEntry("Interface", "Themes, colors, and layout", "interface", Icons.Outlined.Palette, GsColorPurple),
        GlobalSettingsSearchEntry("Tap Haptics", "Vibration on taps across the app", "tap_haptics", Icons.Outlined.Vibration, GsColorPurple),
        GlobalSettingsSearchEntry("Ring Haptic", "Incoming call vibration pattern, beat sync, and intensity", "ring_haptic", Icons.Outlined.RingVolume, GsColorPurple) { it.navigate(com.ramcosta.composedestinations.generated.destinations.RingHapticScreenDestination) },
        GlobalSettingsSearchEntry("Scroll Haptics", "Vibrate on scroll gestures across the app", "scroll_haptics", Icons.Outlined.SwipeVertical, GsColorIndigo),
        GlobalSettingsSearchEntry("Passwords & Security", "App lock, biometrics, PIN, pattern, and password", "passwords_and_security", Icons.Outlined.Security, Color(0xFF6750A4)) { it.navigate(BiometricScreenDestination()) },
        GlobalSettingsSearchEntry("Contacts Hider", "Hide contacts behind a secret code", "contacts_hider", Icons.Outlined.Lock, Color(0xFF5E35B1)),
        GlobalSettingsSearchEntry("Alternate Numbers", "Save numbers in-app without syncing to device contacts", "alternate_numbers", Icons.Outlined.ContactPhone, Color(0xFF00897B)) { it.navigate(com.ramcosta.composedestinations.generated.destinations.AlternateNumbersScreenDestination()) },
        GlobalSettingsSearchEntry("Fake Call", "Schedule fake incoming calls without calling the real person", "fake_call", Icons.Outlined.PhoneCallback, GsColorRed),
        GlobalSettingsSearchEntry("Ghost Mode", "Make incoming calls appear unavailable or unreachable via Shizuku — invisible mode", "ghost_mode", Icons.Outlined.PhoneDisabled, Color(0xFF7B5CFF)) { it.navigate(GhostModeScreenDestination) },
        GlobalSettingsSearchEntry("Call Recording", "Open Call Recorder", "call_recording", Icons.Default.FiberManualRecord, Color(0xFFE53935)),
        GlobalSettingsSearchEntry("Silence Unknown Callers", "Automatically decline calls from unknown numbers", "silence_unknown", Icons.Outlined.PhoneDisabled, GsColorRed),
        GlobalSettingsSearchEntry("Blocked Numbers", "Numbers you've blocked from calling you", "blocked_numbers", Icons.Outlined.PersonOff, GsColorBluGrey),
        GlobalSettingsSearchEntry("Global Spam Protection", "Offline country rules, Wangiri 1-ring scam guard, weekly spam DB & custom blocklists", "global_spam_protection", Icons.Outlined.Shield, GsColorRed) { it.navigate(com.ramcosta.composedestinations.generated.destinations.GlobalSpamProtectionScreenDestination()) },
        GlobalSettingsSearchEntry("Country Spam Presets", "India TRAI, France ARCEP, USA, Japan, Portugal, Russia telemarketing filters", "global_spam_protection", Icons.Outlined.OutlinedFlag, GsColorRed) { it.navigate(com.ramcosta.composedestinations.generated.destinations.GlobalSpamProtectionScreenDestination()) },
        GlobalSettingsSearchEntry("Wangiri 1-Ring Scam Guard", "Detect repeat unknown calls whose prior missed call lasted under 3 seconds", "global_spam_protection", Icons.Outlined.PhoneMissed, GsColorAmber) { it.navigate(com.ramcosta.composedestinations.generated.destinations.GlobalSpamProtectionScreenDestination()) },
        GlobalSettingsSearchEntry("Weekly Spam DB & Custom URLs", "GitHub Releases spam database sync and .csv/.txt/.json blocklist URLs", "global_spam_protection", Icons.Outlined.CloudSync, GsColorTeal) { it.navigate(com.ramcosta.composedestinations.generated.destinations.GlobalSpamProtectionScreenDestination()) },
        GlobalSettingsSearchEntry("Notifications", "PC Connect, Call Recording, and 4G/5G Switcher notifications", "notifications", Icons.Outlined.Notifications, GsColorOrange) { it.navigate(NotificationsSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Oie Ai Assistant", "Natural language assistant for Call Logs, Contacts, SMS & UPI Passbook", "oie_ai_hub", Icons.Outlined.AutoAwesome, Color(0xFF2B32FF)) { it.navigate(com.ramcosta.composedestinations.generated.destinations.OieAiHubScreenDestination()) },
        GlobalSettingsSearchEntry("Floating Oie Ai Orb Button", "Show glowing royal-blue Oie Ai button in bottom-right of Home screen", "oie_ai_fab", Icons.Outlined.TouchApp, Color(0xFF2B32FF)) { it.navigate(com.ramcosta.composedestinations.generated.destinations.OieAiHubScreenDestination(highlightKey = "oie_ai_fab")) },
        GlobalSettingsSearchEntry("Auto-Free RAM Immediately After Reply", "Free 100% LLM memory right after Oie Ai finishes generating reply", "oie_ai_auto_free_ram", Icons.Outlined.CleaningServices, GsColorTeal) { it.navigate(com.ramcosta.composedestinations.generated.destinations.OieAiHubScreenDestination(highlightKey = "oie_ai_auto_free_ram")) },
        GlobalSettingsSearchEntry("Import Custom LLM (.gguf / .litertlm / .bin)", "Load any local quantized model from storage for Oie Ai", "oie_ai_import_llm", Icons.Outlined.FileOpen, Color(0xFF6750A4)) { it.navigate(com.ramcosta.composedestinations.generated.destinations.OieAiHubScreenDestination(highlightKey = "oie_ai_import_llm")) },
        GlobalSettingsSearchEntry("Offline AI & Models", "RAM tier, Cactus engine & tiny offline AI models (voice, SMS, summarizer)", "offline_ai_models", Icons.Outlined.Memory, Color(0xFF6750A4)) { it.navigate(com.ramcosta.composedestinations.generated.destinations.OfflineAiSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("RAM Adaptive AI & Battery Guard", "Device RAM tier detection, Battery & Thermal Guard and Wi-Fi Only AI model downloads", "offline_ai_models", Icons.Outlined.BatterySaver, GsColorTeal) { it.navigate(com.ramcosta.composedestinations.generated.destinations.OfflineAiSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Smart Action Cards", "AI & SMS: Bill Due, Train PNR, Flight & Courier reminder carousel", "offline_ai_models", Icons.Outlined.AutoAwesome, Color(0xFFEF6C00)) { it.navigate(com.ramcosta.composedestinations.generated.destinations.OfflineAiSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("AI Memory & Flow Diagnostics", "Live RAM diagnostics, Stress Test & Force Release AI Memory", "offline_ai_models", Icons.Outlined.CleaningServices, GsColorBlue) { it.navigate(com.ramcosta.composedestinations.generated.destinations.OfflineAiSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Voice Dictation Language", "Hindi, Hinglish, English & Whisper Multilingual offline voice", "offline_ai_models", Icons.Outlined.Translate, GsColorTeal) { it.navigate(com.ramcosta.composedestinations.generated.destinations.OfflineAiSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Show blocked numbers in call logs", "Display calls from blocked numbers in your call history", "show_blocked_calls_in_call_logs", Icons.Outlined.PersonOff, GsColorBluGrey),
        GlobalSettingsSearchEntry("Auto Check For Updates", "Automatically check for updates when the app opens", "auto_check_updates", Icons.Default.Autorenew, GsColorAmber) { it.navigate(UpdatesScreenDestination) },
        GlobalSettingsSearchEntry("Backup And Restore", "Save or restore app configuration, settings and calling cards", "backup_and_restore", Icons.Default.Backup, GsColorGreen) { it.navigate(BackupSettingsScreenDestination(initialTab = 0)) },
        GlobalSettingsSearchEntry("About The Dialer", "Version $APP_VERSION · Developer info", "about_app", Icons.Outlined.Info, GsColorBluGrey),
        GlobalSettingsSearchEntry("Welcome & Setup Guide", "About: Replay the 7-page onboarding, permissions & Shizuku setup", "welcome_setup_guide", Icons.Outlined.VerifiedUser, GsColorBlue) { it.navigate(OnboardingGuideScreenDestination) },

        // ── App Settings screen ──────────────────────────────────────────────────
        GlobalSettingsSearchEntry("Call Sensors & Gestures", "Calling & SIM: Raise to Answer, Rain Mode, proximity, auto speaker & hardware buttons", "app_settings", Icons.Outlined.Tune, GsColorTeal) { it.navigate(AppSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Swipe Actions", "Configure left and right swipe gestures for Call Logs, Contacts, Call Recordings, Notes, and Messages", "swipe_actions", Icons.Outlined.SwipeVertical, Color(0xFF673AB7)) { it.navigate(SwipeActionsScreenDestination()) },
        GlobalSettingsSearchEntry("Favourites Swipe Actions", "Configure swipe actions for favourite contacts", "favourites_swipe_actions", Icons.Default.Favorite, Color(0xFFE91E63)) { it.navigate(SwipeActionsScreenDestination()) },
        GlobalSettingsSearchEntry("Call Logs Swipe Actions", "Configure swipe actions for call log items", "call_logs_swipe_actions", Icons.Outlined.History, GsColorGreen) { it.navigate(SwipeActionsScreenDestination()) },
        GlobalSettingsSearchEntry("Contacts Swipe Actions", "Configure swipe actions for contact items", "contacts_swipe_actions", Icons.Outlined.Person, GsColorBlue) { it.navigate(SwipeActionsScreenDestination()) },
        GlobalSettingsSearchEntry("Call Recordings Swipe Actions", "Configure swipe actions for call recording items", "recordings_swipe_actions", Icons.Outlined.Mic, GsColorAmber) { it.navigate(SwipeActionsScreenDestination()) },
        GlobalSettingsSearchEntry("Notes Swipe Actions", "Configure swipe actions for notes items", "notes_swipe_actions", Icons.Outlined.Notes, GsColorTeal) { it.navigate(SwipeActionsScreenDestination()) },
        GlobalSettingsSearchEntry("SMS / Messages Swipe Actions", "Configure swipe actions for messages items", "sms_swipe_actions", Icons.Outlined.Message, GsColorPurple) { it.navigate(SwipeActionsScreenDestination()) },
        GlobalSettingsSearchEntry("4G/5G Switcher", "Quickly switch network mode per app", "network_switcher", Icons.Outlined.NetworkCell, GsColorBlue) { it.navigate(AppSettingsScreenDestination(highlightKey = "network_switcher")) },
        GlobalSettingsSearchEntry("Integrate Notes Section", "Show notes alongside call recordings", "integrate_notes", Icons.Outlined.Notes, GsColorGreen) { it.navigate(AppSettingsScreenDestination(highlightKey = "integrate_notes")) },
        GlobalSettingsSearchEntry("Delete Notes With Recording", "Remove the note when its recording is deleted", "delete_notes_with_recording", Icons.Outlined.NoteAlt, GsColorRed) { it.navigate(AppSettingsScreenDestination(highlightKey = "delete_notes_with_recording")) },

        // ── Sim And Call Placement screen ──────────────────────────────────────
        GlobalSettingsSearchEntry("Sim And Call Placement", "Default SIM, SIM colors, confirm calls, contacts", "sim_and_call_placement", Icons.Outlined.SimCard, GsColorGreen) { it.navigate(SimAndCallPlacementScreenDestination(highlightKey = "sim_and_call_placement")) },
        GlobalSettingsSearchEntry("Sound & Vibration", "Ringtones and dialpad tones", "sound_vibration_link", Icons.Outlined.VolumeUp, GsColorBlue) { it.navigate(SimAndCallPlacementScreenDestination(highlightKey = "sound_vibration_link")) },
        GlobalSettingsSearchEntry("Default SIM", "Which SIM is used to place calls", "default_sim", Icons.Outlined.SimCard, GsColorGreen) { it.navigate(SimAndCallPlacementScreenDestination(highlightKey = "default_sim")) },
        GlobalSettingsSearchEntry("Confirm placing a call", "Ask for confirmation before placing any outgoing call", "confirm_placing_call", Icons.Outlined.CheckCircle, Color(0xFF3F51B5)) { it.navigate(SimAndCallPlacementScreenDestination(highlightKey = "confirm_placing_call")) },
        GlobalSettingsSearchEntry("Show SIM buttons", "Show SIM 1 and SIM 2 buttons instead of dial button in dialpad", "show_sim_buttons_in_dialpad", Icons.Outlined.Dialpad, GsColorTeal) { it.navigate(SimAndCallPlacementScreenDestination(highlightKey = "show_sim_buttons_in_dialpad")) },
        GlobalSettingsSearchEntry("Use SIM based on call logs history on any call", "Automatically select the same SIM from call log history", "use_sim_from_call_log", Icons.Outlined.History, Color(0xFF3F51B5)) { it.navigate(SimAndCallPlacementScreenDestination(highlightKey = "use_sim_from_call_log")) },
        GlobalSettingsSearchEntry("Customize SIM Colors", "Choose custom colors for SIM 1 and SIM 2", "customize_sim_colors", Icons.Outlined.Palette, GsColorAmber) { it.navigate(SimAndCallPlacementScreenDestination(highlightKey = "customize_sim_colors")) },
        GlobalSettingsSearchEntry("Contacts to display", "Choose which accounts' contacts are shown", "contacts_to_display", Icons.Outlined.Contacts, GsColorBlue) { it.navigate(SimAndCallPlacementScreenDestination(highlightKey = "contacts_to_display")) },
        GlobalSettingsSearchEntry("Missed Call Notification", "Show missed call notifications through The Dialer", "missed_call_notification", Icons.AutoMirrored.Filled.CallMissed, GsColorRed) { it.navigate(SimAndCallPlacementScreenDestination(highlightKey = "missed_call_notification")) },

        // ── Call Features & Behavior ─────────────────────────────────────────────
        GlobalSettingsSearchEntry("Proximity & Orientation", "Call Sensors & Gestures: Combine orientation and proximity to prevent false screen-offs during a call", "proximity_orientation_bg", Icons.Outlined.ScreenLockPortrait, GsColorPink) { it.navigate(AppSettingsScreenDestination(highlightKey = "proximity_orientation_bg")) },
        GlobalSettingsSearchEntry("Background Proximity", "Call Sensors & Gestures: Turn off screen when phone is near ear during a call", "proximity_sensor_bg", Icons.Outlined.Sensors, GsColorTeal) { it.navigate(AppSettingsScreenDestination(highlightKey = "proximity_sensor_bg")) },
        GlobalSettingsSearchEntry("Pocket Mode", "Call Sensors & Gestures: Block accidental answer/decline when phone is in pocket", "pocket_mode_prevention", Icons.Outlined.Sensors, GsColorAmber) { it.navigate(AppSettingsScreenDestination(highlightKey = "pocket_mode_prevention")) },
        GlobalSettingsSearchEntry("Floating Ongoing Call", "Draggable floating bubble during calls", "floating_ongoing_call", Icons.Outlined.Sensors, GsColorBlue) { it.navigate(AppSettingsScreenDestination(highlightKey = "floating_ongoing_call")) },
        GlobalSettingsSearchEntry("Direct Call on Tap", "Tap a call log entry to call directly", "direct_call_on_tap", Icons.Outlined.Call, GsColorGreen) { it.navigate(AppSettingsScreenDestination(highlightKey = "direct_call_on_tap")) },
        GlobalSettingsSearchEntry("Auto Speaker", "Switch to loudspeaker when phone is away from ear", "auto_speaker", Icons.Outlined.VolumeUp, GsColorRed) { it.navigate(AppSettingsScreenDestination(highlightKey = "auto_speaker")) },
        GlobalSettingsSearchEntry("Rain Mode", "Answer/decline calls by shaking your device", "rain_mode_link", Icons.Outlined.WaterDrop, Color(0xFF0288D1)) { it.navigate(RainModeScreenDestination()) },
        GlobalSettingsSearchEntry("Auto Redial", "Automatically redial on rejected/unanswered/busy calls", "auto_redial", Icons.Default.Replay, GsColorBlue) { it.navigate(AppSettingsScreenDestination(highlightKey = "auto_redial")) },
        GlobalSettingsSearchEntry("Call Popup Card", "Show interactive popup card over other apps on missed/ended calls", "missed_call_popup", Icons.AutoMirrored.Filled.CallMissed, GsColorAmber) { it.navigate(AppSettingsScreenDestination(highlightKey = "missed_call_popup")) },
        GlobalSettingsSearchEntry("Show After Every Call", "Call Screens & Floating UI: Show popup after every call ends with custom response", "always_show_after_call_ends", Icons.AutoMirrored.Filled.CallMissed, GsColorAmber) { it.navigate(AppSettingsScreenDestination(highlightKey = "missed_call_popup")) },
        GlobalSettingsSearchEntry("Volume DND", "Toggle Do Not Disturb using volume button combination", "volume_dnd", Icons.Outlined.VolumeUp, GsColorPurple) { it.navigate(VolumeDndScreenDestination(highlightKey = "volume_dnd")) },
        GlobalSettingsSearchEntry("Hardware Buttons", "Volume Up, Volume Down & Power button in-call/ringing shortcuts", "hardware_buttons_link", Icons.Outlined.PowerSettingsNew, GsColorTeal) { it.navigate(com.ramcosta.composedestinations.generated.destinations.HardwareButtonsScreenDestination()) },
        GlobalSettingsSearchEntry("Volume Up ringing action", "Silence, answer, or decline incoming calls with Volume Up", "hw_vol_up_ringing", Icons.Outlined.VolumeUp, GsColorBlue) { it.navigate(com.ramcosta.composedestinations.generated.destinations.HardwareButtonsScreenDestination(highlightKey = "hw_vol_up_ringing")) },
        GlobalSettingsSearchEntry("Volume Down ringing action", "Silence, answer, or decline incoming calls with Volume Down", "hw_vol_down_ringing", Icons.Outlined.VolumeDown, GsColorTeal) { it.navigate(com.ramcosta.composedestinations.generated.destinations.HardwareButtonsScreenDestination(highlightKey = "hw_vol_down_ringing")) },
        GlobalSettingsSearchEntry("Power Button Action", "Configure Power button action during active or ringing calls", "hw_power_action", Icons.Outlined.PowerSettingsNew, GsColorRed) { it.navigate(com.ramcosta.composedestinations.generated.destinations.HardwareButtonsScreenDestination(highlightKey = "hw_power_action")) },

        // ── Rain Mode screen ─────────────────────────────────────────────────────
        GlobalSettingsSearchEntry("Enable Rain Mode", "Answer or decline calls by shaking device", "enable_rain_mode", Icons.Outlined.WaterDrop, Color(0xFF0288D1)) { it.navigate(RainModeScreenDestination(highlightKey = "enable_rain_mode")) },
        GlobalSettingsSearchEntry("Rain Mode Shake Sensitivity", "Adjust shake intensity threshold for Rain Mode", "rain_mode_intensity", Icons.Outlined.Tune, Color(0xFF0288D1)) { it.navigate(RainModeScreenDestination()) },
        GlobalSettingsSearchEntry("Rain Mode Vibration Feedback", "Vibrate when call is answered or declined via shake gesture", "rain_mode_vibrate", Icons.Outlined.Vibration, GsColorPurple) { it.navigate(RainModeScreenDestination(highlightKey = "rain_mode_vibrate")) },

        // ── Raise to Answer screen ───────────────────────────────────────────────
        GlobalSettingsSearchEntry("Enable Raise to Answer", "Answer calls by raising the phone to your ear", "enable_raise_to_answer", Icons.Outlined.Vibration, GsColorTeal) { it.navigate(RaiseToAnswerScreenDestination(highlightKey = "enable_raise_to_answer")) },
        GlobalSettingsSearchEntry("Answer at Any Angle", "Raise to Answer sensitivity", "answer_any_angle", Icons.Outlined.Vibration, GsColorTeal) { it.navigate(RaiseToAnswerScreenDestination(highlightKey = "answer_any_angle")) },
        GlobalSettingsSearchEntry("Decline by Flipping", "Flip the phone face down to decline a call", "decline_by_flipping", Icons.Outlined.Vibration, GsColorRed) { it.navigate(RaiseToAnswerScreenDestination(highlightKey = "decline_by_flipping")) },
        GlobalSettingsSearchEntry("Raise to Answer Beep Feedback", "Play a beep when raise/flip is detected", "raise_beep_feedback", Icons.Outlined.Vibration, GsColorAmber) { it.navigate(RaiseToAnswerScreenDestination(highlightKey = "raise_beep_feedback")) },
        GlobalSettingsSearchEntry("Raise to Answer Vibrate Feedback", "Vibrate when raise/flip is detected", "raise_vibrate_feedback", Icons.Outlined.Vibration, GsColorPurple) { it.navigate(RaiseToAnswerScreenDestination(highlightKey = "raise_vibrate_feedback")) },

        // ── Ever Call Recorder Settings ──────────────────────────────────────────
        GlobalSettingsSearchEntry("Call Recording Master Switch", "Enable or disable all background call recording", "call_recording_master", Icons.Default.FiberManualRecord, Color(0xFFE53935)) { it.navigate(RecordingsScreenDestination(openedFromSettings = true)) },
        GlobalSettingsSearchEntry("Auto Record Incoming Calls", "Automatically record incoming calls from all or specific contacts", "auto_record_incoming", Icons.Outlined.CallReceived, GsColorGreen) { it.navigate(RecordingsScreenDestination(openedFromSettings = true)) },
        GlobalSettingsSearchEntry("Auto Record Outgoing Calls", "Automatically record outgoing calls to all or specific contacts", "auto_record_outgoing", Icons.Outlined.CallMade, GsColorBlue) { it.navigate(RecordingsScreenDestination(openedFromSettings = true)) },
        GlobalSettingsSearchEntry("Recording Storage Location", "Choose custom folder or app-private storage for recordings", "recording_storage", Icons.Outlined.Folder, GsColorAmber) { it.navigate(RecordingsScreenDestination(openedFromSettings = true)) },
        GlobalSettingsSearchEntry("Recording Audio Source", "Microphone, media projection, or internal call stream", "recording_audio_source", Icons.Outlined.Mic, GsColorTeal) { it.navigate(RecordingsScreenDestination(openedFromSettings = true)) },
        GlobalSettingsSearchEntry("Recording Audio Codec", "Audio recording format (AAC, Opus, etc.)", "recording_audio_codec", Icons.Outlined.GraphicEq, GsColorPurple) { it.navigate(RecordingsScreenDestination(openedFromSettings = true)) },
        GlobalSettingsSearchEntry("Recording Sample Rate", "Audio quality sample rate (e.g. 48kHz, 44.1kHz)", "recording_sample_rate", Icons.Outlined.Equalizer, GsColorIndigo) { it.navigate(RecordingsScreenDestination(openedFromSettings = true)) },
        GlobalSettingsSearchEntry("Auto Delete Old Recordings", "Clean up call recordings older than 7/30/90 days", "auto_delete_recordings", Icons.Outlined.DeleteSweep, GsColorRed) { it.navigate(RecordingsScreenDestination(openedFromSettings = true)) },
        GlobalSettingsSearchEntry("Recording Notifications", "Show persistent notification while recording calls", "recording_notifications", Icons.Outlined.Notifications, GsColorAmber) { it.navigate(RecordingsScreenDestination(openedFromSettings = true)) },
        GlobalSettingsSearchEntry("Post-Recording File Actions", "Quick play, share, or delete notification after call ends", "post_recording_actions", Icons.Outlined.DoneAll, GsColorGreen) { it.navigate(RecordingsScreenDestination(openedFromSettings = true)) },
        GlobalSettingsSearchEntry("Call Recording App Lock", "Require PIN or biometric authentication for recordings", "recording_app_lock", Icons.Default.Fingerprint, Color(0xFF6750A4)) { it.navigate(RecordingsScreenDestination(openedFromSettings = true)) },
        GlobalSettingsSearchEntry("Separate Audio Channels", "Record caller and receiver on left and right channels", "separate_channels", Icons.Outlined.Headphones, GsColorCyan) { it.navigate(RecordingsScreenDestination(openedFromSettings = true)) },

        // ── 4G/5G Network Switch Settings ─────────────────────────────────────────
        GlobalSettingsSearchEntry("4G/5G Network Switcher", "Force LTE/NR network mode or per-app automation", "network_switcher_app", Icons.Outlined.NetworkCell, GsColorBlue) { it.navigate(AppSettingsScreenDestination(highlightKey = "network_switcher")) },
        GlobalSettingsSearchEntry("Per-App Network Mode Automation", "Automatically switch network mode per application", "network_automation", Icons.Outlined.AutoMode, GsColorIndigo) { it.navigate(AppSettingsScreenDestination(highlightKey = "network_switcher")) },
        GlobalSettingsSearchEntry("Preferred Network Mode", "Select 5G NR, 4G LTE, 3G, or 2G network modes", "preferred_network_mode", Icons.Outlined.SignalCellularAlt, GsColorTeal) { it.navigate(AppSettingsScreenDestination(highlightKey = "network_switcher")) },
        GlobalSettingsSearchEntry("Network Switcher Shizuku Mode", "Switch network modes without root using Shizuku", "network_shizuku", Icons.Outlined.Security, GsColorGreen) { it.navigate(AppSettingsScreenDestination(highlightKey = "network_switcher")) },
        GlobalSettingsSearchEntry("Network Switcher Root Mode", "Direct shell network mode execution with root access", "network_root", Icons.Outlined.AdminPanelSettings, GsColorRed) { it.navigate(AppSettingsScreenDestination(highlightKey = "network_switcher")) },
        GlobalSettingsSearchEntry("Network Switch Quick Settings Tile", "Toggle 4G/5G directly from Android notification shade", "network_tile", Icons.Outlined.ViewStream, GsColorAmber) { it.navigate(AppSettingsScreenDestination(highlightKey = "network_switcher")) },
        GlobalSettingsSearchEntry("Network Switch Floating Hint", "Show on-screen network mode floating indicator", "network_floating_hint", Icons.Outlined.PictureInPicture, GsColorCyan) { it.navigate(AppSettingsScreenDestination(highlightKey = "network_switcher")) },

        // ── Sound & Vibration screen ─────────────────────────────────────────────
        GlobalSettingsSearchEntry("DTMF Tone", "Play tones when dialing digits", "dtmf_tone", Icons.Outlined.VolumeUp, GsColorBlue) { it.navigate(SoundVibrationScreenDestination(highlightKey = "dtmf_tone")) },
        GlobalSettingsSearchEntry("Dial Pad Tone", "Choose the dialpad key tone", "dialpad_tone", Icons.Outlined.VolumeUp, GsColorTeal) { it.navigate(SoundVibrationScreenDestination(highlightKey = "dialpad_tone")) },
        GlobalSettingsSearchEntry("Ringtone Settings", "Choose your incoming call ringtone", "ringtone_settings", Icons.Outlined.VolumeUp, GsColorAmber) { it.navigate(SoundVibrationScreenDestination(highlightKey = "ringtone_settings")) },
        GlobalSettingsSearchEntry("Do Not Disturb", "Manage Do Not Disturb access", "dnd_settings", Icons.Outlined.VolumeUp, GsColorIndigo) { it.navigate(SoundVibrationScreenDestination(highlightKey = "dnd_settings")) },

        // ── Passwords & Security screen ────────────────────────────────────
        GlobalSettingsSearchEntry("Unlock Methods", "System biometrics, PIN, password, or pattern", "auth_method", Icons.Outlined.Security, Color(0xFF6750A4)) { it.navigate(BiometricScreenDestination(highlightKey = "auth_method")) },
        GlobalSettingsSearchEntry("Auto-enter (PIN & Password)", "Unlock immediately when exact PIN or Password matches", "auth_auto_enter", Icons.Outlined.CheckCircle, GsColorTeal) { it.navigate(BiometricScreenDestination(highlightKey = "auth_auto_enter")) },
        GlobalSettingsSearchEntry("Lock App on Open", "Require authentication whenever the app opens", "lock_app_open", Icons.Outlined.Lock, GsColorRed) { it.navigate(BiometricScreenDestination(highlightKey = "lock_app_open")) },
        GlobalSettingsSearchEntry("Lock Call Actions", "Require authentication for sensitive call actions", "lock_call_actions", Icons.Outlined.PhonePaused, GsColorTeal) { it.navigate(BiometricScreenDestination(highlightKey = "lock_call_actions")) },

        // ── Interface screen ──────────────────────────────────────────────────────
        GlobalSettingsSearchEntry("App Look", "App Theme: Choose between The-Dialer, EyeOS UI, Material Expressive, and OxygenOS", "app_look", Icons.Outlined.Layers, GsColorPurple) { it.navigate(AppLookScreenDestination()) },
        GlobalSettingsSearchEntry("EyeOS UI", "App Look: Clean iOS-inspired Right Dialer layout", "app_look_frosted", Icons.Outlined.BlurOn, GsColorCyan) { it.navigate(AppLookScreenDestination()) },
        GlobalSettingsSearchEntry("Material Expressive", "App Look: DialX-inspired expressive M3 cards, collapsible headers & spring motion", "app_look_expressive", Icons.Outlined.Style, GsColorPurple) { it.navigate(AppLookScreenDestination()) },
        GlobalSettingsSearchEntry("OxygenOS", "App Look: AMOLED black, frosted glass controls & emerald-cobalt accents", "app_look_oxygen", Icons.Outlined.Layers, GsColorTeal) { it.navigate(AppLookScreenDestination()) },
        GlobalSettingsSearchEntry("App Mode", "Visual Effects: One-handed collapsible headers or Compact headers", "app_bar_mode", Icons.Outlined.ViewAgenda, GsColorIndigo) { it.navigate(InterfaceScreenDestination(highlightKey = "app_bar_mode")) },
        GlobalSettingsSearchEntry("Dynamic Colors", "Match app colors to your wallpaper (Material You)", "dynamic_colors", Icons.Outlined.Palette, GsColorPurple) { it.navigate(InterfaceScreenDestination(highlightKey = "dynamic_colors")) },
        GlobalSettingsSearchEntry("Saturated Colors", "Apply rich saturated colors behind containers", "saturated_colors", Icons.Outlined.Palette, GsColorAmber) { it.navigate(InterfaceScreenDestination(highlightKey = "saturated_colors")) },
        GlobalSettingsSearchEntry("Bottom Settings Header", "Appearance: Show Back button and settings heading at bottom center", "settings_header_at_bottom", Icons.Outlined.VerticalAlignBottom, GsColorTeal) { it.navigate(InterfaceScreenDestination(highlightKey = "settings_header_at_bottom")) },
        GlobalSettingsSearchEntry("Material Liquid You Glass", "Liquid glass visual effects", "liquid_glass_toggle", Icons.Outlined.Palette, GsColorBlue) { it.navigate(InterfaceScreenDestination(highlightKey = "liquid_glass_toggle")) },
        GlobalSettingsSearchEntry("Elements to have liquid glass effect", "Choose where liquid glass effects apply", "liquid_glass_elements_link", Icons.Outlined.Palette, GsColorBlue) { it.navigate(InterfaceScreenDestination(highlightKey = "liquid_glass_elements_link")) },
        GlobalSettingsSearchEntry("Material Blur Effects", "Blur effects across the interface", "blur_effects_toggle", Icons.Outlined.Palette, GsColorIndigo) { it.navigate(InterfaceScreenDestination(highlightKey = "blur_effects_toggle")) },
        GlobalSettingsSearchEntry("Elements to have blur effect", "Choose where blur effects apply", "blur_effects_elements_link", Icons.Outlined.Palette, GsColorIndigo) { it.navigate(InterfaceScreenDestination(highlightKey = "blur_effects_elements_link")) },

        // ── Call UI ──────────────────────────────────────────────────────────────
        GlobalSettingsSearchEntry("Call UI", "Incoming Call UI and Ongoing Call UI", "call_ui_section", Icons.Outlined.Call, GsColorGreen) { it.navigate(InterfaceScreenDestination(highlightKey = "incoming_call_ui_link")) },
        GlobalSettingsSearchEntry("Incoming Call UI", "Call UI: Customize the incoming call screen appearance", "incoming_call_ui_link", Icons.Outlined.CallReceived, GsColorGreen) { it.navigate(IncomingCallUIScreenDestination()) },
        GlobalSettingsSearchEntry("Ongoing Call UI", "Call UI: Customize the in-call screen layout and controls", "caller_ui_link", Icons.Outlined.Person, GsColorBlue) { it.navigate(CallerUIScreenDestination()) },
        GlobalSettingsSearchEntry("Calls Section Elements", "Call Logs: Toggle and drag to reorder Today, Missed, Outgoing, Call Time, Contacts, Groups cards", "calls_section_elements", Icons.Default.Dashboard, GsColorOrange) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "calls_section_elements")) },
        GlobalSettingsSearchEntry("Call Overview Card", "Call Logs: Show call summary cards at the top of call logs", "call_overview_card", Icons.Default.DashboardCustomize, GsColorOrange) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "call_overview_card")) },
        GlobalSettingsSearchEntry("Call Overview Animation", "Call Logs: Animate Call Overview cards with an expressive elastic carousel effect while sliding", "call_overview_animation", Icons.Outlined.Animation, GsColorPurple) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "call_overview_animation")) },

        // ── UI Elements ──────────────────────────────────────────────────────────
        GlobalSettingsSearchEntry("UI Elements", "Backgrounds, Call Logs, Contacts, Dialpad, Contact info, Favourites, Navigation, Context Menu and Contact Info Elements", "ui_elements_section", Icons.Outlined.Widgets, GsColorPurple) { it.navigate(InterfaceScreenDestination(highlightKey = "backgrounds_settings_link")) },
        GlobalSettingsSearchEntry("Backgrounds", "Custom wallpapers, headers & backgrounds for calls, contact info, dialpad, and SMS", "backgrounds_settings_link", Icons.Outlined.Wallpaper, GsColorPurple) { it.navigate(BackgroundsSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Backgrounds — Incoming Call Background & PFP", "Backgrounds: Customize incoming call screen background and avatar photo", "bg_incoming_call", Icons.Outlined.PhoneCallback, GsColorPurple) { it.navigate(BackgroundsSettingsScreenDestination(highlightKey = "bg_incoming_call")) },
        GlobalSettingsSearchEntry("Backgrounds — Ongoing Call Background & PFP", "Backgrounds: Customize ongoing call screen background and avatar photo", "bg_ongoing_call", Icons.Outlined.PhoneInTalk, GsColorBlue) { it.navigate(BackgroundsSettingsScreenDestination(highlightKey = "bg_ongoing_call")) },
        GlobalSettingsSearchEntry("Backgrounds — Custom Header (Contact Info)", "Backgrounds: Customize contact info header banner behind PFP", "bg_contact_header", Icons.Outlined.Panorama, GsColorTeal) { it.navigate(BackgroundsSettingsScreenDestination(highlightKey = "bg_contact_header")) },
        GlobalSettingsSearchEntry("Backgrounds — Custom Background (Contact Info)", "Backgrounds: Customize entire Contact Info screen background", "bg_contact_info", Icons.Outlined.Wallpaper, GsColorPink) { it.navigate(BackgroundsSettingsScreenDestination(highlightKey = "bg_contact_info")) },
        GlobalSettingsSearchEntry("Backgrounds — Customise Dialpad", "Backgrounds: Set dialpad background, button styles & layout", "bg_dialpad_customise", Icons.Outlined.Dialpad, GsColorGreen) { it.navigate(BackgroundsSettingsScreenDestination(highlightKey = "bg_dialpad_customise")) },
        GlobalSettingsSearchEntry("Backgrounds — Chat Customisation", "Backgrounds: SMS chat wallpaper, bubble colors & text animation", "bg_sms_chat_customisation", Icons.Outlined.Chat, GsColorTeal) { it.navigate(BackgroundsSettingsScreenDestination(highlightKey = "bg_sms_chat_customisation")) },
        GlobalSettingsSearchEntry("Call Logs Settings", "Calling & SIM: Customize call log grouping, SIM icons, call counts, formatting and auto-deletion", "call_logs_settings_link", Icons.Outlined.Call, GsColorGreen) { it.navigate(CallLogsSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Contacts Settings", "Messages, Contacts & Notes: Customize contacts to display and swipe actions", "contacts_settings_link", Icons.Outlined.Person, GsColorBlue) { it.navigate(ContactsSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Alphabet Scroll Bar", "Contacts: Normal scroll bar or Snakey scroll bar, or hide completely", "alphabet_scrollbar_style", Icons.Outlined.SwipeVertical, GsColorTeal) { it.navigate(ContactsSettingsScreenDestination(highlightKey = "alphabet_scrollbar_style")) },
        GlobalSettingsSearchEntry("Dialpad Settings", "Calling & SIM: Customize dialpad memory, search list call logs, and startup behavior", "dialpad_settings_link", Icons.Outlined.Dialpad, GsColorBlue) { it.navigate(DialpadSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Speed Dial", "Dialpad: Configure 3x3 speed dial grid (Keys 1–9) and voicemail", "speed_dial", Icons.Outlined.Speed, GsColorTeal) { it.navigate(SpeedDialScreenDestination()) },
        GlobalSettingsSearchEntry("USSD Codes", "Dialpad: Carrier balances, IMEI, network shortcuts, and hardware diagnostics", "ussd_codes", Icons.Outlined.Numbers, GsColorPurple) { it.navigate(UssdCodesScreenDestination()) },
        GlobalSettingsSearchEntry("Circle buttons", "Dialpad: Use circular buttons on the dialpad", "circle_buttons", Icons.Outlined.Lens, GsColorPurple) { it.navigate(DialpadSettingsScreenDestination(highlightKey = "circle_buttons")) },
        GlobalSettingsSearchEntry("Customise Dialpad", "Dialpad: Customize dialpad height, spacing, button size, style & background", "customise_dialpad", Icons.Outlined.Dialpad, GsColorPurple) { it.navigate(DialpadCustomizationScreenDestination()) },
        GlobalSettingsSearchEntry("Dialpad Button Shapes", "Dialpad: Customize button shapes, rotation & letter size", "dialpad_button_shapes", Icons.Outlined.Category, GsColorPurple) { it.navigate(DialpadButtonShapesScreenDestination()) },
        GlobalSettingsSearchEntry("Contact info Settings", "Messages, Contacts & Notes: Customize contact info display and duplicate numbers", "contact_info_settings_link", Icons.Outlined.Person, GsColorPurple) { it.navigate(ContactInfoSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Favourites Settings", "Messages, Contacts & Notes: Customize favourites layout and view mode", "favourites_settings_link", Icons.Outlined.Star, Color(0xFFE91E63)) { it.navigate(FavouritesSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Contact Info PFP Size", "Contact Info: Adjust profile picture size slider", "contact_info_pfp_size", Icons.Default.PhotoSizeSelectLarge, Color(0xFF009688)) { it.navigate(ContactInfoSettingsScreenDestination(highlightKey = "contact_info_pfp_size")) },
        GlobalSettingsSearchEntry("PFP Shapes", "Appearance: Customize avatar and profile picture shapes across all screens", "pfp_shapes_settings_link", Icons.Outlined.AccountCircle, GsColorPurple) { it.navigate(PfpShapesSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Navigation Settings", "Appearance & Navigation: Customize tab sections, default tab, and bottom bar appearance", "navigation_settings_link", Icons.Default.ViewWeek, GsColorIndigo) { it.navigate(NavigationSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Context Menu Elements", "UI Elements: Customize Favourites, Call Logs, and Contacts context menus", "context_menu_elements", Icons.Default.MoreVert, GsColorTeal) { it.navigate(InterfaceScreenDestination(highlightKey = "context_menu_elements")) },
        GlobalSettingsSearchEntry("Contact Info Elements", "UI Elements: Toggle and drag to reorder elements in contact details", "contact_info_elements", Icons.Default.Contacts, GsColorAmber) { it.navigate(ContactInfoSettingsScreenDestination(highlightKey = "contact_info_elements")) },
        GlobalSettingsSearchEntry("Tab Bar Customization", "Navigation: Expressive Split, Classic Floating Pill & Liquid Glass navbar", "tab_bar_customization", Icons.Outlined.Tune, GsColorTeal) { it.navigate(com.ramcosta.composedestinations.generated.destinations.TabBarCustomizationScreenDestination(highlightKey = "tab_bar_customization")) },
        GlobalSettingsSearchEntry("Liquid Glass Navbar", "Tab Bar: Frosted blur glass navbar preserving active skin accent colors", "nav_bar_liquid_glass", Icons.Outlined.BlurOn, GsColorIndigo) { it.navigate(com.ramcosta.composedestinations.generated.destinations.TabBarCustomizationScreenDestination(highlightKey = "nav_bar_liquid_glass")) },
        GlobalSettingsSearchEntry("Tab Sections", "UI Elements: Choose which bottom tabs are visible", "tab_sections", Icons.Outlined.Palette, GsColorAmber) { it.navigate(NavigationSettingsScreenDestination(highlightKey = "tab_sections")) },
        GlobalSettingsSearchEntry("Animation Style", "Zoom (in/out), Cards, or Windows Phone transition", "animation_style", Icons.Outlined.Animation, GsColorTeal) { it.navigate(InterfaceScreenDestination(highlightKey = "animation_style")) },
        GlobalSettingsSearchEntry("App Animations", "Adjust animation speed scale across the whole app", "animation_scale", Icons.Outlined.Speed, GsColorTeal) { it.navigate(InterfaceScreenDestination(highlightKey = "animation_scale")) },
        GlobalSettingsSearchEntry("Motion Blur in Animation", "Apply dynamic motion blur during page transitions", "motion_blur_animation", Icons.Outlined.BlurOn, GsColorPurple) { it.navigate(InterfaceScreenDestination(highlightKey = "motion_blur_animation")) },
        GlobalSettingsSearchEntry("Scroll Animation", "Animate list scrolling", "scroll_animation", Icons.Outlined.Palette, GsColorBlue) { it.navigate(InterfaceScreenDestination(highlightKey = "scroll_animation")) },
        GlobalSettingsSearchEntry("Tab Bar Customization", "Navigation: Style, Liquid Glass blur, Horizontal Scroll Navbar & 6-tab drawer", "nav_bar_horizontal_scroll", Icons.Outlined.Palette, GsColorIndigo) { it.navigate(com.ramcosta.composedestinations.generated.destinations.TabBarCustomizationScreenDestination(highlightKey = "nav_bar_horizontal_scroll")) },
        GlobalSettingsSearchEntry("Scroll Indication", "UI Elements: Show floating line indicator when tabs are scrollable", "scroll_indication", Icons.Outlined.Palette, GsColorPurple) { it.navigate(NavigationSettingsScreenDestination(highlightKey = "scroll_indication")) },
        GlobalSettingsSearchEntry("Pill Style Navigation", "UI Elements: Pill-shaped bottom navigation bar", "pill_style_nav", Icons.Outlined.Palette, GsColorPurple) { it.navigate(NavigationSettingsScreenDestination(highlightKey = "pill_style_nav")) },
        GlobalSettingsSearchEntry("Group By Latest Calls", "Call Logs: Group call logs by number and sort by latest calls", "group_calls_by_latest", Icons.Outlined.Palette, GsColorBlue) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "group_calls_by_latest")) },
        GlobalSettingsSearchEntry("Combine Group Calls", "Call Logs: Combine simultaneous or conference calls in call logs", "combine_group_calls", Icons.Outlined.Group, GsColorTeal) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "combine_group_calls")) },
        GlobalSettingsSearchEntry("Show SIM Icons", "Call Logs: Show which SIM a call used in the call log", "show_sims_call_logs", Icons.Outlined.Palette, GsColorGreen) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "show_sims_call_logs")) },
        GlobalSettingsSearchEntry("Show Call Count", "Call Logs: Show total call count in call logs", "show_total_calls_made", Icons.Outlined.Palette, GsColorPurple) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "show_total_calls_made")) },
        GlobalSettingsSearchEntry("Hide Duplicate Numbers", "Contact Info: Show only one of multiple identical phone numbers", "hide_duplicate_numbers_in_contact", Icons.Outlined.Palette, GsColorPurple) { it.navigate(ContactInfoSettingsScreenDestination(highlightKey = "hide_duplicate_numbers_in_contact")) },
        GlobalSettingsSearchEntry("Label Unsaved as Unknown", "Call Logs: Display Unknown or phone number for unsaved callers", "name_non_contacts_as_unknown", Icons.Outlined.Palette, GsColorTeal) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "name_non_contacts_as_unknown")) },
        GlobalSettingsSearchEntry("Dialpad Memory", "Dialpad: Remember typed numbers when switching tabs or closing dialpad", "dialpad_memory", Icons.Outlined.Palette, GsColorTeal) { it.navigate(DialpadSettingsScreenDestination(highlightKey = "dialpad_memory")) },
        GlobalSettingsSearchEntry("Auto-Delete Unknown", "Call Logs: Automatically clean up unknown-number entries", "auto_delete_unknown_calllog", Icons.Outlined.Palette, GsColorRed) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "auto_delete_unknown_calllog")) },

        GlobalSettingsSearchEntry("24-Hour Time Format", "Call Logs: 12-hour or 24-hour time format", "call_time_format", Icons.Outlined.Palette, GsColorTeal) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "call_time_format")) },
        GlobalSettingsSearchEntry("Show Talk Time", "Call Logs: Show call duration for non-missed calls", "talk_time_in_call_logs", Icons.Outlined.Timer, GsColorGreen) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "talk_time_in_call_logs")) },
        GlobalSettingsSearchEntry("Missed Call Duration", "UI Elements: Show duration for missed calls in call logs", "missed_call_duration", Icons.Outlined.Timer, GsColorRed) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "missed_call_duration")) },
        GlobalSettingsSearchEntry("Icon-Only Bottom Bar", "UI Elements: Hide labels on the bottom navigation bar", "icon_only_bottom_bar", Icons.Outlined.Palette, GsColorIndigo) { it.navigate(NavigationSettingsScreenDestination(highlightKey = "icon_only_bottom_bar")) },
        GlobalSettingsSearchEntry("Open Dialpad by Default", "UI Elements: Launch straight into the dialpad", "open_dialpad_default", Icons.Outlined.Palette, GsColorBlue) { it.navigate(DialpadSettingsScreenDestination(highlightKey = "open_dialpad_default")) },
        GlobalSettingsSearchEntry("Turn off liquid glass & blur on Grid dialpad style", "Dialpad: Render Grid dialpad cleanly without glass or blur", "disable_glass_on_grid_dialpad", Icons.Outlined.Lens, GsColorPurple) { it.navigate(DialpadSettingsScreenDestination(highlightKey = "disable_glass_on_grid_dialpad")) },
        GlobalSettingsSearchEntry("Favourite Layout Styles", "Favourites: Switch between Photo Cards, List View, and Bento Collage", "favorites_in_list", Icons.Outlined.Palette, GsColorPink) { it.navigate(FavouritesSettingsScreenDestination(highlightKey = "favorites_in_list")) },
        GlobalSettingsSearchEntry("Hide favourite contacts from Recents", "Favourites: Hide the Favourites strip from the Recents screen", "hide_recents_favourites", Icons.Outlined.Star, GsColorPink) { it.navigate(FavouritesSettingsScreenDestination(highlightKey = "hide_recents_favourites")) },
        GlobalSettingsSearchEntry("Recents Favourites startup state", "Favourites: Always expanded, always collapsed, or remember last state on launch", "recents_favourites_startup_state", Icons.Outlined.Star, GsColorAmber) { it.navigate(FavouritesSettingsScreenDestination(highlightKey = "recents_favourites_startup_state")) },
        GlobalSettingsSearchEntry("Horizontally moving favourite contacts", "Favourites: Smoothly auto-scroll Recents favourites from right to left", "recents_favourites_auto_scroll", Icons.Outlined.Animation, GsColorPurple) { it.navigate(FavouritesSettingsScreenDestination(highlightKey = "recents_favourites_auto_scroll")) },
        GlobalSettingsSearchEntry("Hide Rate and Review", "Hide Rate and Review tile in settings", "hide_rate_and_review", Icons.Outlined.Palette, GsColorTeal) { it.navigate(InterfaceScreenDestination(highlightKey = "hide_rate_and_review")) },
        GlobalSettingsSearchEntry("Show First Letter in Avatar", "Fallback avatar shows a contact's initial", "avatar_first_letter", Icons.Outlined.Palette, GsColorAmber) { it.navigate(InterfaceScreenDestination(highlightKey = "avatar_first_letter")) },
        GlobalSettingsSearchEntry("Icon Shapes and Size", "Appearance: Customize icon shapes and size across the app", "icon_shapes", Icons.Outlined.Category, GsColorCyan) { it.navigate(IconShapesScreenDestination()) },
        GlobalSettingsSearchEntry("Icon Size", "Appearance: Adjust icon size across the app", "icon_size", Icons.Default.PhotoSizeSelectLarge, GsColorCyan) { it.navigate(IconShapesScreenDestination()) },
        GlobalSettingsSearchEntry("Solid Icons", "Use solid background behind icons without colors", "solid_icons", Icons.Outlined.Palette, GsColorBluGrey) { it.navigate(InterfaceScreenDestination(highlightKey = "solid_icons")) },
        GlobalSettingsSearchEntry("Use Colorful Avatars", "Give fallback avatars varied colors", "colorful_avatars", Icons.Outlined.Palette, GsColorPurple) { it.navigate(InterfaceScreenDestination(highlightKey = "colorful_avatars")) },
        GlobalSettingsSearchEntry("Show Avatars in Calls", "Display avatars in call history and logs", "avatar_calls", Icons.Outlined.Call, GsColorIndigo) { it.navigate(InterfaceScreenDestination(highlightKey = "avatar_calls")) },
        GlobalSettingsSearchEntry("Show Avatars in Contacts", "Display avatars in contacts list", "avatar_contacts", Icons.Outlined.Person, GsColorTeal) { it.navigate(InterfaceScreenDestination(highlightKey = "avatar_contacts")) },
        GlobalSettingsSearchEntry("Show Picture in Avatar", "Show a contact's photo in their avatar", "avatar_picture", Icons.Outlined.Palette, GsColorGreen) { it.navigate(InterfaceScreenDestination(highlightKey = "avatar_picture")) },
        GlobalSettingsSearchEntry("App Icon & Name", "Appearance & Navigation: Customize launcher icon, name, and app drawer shortcuts for Phone, SMS, and Contacts", "app_icon_and_name", Icons.Outlined.Apps, GsColorIndigo) { it.navigate(AppIconAndNameScreenDestination()) },
        GlobalSettingsSearchEntry("Phone (App Icon & Name)", "Appearance: Customize Phone app name and launcher icon", "app_icon_name_phone", Icons.Outlined.Phone, GsColorBlue) { it.navigate(PhoneAppIconNameScreenDestination()) },
        GlobalSettingsSearchEntry("SMS (App Icon & Name)", "Appearance: Toggle SMS app drawer icon, name, and launcher icon", "app_icon_name_sms", Icons.Outlined.Sms, GsColorTeal) { it.navigate(SmsAppIconNameScreenDestination()) },
        GlobalSettingsSearchEntry("Contacts (App Icon & Name)", "Appearance: Toggle Contacts app drawer icon, name, and launcher icon", "app_icon_name_contacts", Icons.Outlined.Contacts, GsColorPurple) { it.navigate(ContactsAppIconNameScreenDestination()) },
        GlobalSettingsSearchEntry("App Icon (Change)", "Phone: Choose a custom launcher icon", "app_icon_link", Icons.Outlined.Palette, GsColorRed) { it.navigate(PhoneAppIconNameScreenDestination(highlightKey = "app_icon_link")) },
        GlobalSettingsSearchEntry("App Name (Change)", "Phone: Change the name shown for the app", "app_name_link", Icons.Outlined.Badge, GsColorTeal) { it.navigate(PhoneAppIconNameScreenDestination(highlightKey = "app_name_link")) },
        GlobalSettingsSearchEntry("Add Contacts icon on app drawer", "Contacts: Show dedicated icon, custom name & launcher icon in App Drawer", "contacts_app_icon", Icons.Outlined.Contacts, GsColorBlue) { it.navigate(ContactsAppIconNameScreenDestination(highlightKey = "contacts_app_icon")) },
        GlobalSettingsSearchEntry("Contacts App Name", "Contacts: Customize launcher name for the dedicated Contacts shortcut", "contacts_app_name", Icons.Outlined.Badge, GsColorTeal) { it.navigate(ContactsAppIconNameScreenDestination(highlightKey = "contacts_app_name")) },
        GlobalSettingsSearchEntry("Contacts App Icon", "Contacts: Choose Liquid Gold, Liquid Silver, Obsidian Chrome, Cobalt 3D, Reflective Chrome, Frosted Sky or Monochrome 3D", "contacts_app_icon_picker", Icons.Outlined.Palette, GsColorPurple) { it.navigate(ContactsAppIconScreenDestination) },
        GlobalSettingsSearchEntry("Show call logs in the dialpad search list", "UI Elements: Show recent call logs in the search list when nothing is typed or searched", "show_call_logs_in_dialpad_search_list", Icons.Outlined.History, GsColorTeal) { it.navigate(DialpadSettingsScreenDestination(highlightKey = "show_call_logs_in_dialpad_search_list")) },
        GlobalSettingsSearchEntry("Show Phone Numbers", "Call Logs: Show phone numbers below contact names in call logs", "show_numbers_in_call_logs", Icons.Outlined.Numbers, GsColorBlue) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "show_numbers_in_call_logs")) },
        GlobalSettingsSearchEntry("Show WhatsApp Calls", "Call Logs: Display incoming, missed, and outgoing WhatsApp calls in call logs", "show_whatsapp_calls", Icons.Outlined.Call, GsColorGreen) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "show_whatsapp_calls")) },
        GlobalSettingsSearchEntry("Call Insights", "Calling & SIM: Call usage analytics, WA/SIM stats, contact usage & goals", "call_insights", Icons.Outlined.BarChart, GsColorTeal) { it.navigate(CallInsightsScreenDestination) },
        GlobalSettingsSearchEntry("Kadi", "Calling & SIM: 3D relationship orbit, links, call recency & AI memory", "kadi", Icons.Outlined.BubbleChart, GsColorPurple) { it.navigate(KadiScreenDestination) },
        GlobalSettingsSearchEntry("Fonts", "Typography styles, Playwrite USA Modern, Comfortaa, Patrick Hand, Gochi Hand, Advent Pro, Righteous, Silkscreen, DotGothic16, Fredoka, Sniglet, Aldrich, Bruno Ace SC, Russo One, Sarpanch, Nova Square, Turret Road, MedievalSharp, Pirata One, Eater, Audiowide, Black Ops One, Grenze Gotisch, and font scaling", "fonts", Icons.Outlined.TextFormat, GsColorPurple) { it.navigate(CustomFontScreenDestination()) },
        GlobalSettingsSearchEntry("Text Animation", "Appearance -> Fonts: Character typing, deletion particles & liquid cursor effects", "text_animation_link", Icons.Outlined.TextFields, GsColorPink) { it.navigate(TextAnimationScreenDestination()) },
        GlobalSettingsSearchEntry("Text Animation — Appearance & Speed", "Appearance -> Fonts: Blur, slide from above, grow from a point, rotate in & curves", "text_anim_speed", Icons.Outlined.TextFields, GsColorBlue) { it.navigate(TextAnimationScreenDestination(highlightKey = "text_anim_speed")) },
        GlobalSettingsSearchEntry("Text Animation — Deletion Scatter", "Appearance -> Fonts: Dust, snowflakes, sakura petals, letters & burst into send button", "text_anim_scatter", Icons.Outlined.TextFields, GsColorAmber) { it.navigate(TextAnimationScreenDestination(highlightKey = "text_anim_scatter")) },
        GlobalSettingsSearchEntry("Text Animation — Liquid Cursor & Selection", "Appearance -> Fonts: Cursor shape, rainbow color, soft blinking & trail", "text_anim_liquid_cursor", Icons.Outlined.TextFields, GsColorPurple) { it.navigate(TextAnimationScreenDestination(highlightKey = "text_anim_liquid_cursor")) },

        // ── Incoming Call UI screen ──────────────────────────────────────────────
        GlobalSettingsSearchEntry("Full-Screen Incoming Call", "Incoming Call UI: Open full screen incoming call UI over any app", "show_fullscreen_call_ui_on_any_apps", Icons.Outlined.Call, GsColorGreen) { it.navigate(IncomingCallUIScreenDestination(highlightKey = "show_fullscreen_call_ui_on_any_apps")) },
        GlobalSettingsSearchEntry("Show Mute Button", "Incoming Call UI: Show a button to silence ringtone during incoming calls", "incoming_show_mute_button", Icons.Outlined.VolumeUp, GsColorAmber) { it.navigate(IncomingCallUIScreenDestination(highlightKey = "incoming_show_mute_button")) },
        GlobalSettingsSearchEntry("Answer Style", "Choose between modern and classic incoming call answer style", "answer_style", Icons.Outlined.SwipeVertical, GsColorGreen) { it.navigate(AnswerStyleScreenDestination) },
        GlobalSettingsSearchEntry("Background & Contact PFP (Incoming)", "Incoming Call UI: Customize background and avatar photo for incoming calls", "incoming_custom_background", Icons.Outlined.Wallpaper, GsColorPurple) { it.navigate(IncomingCallUIScreenDestination(highlightKey = "incoming_custom_background")) },
        GlobalSettingsSearchEntry("Show Contact PFP", "Incoming Call UI: Display caller's avatar photo over incoming call screen", "incoming_show_contact_pfp", Icons.Outlined.Contacts, GsColorCyan) { it.navigate(IncomingCallUIScreenDestination(highlightKey = "incoming_show_contact_pfp")) },
        GlobalSettingsSearchEntry("Fallback Contact Photo (Incoming)", "Incoming Call UI: Display avatar for incoming callers without photo", "incoming_custom_pfp_show_for_no_pfp", Icons.Outlined.Contacts, GsColorCyan) { it.navigate(IncomingCallUIScreenDestination(highlightKey = "incoming_custom_pfp_show_for_no_pfp")) },
        GlobalSettingsSearchEntry("Show Phone Number", "Display caller's phone number on incoming call screen", "incoming_show_phone_number", Icons.Outlined.Call, GsColorGreen) { it.navigate(IncomingCallUIScreenDestination(highlightKey = "incoming_show_phone_number")) },
        GlobalSettingsSearchEntry("Default Message", "Quick-reply message shown for incoming calls", "default_message_link", Icons.Outlined.Message, GsColorBlue) { it.navigate(IncomingCallUIScreenDestination(highlightKey = "default_message_link")) },
        GlobalSettingsSearchEntry("Default Message App", "Choose default messaging app for quick replies", "default_message_app", Icons.Outlined.Message, GsColorBlue) { it.navigate(DefaultMessageAppScreenDestination) },

        // ── Ongoing Call UI screen ───────────────────────────────────────────────
        GlobalSettingsSearchEntry("Unlocked Full-Screen Call", "Ongoing Call UI: Display full screen in-call screen after answering", "show_ongoing_call_ui_when_answered", Icons.Outlined.Call, GsColorBlue) { it.navigate(CallerUIScreenDestination(highlightKey = "show_ongoing_call_ui_when_answered")) },
        GlobalSettingsSearchEntry("Lockscreen Full-Screen Call", "Ongoing Call UI: Display in-call screen on lockscreen after answering", "show_ongoing_call_ui_on_lockscreen_when_answered", Icons.Outlined.Lock, GsColorIndigo) { it.navigate(CallerUIScreenDestination(highlightKey = "show_ongoing_call_ui_on_lockscreen_when_answered")) },
        GlobalSettingsSearchEntry("Background & Contact PFP (Ongoing)", "Ongoing Call UI: Customize background and avatar photo for ongoing in-call screen", "ongoing_custom_background", Icons.Outlined.Wallpaper, GsColorPurple) { it.navigate(CallerUIScreenDestination(highlightKey = "ongoing_custom_background")) },
        GlobalSettingsSearchEntry("Show Contact PFP (Ongoing)", "Ongoing Call UI: Display contact avatar photo on ongoing call screen", "ongoing_show_contact_pfp", Icons.Outlined.Contacts, GsColorCyan) { it.navigate(CallerUIScreenDestination(highlightKey = "ongoing_show_contact_pfp")) },
        GlobalSettingsSearchEntry("Fallback Contact Photo (Ongoing)", "Ongoing Call UI: Display avatar on ongoing call screen for callers without photo", "ongoing_custom_pfp_show_for_no_pfp", Icons.Outlined.Contacts, GsColorCyan) { it.navigate(CallerUIScreenDestination(highlightKey = "ongoing_custom_pfp_show_for_no_pfp")) },
        GlobalSettingsSearchEntry("Show Phone Number in Ongoing Call", "Display phone number on ongoing call screen", "ongoing_show_phone_number", Icons.Outlined.Call, GsColorGreen) { it.navigate(CallerUIScreenDestination(highlightKey = "ongoing_show_phone_number")) },

        // ── Languages ────────────────────────────────────────────────────────
        GlobalSettingsSearchEntry("Languages", "Change app language (System, English, Arabic, Hindi, Tamil)", "app_language", Icons.Outlined.Translate, GsColorTeal) { it.navigate(LanguageSettingsScreenDestination()) },

        // ── About screen ──────────────────────────────────────────────────────────
        GlobalSettingsSearchEntry("Prince Kumar Modi (@modiprincekr)", "About: Creator & Lead Maintainer • GitHub, Telegram & Portfolio", "developer_prince", Icons.Outlined.Info, GsColorBluGrey) { it.navigate(AboutAppScreenDestination(highlightKey = "developer_prince")) },
        GlobalSettingsSearchEntry("Source Code", "About: View The Dialer repository on GitHub (GNU GPL v3)", "source_code", Icons.Outlined.Info, GsColorBluGrey) { it.navigate(AboutAppScreenDestination(highlightKey = "source_code")) },
        GlobalSettingsSearchEntry("Donate & UPI Support", "About: Support via UPI QR, Buy Me a Coffee, or GitHub", "donate", Icons.Default.Favorite, GsColorPink) { it.navigate(AboutAppScreenDestination(highlightKey = "donate")) },

        // ── PC Connect & PC Sync ─────────────────────────────────────────────────
        GlobalSettingsSearchEntry("PC Connect", "Connect and sync with The Dialer PC over Bluetooth", "pc_connect", Icons.Outlined.Devices, GsColorBlue) { it.navigate(PcConnectScreenDestination()) },
        GlobalSettingsSearchEntry("Bluetooth PC Sync", "PC Connect: Synchronize data and enable desktop landscape view in The Dialer PC", "pc_bluetooth_sync", Icons.Outlined.BluetoothSearching, GsColorBlue) { it.navigate(PcSyncSettingsScreenDestination(highlightKey = "pc_bluetooth_sync")) },
        GlobalSettingsSearchEntry("Sync Favourites", "PC Connect: Sync starred & favorite contacts to PC", "pc_sync_favourites", Icons.Default.Favorite, Color(0xFFE91E63)) { it.navigate(PcConnectScreenDestination(highlightKey = "pc_sync_favourites")) },
        GlobalSettingsSearchEntry("Sync Call Logs", "PC Connect: Sync incoming, outgoing, and missed call history to PC", "pc_sync_call_logs", Icons.Default.History, GsColorGreen) { it.navigate(PcConnectScreenDestination(highlightKey = "pc_sync_call_logs")) },
        GlobalSettingsSearchEntry("Sync Contacts", "PC Connect: Sync full contact list and details to PC", "pc_sync_contacts", Icons.Default.Person, GsColorBlue) { it.navigate(PcConnectScreenDestination(highlightKey = "pc_sync_contacts")) },
        GlobalSettingsSearchEntry("Sync SMS", "PC Connect: Sync text message conversations and chats to PC", "pc_sync_sms", Icons.Default.Chat, GsColorPurple) { it.navigate(PcConnectScreenDestination(highlightKey = "pc_sync_sms")) },
        GlobalSettingsSearchEntry("Sync Notes", "PC Connect: Sync call notes and custom notes to PC", "pc_sync_notes", Icons.Default.Note, GsColorOrange) { it.navigate(PcConnectScreenDestination(highlightKey = "pc_sync_notes")) },
        GlobalSettingsSearchEntry("Sync Contact PFP", "PC Connect: Sync contact profile pictures to PC", "pc_sync_contact_pfp", Icons.Default.AccountCircle, GsColorTeal) { it.navigate(PcConnectScreenDestination(highlightKey = "pc_sync_contact_pfp")) },
        GlobalSettingsSearchEntry("Dynamic colors", "PC Connect: Sync phone's theme color to desktop version", "pc_sync_dynamic_colors", Icons.Default.Palette, GsColorPurple) { it.navigate(PcConnectScreenDestination(highlightKey = "pc_sync_dynamic_colors")) },
        GlobalSettingsSearchEntry("PC Sync Settings", "PC Connect: Bluetooth connection status, device pairing, and manual sync", "pc_sync_settings", Icons.Outlined.BluetoothConnected, GsColorBlue) { it.navigate(PcSyncSettingsScreenDestination()) },

        // ── Categories & Default Category (Call Logs & SMS) ──────────────────────
        GlobalSettingsSearchEntry("Category (Call Logs)", "Call Logs: Customize pills, reorder, visibility & custom categories", "call_category", Icons.Default.Category, GsColorPurple) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "call_category")) },
        GlobalSettingsSearchEntry("Default Category (Call Logs)", "Call Logs: Choose which category opens when call logs screen starts", "call_default_category", Icons.Default.Tab, GsColorPurple) { it.navigate(CallLogsSettingsScreenDestination(highlightKey = "call_default_category")) },
        GlobalSettingsSearchEntry("Create Call Category", "Call Logs: Create custom category and choose contacts to display in call logs", "create_call_category", Icons.Default.Category, GsColorPurple) { it.navigate(CreateCallCategoryScreenDestination()) },
        GlobalSettingsSearchEntry("SMS Settings", "Messages, Contacts & Notes: Quik SMS settings, SMS Appearance, sending & storage", "sms_settings_link", Icons.Outlined.Sms, GsColorPurple) { it.navigate(SmsSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("SMS Appearance", "SMS & Messages: Categories, unread header, avatars, SIM badges & floating SMS", "sms_appearance", Icons.Outlined.Palette, GsColorPurple) { it.navigate(SmsAppearanceSettingsScreenDestination()) },
        GlobalSettingsSearchEntry("Category (SMS)", "SMS Appearance: Customize pills, reorder, visibility & custom categories", "sms_category", Icons.Default.Category, GsColorPurple) { it.navigate(SmsAppearanceSettingsScreenDestination(highlightKey = "sms_category")) },
        GlobalSettingsSearchEntry("Default Category (SMS)", "SMS Appearance: Choose which category opens when SMS screen starts", "sms_default_category", Icons.Default.Tab, GsColorPurple) { it.navigate(SmsAppearanceSettingsScreenDestination(highlightKey = "sms_default_category")) },
        GlobalSettingsSearchEntry("Create SMS Category", "SMS Appearance: Create custom category and choose contacts to display in SMS logs", "create_sms_category", Icons.Default.Category, GsColorPurple) { it.navigate(CreateSmsCategoryScreenDestination()) },
        GlobalSettingsSearchEntry("Show all unread messages on top", "SMS Appearance: Show a separate Unread section at the top of SMS", "sms_show_all_unread_on_top", Icons.Outlined.MarkChatUnread, GsColorBlue) { it.navigate(SmsAppearanceSettingsScreenDestination(highlightKey = "sms_show_all_unread_on_top")) },

        // ── SMS Nested Settings ──────────────────────────────────────────────────
        GlobalSettingsSearchEntry("Chat Customisation", "SMS: Custom background, bubble colors, text size & text animation", "sms_chat_customization", Icons.Outlined.Wallpaper, GsColorTeal) { it.navigate(SmsChatCustomizationScreenDestination()) },
        GlobalSettingsSearchEntry("SMS Chat Background", "SMS Chat Customisation: Choose wallpaper, photo, video, or solid color for SMS chats", "sms_chat_wallpaper", Icons.Outlined.Wallpaper, GsColorTeal) { it.navigate(SmsChatCustomizationScreenDestination()) },
        GlobalSettingsSearchEntry("SMS Bubble Colors", "SMS Chat Customisation: Customize incoming and outgoing bubble colors", "sms_bubble_colors", Icons.Outlined.Palette, GsColorPurple) { it.navigate(SmsChatCustomizationScreenDestination()) },
        GlobalSettingsSearchEntry("SMS Chat Text Animation", "SMS Chat Customisation: Configure character typing, particles & cursor effects", "sms_chat_text_animation", Icons.Outlined.TextFields, GsColorPink) { it.navigate(TextAnimationScreenDestination()) },
        GlobalSettingsSearchEntry("Message Text Size", "SMS: Customize message font size in chats", "sms_text_size", Icons.Outlined.FormatSize, GsColorPurple) { it.navigate(SmsChatCustomizationScreenDestination()) },
        GlobalSettingsSearchEntry("Show Avatar in SMS", "SMS: Show contact avatars in message logs", "sms_show_avatar", Icons.Outlined.AccountCircle, GsColorPurple) { it.navigate(SmsAppearanceSettingsScreenDestination(highlightKey = "sms_show_avatar")) },
        GlobalSettingsSearchEntry("Show Speech-to-Text Button", "SMS: Display microphone button in message composer", "sms_show_stt", Icons.Outlined.Mic, GsColorAmber) { it.navigate(SmsAppearanceSettingsScreenDestination(highlightKey = "sms_show_stt")) },
        GlobalSettingsSearchEntry("Show Smart Quick Replies", "SMS & Offline AI: Contextual Hinglish/English reply chips", "sms_show_quick_replies", Icons.Outlined.AutoAwesome, GsColorPurple) { it.navigate(SmsAppearanceSettingsScreenDestination(highlightKey = "sms_show_quick_replies")) },
        GlobalSettingsSearchEntry("Show SIMs in Chat", "SMS: Display SIM 1 / SIM 2 badge beside message timestamps", "sms_show_sims_in_chat", Icons.Outlined.SimCard, GsColorBlue) { it.navigate(SmsAppearanceSettingsScreenDestination(highlightKey = "sms_show_sims_in_chat")) },
        GlobalSettingsSearchEntry("Prevent Screenshots in SMS", "SMS: Block screen captures and screen recording in SMS", "sms_prevent_screenshots", Icons.Outlined.Security, GsColorRed) { it.navigate(SmsAppearanceSettingsScreenDestination(highlightKey = "sms_prevent_screenshots")) },
        GlobalSettingsSearchEntry("Floating SMS", "SMS: Float bubble on incoming messages to chat without leaving apps", "sms_floating_bubble", Icons.Outlined.SpeakerNotes, GsColorBlue) { it.navigate(SmsAppearanceSettingsScreenDestination(highlightKey = "sms_floating_bubble")) },
        GlobalSettingsSearchEntry("Add SMS icon on app drawer", "SMS: Show dedicated icon in app drawer to launch SMS directly", "sms_app_icon_drawer", Icons.Outlined.Apps, GsColorIndigo) { it.navigate(SmsAppIconNameScreenDestination(highlightKey = "sms_app_icon_drawer")) },
        GlobalSettingsSearchEntry("SMS App Icon", "SMS: Choose Plush Blue, Jellyfish Glass, Liquid Frost, Obsidian 3D or Emerald 3D", "sms_app_icon_picker", Icons.Outlined.Palette, GsColorPurple) { it.navigate(SmsAppIconScreenDestination) },
        GlobalSettingsSearchEntry("SMS App Name", "SMS: Customize launcher name for the dedicated SMS shortcut", "sms_app_name", Icons.Outlined.Badge, GsColorTeal) { it.navigate(SmsAppIconNameScreenDestination(highlightKey = "sms_app_name")) },
        GlobalSettingsSearchEntry("SMS Archive Settings", "SMS: Keep chats archived on notification and 3-dot menu indicator", "sms_archive_settings", Icons.Outlined.Archive, GsColorPurple) { it.navigate(SmsArchiveSettingsScreenDestination) },
        GlobalSettingsSearchEntry("Delay Sending SMS", "SMS: Delay outgoing messages for a few seconds to allow cancelling", "sms_send_delay", Icons.Outlined.Timer, GsColorAmber) { it.navigate(SmsSendingReceivingSettingsScreenDestination(highlightKey = "sms_send_delay")) },
        GlobalSettingsSearchEntry("SMS Delivery Reports", "SMS: Request delivery confirmation for sent text messages", "sms_delivery_reports", Icons.Outlined.DoneAll, GsColorGreen) { it.navigate(SmsSendingReceivingSettingsScreenDestination(highlightKey = "sms_delivery_reports")) },
        GlobalSettingsSearchEntry("SMS Signature", "SMS: Automatically append custom text signature to messages", "sms_signature", Icons.Outlined.Notes, GsColorPurple) { it.navigate(SmsSendingReceivingSettingsScreenDestination(highlightKey = "sms_signature")) },
        GlobalSettingsSearchEntry("Strip Unicode Characters", "SMS: Replace accented characters with standard ones to save characters", "sms_strip_unicode", Icons.Outlined.TextFormat, GsColorBlue) { it.navigate(SmsSendingReceivingSettingsScreenDestination(highlightKey = "sms_strip_unicode")) },
        GlobalSettingsSearchEntry("Send to Mobile-Only Numbers", "SMS: Prevent sending SMS to landlines or non-mobile numbers", "sms_mobile_only", Icons.Outlined.PhoneAndroid, GsColorIndigo) { it.navigate(SmsSendingReceivingSettingsScreenDestination(highlightKey = "sms_mobile_only")) },
        GlobalSettingsSearchEntry("Send Long Messages as MMS", "SMS: Automatically convert multi-part long text messages to MMS", "sms_long_as_mms", Icons.Outlined.Attachment, GsColorOrange) { it.navigate(SmsSendingReceivingSettingsScreenDestination(highlightKey = "sms_long_as_mms")) },
        GlobalSettingsSearchEntry("Maximum MMS Size", "SMS: Choose file size limit for outgoing multimedia messages", "sms_max_mms_size", Icons.Outlined.PhotoSizeSelectActual, GsColorTeal) { it.navigate(SmsSendingReceivingSettingsScreenDestination(highlightKey = "sms_max_mms_size")) }
    )
}

/** The full, flat list of every setting reachable from Settings, used by [SettingsSearchEntryPoint]
 *  so the same search box can be dropped onto any settings page. */
fun buildGlobalSettingsSearchEntries(): List<GlobalSettingsSearchEntry> = globalSettingsSearchEntries

/**
 * Shared animated wrapper that smoothly shrinks a full-width Settings search pill horizontally
 * toward the trailing edge and up into the pinned top-right search button as [collapseProgress]
 * advances from `0f` to `1f`.
 */
@Composable
fun CollapsibleSettingsSearchPillContainer(
    collapseProgress: Float,
    shape: Shape,
    containerColor: Color,
    border: BorderStroke? = null,
    surfaceModifier: Modifier = Modifier,
    leadingIconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier,
    content: @Composable (textAndMicAlpha: Float) -> Unit
) {
    val p = collapseProgress.coerceIn(0f, 1f)
    val easedP = FastOutSlowInEasing.transform(p)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val fullWidth = maxWidth
        val widthProgress = (easedP / 0.80f).coerceIn(0f, 1f)
        val currentWidth = lerp(fullWidth, 48.dp, widthProgress)
        // Fade text & mic out smoothly BEFORE the pill shrinks past ~65% width so content never wraps or crushes
        val textAndMicAlpha = (1f - easedP / 0.34f).coerceIn(0f, 1f)
        val badgeIconAlpha = ((easedP - 0.14f) / 0.22f).coerceIn(0f, 1f)
        val pillScale = androidx.compose.ui.util.lerp(1f, 0.86f, ((easedP - 0.45f) / 0.35f).coerceIn(0f, 1f))
        val pillAlpha = (1f - ((easedP - 0.56f) / 0.24f)).coerceIn(0f, 1f)
        val heightFactor = (1f - ((easedP - 0.52f) / 0.48f)).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val h = if (p <= 0.001f) {
                        placeable.height
                    } else {
                        (placeable.height * heightFactor).roundToInt().coerceAtLeast(0)
                    }
                    layout(placeable.width, h) {
                        placeable.placeRelative(0, 0)
                    }
                },
            contentAlignment = Alignment.TopEnd
        ) {
            Surface(
                shape = shape,
                color = containerColor,
                border = border,
                modifier = Modifier
                    .width(currentWidth)
                    .graphicsLayer {
                        alpha = pillAlpha
                        scaleX = pillScale
                        scaleY = pillScale
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f)
                    }
                    .clip(shape)
                    .then(surfaceModifier)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().clipToBounds(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(modifier = Modifier.requiredWidth(fullWidth)) {
                        content(textAndMicAlpha)
                    }
                    if (badgeIconAlpha > 0.005f) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = leadingIconTint,
                            modifier = Modifier
                                .padding(start = lerp(16.dp, 14.dp, widthProgress))
                                .size(20.dp)
                                .graphicsLayer { alpha = badgeIconAlpha }
                        )
                    }
                }
            }
        }
    }
}

/**
 * A "Search settings" box that can be dropped as the first item on any settings page (main
 * Settings screen included, in principle, though it has its own richer local search). Typing
 * here searches every setting across every settings page; tapping a result navigates straight
 * to it (or back to the main Settings screen with that row highlighted, if it lives there).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsSearchEntryPoint(navigator: DestinationsNavigator, modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    val entries = globalSettingsSearchEntries
    val filtered = remember(query) {
        val q = query.trim()
        if (q.isBlank()) emptyList()
        else entries.filter {
            com.modiprincekr.thedialer.controller.util.matchesFuzzySearch(it.title, q) ||
                    com.modiprincekr.thedialer.controller.util.matchesFuzzySearch(it.subtitle, q)
        }.take(8)
    }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = androidx.compose.ui.platform.LocalContext.current

    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val searchController = LocalSettingsSearchController.current
    val collapseProgress = LocalSettingsSearchCollapseProgress.current

    DisposableEffect(searchController) {
        searchController?.hasSearchBar = true
        searchController?.focusSearchAction = {
            scope.launch {
                searchController.resetScroll(smoothHero = true)
                runCatching { bringIntoViewRequester.bringIntoView() }
                runCatching { focusRequester.requestFocus() }
                keyboardController?.show()
            }
        }
        onDispose {
            searchController?.hasSearchBar = false
            searchController?.isSearchActive = false
            searchController?.focusSearchAction = null
        }
    }
    LaunchedEffect(isFocused, query) {
        searchController?.isSearchActive = isFocused || query.isNotBlank()
    }

    val prefs: PreferenceManager = koinInject()
    val settingsState by prefs.settingsChanged.collectAsState()
    val settingsSearchHistory = remember(settingsState) {
        SearchHistoryManager.getHistory(prefs, SearchHistoryManager.Type.SETTINGS)
    }
    fun saveQuery(q: String = query) {
        if (q.isNotBlank()) {
            SearchHistoryManager.addHistory(prefs, SearchHistoryManager.Type.SETTINGS, q)
        }
    }

    val startVoiceSearch = com.modiprincekr.thedialer.controller.util.rememberAdaptiveVoiceSearchAction { spokenText ->
        query = spokenText
        saveQuery(spokenText)
    }

    val settingsSearchGlassState = rememberElementLiquidBlurState(
        lgKey = PreferenceManager.KEY_LG_SETTINGS_TOP_BAR,
        blurKey = PreferenceManager.KEY_BLUR_SETTINGS_TOP_BAR,
        defaultElementEnabled = false,
        backdrop = null
    )
    val appLook = LocalAppLook.current
    val useGlass = LocalEyeOsLiquidGlass.current
    val isOxygenGlass = appLook == AppLook.OXYGEN_OS && useGlass
    val isEyeOsGlass = appLook == AppLook.FROSTED_EYEOS_GLASS
    val isEyeOsDark = eyeOsIsDark()
    val useGlass3dSearch = settingsSearchGlassState.isFeatureToggledOn || isOxygenGlass || (isEyeOsGlass && useGlass)
    val appRoundness = LocalCardCornerRadius.current.value.coerceAtLeast(0f).dp
    val searchShape = RoundedCornerShape(appRoundness)

    val containerBg = when {
        useGlass3dSearch -> Color.Transparent
        isEyeOsGlass -> if (isEyeOsDark) EyeOsColors.DarkCard else EyeOsColors.LightSecondaryFill
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val glassModifier = if (useGlass3dSearch) {
        Modifier.glass3dSurface(shape = searchShape, config = settingsSearchGlassState.glass3dConfig, isDark = settingsSearchGlassState.isDark)
    } else {
        Modifier
    }
    val surfaceBorder = if (useGlass3dSearch) null
    else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

    Column(modifier = modifier.fillMaxWidth().bringIntoViewRequester(bringIntoViewRequester)) {
        CollapsibleSettingsSearchPillContainer(
            collapseProgress = collapseProgress,
            shape = searchShape,
            containerColor = containerBg,
            border = surfaceBorder,
            surfaceModifier = glassModifier,
            leadingIconTint = MaterialTheme.colorScheme.onSurfaceVariant
        ) { textAndMicAlpha ->
            AnimatedTypingBasicTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { isFocused = it.isFocused }
                    .graphicsLayer { alpha = textAndMicAlpha },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Search
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onSearch = {
                        saveQuery()
                        keyboardController?.hide()
                    }
                ),
                singleLine = true,
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    "Search settings",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            innerTextField()
                        }
                        AnimatedVisibility(visible = query.isNotEmpty(), enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                        IconButton(onClick = {
                            startVoiceSearch()
                        }) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = isFocused && query.isBlank() && settingsSearchHistory.isNotEmpty(),
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(250)) +
                    androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(300)),
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200)) +
                    androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(250))
        ) {
            Column {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
                SearchHistorySection(
                    history = settingsSearchHistory,
                    onItemClick = { item ->
                        query = item
                        saveQuery(item)
                    },
                    onRemoveItem = { item ->
                        com.modiprincekr.thedialer.controller.util.SearchHistoryManager.removeHistoryItem(
                            prefs,
                            com.modiprincekr.thedialer.controller.util.SearchHistoryManager.Type.SETTINGS,
                            item
                        )
                    },
                    onClearAll = {
                        com.modiprincekr.thedialer.controller.util.SearchHistoryManager.clearHistory(
                            prefs,
                            com.modiprincekr.thedialer.controller.util.SearchHistoryManager.Type.SETTINGS
                        )
                    }
                )
            }
        }

        if (query.isNotBlank()) {
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "No settings found for \"$query\"",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                RivoExpressiveCard {
                    filtered.forEachIndexed { index, entry ->
                        RivoListItem(
                            headline = entry.title,
                            supporting = entry.subtitle,
                            leadingIcon = entry.icon,
                            iconContainerColor = entry.iconContainerColor,
                            trailingIcon = Icons.Default.ChevronRight,
                            onClick = {
                                saveQuery()
                                keyboardController?.hide()
                                focusManager.clearFocus(force = true)
                                if (entry.navigateTo != null) {
                                    entry.navigateTo.invoke(navigator)
                                } else {
                                    navigator.navigate(SettingsScreenDestination(highlightKey = entry.key))
                                }
                            }
                        )
                        if (index < filtered.size - 1) CardDivider()
                    }
                }
            }
        }
    }
}
