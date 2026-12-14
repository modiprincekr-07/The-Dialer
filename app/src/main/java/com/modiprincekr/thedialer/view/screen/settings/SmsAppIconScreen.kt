package com.modiprincekr.thedialer.view.screen.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.RivoSettingsScaffold
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject

internal const val DEFAULT_SMS_APP_ICON_KEY = "custom_5"

internal data class LauncherIconOption(
    val key: String,
    val label: String,
    @DrawableRes val previewRes: Int
)

private val SMS_ICON_ALIAS_SUFFIXES = linkedMapOf(
    "custom_5" to "_Custom5",
    "custom_4" to "_Custom4",
    "custom_3" to "_Custom3",
    "custom_2" to "_Custom2",
    "custom_1" to "_Custom1"
)

internal fun normalizeSmsAppIconKey(iconKey: String?): String =
    if (iconKey != null && iconKey in SMS_ICON_ALIAS_SUFFIXES) iconKey else DEFAULT_SMS_APP_ICON_KEY

internal fun getSmsAppIconDisplayName(iconKey: String?): String = when (normalizeSmsAppIconKey(iconKey)) {
    "custom_4" -> "Jellyfish Glass"
    "custom_3" -> "Liquid Frost"
    "custom_2" -> "Obsidian 3D"
    "custom_1" -> "Emerald 3D"
    else -> "Plush Blue"
}

internal fun buildSmsIcons(): List<LauncherIconOption> = listOf(
    LauncherIconOption("custom_5", "Plush Blue", R.drawable.ic_sms_custom_5),
    LauncherIconOption("custom_4", "Jellyfish Glass", R.drawable.ic_sms_custom_4),
    LauncherIconOption("custom_3", "Liquid Frost", R.drawable.ic_sms_custom_3),
    LauncherIconOption("custom_2", "Obsidian 3D", R.drawable.ic_sms_custom_2),
    LauncherIconOption("custom_1", "Emerald 3D", R.drawable.ic_sms_custom_1)
)

internal fun syncLauncherAliasComponents(
    context: Context,
    allAliasComponentNames: List<String>,
    targetAliasComponentName: String,
    enabled: Boolean
) {
    val pm = context.packageManager
    for (aliasComponentStr in allAliasComponentNames) {
        try {
            val shouldEnable = enabled && (aliasComponentStr == targetAliasComponentName)
            val newState = if (shouldEnable) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            val componentName = ComponentName(context.packageName, aliasComponentStr)
            if (pm.getComponentEnabledSetting(componentName) != newState) {
                pm.setComponentEnabledSetting(componentName, newState, PackageManager.DONT_KILL_APP)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

internal fun updateSmsLauncherAliasFull(
    context: Context,
    enabled: Boolean,
    appName: String,
    iconKey: String
) {
    val nameKeyMap = mapOf(
        "The SMS" to "EverSms",
        "The Messages" to "EverMessages",
        "Ever SMS" to "EverSms",
        "Ever Messages" to "EverMessages",
        "SMS" to "Sms",
        "Messages" to "Messages",
        "Chats" to "Chats"
    )
    val normalizedIconKey = normalizeSmsAppIconKey(iconKey)
    val nameSuffix = nameKeyMap[appName] ?: "EverSms"
    val iconSuffix = SMS_ICON_ALIAS_SUFFIXES[normalizedIconKey] ?: "_Custom5"
    val targetAlias = "${context.packageName}.SmsLauncherAlias${nameSuffix}${iconSuffix}"

    val allCandidates = nameKeyMap.values.distinct().flatMap { curNameSuffix ->
        SMS_ICON_ALIAS_SUFFIXES.values.map { curIconSuffix ->
            "${context.packageName}.SmsLauncherAlias${curNameSuffix}${curIconSuffix}"
        }
    }
    syncLauncherAliasComponents(context, allCandidates, targetAlias, enabled)
}

internal fun loadLauncherBitmapFromRes(context: Context, resId: Int): Bitmap? {
    if (resId == 0) return null
    return try {
        val drawable = context.resources.getDrawable(resId, context.theme)
        when (drawable) {
            is BitmapDrawable -> drawable.bitmap
            is AdaptiveIconDrawable -> {
                val bmp = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, 192, 192)
                drawable.draw(canvas)
                bmp
            }
            else -> drawable.toBitmap(192, 192)
        }
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LauncherIconGridScreen(
    title: String,
    icons: List<LauncherIconOption>,
    selectedKey: String,
    onBackClick: () -> Unit,
    onSelectIcon: (LauncherIconOption) -> Unit
) {
    val context = LocalContext.current
    val iconBitmaps = remember(icons) {
        icons.associate { entry ->
            entry.key to loadLauncherBitmapFromRes(context, entry.previewRes)?.asImageBitmap()
        }
    }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = title,
                onBackClick = onBackClick
            )
        }
    ) { padding ->
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            padding.calculateBottomPadding()
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(icons) { _, entry ->
                val isSelected = selectedKey == entry.key
                val bitmap = iconBitmaps[entry.key]

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelectIcon(entry) }
                        .padding(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        3.dp,
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(20.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = entry.label,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun SmsAppIconScreen(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()

    val icons = remember { buildSmsIcons() }
    var selectedKey by remember(settingsVer) {
        mutableStateOf(
            normalizeSmsAppIconKey(
                prefs.getString(PreferenceManager.KEY_SMS_SELECTED_APP_ICON, DEFAULT_SMS_APP_ICON_KEY)
            )
        )
    }

    LauncherIconGridScreen(
        title = "SMS App Icon",
        icons = icons,
        selectedKey = selectedKey,
        onBackClick = { navigator.navigateUp() },
        onSelectIcon = { entry ->
            selectedKey = entry.key
            prefs.setString(PreferenceManager.KEY_SMS_SELECTED_APP_ICON, entry.key)
            val smsLauncherIconEnabled =
                prefs.getBoolean(PreferenceManager.KEY_SMS_LAUNCHER_ICON_ENABLED, false)
            val smsAppName =
                prefs.getString(PreferenceManager.KEY_SMS_LAUNCHER_APP_NAME, "The SMS") ?: "The SMS"
            updateSmsLauncherAliasFull(context, smsLauncherIconEnabled, smsAppName, entry.key)
        }
    )
}
