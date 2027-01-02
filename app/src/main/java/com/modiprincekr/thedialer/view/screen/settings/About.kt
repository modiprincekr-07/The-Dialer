package com.modiprincekr.thedialer.view.screen.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.*
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.controller.util.GitChangelogHelper
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.modiprincekr.thedialer.APP_VERSION
import com.modiprincekr.thedialer.controller.util.DonateConfig
import com.modiprincekr.thedialer.controller.util.DonateConfigRepository
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.openLink
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoListItem
import com.modiprincekr.thedialer.view.components.RivoSectionHeader
import com.modiprincekr.thedialer.view.components.SettingsSearchEntryPoint
import com.modiprincekr.thedialer.view.components.rememberBottomSheetGlassState
import com.modiprincekr.thedialer.view.components.rivoGlassSheetSurface
import com.modiprincekr.thedialer.view.components.settingsSearchHighlight
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.expressive.PfpShapeRegistry
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.OnboardingGuideScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject

private val ColorBlue     = Color(0xFF2196F3)
private val ColorGreen    = Color(0xFF4CAF50)
private val ColorDeepPurp = Color(0xFF7C4DFF)
private val ColorOrange   = Color(0xFFFF9800)
private val ColorCyan     = Color(0xFF00BCD4)
private val ColorTeal     = Color(0xFF009688)
private val ColorPurple   = Color(0xFF9C27B0)

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun AboutAppScreen(navigator: DestinationsNavigator, highlightKey: String? = null) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    var donateConfig by remember { mutableStateOf(DonateConfigRepository.loadCached(context)) }
    LaunchedEffect(Unit) {
        donateConfig = DonateConfigRepository.fetchLatest(context)
    }

    val selectedAppNameKey = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_APP_NAME_PRESET, "default") ?: "default"
    }
    val displayAppName = remember(selectedAppNameKey) {
        buildAppNamePresets(context).firstOrNull { it.key == selectedAppNameKey }?.label
            ?.substringBefore(" (Default)")
            ?: com.modiprincekr.thedialer.APP_NAME
    }
    val selectedIconEntry = remember(settingsVer) {
        resolveSelectedAppIconEntry(context, prefs)
    }
    var highlightedKey by remember { mutableStateOf(highlightKey) }
    var showUpiSheet by remember { mutableStateOf(false) }
    var whatsNewExpanded by remember { mutableStateOf(false) }

    var visible by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.75f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "logoScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(450),
        label = "logoAlpha"
    )
    LaunchedEffect(Unit) { visible = true }

    com.modiprincekr.thedialer.view.components.RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar(
                title = "About The Dialer",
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
                .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SettingsSearchEntryPoint(navigator = navigator)

            // ── Unified Hero Card with Material Expressive Dual-Pane Shape ────
            RivoAnimatedSection(delayMs = 40L) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Top row: Dual-pane header (App Icon on left, Title & Badges on right)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            // Left pane: App Icon with expressive container
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .size(86.dp)
                                    .scale(scale)
                                    .alpha(alpha),
                                shadowElevation = 0.dp
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = selectedIconEntry.previewRes),
                                        contentDescription = "$displayAppName Icon",
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(RoundedCornerShape(18.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }

                            // Right pane: Title, Tagline and Badges
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = displayAppName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = "Modern. Fast. Reliable.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(Modifier.height(4.dp))

                                // Chips row
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Version chip
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Info,
                                                contentDescription = null,
                                                modifier = Modifier.size(13.dp),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = "v$APP_VERSION",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }

                                    // Open Source badge
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.VerifiedUser,
                                                contentDescription = null,
                                                modifier = Modifier.size(13.dp),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                text = "GPL-3.0",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom row: Quick stats row (App Build & License)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AboutStatCard(
                                label = "Installed Build",
                                value = "v$APP_VERSION",
                                icon = Icons.Outlined.PhoneAndroid,
                                modifier = Modifier.weight(1f)
                            )
                            AboutStatCard(
                                label = "License",
                                value = "GNU GPL v3",
                                icon = Icons.Outlined.Code,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // ── Creator & Support (4-Card Animated GIF Bento) ─────────────────
            RivoAnimatedSection(delayMs = 100L) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RivoSectionHeader(title = "Creator & Support")

                    CreatorAndDonateBentoSection(
                        donateConfig = donateConfig,
                        highlightedKey = highlightedKey,
                        onConsumeHighlight = { highlightedKey = null },
                        onPortfolioClick = { openLink(context, donateConfig.portfolioUrl) },
                        onUpiClick = { showUpiSheet = true },
                        onBuyMeACoffeeClick = { openLink(context, donateConfig.buyMeACoffeeUrl) },
                        onGitHubSponsorClick = { openLink(context, donateConfig.githubRepoUrl) }
                    )
                }
            }

            // ── Project & Changelog Section ────────────────────────────────────
            RivoAnimatedSection(delayMs = 160L) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RivoSectionHeader(title = "Developer & Source")

                    RivoExpressiveCard {
                        RivoListItem(
                            headline = "Welcome & Setup Guide",
                            supporting = "Replay the 7-page onboarding, permissions & Shizuku setup",
                            leadingIcon = Icons.Outlined.VerifiedUser,
                            iconContainerColor = ColorBlue,
                            trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                            modifier = Modifier.settingsSearchHighlight("welcome_setup_guide", highlightedKey) { highlightedKey = null },
                            onClick = { navigator.navigate(OnboardingGuideScreenDestination) }
                        )
                    }

                    RivoExpressiveCard {
                        RivoListItem(
                            headline = "Source Code",
                            supporting = "GitHub Repository • GNU GPL v3",
                            leadingIcon = Icons.Outlined.Code,
                            iconContainerColor = ColorGreen,
                            trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                            modifier = Modifier.settingsSearchHighlight("source_code", highlightedKey) { highlightedKey = null },
                            onClick = { openLink(context, donateConfig.githubRepoUrl) }
                        )
                    }

                    RivoExpressiveCard(
                        modifier = Modifier.settingsSearchHighlight("whats_new_contributions", highlightedKey) { highlightedKey = null }
                    ) {
                        RivoListItem(
                            headline = "What's New & Key Contributions",
                            supporting = if (whatsNewExpanded) "Tap to collapse" else "Major features & architectural enhancements",
                            leadingIcon = Icons.Outlined.AutoAwesome,
                            iconContainerColor = ColorOrange,
                            trailingIcon = if (whatsNewExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            trailingIconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { whatsNewExpanded = !whatsNewExpanded }
                        )

                        AnimatedVisibility(
                            visible = whatsNewExpanded,
                            enter = expandVertically(animationSpec = tween(200, easing = FastOutSlowInEasing)) + fadeIn(animationSpec = tween(160)),
                            exit = shrinkVertically(animationSpec = tween(150, easing = FastOutLinearInEasing)) + fadeOut(animationSpec = tween(110))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )

                                val gitCommits = remember { GitChangelogHelper.getRecentGitCommits() }
                                if (gitCommits.isNotEmpty()) {
                                    ContributionCategory(
                                        title = "Recent Git Changelog (v$APP_VERSION)",
                                        icon = Icons.Outlined.AutoAwesome,
                                        iconColor = ColorOrange,
                                        items = gitCommits.take(15).map { c ->
                                            if (c.hash.isNotBlank() && c.date.isNotBlank()) {
                                                "${c.hash} (${c.date}) — ${c.message}"
                                            } else {
                                                c.message
                                            }
                                        }
                                    )
                                }

                                ContributionCategory(
                                    title = "New Personalization, Glass & Call Upgrades",
                                    icon = Icons.Outlined.Palette,
                                    iconColor = ColorPurple,
                                    items = listOf(
                                        "Liquid Ripple Animation overhaul: 1.0x–5.0x speed, live reactive flows & 9 isolated triggers",
                                        "Directional 3D tilt + fade Scroll Animation across Recents, Contacts, SMS & Settings",
                                        "Floating Liquid Glass & Blur SMS Chat pills matching Bottom Bar & Dialpad FAB + SIM badges in chat",
                                        "In-call Hardware Buttons shortcuts (Vol Up, Vol Down & Power) strictly gated to active/ringing calls",
                                        "Redesigned 56.dp circular WhatsApp Call Bubble with Playback+Mic Video recording & instant permission sync",
                                        "7 expressive UI Icon Shapes + size/padding sliders & dedicated 32-shape PFP Gallery per screen",
                                        "Optional Contacts app icon in launcher App Drawer & PIN/Password Auto-Enter unlock"
                                    )
                                )

                                ContributionCategory(
                                    title = "Calling & In-Call Experience",
                                    icon = Icons.Outlined.Call,
                                    iconColor = ColorGreen,
                                    items = listOf(
                                        "Full Screen Calling Card answer style with glassmorphic cards and intuitive swipe gestures",
                                        "One-tap direct WhatsApp Video Call handoff during active cellular calls",
                                        "Manual SIM call recording toggle & AyuGram Telegram client support",
                                        "Floating call bubble fluid vertical swipe-up gesture to return to call",
                                        "Persistent auto-redial engine with countdown timer and tone feedback"
                                    )
                                )

                                ContributionCategory(
                                    title = "Privacy & Security Suite",
                                    icon = Icons.Outlined.Security,
                                    iconColor = ColorDeepPurp,
                                    items = listOf(
                                        "Isolated Alternate Numbers manager with in-app storage, backup/restore & Alt Caller ID badges",
                                        "Auth Lock screen with Smart Biometric Fallback (PIN, Pattern, or Password)",
                                        "Custom tactile Pattern Lock canvas with real-time haptic nodes & error animations",
                                        "PIN and Password credential entry screens with instant visibility toggles",
                                        "Biometric Call gating to protect incoming call answering and declining"
                                    )
                                )

                                ContributionCategory(
                                    title = "Expressive UI & Media",
                                    icon = Icons.Outlined.Palette,
                                    iconColor = ColorOrange,
                                    items = listOf(
                                        "32 PFP shapes: 30 Material 3 Expressive rotating frames with upright counter-rotated photos",
                                        "Interactive shape-aware PFP Crop Studio with multi-touch pan, zoom, rotate & live preview",
                                        "30-second looping MP4/MKV video backgrounds via ExoPlayer & animated GIF backgrounds",
                                        "Call Recorder expressive polygon shape synchronization"
                                    )
                                )

                                ContributionCategory(
                                    title = "Dialpad, Recents & SMS",
                                    icon = Icons.Outlined.Dialpad,
                                    iconColor = ColorBlue,
                                    items = listOf(
                                        "Local WhatsApp & WA Business call logs tracking with disclosure dialog & category pill",
                                        "Today & Incoming call count summary cards in Recents",
                                        "T9 predictive search and speed dial keypad integration",
                                        "* and # USSD codes & brand secret diagnostic menus database (Samsung, Xiaomi, Pixel, OnePlus)",
                                        "* long-press safe clipboard paste with symbol support & auto scroll-hide dialpad",
                                        "Smart SMS Payments & Recharge tabs with reorderable filter pills dialog"
                                    )
                                )

                                ContributionCategory(
                                    title = "Theming & Stability",
                                    icon = Icons.Outlined.Speed,
                                    iconColor = ColorTeal,
                                    items = listOf(
                                        "Pure Nothing-style B/W monochrome theme with ultra-deep blacks & crisp whites",
                                        "Restored high-contrast White mode card surfaces and borders",
                                        "Flagship 0.8x animation transition speed with smooth motion blur effects",
                                        "120fps synchronized root avatar rotation ticker with zero list lag",
                                        "Android 17 RenderThread stack overflow fix & dialpad unbounded height crash resolution"
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // ── Subtle Honest GPL-3.0 Attribution Footer ──────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Licensed under GNU GPL v3 • Based on open-source Ever Dialer",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }
        }

        if (showUpiSheet) {
            UpiDonateBottomSheet(
                config = donateConfig,
                onDismiss = { showUpiSheet = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun UpiDonateBottomSheet(
    config: DonateConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedAmount by remember { mutableStateOf<Int?>(null) }

    val amountOptions = remember {
        listOf(
            null to "Any",
            50 to "₹50",
            100 to "₹100",
            250 to "₹250",
            500 to "₹500"
        )
    }

    val upiUri = remember(config.upiId, config.upiPayeeName, selectedAmount) {
        DonateConfigRepository.buildUpiUri(config.upiId, config.upiPayeeName, selectedAmount)
    }
    val qrBitmap = remember(upiUri) {
        DonateConfigRepository.generateUpiQrBitmap(upiUri, sizePx = 560)
    }

    fun copyUpiId(message: String) {
        clipboard.setText(AnnotatedString(config.upiId))
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val sheetGlass = rememberBottomSheetGlassState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (sheetGlass.isFeatureToggledOn) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .rivoGlassSheetSurface(sheetGlass)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Support via UPI",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = config.upiPayeeName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Live UPI ID Pill with 1-Tap Copy
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCode2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = config.upiId,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { copyUpiId("UPI ID copied") },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy UPI ID",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Pure White Card for reliable scannability in all themes including AMOLED
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                tonalElevation = 0.dp,
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .padding(16.dp)
                        .size(210.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "UPI Payment QR Code",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(72.dp)
                        )
                    }
                }
            }

            // Quick Amount Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                amountOptions.forEach { (amount, label) ->
                    val isSelected = selectedAmount == amount
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedAmount = amount },
                        label = {
                            Text(
                                text = label,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            // Direct Pay via UPI App button
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        val chooser = Intent.createChooser(intent, "Pay with UPI app").apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(chooser)
                    } catch (_: ActivityNotFoundException) {
                        copyUpiId("No UPI app found — UPI ID copied!")
                    } catch (_: Exception) {
                        copyUpiId("No UPI app found — UPI ID copied!")
                    }
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.OpenInBrowser,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (selectedAmount != null) "Pay ₹$selectedAmount via UPI App" else "Pay via UPI App",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Zero-dependency native animated GIF background composable using [ImageDecoder] + [AnimatedImageDrawable]
 * on API 28+ (with graceful [Image] fallback on older APIs or decode failures).
 */
@Composable
fun AnimatedGifBackground(
    @DrawableRes resId: Int,
    modifier: Modifier = Modifier
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val context = LocalContext.current
        val decodedDrawable = remember(resId) {
            runCatching {
                val source = ImageDecoder.createSource(context.resources, resId)
                ImageDecoder.decodeDrawable(source)
            }.getOrNull()
        }
        if (decodedDrawable != null) {
            DisposableEffect(decodedDrawable) {
                (decodedDrawable as? AnimatedImageDrawable)?.start()
                onDispose {
                    (decodedDrawable as? AnimatedImageDrawable)?.stop()
                }
            }
            AndroidView(
                factory = { ctx ->
                    ImageView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        setImageDrawable(decodedDrawable)
                        (decodedDrawable as? AnimatedImageDrawable)?.start()
                    }
                },
                update = { imageView ->
                    if (imageView.drawable !== decodedDrawable) {
                        imageView.setImageDrawable(decodedDrawable)
                    }
                    val anim = imageView.drawable as? AnimatedImageDrawable
                    if (anim != null && !anim.isRunning) {
                        anim.start()
                    }
                },
                modifier = modifier
            )
            return
        }
    }

    Image(
        painter = painterResource(id = resId),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

@Composable
private fun CreatorAndDonateBentoSection(
    donateConfig: DonateConfig,
    highlightedKey: String?,
    onConsumeHighlight: () -> Unit,
    onPortfolioClick: () -> Unit,
    onUpiClick: () -> Unit,
    onBuyMeACoffeeClick: () -> Unit,
    onGitHubSponsorClick: () -> Unit
) {
    val context = LocalContext.current
    val scallopShape: Shape = remember<Shape> { PfpShapeRegistry.Scallop8.shape }
    val avatarSpin = rememberInfiniteTransition(label = "creatorAvatarScallopSpin")
    val avatarAngle by avatarSpin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "creatorAvatarAngle"
    )
    val cardShape = RoundedCornerShape(28.dp)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Card 1: Creator Card (Full-Width, directly above Donate cards) ──
        Surface(
            shape = cardShape,
            color = Color(0xFF140B24),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .fillMaxWidth()
                .settingsSearchHighlight("developer_prince", highlightedKey, onConsumeHighlight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp)
            ) {
                AnimatedGifBackground(
                    resId = R.drawable.gif_creator_bg,
                    modifier = Modifier
                        .matchParentSize()
                        .clip(cardShape)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x6E1B0E34),
                                    Color(0xAD130A26),
                                    Color(0xE00C0618)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Creator avatar framed inside rotating 8-wave scallop + glowing ring
                        Box(
                            modifier = Modifier.size(84.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFFC084FC).copy(alpha = 0.55f),
                                                Color(0xFF7C3AED).copy(alpha = 0.25f),
                                                Color.Transparent
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .size(78.dp)
                                    .graphicsLayer { rotationZ = avatarAngle }
                                    .border(
                                        width = 2.dp,
                                        brush = Brush.sweepGradient(
                                            colors = listOf(
                                                Color(0xFFE9D5FF),
                                                Color(0xFFA855F7),
                                                Color.White.copy(alpha = 0.92f),
                                                Color(0xFFC084FC),
                                                Color(0xFFE9D5FF)
                                            )
                                        ),
                                        shape = scallopShape
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .graphicsLayer { rotationZ = avatarAngle }
                                    .clip(scallopShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.creator_avatar),
                                    contentDescription = donateConfig.creatorName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            rotationZ = -avatarAngle
                                            scaleX = 1.18f
                                            scaleY = 1.18f
                                        }
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = donateConfig.creatorName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${donateConfig.handle} • Creator & Maintainer",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BentoTactileButton(
                            text = "Portfolio & Socials",
                            leadingIcon = Icons.Rounded.Language,
                            onClick = onPortfolioClick,
                            fillWidth = true,
                            modifier = Modifier.weight(1f)
                        )
                        BentoTactileButton(
                            text = "Community",
                            leadingIcon = Icons.Rounded.Groups,
                            onClick = { openLink(context, "https://t.me/yawpex") },
                            fillWidth = true,
                            modifier = Modifier
                                .weight(1f)
                                .settingsSearchHighlight("about_community_telegram", highlightedKey, onConsumeHighlight)
                        )
                    }
                }
            }
        }

        // ── Card 2: UPI Instant Support (Full-Width) ─────────────────────────
        Surface(
            shape = cardShape,
            color = Color(0xFF070B16),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .fillMaxWidth()
                .settingsSearchHighlight("donate", highlightedKey, onConsumeHighlight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 148.dp)
            ) {
                AnimatedGifBackground(
                    resId = R.drawable.gif_upi_bg,
                    modifier = Modifier
                        .matchParentSize()
                        .clip(cardShape)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x70050914),
                                    Color(0xBA060A18),
                                    Color(0xE8040710)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "UPI Instant Support",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Instant QR & direct UPI app payment",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                    Spacer(Modifier.height(2.dp))
                    BentoTactileButton(
                        text = "Pay via UPI",
                        leadingIcon = Icons.Outlined.QrCode2,
                        onClick = onUpiClick
                    )
                }
            }
        }

        // ── Card 3 & Card 4: Two Side-by-Side Half-Width Bento Cards ──────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 3: Buy Me a Coffee
            Surface(
                shape = cardShape,
                color = Color(0xFF1A0908),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .heightIn(min = 156.dp)
                ) {
                    AnimatedGifBackground(
                        resId = R.drawable.gif_bmc_bg,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(cardShape)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x661E0A08),
                                        Color(0xB8160706),
                                        Color(0xEB100404)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Buy Me a Coffee",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Tip the creator",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        BentoTactileButton(
                            text = "Support",
                            fillWidth = true,
                            onClick = onBuyMeACoffeeClick
                        )
                    }
                }
            }

            // Card 4: GitHub Sponsor
            Surface(
                shape = cardShape,
                color = Color(0xFF0A0B0E),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .heightIn(min = 156.dp)
                ) {
                    AnimatedGifBackground(
                        resId = R.drawable.gif_github_bg,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(cardShape)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x6E08090C),
                                        Color(0xBA090A0E),
                                        Color(0xEB050608)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "GitHub Sponsor",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Open source repo",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        BentoTactileButton(
                            text = "Star / Sponsor",
                            fillWidth = true,
                            onClick = onGitHubSponsorClick
                        )
                    }
                }
            }
        }
    }
}

/**
 * Crisp architectural tactile button with 12dp corner radius, glass/tonal fill,
 * 1dp hairline border, and spring press scale micro-interaction.
 */
@Composable
private fun BentoTactileButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    fillWidth: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bentoTactileScale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (fillWidth) Arrangement.SpaceBetween else Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = if (fillWidth) Modifier.weight(1f, fill = false) else Modifier
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (fillWidth) {
                Spacer(Modifier.width(6.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun AboutStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ContributionCategory(
    title: String,
    icon: ImageVector,
    iconColor: Color,
    items: List<String>
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = iconColor.copy(alpha = 0.15f),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(5.dp)
                                .background(
                                    color = iconColor.copy(alpha = 0.8f),
                                    shape = CircleShape
                                )
                        )
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}
