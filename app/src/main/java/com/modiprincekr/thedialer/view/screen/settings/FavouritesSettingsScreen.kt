package com.modiprincekr.thedialer.view.screen.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoCollapsibleSwitchItem
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoIconBox
import com.modiprincekr.thedialer.view.components.RivoSwitchListItem
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.components.rivoHeadingColor
import com.modiprincekr.thedialer.view.components.settingsSearchHighlight
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject
import androidx.compose.material3.HorizontalDivider

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun FavouritesSettingsScreen(
    navigator: DestinationsNavigator,
    highlightKey: String? = null
) {
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    var highlightedKey by remember { mutableStateOf(highlightKey) }

    var favouritesLayoutStyle by remember(settingsVer) {
        mutableStateOf(prefs.getFavouritesLayoutStyle())
    }
    val hideRecentsFavourites = remember(settingsVer) {
        prefs.isHideRecentsFavourites()
    }
    val recentsStartupState = remember(settingsVer) {
        prefs.getRecentsFavouritesStartupState()
    }
    val recentsAutoScroll = remember(settingsVer) {
        prefs.isRecentsFavouritesAutoScroll()
    }

    com.modiprincekr.thedialer.view.components.RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "Favourites",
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
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    top = padding.calculateTopPadding() + 16.dp,
                    end = 16.dp,
                    bottom = 16.dp + navBarBottom
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            RivoAnimatedSection(delayMs = 0L) {
                Column {
                    Text(
                        "Favourite Layout Styles",
                        style = MaterialTheme.typography.labelLarge,
                        color = rivoHeadingColor(),
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                    )
                    RivoExpressiveCard(
                        modifier = Modifier.settingsSearchHighlight("favorites_in_list", highlightedKey) { highlightedKey = null }
                    ) {
                        val layoutOptions = listOf(
                            Triple(
                                PreferenceManager.FAVOURITES_LAYOUT_PHOTO_CARDS,
                                "Photo Cards",
                                "3-column uniform photo cards with call button"
                            ),
                            Triple(
                                PreferenceManager.FAVOURITES_LAYOUT_LIST_VIEW,
                                "List View",
                                "Vertical contact rows with swipe actions"
                            ),
                            Triple(
                                PreferenceManager.FAVOURITES_LAYOUT_BENTO,
                                "Bento Collage",
                                "Asymmetric organic photo & circle mosaic"
                            )
                        )
                        layoutOptions.forEachIndexed { index, (styleId, title, subtitle) ->
                            val isSelected = favouritesLayoutStyle == styleId
                            val icon = when (styleId) {
                                PreferenceManager.FAVOURITES_LAYOUT_LIST_VIEW -> Icons.Outlined.FormatListBulleted
                                PreferenceManager.FAVOURITES_LAYOUT_BENTO -> Icons.Outlined.Dashboard
                                else -> Icons.Outlined.GridView
                            }
                            val iconBg = when (styleId) {
                                PreferenceManager.FAVOURITES_LAYOUT_LIST_VIEW -> Color(0xFFE91E63)
                                PreferenceManager.FAVOURITES_LAYOUT_BENTO -> Color(0xFF7E57C2)
                                else -> Color(0xFF2196F3)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        favouritesLayoutStyle = styleId
                                        prefs.setFavouritesLayoutStyle(styleId)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                RivoIconBox(
                                    icon = icon,
                                    iconContainerColor = iconBg
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        favouritesLayoutStyle = styleId
                                        prefs.setFavouritesLayoutStyle(styleId)
                                    }
                                )
                            }
                            if (index < layoutOptions.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }

            RivoAnimatedSection(delayMs = 30L) {
                SwipeActionConfigSection(sectionKey = "favourites")
            }

            RivoAnimatedSection(delayMs = 60L) {
                Column {
                    Text(
                        "Recents Favourites",
                        style = MaterialTheme.typography.labelLarge,
                        color = rivoHeadingColor(),
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                    )
                    RivoExpressiveCard {
                        RivoCollapsibleSwitchItem(
                            headline = "Hide favourite contacts from Recents",
                            supporting = "Completely hide the Favourites strip on the Recents screen",
                            leadingIcon = Icons.Outlined.VisibilityOff,
                            iconContainerColor = Color(0xFFE91E63),
                            checked = hideRecentsFavourites,
                            modifier = Modifier.settingsSearchHighlight("hide_recents_favourites", highlightedKey) { highlightedKey = null },
                            onCheckedChange = { prefs.setHideRecentsFavourites(it) },
                            subContent = if (!hideRecentsFavourites) {
                                {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .settingsSearchHighlight("recents_favourites_startup_state", highlightedKey) { highlightedKey = null }
                                            .padding(top = 12.dp, bottom = 4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                        ) {
                                            RivoIconBox(
                                                icon = Icons.Outlined.UnfoldLess,
                                                iconContainerColor = Color(0xFFFF9800)
                                            )
                                            Spacer(Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Recents Favourites startup state",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = when (recentsStartupState) {
                                                        PreferenceManager.RECENTS_FAVS_STARTUP_ALWAYS_COLLAPSED -> "Always collapsed"
                                                        PreferenceManager.RECENTS_FAVS_STARTUP_REMEMBER_LAST -> "Remember last state"
                                                        else -> "Always expanded"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        RecentsFavouritesRadioRow(
                                            title = "Always expanded",
                                            subtitle = "Favourites bar opens expanded every time the app launches",
                                            selected = recentsStartupState == PreferenceManager.RECENTS_FAVS_STARTUP_ALWAYS_EXPANDED,
                                            onClick = {
                                                prefs.setRecentsFavouritesStartupState(PreferenceManager.RECENTS_FAVS_STARTUP_ALWAYS_EXPANDED)
                                            }
                                        )
                                        RecentsFavouritesRadioRow(
                                            title = "Always collapsed",
                                            subtitle = "Favourites bar starts collapsed on launch and expands when tapped",
                                            selected = recentsStartupState == PreferenceManager.RECENTS_FAVS_STARTUP_ALWAYS_COLLAPSED,
                                            onClick = {
                                                prefs.setRecentsFavouritesStartupState(PreferenceManager.RECENTS_FAVS_STARTUP_ALWAYS_COLLAPSED)
                                            }
                                        )
                                        RecentsFavouritesRadioRow(
                                            title = "Remember last state",
                                            subtitle = "Restore your last expanded or collapsed state on next launch",
                                            selected = recentsStartupState == PreferenceManager.RECENTS_FAVS_STARTUP_REMEMBER_LAST,
                                            onClick = {
                                                prefs.setRecentsFavouritesStartupState(PreferenceManager.RECENTS_FAVS_STARTUP_REMEMBER_LAST)
                                            }
                                        )
                                    }

                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    RivoSwitchListItem(
                                        headline = "Horizontally moving favourite contacts",
                                        supporting = "Smoothly auto-scroll Recents favourites from right to left",
                                        leadingIcon = Icons.Outlined.Animation,
                                        iconContainerColor = Color(0xFF9C27B0),
                                        checked = recentsAutoScroll,
                                        modifier = Modifier.settingsSearchHighlight("recents_favourites_auto_scroll", highlightedKey) { highlightedKey = null },
                                        onCheckedChange = { prefs.setRecentsFavouritesAutoScroll(it) }
                                    )
                                }
                            } else null
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentsFavouritesRadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
