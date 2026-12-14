package com.modiprincekr.thedialer.view.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.UiSoundEvent
import com.modiprincekr.thedialer.controller.util.UiSoundManager
import com.modiprincekr.thedialer.controller.util.tr
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.EyeOsColors
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.LocalEyeOsLiquidGlass
import com.modiprincekr.thedialer.view.theme.eyeOsGlassPill
import com.modiprincekr.thedialer.view.theme.eyeOsIsDark
import com.modiprincekr.thedialer.view.theme.OxygenOsColors
import com.modiprincekr.thedialer.view.theme.oxygenGlass
import com.modiprincekr.thedialer.view.theme.oxygenOsIsDark
import org.koin.compose.koinInject

/**
 * Unified search bar component used across both the resting main screen (pill mode)
 * and the active search screen (editable mode).
 *
 * Sharing this single component guarantees identical pill shape, height (52.dp),
 * typography, theme colors, and seamless icon transitions without hardcoded discrepancies.
 */
@Composable
fun AppSearchBar(
    modifier: Modifier = Modifier,
    isEditable: Boolean = false,
    query: TextFieldValue = TextFieldValue(""),
    onQueryChange: (TextFieldValue) -> Unit = {},
    placeholderText: String = tr("Search in The Dialer"),
    onSearchBarClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    onClearClick: (() -> Unit)? = null,
    onVoiceClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    onSearchAction: (() -> Unit)? = null,
    animProgress: Float = 1f,
    interactionSource: MutableInteractionSource? = null,
    onGloballyPositioned: ((LayoutCoordinates) -> Unit)? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(settingsVer, isDark) { prefs.isSaturatedForTheme(isDark) }
    val isSaturatedContainer = remember(settingsVer) { prefs.getSaturatedTarget() == PreferenceManager.SATURATED_TARGET_CONTAINER }
    val isBackgroundTarget = remember(settingsVer) { prefs.getSaturatedTarget() == PreferenceManager.SATURATED_TARGET_BACKGROUND }

    val searchBarBg = if (isSaturatedActive && isSaturatedContainer) {
        MaterialTheme.colorScheme.primary
    } else if (isSaturatedActive && isBackgroundTarget) {
        if (isDark) Color.Black else Color.White
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val searchBarFg = if (isSaturatedActive && isSaturatedContainer) {
        if (isDark) Color.Black else MaterialTheme.colorScheme.onPrimary
    } else if (isSaturatedActive && isBackgroundTarget) {
        if (isDark) Color.White else Color(0xFF111827)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val searchBarPlaceholder = if (isSaturatedActive && isSaturatedContainer) {
        (if (isDark) Color.Black else MaterialTheme.colorScheme.onPrimary).copy(alpha = 0.7f)
    } else if (isSaturatedActive && isBackgroundTarget) {
        (if (isDark) Color.White else Color(0xFF111827)).copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val defaultSource = remember { MutableInteractionSource() }
    val activeSource = interactionSource ?: defaultSource
    val searchPressed by activeSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (!isEditable && searchPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "appSearchBarPressScale"
    )
    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    val isOxygenOsLook = LocalAppLook.current == AppLook.OXYGEN_OS
    val isEyeOsLiquidGlass = isEyeOsGlass && LocalEyeOsLiquidGlass.current
    val isEyeOsDark = eyeOsIsDark()
    val useEyeOsSearchPill = isEyeOsGlass && !(isSaturatedActive && (isSaturatedContainer || isBackgroundTarget))
    val useGlassSearchPill = useEyeOsSearchPill && isEyeOsLiquidGlass
    val resolvedSearchBg = when {
        isOxygenOsLook -> Color.Transparent
        useEyeOsSearchPill && !isEyeOsLiquidGlass ->
            if (isEyeOsDark) EyeOsColors.DarkCard else EyeOsColors.LightSecondaryFill
        else -> searchBarBg
    }
    val resolvedSearchFg = when {
        isOxygenOsLook -> if (isEditable) com.modiprincekr.thedialer.view.theme.OxygenOsColors.primaryTextColor(isDark) else com.modiprincekr.thedialer.view.theme.OxygenOsColors.DarkSecondaryText
        useEyeOsSearchPill -> if (isEditable) MaterialTheme.colorScheme.onSurface else EyeOsColors.MutedGray
        else -> searchBarFg
    }
    val resolvedPlaceholder = if (isOxygenOsLook) {
        com.modiprincekr.thedialer.view.theme.OxygenOsColors.DarkSecondaryText
    } else if (useEyeOsSearchPill) {
        EyeOsColors.MutedGray
    } else {
        searchBarPlaceholder
    }

    Surface(
        onClick = { onSearchBarClick?.invoke() },
        enabled = (!isEditable && onSearchBarClick != null),
        modifier = modifier
            .height(if (isEyeOsGlass || isOxygenOsLook) 48.dp else 52.dp)
            .scale(pressScale)
            .then(
                if (onGloballyPositioned != null) Modifier.onGloballyPositioned(onGloballyPositioned)
                else Modifier
            )
            .then(
                when {
                    isOxygenOsLook -> Modifier.oxygenGlass(shape = CircleShape, isDark = isDark, elevated = isEditable)
                    useGlassSearchPill -> Modifier.eyeOsGlassPill(elevated = isEditable, useLiquidGlass = true)
                    else -> Modifier
                }
            ),
        shape = CircleShape,
        color = if (useGlassSearchPill) Color.Transparent else resolvedSearchBg,
        shadowElevation = 0.dp,
        interactionSource = activeSource
    ) {
        if (!isEditable) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = resolvedSearchFg
                )
                Text(
                    text = placeholderText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = resolvedSearchFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onVoiceClick != null) {
                    IconButton(onClick = onVoiceClick) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice Search",
                            tint = resolvedSearchFg
                        )
                    }
                }
            }
        } else {
            var searchFieldFocused by remember { mutableStateOf(false) }
            AnimatedTypingBasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .onFocusChanged { st ->
                        if (st.isFocused && !searchFieldFocused) {
                            UiSoundManager.play(context, UiSoundEvent.SEARCH_FOCUS)
                        }
                        searchFieldFocused = st.isFocused
                    },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = resolvedSearchFg,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(
                    onSearch = { onSearchAction?.invoke() }
                ),
                singleLine = true,
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 4.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            UiSoundManager.play(context, UiSoundEvent.CLICK_TAP)
                            onBackClick?.invoke()
                        }) {
                            val iconRotation = lerp(-90f, 0f, animProgress)
                            Icon(
                                imageVector = if (animProgress < 0.35f) Icons.Default.Search else Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = resolvedSearchFg,
                                modifier = Modifier.graphicsLayer { rotationZ = iconRotation }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.text.isEmpty()) {
                                Text(
                                    text = if (animProgress < 0.35f) placeholderText else tr("Search in The Dialer"),
                                    color = resolvedPlaceholder,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                        if (query.text.isNotEmpty() && onClearClick != null) {
                            IconButton(onClick = {
                                UiSoundManager.play(context, UiSoundEvent.CLICK_TAP)
                                onClearClick()
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = resolvedSearchFg)
                            }
                        }
                        if (onVoiceClick != null) {
                            IconButton(onClick = onVoiceClick) {
                                Icon(Icons.Default.Mic, contentDescription = "Voice Search", tint = resolvedSearchFg)
                            }
                        }
                    }
                }
            )
        }
    }
}
