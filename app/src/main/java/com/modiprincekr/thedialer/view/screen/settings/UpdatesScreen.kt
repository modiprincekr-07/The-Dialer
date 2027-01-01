package com.modiprincekr.thedialer.view.screen.settings

import android.app.DownloadManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.modiprincekr.thedialer.controller.util.GitChangelogHelper
import com.modiprincekr.thedialer.controller.util.UpdateNotificationManager
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.modiprincekr.thedialer.APP_VERSION
import com.modiprincekr.thedialer.GITHUB_API_RELEASES
import com.modiprincekr.thedialer.GITHUB_API_RELEASES_LIST
import com.modiprincekr.thedialer.controller.util.LatestReleaseResult
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.ReleaseInfo
import com.modiprincekr.thedialer.controller.util.canInstallUnknownApps
import com.modiprincekr.thedialer.controller.util.createUnknownSourcesIntent
import com.modiprincekr.thedialer.controller.util.enqueueApkDownload
import com.modiprincekr.thedialer.controller.util.fetchLatestReleaseResult
import com.modiprincekr.thedialer.controller.util.fetchReleaseForVersion
import com.modiprincekr.thedialer.controller.util.getApkDestinationFile
import com.modiprincekr.thedialer.controller.util.installApkAndScheduleDelete
import com.modiprincekr.thedialer.controller.util.isNewerVersion
import com.modiprincekr.thedialer.view.components.PostUpdateGuidanceRegistry
import com.modiprincekr.thedialer.view.components.rememberBottomSheetGlassState
import com.modiprincekr.thedialer.view.components.rivoGlassSheetSurface
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoListItem
import com.modiprincekr.thedialer.view.components.RivoSectionHeader
import com.modiprincekr.thedialer.view.components.RivoSwitchListItem
import com.modiprincekr.thedialer.view.components.performAppHaptic
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import kotlin.math.roundToInt

// ─── State machines ────────────────────────────────────────────────────────

private sealed class CheckState {
    object Idle : CheckState()
    object Checking : CheckState()
    data class Done(val latest: ReleaseInfo?, val isNewer: Boolean) : CheckState()
    object Failed : CheckState()
}

private sealed class DownloadState {
    object Idle : DownloadState()
    data class Confirm(val release: ReleaseInfo, val readyToInstall: Boolean) : DownloadState()
    data class Downloading(val release: ReleaseInfo, val downloadId: Long, val progress: Float) : DownloadState()
    object Failed : DownloadState()
}

private val ColorPurple  = Color(0xFF9C27B0)
private val ColorOrange  = Color(0xFFFF9800)
private val ColorBlue    = Color(0xFF2196F3)
private val ColorGreen   = Color(0xFF4CAF50)
private val ColorRed     = Color(0xFFE91E63)
private val ColorTeal    = Color(0xFF009688)
private val ColorIndigo  = Color(0xFF3F51B5)
private val ColorBluGrey = Color(0xFF607D8B)
private val ColorAmber   = Color(0xFFFFC107)
private val ColorCyan    = Color(0xFF00BCD4)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun UpdatesScreen(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val scope = rememberCoroutineScope()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    var checkState by remember { mutableStateOf<CheckState>(CheckState.Idle) }
    var downloadState by remember { mutableStateOf<DownloadState>(DownloadState.Idle) }
    var installedNotes by remember { mutableStateOf<String?>(null) }
    var installedNotesLoaded by remember { mutableStateOf(false) }
    var showCompareSheet by remember { mutableStateOf(false) }
    var pendingPermissionRelease by remember { mutableStateOf<Pair<ReleaseInfo, Boolean>?>(null) }

    fun proceedWithDownloadOrInstall(release: ReleaseInfo, readyToInstall: Boolean) {
        if (readyToInstall) {
            downloadState = DownloadState.Idle
            installApkAndScheduleDelete(context, getApkDestinationFile(context))
        } else {
            val url = release.apkUrl
            if (url != null) {
                val id = enqueueApkDownload(context, url)
                downloadState = if (id != null) DownloadState.Downloading(release, id, 0f) else DownloadState.Failed
            } else {
                downloadState = DownloadState.Failed
            }
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val pending = pendingPermissionRelease
        pendingPermissionRelease = null
        if (pending != null && canInstallUnknownApps(context)) {
            proceedWithDownloadOrInstall(pending.first, pending.second)
        }
    }

    LaunchedEffect(Unit) {
        PostUpdateGuidanceRegistry.markVisited(prefs, "check_for_updates")
    }

    val settingsVersion by prefs.settingsChanged.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current

    var autoUpdateEnabled by remember(settingsVersion) {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_AUTO_UPDATE_CHECK, true))
    }
    var notifyUpdatesEnabled by remember(settingsVersion) {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_NOTIFY_UPDATES_ENABLED, false))
    }
    var notifyUpdatesValue by remember(settingsVersion) {
        mutableStateOf(prefs.getInt(PreferenceManager.KEY_NOTIFY_UPDATES_VALUE, 6).toString())
    }
    var notifyUpdatesUnit by remember(settingsVersion) {
        mutableStateOf(prefs.getString(PreferenceManager.KEY_NOTIFY_UPDATES_UNIT, "hours") ?: "hours")
    }

    fun triggerHaptic() {
        if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
            performAppHaptic(
                context,
                prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
            )
        }
    }

    fun runCheck() {
        triggerHaptic()
        scope.launch {
            checkState = CheckState.Checking
            checkState = when (val result = fetchLatestReleaseResult(GITHUB_API_RELEASES)) {
                is LatestReleaseResult.Available -> {
                    val release = result.release
                    CheckState.Done(release, isNewerVersion(release.tagName, APP_VERSION))
                }
                LatestReleaseResult.NoReleases -> CheckState.Done(latest = null, isNewer = false)
                LatestReleaseResult.Error -> CheckState.Failed
            }
        }
    }

    LaunchedEffect(Unit) {
        runCheck()
    }
    LaunchedEffect(Unit) {
        val localChangelog = GitChangelogHelper.buildInstalledChangelogMarkdown(APP_VERSION)
        installedNotes = localChangelog
        val remoteNotes = fetchReleaseForVersion(GITHUB_API_RELEASES_LIST, APP_VERSION)?.releaseNotes
        if (!remoteNotes.isNullOrBlank() && !remoteNotes.contains("Ever Dialer", ignoreCase = true)) {
            installedNotes = "$remoteNotes\n\n---\n\n$localChangelog"
        }
        installedNotesLoaded = true
    }

    // ── Download confirmation + progress flow ──────────────────────────────
    when (val ds = downloadState) {
        is DownloadState.Confirm -> {
            val canInstall = canInstallUnknownApps(context)
            PermissionToDownloadDialog(
                currentVersion = APP_VERSION,
                latestVersion = ds.release.tagName,
                readyToInstall = ds.readyToInstall,
                releaseNotes = ds.release.releaseNotes,
                needsInstallPermission = !canInstall,
                onConfirm = {
                    triggerHaptic()
                    if (!canInstallUnknownApps(context)) {
                        pendingPermissionRelease = ds.release to ds.readyToInstall
                        downloadState = DownloadState.Idle
                        unknownSourcesLauncher.launch(createUnknownSourcesIntent(context))
                    } else {
                        proceedWithDownloadOrInstall(ds.release, ds.readyToInstall)
                    }
                },
                onDismiss = { downloadState = DownloadState.Idle }
            )
        }
        is DownloadState.Downloading -> {
            LaunchedEffect(ds.downloadId) {
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                while (true) {
                    delay(300)
                    val query = DownloadManager.Query().setFilterById(ds.downloadId)
                    val cursor = dm.query(query)
                    if (!cursor.moveToFirst()) { cursor.close(); break }
                    val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    cursor.close()
                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            prefs.setString(PreferenceManager.KEY_DOWNLOADED_UPDATE_VERSION, ds.release.tagName)
                            downloadState = DownloadState.Idle
                            installApkAndScheduleDelete(context, getApkDestinationFile(context))
                            break
                        }
                        DownloadManager.STATUS_FAILED -> {
                            downloadState = DownloadState.Failed
                            break
                        }
                        else -> {
                            val p = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                            downloadState = ds.copy(progress = p)
                        }
                    }
                }
            }
            DownloadingDialog(latestVersion = ds.release.tagName, progress = ds.progress)
        }
        is DownloadState.Failed -> {
            AlertDialog(
                onDismissRequest = { downloadState = DownloadState.Idle },
                shape = RoundedCornerShape(28.dp),
                icon = {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ColorRed.copy(alpha = 0.16f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = ColorRed,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                },
                title = { Text("Download Failed", fontWeight = FontWeight.Bold) },
                text = { Text("Something went wrong while downloading the update. Please check your internet connection and try again.") },
                confirmButton = {
                    Button(
                        onClick = { downloadState = DownloadState.Idle },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("OK")
                    }
                }
            )
        }
        else -> {}
    }

    if (showCompareSheet) {
        val latestForCompare = (checkState as? CheckState.Done)?.latest
        CompareReleaseNotesSheet(
            installedVersion = APP_VERSION,
            installedNotes = installedNotes,
            latestVersion = latestForCompare?.tagName,
            latestNotes = latestForCompare?.releaseNotes,
            onDismiss = { showCompareSheet = false }
        )
    }

    com.modiprincekr.thedialer.view.components.RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar(
                title = "Updates",
                onBackClick = { navigator.navigateUp() }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { padding ->
        val navBarBottom = maxOf(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(), padding.calculateBottomPadding())
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .imePadding()
                .verticalScroll(scrollState)
                .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ── Unified Top Card with Background Container ───────────
            RivoAnimatedSection(delayMs = 0L) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // ── Top Hero Banner (Dual Pane) ──
                        ExpressiveUpdateHeroCard(checkState = checkState)

                        // ── Version Stat Cards ──
                        VersionStatsRow(checkState = checkState)

                        // ── Action Buttons ──
                        ExpressiveActionArea(
                            checkState = checkState,
                            onCheckAgain = { runCheck() },
                            onUpdateClick = { latest ->
                                triggerHaptic()
                                val apkFile = getApkDestinationFile(context)
                                val downloadedVersion = prefs.getString(PreferenceManager.KEY_DOWNLOADED_UPDATE_VERSION, null)
                                val readyToInstall = apkFile.exists() && apkFile.length() > 0L && downloadedVersion == latest.tagName
                                downloadState = DownloadState.Confirm(latest, readyToInstall)
                            }
                        )
                    }
                }
            }

            // ── Compare Release Notes (moved directly below Check for Updates) ────────
            RivoAnimatedSection(delayMs = 90L) {
                RivoExpressiveCard {
                    RivoListItem(
                        headline = "Compare Release Notes",
                        supporting = "Compare installed v$APP_VERSION with the latest release",
                        leadingIcon = Icons.Outlined.Difference,
                        iconContainerColor = MaterialTheme.colorScheme.primary,
                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = { showCompareSheet = true }
                    )
                }
            }

            // ── Update Preferences Card (moved directly below Compare Release Notes) ─
            RivoAnimatedSection(delayMs = 130L) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RivoSectionHeader(title = "Options")
                    RivoExpressiveCard {
                        RivoSwitchListItem(
                            headline = "Auto Check For Updates",
                            supporting = "Automatically check for new releases when app launches",
                            leadingIcon = Icons.Default.Autorenew,
                            iconContainerColor = MaterialTheme.colorScheme.primary,
                            checked = autoUpdateEnabled,
                            onCheckedChange = { enabled ->
                                autoUpdateEnabled = enabled
                                prefs.setBoolean(PreferenceManager.KEY_AUTO_UPDATE_CHECK, enabled)
                            }
                        )
                    }

                    RivoExpressiveCard {
                        RivoSwitchListItem(
                            headline = "Notify Updates",
                            supporting = if (notifyUpdatesEnabled)
                                "Checking every $notifyUpdatesValue ${if (notifyUpdatesUnit == "hours") "hour(s)" else "day(s)"} in the background"
                            else
                                "Periodically check for new releases in background and notify when an update is available",
                            leadingIcon = Icons.Outlined.NotificationsActive,
                            iconContainerColor = MaterialTheme.colorScheme.primary,
                            checked = notifyUpdatesEnabled,
                            onCheckedChange = { enabled ->
                                notifyUpdatesEnabled = enabled
                                prefs.setBoolean(PreferenceManager.KEY_NOTIFY_UPDATES_ENABLED, enabled)
                                if (enabled) {
                                    val n = notifyUpdatesValue.toIntOrNull()?.coerceAtLeast(1) ?: 6
                                    notifyUpdatesValue = n.toString()
                                    prefs.setInt(PreferenceManager.KEY_NOTIFY_UPDATES_VALUE, n)
                                    prefs.setString(PreferenceManager.KEY_NOTIFY_UPDATES_UNIT, notifyUpdatesUnit)
                                    UpdateNotificationManager.scheduleUpdateCheck(context)
                                } else {
                                    UpdateNotificationManager.cancelUpdateCheck(context)
                                }
                            }
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(bringIntoViewRequester)
                                .padding(horizontal = 4.dp)
                        ) {
                            OutlinedTextField(
                                value = notifyUpdatesValue,
                                onValueChange = { raw ->
                                    val digitsOnly = raw.filter { it.isDigit() }.take(4)
                                    notifyUpdatesValue = digitsOnly
                                    scope.launch {
                                        bringIntoViewRequester.bringIntoView()
                                    }
                                    val n = digitsOnly.toIntOrNull()
                                    if (n != null && n > 0) {
                                        prefs.setInt(PreferenceManager.KEY_NOTIFY_UPDATES_VALUE, n)
                                        if (notifyUpdatesEnabled) {
                                            UpdateNotificationManager.scheduleUpdateCheck(context)
                                        }
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .width(90.dp)
                                    .onFocusEvent { focusState ->
                                        if (focusState.isFocused) {
                                            scope.launch {
                                                delay(200)
                                                bringIntoViewRequester.bringIntoView()
                                            }
                                        }
                                    }
                            )
                            FilterChip(
                                selected = notifyUpdatesUnit == "hours",
                                onClick = {
                                    notifyUpdatesUnit = "hours"
                                    prefs.setString(PreferenceManager.KEY_NOTIFY_UPDATES_UNIT, "hours")
                                    if (notifyUpdatesEnabled) {
                                        UpdateNotificationManager.scheduleUpdateCheck(context)
                                    }
                                },
                                label = { Text("Hours") }
                            )
                            FilterChip(
                                selected = notifyUpdatesUnit == "days",
                                onClick = {
                                    notifyUpdatesUnit = "days"
                                    prefs.setString(PreferenceManager.KEY_NOTIFY_UPDATES_UNIT, "days")
                                    if (notifyUpdatesEnabled) {
                                        UpdateNotificationManager.scheduleUpdateCheck(context)
                                    }
                                },
                                label = { Text("Days") }
                            )
                        }
                    }
                }
            }

            // ── Release Notes Section ────────────────────────────────
            RivoAnimatedSection(delayMs = 180L) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RivoSectionHeader(title = "What's New")
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v16.7",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Latest Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v167Highlights = remember {
                                listOf(
                                    "Scroll-Collapsing Settings Search Bar: Smoothly shrinks the Search settings pill horizontally into a pinned top-right Search icon button aligned with Back on scroll down across all Settings screens (and smoothly expands back on tap or scroll to top)",
                                    "Rebranded About Screen: Highlighted Prince Kumar Modi (@modiprincekr) as Creator & Lead Maintainer with direct GitHub, Telegram, and Portfolio links, pointed Source Code to github.com/modiprincekr-07/The-Dialer, added clean GNU GPL v3 upstream attribution, and removed legacy ecosystem links",
                                    "Native UPI Support Bottom Sheet & Remote donate.json Sync: Dynamic ZXing QR code on a pure white card, quick amount chips (Any, ₹50, ₹100, ₹250, ₹500), 1-tap UPI ID copy, direct UPI app chooser, plus instant browser links for Buy Me a Coffee and GitHub"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v167Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v16.6",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Previous Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v166Highlights = remember {
                                listOf(
                                    "7-Category Grouped Settings Redesign: Reorganized all Settings into 7 calm, unified category cards (Calling & SIM, Call Screens & Floating UI, Privacy/Stealth & Spam, Messages/Contacts & Notes, Appearance & Navigation, Sounds/Haptics & Alerts, Connected Tools/Backup & App) with a \"7 categories • 246 features\" summary and zero features removed",
                                    "Clear Screen Naming & Crisp Titles: Renamed SMS's appearance screen to \"SMS Appearance\" (keeping main \"Appearance\" purely visual), converted \"Interesting Settings !\" into \"Call Sensors & Gestures\", and shortened long sentence titles to crisp 2-4 word labels with full marquee explanations",
                                    "Section Reset Buttons: Added top-right Reset to Defaults buttons with confirmation dialogs in Call Logs, Incoming Call UI, and Ongoing Call UI"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v166Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v16.5",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Previous Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v165Highlights = remember {
                                listOf(
                                    "Unified Collapsible Settings Accordions: Converted permanently open slider groups and switch sub-options across Appearance, Call Logs, Contact Info, Ongoing/Incoming Call PFP Customisation, Dialpad Customization, Call Recording, SMS, Notifications, Volume DND, Rain Mode, and more into clean collapsed-by-default accordion cards with rotating chevrons and zero settings removed",
                                    "SMS Chat Keyboard & Status Bar Fix: Placed the conversation top bar cleanly below status bars with a clipped LazyColumn viewport so messages never scroll behind the clock, camera cutout, or top bar when the keyboard opens"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v165Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v16.4",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Previous Release",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v164Highlights = remember {
                                listOf(
                                    "Ghost Mode Crash Fix & Gesture Polish: Fixed GhostViewModel initialization crash when opening Ghost Mode and wired Press & Hold on the Recents Ghost button directly to Ghost Mode settings",
                                    "Main-Tab Title Press & Hold: Press & hold main tab section titles (Recents, Contacts, Messages, Favourites, Call Recorder) to jump directly to their respective Settings pages",
                                    "Single-Line Marquee Descriptions: Replaced ... truncated single-line item descriptions in Settings with smooth horizontal right-to-left marquee scrolling without expanding card height"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v164Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v16.3",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Previous Release",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v163Highlights = remember {
                                listOf(
                                    "Ghost Mode (Shizuku): Native engine to make incoming calls appear Unavailable / Out of Reach per SIM slot with automatic pre-Ghost modem & IMS snapshot restore",
                                    "Quick Recents Action & Full Suite: Quick Ghost toggle button next to Search on Recents and full Ghost Mode controls in Settings -> Calls & System (Presets, SIM selector, Schedules, Auto-off timer, Statistics, Diagnostics, Command Log, and Quick Settings Tile)"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v163Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v16.2",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Previous Release",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v162Highlights = remember {
                                listOf(
                                    "Unified One-Handed Mode: Larger top-shifted hero headers with thumb-reachable action icons positioned cleanly below the title across every tab and all 4 skins",
                                    "Layout Overlap & Compact Pill Fix: Eliminated card/title overlap across Settings & sub-screens and refined Compact Mode's stadium top heading pill",
                                    "100% Liquid Glass & Blur Control: Toggle cleanly between liquid glass/blur and solid theme colors across all skins including EyeOS UI & OxygenOS",
                                    "Unlocked Customization & Per-Skin Reset: Full theme colors, icon shapes, 360° shape rotation, and fonts in OxygenOS and every skin, plus a one-tap Reset icon next to every skin"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v162Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v16.1",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Previous Release",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v161Highlights = remember {
                                listOf(
                                    "QR Studio Upgrade: 320+ emojis across 10 categories with frosted-glass search, 10 curated presets, non-overlapping orbital toroidal lattice, and endless 360° directional swipe with momentum",
                                    "View Contact PFP Physics: Magnetic sand-clock / hourglass merge into the camera punch-hole on both scroll-up and tap, plus latched pull-down full-bleed photo expansion"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v161Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v16.0",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Latest Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v160Highlights = remember {
                                listOf(
                                    "Liquid Metaball Profile Merge in View Contact: tap any contact's profile picture to shrink and flow seamlessly through a tangential cubic-Bezier liquid bridge into the camera punch-hole, with tap-to-emerge or pull-down reversal",
                                    "Interactive Contact QR Customization Studio: theme-matched QR card with 30 gradient swatches, 3 QR module styles (Dots, Squares, Diamonds), vCard/Phone payload toggle, Share & Save to Pictures/The-Dialer",
                                    "Living Orbital Emoji Physics: 28 multi-ring breathing emojis with continuous size oscillation and multi-directional curl/parallax swipe kinematics plus preset & category emoji picker",
                                    "Integrated CameraX + ZXing QR Scanner: live viewfinder laser scanner, flashlight toggle, and gallery image QR decoding with one-tap Save Contact or Call actions"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v160Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v15.9",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Latest Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v159Highlights = remember {
                                listOf(
                                    "Unified One-Handed Mode across all 4 skins (The-Dialer, EyeOS UI, Material Expressive & OxygenOS) with 240dp collapsible hero headers and 44sp display titles",
                                    "OxygenOS fixes: frosted bottom navigation dock with translucent active tab capsule, crisp Light Mode icon & Dialpad key contrast, and multi-tab pill ellipsis protection",
                                    "Fixed Appearance collapsing header overlap, SMS double header spacing, and Dialpad recent call log contact name resolution",
                                    "Hardened WhatsApp VoIP call detection so regular text/media notifications never false-trigger call recording"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v159Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v15.8",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Latest Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v158Highlights = remember {
                                listOf(
                                    "Per-skin isolated preset profiles: switching between The-Dialer, EyeOS UI, Material Expressive, and OxygenOS preserves each skin's own customized settings independently",
                                    "Zero cross-overwriting: visual, theme, nav bar, glass, Dialpad, and Call UI tweaks stay scoped to the active skin workspace",
                                    "Per-skin \"Reset preset to defaults\" option on App Look screen restores only the selected skin"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v158Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v15.7",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Latest Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v157Highlights = remember {
                                listOf(
                                    "Complete OxygenOS Skin preset with AMOLED black canvas, emerald green & cobalt blue accents",
                                    "Top-lit specular frosted glass floating controls, docks, menus & wide pill-key Dialpad",
                                    "Calm grouped dark charcoal Settings cards with monochrome rows & 1dp dividers",
                                    "Clutter-free 3-tab preset defaults on OxygenOS activation with full customization unlocked"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v157Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v15.6",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Latest Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v156Highlights = remember {
                                listOf(
                                    "Larger rectangular pull-lever & crisp hardware-feedback mechanical haptics across onboarding",
                                    "Directional swipe lock (left-to-right back swipe only; forward via lever)",
                                    "Page 2 dramatic 3-card slide/zoom-in animation & Page 3 neural-network orbital hub",
                                    "Aligned Page 4 permissions & Page 6 SMS + Contacts app drawer icon toggles"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v156Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v15.5",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Previous Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v155Highlights = remember {
                                listOf(
                                    "Fixed touch/long-press ANR freeze in horizontally auto-scrolling Recents Favourites",
                                    "Added \"Call Overview Animation\" expandable toggle under Settings -> Appearance -> Call Logs with Material 3 Expressive carousel slide morphing on Recents summary cards"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v155Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v15.4",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Previous Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v154Highlights = remember {
                                listOf(
                                    "Recents-first search ranking & 3-tier Dialpad number matching (Recent logs -> Prefix match -> Contains match)",
                                    "Recents Favourites controls: Hide option, Always Collapsed / Remember Last State startup modes, and smooth auto-scrolling horizontal Favourites ticker"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v154Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v15.3",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Previous Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v153Highlights = remember {
                                listOf(
                                    "Redesigned Blockit-inspired ultra-minimal onboarding with pure flat canvas, 1.5dp hairline expressive gear & crisp hairline dividers",
                                    "True hardware mechanical haptic engine combining CLOCK_TICK / CONFIRM / KEYBOARD_TAP with Vibrator VibrationEffect ratchets",
                                    "Smart Android 14+ Restricted Settings placed before Default Apps plus instant Shizuku authorization updates"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v153Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v15.2",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Previous Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v152Highlights = remember {
                                listOf(
                                    "Interactive Material You expressive gear across all 7 onboarding pages synced live with the pull lever & slide-to-start pill",
                                    "Fixed tactile Pull-the-Lever mechanics with larger standardized track, crisp ratchet haptic ticks & smooth spring reset",
                                    "Single default launcher icon on fresh install plus an \"Add SMS icon to app drawer\" toggle right on Page 5",
                                    "Fixed Fake Call expandable FAB spacing so actions sit cleanly above the bottom navigation bar"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v152Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "The Dialer v15.1",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Previous Release Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            val v151Highlights = remember {
                                listOf(
                                    "New 7-page full-screen aesthetic onboarding & setup flow with fluid gradient motion",
                                    "Blockit-inspired tactile Pull-the-Lever & Slide-to-Start setup controls",
                                    "Dedicated runtime permissions, optional Default SMS role, Call Recording & Shizuku setup, and Android 14+ Restricted Settings guide"
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                v151Highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    ExpressiveReleaseNotesCard(
                        checkState = checkState,
                        installedNotes = installedNotes,
                        onCompareClick = { showCompareSheet = true }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

// ─── Expressive Hero Status Card (Dual Pane Layout) ───────────────────────

@Composable
private fun ExpressiveUpdateHeroCard(checkState: CheckState) {
    val containerColor = when {
        checkState is CheckState.Done -> if (checkState.isNewer) MaterialTheme.colorScheme.primaryContainer
                                         else MaterialTheme.colorScheme.secondaryContainer
        checkState is CheckState.Failed -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }

    val (titleColor, subtitleColor, tagColor) = when {
        checkState is CheckState.Done -> if (checkState.isNewer) {
            Triple(
                MaterialTheme.colorScheme.onPrimaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                MaterialTheme.colorScheme.primary
            )
        } else {
            Triple(
                MaterialTheme.colorScheme.onSecondaryContainer,
                MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                MaterialTheme.colorScheme.secondary
            )
        }
        checkState is CheckState.Failed -> Triple(
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
            MaterialTheme.colorScheme.error
        )
        else -> Triple(
            MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            MaterialTheme.colorScheme.primary
        )
    }

    val animatedContainerColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(400),
        label = "heroContainerColor"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = animatedContainerColor,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Left Pane: Hero Status Icon & Badge ──
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroStatusIcon(checkState = checkState)

                AnimatedContent(
                    targetState = checkState,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "statusBadge"
                ) { state ->
                    when (state) {
                        is CheckState.Checking -> ExpressiveStatusChip(
                            text = "Checking…",
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            pulsing = true
                        )
                        is CheckState.Done -> if (state.isNewer && state.latest != null) {
                            ExpressiveStatusChip(
                                text = "New v${state.latest.tagName}",
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            ExpressiveStatusChip(
                                text = "Latest Build",
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                        is CheckState.Failed -> ExpressiveStatusChip(
                            text = "Error",
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                        else -> Spacer(Modifier.height(0.dp))
                    }
                }
            }

            // ── Right Pane: App Name, Headline & Description ──
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "THE DIALER",
                    style = MaterialTheme.typography.labelSmall,
                    color = tagColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                AnimatedContent(
                    targetState = checkState,
                    transitionSpec = {
                        (fadeIn(tween(250)) + slideInVertically { it / 2 }) togetherWith
                            (fadeOut(tween(150)) + slideOutVertically { -it / 2 })
                    },
                    label = "heroTitle"
                ) { state ->
                    val (title, subtitle) = when (state) {
                        is CheckState.Checking -> "Checking for updates…" to "Connecting to release repository"
                        is CheckState.Done -> if (state.isNewer && state.latest != null) {
                            "Update Available!" to "Version v${state.latest.tagName} is ready to download"
                        } else {
                            "You're Up to Date" to "The Dialer v$APP_VERSION is the latest version"
                        }
                        is CheckState.Failed -> "Update Check Failed" to "Could not connect to release server"
                        else -> "The Dialer Updates" to "Current installed build v$APP_VERSION"
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = subtitleColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatusIcon(checkState: CheckState) {
    val infinite = rememberInfiniteTransition(label = "heroIconAnim")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "heroSpin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "heroPulse"
    )

    val (icon, iconBgColor, iconTintColor) = when {
        checkState is CheckState.Checking -> Triple(
            Icons.Default.SystemUpdate,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            MaterialTheme.colorScheme.primary
        )
        checkState is CheckState.Done -> if (checkState.isNewer) {
            Triple(
                Icons.Default.NewReleases,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                MaterialTheme.colorScheme.primary
            )
        } else {
            Triple(
                Icons.Default.Verified,
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.20f),
                MaterialTheme.colorScheme.secondary
            )
        }
        checkState is CheckState.Failed -> Triple(
            Icons.Default.CloudOff,
            MaterialTheme.colorScheme.error.copy(alpha = 0.18f),
            MaterialTheme.colorScheme.error
        )
        else -> Triple(
            Icons.Default.SystemUpdate,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            MaterialTheme.colorScheme.primary
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = iconBgColor,
        modifier = Modifier
            .size(64.dp)
            .scale(if (checkState is CheckState.Done && checkState.isNewer) pulse else 1f),
        shadowElevation = 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = checkState,
                transitionSpec = {
                    (fadeIn(tween(250)) + scaleIn(initialScale = 0.6f)) togetherWith
                        (fadeOut(tween(150)) + scaleOut(targetScale = 0.6f))
                },
                label = "heroIconGlyph"
            ) { state ->
                val modifier = if (state is CheckState.Checking) Modifier.rotate(spin) else Modifier
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTintColor,
                    modifier = modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpressiveStatusChip(
    text: String,
    containerColor: Color,
    contentColor: Color,
    pulsing: Boolean = false
) {
    val infinite = rememberInfiniteTransition(label = "statusChipPulse")
    val alphaAnim by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "chipAlpha"
    )

    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        modifier = Modifier.alpha(if (pulsing) alphaAnim else 1f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

// ─── Version Stats Row ─────────────────────────────────────────────────────

@Composable
private fun VersionStatsRow(checkState: CheckState) {
    val latestVersionText = when (checkState) {
        is CheckState.Done -> checkState.latest?.tagName?.let { "v$it" } ?: "v$APP_VERSION"
        is CheckState.Checking -> "Checking…"
        is CheckState.Failed -> "Unavailable"
        else -> "v$APP_VERSION"
    }

    val isNewer = (checkState as? CheckState.Done)?.isNewer == true

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ExpressiveStatCard(
            label = "Installed",
            value = "v$APP_VERSION",
            icon = Icons.Outlined.PhoneAndroid,
            modifier = Modifier.weight(1f),
            iconTint = MaterialTheme.colorScheme.primary,
            containerBgColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )

        ExpressiveStatCard(
            label = "Latest Release",
            value = latestVersionText,
            icon = if (isNewer) Icons.Outlined.CloudDownload else Icons.Outlined.CheckCircle,
            modifier = Modifier.weight(1f),
            iconTint = MaterialTheme.colorScheme.primary,
            highlighted = isNewer,
            containerBgColor = if (isNewer) MaterialTheme.colorScheme.primaryContainer
                              else MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }
}

@Composable
private fun ExpressiveStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    highlighted: Boolean = false,
    containerBgColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh
) {
    val textColor = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val subtextColor = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerBgColor,
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconTint.copy(alpha = 0.16f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtextColor,
                    maxLines = 1
                )
            }
        }
    }
}

// ─── Expressive Action Button Area ─────────────────────────────────────────

@Composable
private fun ExpressiveActionArea(
    checkState: CheckState,
    onCheckAgain: () -> Unit,
    onUpdateClick: (ReleaseInfo) -> Unit
) {
    AnimatedContent(
        targetState = checkState,
        transitionSpec = {
            (fadeIn(tween(250)) + slideInVertically { it / 3 }) togetherWith
                (fadeOut(tween(140)) + slideOutVertically { -it / 3 })
        },
        label = "actionArea"
    ) { state ->
        when {
            state is CheckState.Done && state.isNewer && state.latest != null -> {
                Button(
                    onClick = { onUpdateClick(state.latest) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Download & Install v${state.latest.tagName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            state is CheckState.Failed -> {
                FilledTonalButton(
                    onClick = onCheckAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Try Again", fontWeight = FontWeight.Bold)
                }
            }

            state is CheckState.Checking || state == CheckState.Idle -> {
                FilledTonalButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("Checking for updates…", fontWeight = FontWeight.Medium)
                }
            }

            else -> {
                FilledTonalButton(
                    onClick = onCheckAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Check for Updates", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ─── Expressive Release Notes Card (Dual Pane Layout) ─────────────────────

@Composable
private fun ExpressiveReleaseNotesCard(
    checkState: CheckState,
    installedNotes: String?,
    onCompareClick: () -> Unit
) {
    RivoExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        AnimatedContent(
            targetState = checkState,
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
            label = "notesAnimatedCard"
        ) { state ->
            when (state) {
                CheckState.Idle, is CheckState.Checking -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NotesShimmerPlaceholder()
                    }
                }

                is CheckState.Done -> {
                    if (state.isNewer && state.latest != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            // ── Dual Pane Header ──
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left Pane: Icon Badge + Version Title + Tag
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            "v${state.latest.tagName}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "New Release",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                // Right Pane: Date Badge
                                if (state.latest.publishedAt != null) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                                            Text(
                                                text = state.latest.publishedAt.substringBefore("T"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                            // Inset content container
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(modifier = Modifier.padding(14.dp)) {
                                    SelectionContainer {
                                        ReleaseNotesText(state.latest.releaseNotes)
                                    }
                                }
                            }
                        }
                    } else {
                        // Up to date (Dual Pane Layout)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Left Pane: Status Icon Surface
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }

                            // Right Pane: Info & Action
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "You're on the latest build",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    "There are no pending updates. You're enjoying the most recent build of The Dialer (v$APP_VERSION).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (!installedNotes.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Surface(
                                        onClick = onCompareClick,
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Description,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                "Compare Releases",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (!installedNotes.isNullOrBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(modifier = Modifier.padding(14.dp)) {
                                    SelectionContainer {
                                        ReleaseNotesText(installedNotes)
                                    }
                                }
                            }
                        }
                    }
                }

                is CheckState.Failed -> {
                    // Failed (Dual Pane Layout)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Left Pane: Error Icon Surface
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.18f),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        // Right Pane: Error Info
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "Couldn't check for updates",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Unable to reach the GitHub releases repository. Please verify your connection.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesShimmerPlaceholder() {
    val infinite = rememberInfiniteTransition(label = "shimmer")
    val shimmerX by infinite.animateFloat(
        initialValue = -1f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "shimmerX"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    val highlight = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(0.7f, 1f, 0.88f, 0.65f).forEach { widthFraction ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(widthFraction)
                    .height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(base, highlight, base),
                            start = Offset(shimmerX * 300f, 0f),
                            end = Offset(shimmerX * 300f + 300f, 0f)
                        )
                    )
            )
        }
    }
}

/** Rich GitHub Markdown renderer supporting code blocks, headers, quotes, lists, bold, italic, code, links. */
@Composable
private fun ReleaseNotesText(rawNotes: String?) {
    if (rawNotes.isNullOrBlank()) {
        Text(
            "No release notes were provided for this version.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val codeBgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)

    val lines = rawNotes.lines()
    var inCodeBlock = false
    val codeBlockLines = mutableListOf<String>()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (rawLine in lines) {
            val trimmed = rawLine.trim()

            // Handle code block fences
            if (trimmed.startsWith("```")) {
                if (inCodeBlock) {
                    val codeContent = codeBlockLines.joinToString("\n")
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = codeContent,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = onSurfaceColor,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    codeBlockLines.clear()
                    inCodeBlock = false
                } else {
                    inCodeBlock = true
                }
                continue
            }

            if (inCodeBlock) {
                codeBlockLines.add(rawLine)
                continue
            }

            when {
                trimmed.isBlank() -> Spacer(Modifier.height(4.dp))

                trimmed.startsWith("#### ") -> {
                    Text(
                        text = parseMarkdownInline(trimmed.removePrefix("#### ").trim(), primaryColor, onSurfaceColor, codeBgColor),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurfaceVariantColor,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                trimmed.startsWith("### ") -> {
                    Text(
                        text = parseMarkdownInline(trimmed.removePrefix("### ").trim(), primaryColor, onSurfaceColor, codeBgColor),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = onSurfaceColor,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                trimmed.startsWith("## ") -> {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            text = parseMarkdownInline(trimmed.removePrefix("## ").trim(), primaryColor, onSurfaceColor, codeBgColor),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    }
                }
                trimmed.startsWith("# ") -> {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            text = parseMarkdownInline(trimmed.removePrefix("# ").trim(), primaryColor, onSurfaceColor, codeBgColor),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = primaryColor
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    }
                }

                trimmed.startsWith("> ") || trimmed.startsWith(">") -> {
                    val quoteText = trimmed.removePrefix(">").trim()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(2.dp),
                            color = primaryColor.copy(alpha = 0.7f),
                            modifier = Modifier
                                .width(3.5.dp)
                                .height(22.dp)
                        ) {}
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = parseMarkdownInline(quoteText, primaryColor, onSurfaceVariantColor, codeBgColor),
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = onSurfaceVariantColor
                        )
                    }
                }

                trimmed == "---" || trimmed == "***" || trimmed == "___" -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                }

                trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("+ ") -> {
                    val content = trimmed.substring(2).trim()
                    val leadingSpaces = rawLine.takeWhile { it == ' ' }.length
                    val indent = (leadingSpaces / 2 * 12).dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = indent),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = primaryColor,
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(5.dp)
                        ) {}
                        Text(
                            text = parseMarkdownInline(content, primaryColor, onSurfaceColor, codeBgColor),
                            style = MaterialTheme.typography.bodyMedium,
                            color = onSurfaceColor
                        )
                    }
                }

                trimmed.matches(Regex("""^\d+\.\s+.*""")) -> {
                    val numPrefix = trimmed.substringBefore(".") + "."
                    val content = trimmed.substringAfter(".").trim()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = numPrefix,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )
                        Text(
                            text = parseMarkdownInline(content, primaryColor, onSurfaceColor, codeBgColor),
                            style = MaterialTheme.typography.bodyMedium,
                            color = onSurfaceColor
                        )
                    }
                }

                else -> {
                    Text(
                        text = parseMarkdownInline(trimmed, primaryColor, onSurfaceColor, codeBgColor),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onSurfaceColor
                    )
                }
            }
        }

        if (inCodeBlock && codeBlockLines.isNotEmpty()) {
            val codeContent = codeBlockLines.joinToString("\n")
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = codeContent,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = onSurfaceColor,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

/** Parses GitHub inline markdown into an AnnotatedString with formatting spans. */
private fun parseMarkdownInline(
    text: String,
    primaryColor: Color,
    onSurfaceColor: Color,
    codeBgColor: Color
): AnnotatedString {
    return buildAnnotatedString {
        val pattern = Regex("""(\[(.*?)\]\((.*?)\)|`([^`]+)`|\*\*\*([^*]+)\*\*\*|\*\*([^*]+)\*\*|__([^_]+)__|(?<!\*)\*([^*]+)\*(?!\*)|(?<!_)_([^_]+)_(?!_)|~~([^~]+)~~|(#[0-9]+|@[a-zA-Z0-9_/-]+))""")
        var currentIndex = 0
        val matches = pattern.findAll(text)

        for (match in matches) {
            val start = match.range.first
            val end = match.range.last + 1

            if (start > currentIndex) {
                append(text.substring(currentIndex, start))
            }

            val fullMatch = match.value
            when {
                fullMatch.startsWith("[") && fullMatch.contains("](") -> {
                    val label = match.groupValues[2]
                    pushStyle(SpanStyle(color = primaryColor, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium))
                    append(label)
                    pop()
                }
                fullMatch.startsWith("`") && fullMatch.endsWith("`") -> {
                    val codeText = match.groupValues[4]
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBgColor,
                            color = primaryColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    append(" $codeText ")
                    pop()
                }
                fullMatch.startsWith("***") && fullMatch.endsWith("***") -> {
                    val content = match.groupValues[5]
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                    append(content)
                    pop()
                }
                (fullMatch.startsWith("**") && fullMatch.endsWith("**")) || (fullMatch.startsWith("__") && fullMatch.endsWith("__")) -> {
                    val content = if (match.groupValues[6].isNotEmpty()) match.groupValues[6] else match.groupValues[7]
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(content)
                    pop()
                }
                (fullMatch.startsWith("*") && fullMatch.endsWith("*")) || (fullMatch.startsWith("_") && fullMatch.endsWith("_")) -> {
                    val content = if (match.groupValues[8].isNotEmpty()) match.groupValues[8] else match.groupValues[9]
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(content)
                    pop()
                }
                fullMatch.startsWith("~~") && fullMatch.endsWith("~~") -> {
                    val content = match.groupValues[10]
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                    append(content)
                    pop()
                }
                fullMatch.startsWith("#") || fullMatch.startsWith("@") -> {
                    pushStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.SemiBold))
                    append(fullMatch)
                    pop()
                }
                else -> {
                    append(fullMatch)
                }
            }
            currentIndex = end
        }

        if (currentIndex < text.length) {
            append(text.substring(currentIndex))
        }
    }
}

// ─── Permission-to-download confirmation dialog ────────────────────────────

@Composable
private fun PermissionToDownloadDialog(
    currentVersion: String,
    latestVersion: String,
    readyToInstall: Boolean,
    releaseNotes: String? = null,
    needsInstallPermission: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon = {
            val iconColor = if (readyToInstall) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = iconColor.copy(alpha = 0.16f),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (readyToInstall) Icons.Default.InstallMobile else Icons.Default.Download,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        title = {
            Text(
                if (readyToInstall) "Install v$latestVersion?" else "Update to v$latestVersion?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (readyToInstall) {
                        "The Dialer v$latestVersion is downloaded and ready to install over v$currentVersion."
                    } else if (needsInstallPermission) {
                        "v$currentVersion -> v$latestVersion. Grant \"Install unknown apps\" permission to download & install directly in-app."
                    } else {
                        "v$currentVersion -> v$latestVersion will download and launch the in-app installer automatically."
                    }
                )
                if (!releaseNotes.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "What's New",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                releaseNotes.trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    when {
                        readyToInstall -> "Install Now"
                        needsInstallPermission -> "Allow & Download"
                        else -> "Download & Install"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Not Now")
            }
        }
    )
}

@Composable
private fun DownloadingDialog(latestVersion: String, progress: Float) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(250),
        label = "dlProgress"
    )

    AlertDialog(
        onDismissRequest = {},
        properties = androidx.compose.ui.window.DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        shape = RoundedCornerShape(28.dp),
        icon = {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ColorIndigo.copy(alpha = 0.16f),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Downloading,
                        contentDescription = null,
                        tint = ColorIndigo,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        title = { Text("Downloading v$latestVersion", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    strokeCap = StrokeCap.Round,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${(animatedProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Installing when ready…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {}
    )
}

// ─── Compare release notes bottom sheet ─────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompareReleaseNotesSheet(
    installedVersion: String,
    installedNotes: String?,
    latestVersion: String?,
    latestNotes: String?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Installed, 1 = Latest

    fun closeWithAnimation() {
        scope.launch {
            sheetState.hide()
            onDismiss()
        }
    }

    val sheetGlass = rememberBottomSheetGlassState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (sheetGlass.isFeatureToggledOn) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .rivoGlassSheetSurface(sheetGlass)
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Compare Release Notes",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = { closeWithAnimation() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val hasLatest = latestVersion != null
            if (hasLatest) {
                ExpressiveSegmentedTab(
                    options = listOf("Installed · v$installedVersion", "Latest · v$latestVersion"),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            } else {
                Text(
                    "Showing release notes for your installed version.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedContent(
                targetState = if (hasLatest) selectedTab else 0,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInVertically { it / 4 } + fadeIn(tween(200))) togetherWith
                            (slideOutVertically { -it / 4 } + fadeOut(tween(150)))
                    } else {
                        (slideInVertically { -it / 4 } + fadeIn(tween(200))) togetherWith
                            (slideOutVertically { it / 4 } + fadeOut(tween(150)))
                    }
                },
                label = "compareContent"
            ) { tab ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 160.dp, max = 380.dp)
                            .padding(18.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        SelectionContainer {
                            ReleaseNotesText(if (tab == 0) installedNotes else latestNotes)
                        }
                    }
                }
            }

            Button(
                onClick = { closeWithAnimation() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ExpressiveSegmentedTab(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            .padding(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                animationSpec = tween(220),
                label = "tabBg"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(220),
                label = "tabFg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = fg,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}
