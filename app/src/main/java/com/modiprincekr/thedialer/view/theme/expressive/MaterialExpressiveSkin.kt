package com.modiprincekr.thedialer.view.theme.expressive

import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.modiprincekr.thedialer.liquidglass.glass3dSurface
import com.modiprincekr.thedialer.view.components.rememberMasterGlass3dState
import com.modiprincekr.thedialer.view.theme.AppBarMode
import com.modiprincekr.thedialer.view.theme.LocalAppBarMode

/**
 * Authentic Google Material 3 Expressive design tokens, warm tonal color schemes,
 * grouped list shapes, motion helpers, and top app bars strictly scoped to
 * `AppLook.MATERIAL_EXPRESSIVE`.
 */
object MaterialExpressiveTokens {
    val ScreenHorizontalPadding = 16.dp
    val GroupInnerGap = 2.dp
    val SectionGap = 16.dp
    val OuterCorner = 18.dp
    val InnerCorner = 4.dp
    val TopBarCollapsedHeight = 64.dp
    val TopBarExpandedHeight = 124.dp
}

val MaterialExpressiveWarmDarkScheme = darkColorScheme(
    primary = Color(0xFFFFB2BE),
    onPrimary = Color(0xFF561D2B),
    primaryContainer = Color(0xFF733342),
    onPrimaryContainer = Color(0xFFFFD9DF),
    inversePrimary = Color(0xFF8E4959),
    secondary = Color(0xFFE4BDC3),
    onSecondary = Color(0xFF43292F),
    secondaryContainer = Color(0xFF5B3F45),
    onSecondaryContainer = Color(0xFFFFD9DF),
    tertiary = Color(0xFFECBE91),
    onTertiary = Color(0xFF462A09),
    tertiaryContainer = Color(0xFF60401E),
    onTertiaryContainer = Color(0xFFFFDCBC),
    background = Color(0xFF1A1113),
    onBackground = Color(0xFFF0DEE0),
    surface = Color(0xFF1A1113),
    onSurface = Color(0xFFF0DEE0),
    surfaceVariant = Color(0xFF524346),
    onSurfaceVariant = Color(0xFFD6C2C5),
    surfaceDim = Color(0xFF1A1113),
    surfaceBright = Color(0xFF423739),
    surfaceContainerLowest = Color(0xFF140C0E),
    surfaceContainerLow = Color(0xFF22191B),
    surfaceContainer = Color(0xFF271D1F),
    surfaceContainerHigh = Color(0xFF32272A),
    surfaceContainerHighest = Color(0xFF3D3234),
    outline = Color(0xFF9F8C8F),
    outlineVariant = Color(0xFF524346),
    inverseSurface = Color(0xFFF0DEE0),
    inverseOnSurface = Color(0xFF382E30),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val MaterialExpressiveWarmLightScheme = lightColorScheme(
    primary = Color(0xFF8E4959),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF3B0718),
    inversePrimary = Color(0xFFFFB2BE),
    secondary = Color(0xFF75565C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD9DF),
    onSecondaryContainer = Color(0xFF2B151A),
    tertiary = Color(0xFF7A5733),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCBC),
    onTertiaryContainer = Color(0xFF2C1600),
    background = Color(0xFFFFF8F7),
    onBackground = Color(0xFF22191B),
    surface = Color(0xFFFFF8F7),
    onSurface = Color(0xFF22191B),
    surfaceVariant = Color(0xFFF3DDE0),
    onSurfaceVariant = Color(0xFF524346),
    surfaceDim = Color(0xFFE7D6D8),
    surfaceBright = Color(0xFFFFF8F7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF0F2),
    surfaceContainer = Color(0xFFFAEAEB),
    surfaceContainerHigh = Color(0xFFF4E4E6),
    surfaceContainerHighest = Color(0xFFEEE0E1),
    outline = Color(0xFF847376),
    outlineVariant = Color(0xFFD6C2C5),
    inverseSurface = Color(0xFF382E30),
    inverseOnSurface = Color(0xFFFEEDEE),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

val MaterialExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Computes M3 Expressive grouped/segmented list item corners:
 * larger outer corners (`18.dp`) on the first/last item and subtle inner corners (`4.dp`)
 * between adjacent items of the same section.
 */
fun expressiveGroupedItemShape(
    index: Int,
    count: Int,
    outerRadius: Dp = MaterialExpressiveTokens.OuterCorner,
    innerRadius: Dp = MaterialExpressiveTokens.InnerCorner
): RoundedCornerShape {
    if (count <= 1) return RoundedCornerShape(outerRadius)
    val isFirst = index == 0
    val isLast = index == count - 1
    return RoundedCornerShape(
        topStart = if (isFirst) outerRadius else innerRadius,
        topEnd = if (isFirst) outerRadius else innerRadius,
        bottomStart = if (isLast) outerRadius else innerRadius,
        bottomEnd = if (isLast) outerRadius else innerRadius
    )
}

@Composable
fun rememberExpressiveReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

fun <T> expressiveSpatialSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
    if (reducedMotion) snap()
    else spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)

fun <T> expressiveFastSpatialSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
    if (reducedMotion) snap()
    else spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium)

/**
 * Authentic M3 Expressive Top App Bar:
 * - Navigation (`←`) always leads in the top 64.dp app bar row (never below the title).
 * - Trailing actions sit cleanly on the right of the top bar row as uniform circular buttons.
 * - In One-Handed mode (when there is no back button), smoothly collapses from a warm
 *   `headlineMedium` expanded title row (`120.dp`) to a compact `64.dp` `titleLarge` bar.
 * - In Compact mode or sub-screens with back navigation, renders a crisp `64.dp` top bar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MaterialExpressiveTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    collapseFraction: Float = 0f,
    appBarMode: AppBarMode = LocalAppBarMode.current,
    onBackClick: (() -> Unit)? = null,
    onTitleLongClick: (() -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val useTwoRow = appBarMode == AppBarMode.ONE_HANDED && onBackClick == null
    val effectiveCollapse = if (useTwoRow) collapseFraction.coerceIn(0f, 1f) else 1f

    val titleGesture = if (onTitleLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onTitleLongClick()
            }
        )
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        if (!useTwoRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(MaterialExpressiveTokens.TopBarCollapsedHeight)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBackClick != null) {
                    val backGlassState = rememberMasterGlass3dState(backdrop = null)
                    val useBackGlass = backGlassState.isFeatureToggledOn
                    FilledTonalIconButton(
                        onClick = onBackClick,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (useBackGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .then(
                                if (useBackGlass) {
                                    Modifier.glass3dSurface(
                                        shape = CircleShape,
                                        config = backGlassState.glass3dConfig,
                                        isDark = backGlassState.isDark
                                    )
                                } else Modifier
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                } else {
                    Spacer(Modifier.width(4.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(titleGesture),
                    verticalArrangement = Arrangement.Center
                ) {
                    if (titleContent != null && title.isBlank()) {
                        ProvideTextStyle(
                            MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            titleContent()
                        }
                    } else {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (actions != null) {
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        content = actions
                    )
                }
            }
        } else {
            val expandedExtraHeight = lerp(48.dp, 0.dp, effectiveCollapse)
            val collapsedTitleAlpha = ((effectiveCollapse - 0.55f) / 0.45f).coerceIn(0f, 1f)
            val expandedTitleAlpha = (1f - effectiveCollapse * 1.4f).coerceIn(0f, 1f)
            val scaledStyle = lerp(
                MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                effectiveCollapse
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                // Top action row (64.dp) — actions stay anchored cleanly at the top-right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MaterialExpressiveTokens.TopBarCollapsedHeight)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(titleGesture),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (collapsedTitleAlpha > 0.01f) {
                            if (titleContent != null && title.isBlank()) {
                                ProvideTextStyle(
                                    MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = collapsedTitleAlpha)
                                    )
                                ) {
                                    titleContent()
                                }
                            } else {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = collapsedTitleAlpha),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (actions != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            content = actions
                        )
                    }
                }

                // Collapsible expanded title row (scales cleanly down to 0.dp)
                if (expandedExtraHeight > 1.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(expandedExtraHeight)
                            .padding(horizontal = 16.dp)
                            .then(titleGesture),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column(
                            modifier = Modifier.padding(bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (titleContent != null && title.isBlank()) {
                                ProvideTextStyle(
                                    scaledStyle.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = expandedTitleAlpha)
                                    )
                                ) {
                                    titleContent()
                                }
                            } else {
                                Text(
                                    text = title,
                                    style = scaledStyle,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = expandedTitleAlpha),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = expandedTitleAlpha),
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

/**
 * Renders a connected M3 Expressive grouped settings/control section where
 * consecutive rows live in separate tonal containers with a tight `2.dp` inner
 * gap, `18.dp` outer corners on the first/last rows, and `4.dp` inner corners.
 */
@Composable
fun MaterialExpressiveGroupedSection(
    rows: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier
) {
    if (rows.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        rows.forEachIndexed { index, row ->
            Surface(
                shape = expressiveGroupedItemShape(
                    index = index,
                    count = rows.size,
                    outerRadius = 18.dp,
                    innerRadius = 4.dp
                ),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                row()
            }
        }
    }
}
