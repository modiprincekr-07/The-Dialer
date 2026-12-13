package com.modiprincekr.thedialer.view.screen.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Note
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.coolappstore.everdialer.by.svhp.feature.AppFeatures
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.*
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun NotesSettingsScreen(
    navigator: DestinationsNavigator,
    highlightKey: String? = null
) {
    val prefs = koinInject<PreferenceManager>()
    var highlightedKey by remember { mutableStateOf(highlightKey) }
    var integrateNotes by remember {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_INTEGRATE_NOTES, true))
    }
    var deleteNotesWithRecording by remember {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_DELETE_NOTES_WITH_RECORDING, false))
    }

    com.modiprincekr.thedialer.view.components.RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "Notes",
                onBackClick = { navigator.navigateUp() }
            )
        }
    ) { padding ->
        val navBarBottom = maxOf(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(), padding.calculateBottomPadding())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (AppFeatures.isCallRecorderAvailable) {
                RivoAnimatedSection(delayMs = 0L) {
                    Column {
                        Text(
                            "Notes Integration",
                            style = MaterialTheme.typography.labelLarge,
                            color = rivoHeadingColor(),
                            modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                        )
                        RivoExpressiveCard {
                            RivoCollapsibleSwitchItem(
                                headline = "Integrate Notes Section",
                                supporting = if (integrateNotes)
                                    "Call recording notes stay separate from the app's Notes section"
                                else
                                    "Call recording notes are merged into the app's Notes section",
                                leadingIcon = Icons.Default.Note,
                                iconContainerColor = Color(0xFFE53935),
                                checked = integrateNotes,
                                modifier = Modifier.settingsSearchHighlight("integrate_notes", highlightedKey) { highlightedKey = null },
                                onCheckedChange = {
                                    integrateNotes = it
                                    prefs.setBoolean(PreferenceManager.KEY_INTEGRATE_NOTES, it)
                                },
                                subContent = if (integrateNotes) {
                                    {
                                        CardDivider()
                                        RivoSwitchListItem(
                                            headline = "Delete Notes With Recording",
                                            supporting = "Also delete the linked note in Notes when its call recording is deleted",
                                            leadingIcon = Icons.Default.DeleteSweep,
                                            iconContainerColor = Color(0xFF6D4C41),
                                            checked = deleteNotesWithRecording,
                                            modifier = Modifier.settingsSearchHighlight("delete_notes_with_recording", highlightedKey) { highlightedKey = null },
                                            onCheckedChange = {
                                                deleteNotesWithRecording = it
                                                prefs.setBoolean(PreferenceManager.KEY_DELETE_NOTES_WITH_RECORDING, it)
                                            }
                                        )
                                    }
                                } else null
                            )
                        }
                    }
                }
            }

            RivoAnimatedSection(delayMs = 40L) {
                SwipeActionConfigSection(sectionKey = "notes")
            }
        }
    }
}
