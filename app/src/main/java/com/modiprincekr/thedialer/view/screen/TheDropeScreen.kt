package com.modiprincekr.thedialer.view.screen

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.modiprincekr.thedialer.controller.util.makeCall
import com.modiprincekr.thedialer.thedrope.NfcHardwareState
import com.modiprincekr.thedialer.thedrope.ReceivedDropCard
import com.modiprincekr.thedialer.thedrope.TheDropeHceService
import com.modiprincekr.thedialer.thedrope.TheDropeNfcManager
import com.modiprincekr.thedialer.thedrope.TheDropeProfile
import com.modiprincekr.thedialer.thedrope.TheDropeSocialHandle
import com.modiprincekr.thedialer.thedrope.TheDropeStore
import com.modiprincekr.thedialer.thedrope.TheDropeTemplate
import com.modiprincekr.thedialer.thedrope.TheDropeTransferEvent
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

private enum class DropVisualState {
    IDLE,
    DROPPING,
    SENT,
    RECEIVED,
    FAILED
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun TheDropeScreen(
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var profile by remember { mutableStateOf(TheDropeStore.loadProfile(context)) }
    var isEditMode by remember { mutableStateOf(profile.name.isBlank() && profile.phoneNumber.isBlank()) }
    var nfcState by remember { mutableStateOf(TheDropeNfcManager.checkNfcState(context)) }
    var autoEnableAttempted by remember { mutableStateOf(false) }
    var showFullQrDialog by remember { mutableStateOf(false) }
    var receivedCard by remember { mutableStateOf<ReceivedDropCard?>(null) }

    var dropVisualState by remember { mutableStateOf(DropVisualState.IDLE) }
    var statusOverrideText by remember { mutableStateOf<String?>(null) }
    var dropProgress by remember { mutableStateOf<Float?>(null) }
    var sheetContentVisible by remember { mutableStateOf(false) }

    val cardScale = remember { Animatable(1f) }
    val cardOffsetY = remember { Animatable(0f) }
    val cardShakeX = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }

    val isTransferActive by TheDropeHceService.isTransferActive.collectAsState()

    val triggerSubtleLiftPulse: () -> Unit = {
        scope.launch {
            cardScale.animateTo(0.98f, tween(90, easing = FastOutSlowInEasing))
            cardOffsetY.animateTo(-4f, tween(130, easing = FastOutSlowInEasing))
            cardScale.animateTo(1.015f, tween(140, easing = FastOutSlowInEasing))
            cardScale.animateTo(1f, tween(160, easing = FastOutSlowInEasing))
            cardOffsetY.animateTo(0f, tween(160, easing = FastOutSlowInEasing))
        }
    }

    // Collect real HCE / ReaderMode handshake events and drive native Compose animations
    LaunchedEffect(Unit) {
        TheDropeHceService.transferEvents.collect { event ->
            when (event) {
                is TheDropeTransferEvent.Connecting -> {
                    dropVisualState = DropVisualState.DROPPING
                    statusOverrideText = "Dropping card…"
                    dropProgress = null
                    launch {
                        cardScale.animateTo(0.96f, tween(110, easing = FastOutSlowInEasing))
                        cardScale.animateTo(1.03f, tween(220, easing = FastOutSlowInEasing))
                    }
                    launch {
                        cardOffsetY.animateTo(-8f, tween(220, easing = FastOutSlowInEasing))
                    }
                }
                is TheDropeTransferEvent.Dropping -> {
                    dropVisualState = DropVisualState.DROPPING
                    val fraction = if (event.totalBytes > 0) {
                        (event.bytesTransferred.toFloat() / event.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else null
                    dropProgress = fraction
                    val pct = fraction?.let { "${(it * 100).toInt()}%" } ?: ""
                    statusOverrideText = if (pct.isNotEmpty()) "Dropping card… $pct" else "Dropping card…"
                }
                is TheDropeTransferEvent.Sent -> {
                    dropVisualState = DropVisualState.SENT
                    statusOverrideText = "Card dropped!"
                    dropProgress = 1f
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    launch {
                        burstProgress.snapTo(0f)
                        burstProgress.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
                    }
                    launch {
                        cardScale.animateTo(1.04f, tween(140, easing = FastOutSlowInEasing))
                        cardScale.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
                    }
                    launch {
                        cardOffsetY.animateTo(-6f, tween(140, easing = FastOutSlowInEasing))
                        cardOffsetY.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
                    }
                    launch {
                        delay(1800L)
                        if (dropVisualState == DropVisualState.SENT) {
                            dropVisualState = DropVisualState.IDLE
                            statusOverrideText = null
                            dropProgress = null
                        }
                    }
                }
                is TheDropeTransferEvent.Received -> {
                    dropVisualState = DropVisualState.RECEIVED
                    statusOverrideText = "Card received!"
                    dropProgress = null
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    launch {
                        burstProgress.snapTo(0f)
                        burstProgress.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
                    }
                    launch {
                        cardScale.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
                        cardOffsetY.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
                    }
                    launch {
                        delay(1600L)
                        if (dropVisualState == DropVisualState.RECEIVED) {
                            dropVisualState = DropVisualState.IDLE
                            statusOverrideText = null
                        }
                    }
                }
                is TheDropeTransferEvent.Failed -> {
                    dropVisualState = DropVisualState.FAILED
                    statusOverrideText = event.message
                    dropProgress = null
                    launch {
                        cardScale.animateTo(1f, tween(120, easing = FastOutSlowInEasing))
                        cardOffsetY.animateTo(0f, tween(120, easing = FastOutSlowInEasing))
                    }
                    launch {
                        cardShakeX.snapTo(0f)
                        listOf(-6f, 6f, -5f, 5f, -3f, 3f, 0f).forEach { target ->
                            cardShakeX.animateTo(target, tween(45, easing = LinearEasing))
                        }
                    }
                    launch {
                        delay(2600L)
                        if (dropVisualState == DropVisualState.FAILED) {
                            dropVisualState = DropVisualState.IDLE
                            statusOverrideText = null
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(receivedCard) {
        if (receivedCard != null) {
            sheetContentVisible = false
            delay(40L)
            sheetContentVisible = true
        } else {
            sheetContentVisible = false
        }
    }

    val saveProfile: (TheDropeProfile) -> Unit = { updated ->
        profile = updated
        TheDropeStore.saveProfile(context, updated)
        if (nfcState == NfcHardwareState.ENABLED && activity != null) {
            TheDropeNfcManager.startBroadcastAndReader(activity, updated) { card ->
                receivedCard = card
            }
        }
    }

    // Attempt silent Shizuku NFC enable (only if already running & permitted) or open NFC Panel
    LaunchedEffect(Unit) {
        val current = TheDropeNfcManager.checkNfcState(context)
        nfcState = current
        if (current == NfcHardwareState.DISABLED && !autoEnableAttempted) {
            autoEnableAttempted = true
            val enabledByShizuku = TheDropeNfcManager.tryEnableNfcViaShizuku()
            if (enabledByShizuku) {
                delay(450L)
                nfcState = TheDropeNfcManager.checkNfcState(context)
            } else {
                TheDropeNfcManager.openNfcTogglePanel(context)
            }
        }
    }

    // Re-check NFC state and manage ReaderMode + HCE cleanly with lifecycle
    DisposableEffect(lifecycleOwner, activity, profile) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val state = TheDropeNfcManager.checkNfcState(context)
                    nfcState = state
                    if (state == NfcHardwareState.ENABLED && activity != null) {
                        TheDropeNfcManager.startBroadcastAndReader(activity, profile) { card ->
                            receivedCard = card
                        }
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    if (activity != null) {
                        TheDropeNfcManager.stopBroadcastAndReader(activity)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (nfcState == NfcHardwareState.ENABLED && activity != null) {
            TheDropeNfcManager.startBroadcastAndReader(activity, profile) { card ->
                receivedCard = card
            }
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (activity != null) {
                TheDropeNfcManager.stopBroadcastAndReader(activity)
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = TheDropeStore.saveAvatarFromUri(context, uri)
                if (savedPath != null) {
                    saveProfile(profile.copy(avatarPath = savedPath))
                } else {
                    Toast.makeText(context, "Could not load selected photo", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val shareVcf: () -> Unit = {
        runCatching {
            val file = TheDropeStore.writeTempVcfFile(context, profile)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/x-vcard"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share The-Drope Card"))
        }.onFailure {
            Toast.makeText(context, "Could not share card file", Toast.LENGTH_SHORT).show()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "nfcPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "nfcPulseAlpha"
    )
    val radarProgress by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (dropVisualState == DropVisualState.DROPPING) 1150 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "nfcRadar"
    )
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val isMaterialExpressiveDrope = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isMaterialExpressiveDrope) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isMaterialExpressiveDrope) 64.dp else 56.dp)
                .padding(horizontal = if (isMaterialExpressiveDrope) 12.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isMaterialExpressiveDrope) {
                    Surface(
                        onClick = { navigator.navigateUp() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "The-Drope",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    IconButton(onClick = { navigator.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "The-Drope",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            if (isMaterialExpressiveDrope) {
                val modeOptions = listOf(false to "Card", true to "Edit")
                val modeColors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    activeBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                SingleChoiceSegmentedButtonRow {
                    modeOptions.forEachIndexed { idx, (editFlag, label) ->
                        SegmentedButton(
                            selected = isEditMode == editFlag,
                            onClick = { isEditMode = editFlag },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modeOptions.size),
                            colors = modeColors,
                            icon = {}
                        ) {
                            Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            } else {
                // Preview / Edit segmented pill
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.padding(end = 12.dp)
                ) {
                    Row(modifier = Modifier.padding(2.dp)) {
                        listOf(false to "Card", true to "Edit").forEach { (editFlag, label) ->
                            val selected = isEditMode == editFlag
                            Surface(
                                onClick = { isEditMode = editFlag },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = navBottom + 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // NFC Ready / Handshake Status Banner
            item {
                val effectiveDropping = dropVisualState == DropVisualState.DROPPING || isTransferActive
                val (badgeBg, badgeFg, badgeText) = when {
                    dropVisualState == DropVisualState.SENT -> Triple(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.onPrimary,
                        statusOverrideText ?: "Card dropped!"
                    )
                    dropVisualState == DropVisualState.RECEIVED -> Triple(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.onPrimary,
                        statusOverrideText ?: "Card received!"
                    )
                    dropVisualState == DropVisualState.FAILED -> Triple(
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer,
                        statusOverrideText ?: "Hold phones closer and try again"
                    )
                    effectiveDropping -> Triple(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.onPrimaryContainer,
                        statusOverrideText ?: "Dropping card…"
                    )
                    nfcState == NfcHardwareState.ENABLED -> Triple(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        MaterialTheme.colorScheme.onPrimaryContainer,
                        "Ready to Drop — tap phones together"
                    )
                    nfcState == NfcHardwareState.DISABLED -> Triple(
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.onSecondaryContainer,
                        "NFC is OFF — tap here to enable"
                    )
                    else -> Triple(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        "No NFC hardware — QR & Share ready"
                    )
                }
                Surface(
                    onClick = {
                        if (nfcState == NfcHardwareState.DISABLED) {
                            TheDropeNfcManager.openNfcTogglePanel(context)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = badgeBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationX = if (dropVisualState == DropVisualState.FAILED) {
                                cardShakeX.value * density * 0.55f
                            } else 0f
                        }
                ) {
                    Column {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            dropVisualState == DropVisualState.SENT || dropVisualState == DropVisualState.RECEIVED -> badgeFg
                                            dropVisualState == DropVisualState.FAILED -> MaterialTheme.colorScheme.error
                                            effectiveDropping -> MaterialTheme.colorScheme.primary
                                            nfcState == NfcHardwareState.ENABLED -> MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha)
                                            else -> badgeFg.copy(alpha = 0.55f)
                                        }
                                    )
                            )
                            Icon(
                                imageVector = when (dropVisualState) {
                                    DropVisualState.SENT, DropVisualState.RECEIVED -> Icons.Outlined.Check
                                    DropVisualState.FAILED -> Icons.Outlined.ErrorOutline
                                    else -> Icons.Outlined.Nfc
                                },
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = badgeText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = badgeFg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (effectiveDropping && dropProgress != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(badgeFg.copy(alpha = 0.16f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(dropProgress ?: 0f)
                                        .height(3.dp)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }

            // 2-Pill Template Selector (Identity Badge | Showcase Card)
            item {
                if (isMaterialExpressiveDrope) {
                    val tmplEntries = TheDropeTemplate.entries
                    val tmplColors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        activeBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        tmplEntries.forEachIndexed { idx, tmpl ->
                            val selected = profile.activeTemplate == tmpl
                            SegmentedButton(
                                selected = selected,
                                onClick = { saveProfile(profile.copy(activeTemplate = tmpl)) },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = tmplEntries.size),
                                colors = tmplColors,
                                icon = {}
                            ) {
                                Text(
                                    text = tmpl.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TheDropeTemplate.entries.forEach { tmpl ->
                            val selected = profile.activeTemplate == tmpl
                            Surface(
                                onClick = { saveProfile(profile.copy(activeTemplate = tmpl)) },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tmpl.label,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isEditMode) {
                // LIVE VISIBLE CARD PREVIEW WITH NFC RADAR, BURST & HANDSHAKE MOTION
                item {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val radarActive = nfcState == NfcHardwareState.ENABLED
                    val showBurst = (dropVisualState == DropVisualState.SENT || dropVisualState == DropVisualState.RECEIVED) &&
                        burstProgress.value in 0.01f..0.99f
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        // Concentric NFC Ready / Dropping radar rings + Sent/Received burst ring
                        if (radarActive || showBurst) {
                            Canvas(
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer { clip = false }
                            ) {
                                val maxR = size.minDimension * 0.62f
                                if (radarActive) {
                                    val ringAlphaScale = if (dropVisualState == DropVisualState.DROPPING || isTransferActive) 0.44f else 0.24f
                                    for (i in 0 until 3) {
                                        val phase = (radarProgress + i / 3f) % 1f
                                        val radius = maxR * (0.28f + phase * 0.85f)
                                        val alpha = (1f - phase) * ringAlphaScale
                                        drawCircle(
                                            color = primaryColor.copy(alpha = alpha),
                                            radius = radius,
                                            center = center,
                                            style = Stroke(width = (if (dropVisualState == DropVisualState.DROPPING) 3.dp else 2.dp).toPx())
                                        )
                                    }
                                }
                                if (showBurst) {
                                    val p = burstProgress.value
                                    drawCircle(
                                        color = primaryColor.copy(alpha = (1f - p) * 0.65f),
                                        radius = maxR * (0.22f + p * 0.95f),
                                        center = center,
                                        style = Stroke(width = (6.dp.toPx() * (1f - p)).coerceAtLeast(1f))
                                    )
                                    drawCircle(
                                        color = primaryColor.copy(alpha = (1f - p) * 0.35f),
                                        radius = maxR * (0.14f + p * 0.65f),
                                        center = center,
                                        style = Stroke(width = (3.dp.toPx() * (1f - p)).coerceAtLeast(1f))
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = cardScale.value
                                    scaleY = cardScale.value
                                    translationY = cardOffsetY.value * density
                                    translationX = cardShakeX.value * density
                                }
                        ) {
                            when (profile.activeTemplate) {
                                TheDropeTemplate.IDENTITY_BADGE -> TheDropeIdentityBadgeCard(
                                    profile = profile,
                                    onQrClick = {
                                        triggerSubtleLiftPulse()
                                        showFullQrDialog = true
                                    }
                                )
                                TheDropeTemplate.SHOWCASE_CARD -> TheDropeShowcaseCard(
                                    profile = profile,
                                    onQrClick = {
                                        triggerSubtleLiftPulse()
                                        showFullQrDialog = true
                                    }
                                )
                            }
                        }

                        // Checkmark confirmation badge overlaid cleanly on Drop Sent
                        androidx.compose.animation.AnimatedVisibility(
                            visible = dropVisualState == DropVisualState.SENT,
                            enter = scaleIn(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                            exit = scaleOut(tween(200)) + fadeOut(tween(200))
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 6.dp,
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Card dropped",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Action Row: Show QR | Share .vcf | Edit Card
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                triggerSubtleLiftPulse()
                                showFullQrDialog = true
                            },
                            shape = RoundedCornerShape(if (isMaterialExpressiveDrope) 50 else 14),
                            colors = if (isMaterialExpressiveDrope) ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) else ButtonDefaults.filledTonalButtonColors(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Show QR")
                        }
                        FilledTonalButton(
                            onClick = {
                                triggerSubtleLiftPulse()
                                shareVcf()
                            },
                            shape = RoundedCornerShape(if (isMaterialExpressiveDrope) 50 else 14),
                            colors = if (isMaterialExpressiveDrope) ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ) else ButtonDefaults.filledTonalButtonColors(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share .vcf")
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Full photo shared via QR/File. NFC sends compact vCard fields for instant single-tap transfer.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // CARD BUILDER EDITOR
                item {
                    val avatarBmp = rememberAvatarBitmap(profile.avatarPath)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .clickable {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarBmp != null) {
                                    Image(
                                        bitmap = avatarBmp.asImageBitmap(),
                                        contentDescription = "Profile photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "Pick photo", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Profile Picture", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Saved locally. Full photo shared via QR/File.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                        Text(if (avatarBmp != null) "Change" else "Choose")
                                    }
                                    if (avatarBmp != null) {
                                        TextButton(onClick = {
                                            TheDropeStore.deleteAvatar(context)
                                            saveProfile(profile.copy(avatarPath = null))
                                        }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                            Text("Remove", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = profile.name,
                            onValueChange = { saveProfile(profile.copy(name = it)) },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = profile.nicknameOrStatus,
                            onValueChange = { saveProfile(profile.copy(nicknameOrStatus = it)) },
                            label = { Text("Nickname / Status Tag") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = profile.phoneNumber,
                                onValueChange = { saveProfile(profile.copy(phoneNumber = it)) },
                                label = { Text("Contact Number") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = profile.sharePhone,
                                onCheckedChange = { saveProfile(profile.copy(sharePhone = it)) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = profile.email,
                                onValueChange = { saveProfile(profile.copy(email = it)) },
                                label = { Text("Email ID") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = profile.shareEmail,
                                onCheckedChange = { saveProfile(profile.copy(shareEmail = it)) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = profile.birthday,
                                onValueChange = { saveProfile(profile.copy(birthday = it)) },
                                label = { Text("Birthday (e.g. 14 Aug 2001)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = profile.shareBirthday,
                                onCheckedChange = { saveProfile(profile.copy(shareBirthday = it)) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = profile.address,
                                onValueChange = { saveProfile(profile.copy(address = it)) },
                                label = { Text("Address") },
                                maxLines = 2,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = profile.shareAddress,
                                onCheckedChange = { saveProfile(profile.copy(shareAddress = it)) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = profile.notes,
                                onValueChange = { saveProfile(profile.copy(notes = it)) },
                                label = { Text("Notes / Bio / Tagline") },
                                maxLines = 3,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = profile.shareNotes,
                                onCheckedChange = { saveProfile(profile.copy(shareNotes = it)) }
                            )
                        }
                        OutlinedTextField(
                            value = profile.footerMotto,
                            onValueChange = { saveProfile(profile.copy(footerMotto = it)) },
                            label = { Text("Footer Motto / ID Tag (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = profile.cardCode,
                            onValueChange = { saveProfile(profile.copy(cardCode = it)) },
                            label = { Text("Custom Card Code (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Dynamic Social Handles Editor
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Social Media Handles", fontWeight = FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = profile.shareSocials,
                                    onCheckedChange = { saveProfile(profile.copy(shareSocials = it)) }
                                )
                                FilledTonalButton(
                                    onClick = {
                                        val next = profile.socials + TheDropeSocialHandle(
                                            id = UUID.randomUUID().toString(),
                                            platform = "Instagram",
                                            handle = ""
                                        )
                                        saveProfile(profile.copy(socials = next))
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add")
                                }
                            }
                        }

                        profile.socials.forEachIndexed { idx, social ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = social.platform,
                                    onValueChange = { v ->
                                        val updated = profile.socials.toMutableList()
                                        updated[idx] = social.copy(platform = v)
                                        saveProfile(profile.copy(socials = updated))
                                    },
                                    label = { Text("Platform") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.42f)
                                )
                                OutlinedTextField(
                                    value = social.handle,
                                    onValueChange = { v ->
                                        val updated = profile.socials.toMutableList()
                                        updated[idx] = social.copy(handle = v)
                                        saveProfile(profile.copy(socials = updated))
                                    },
                                    label = { Text("@handle") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.58f)
                                )
                                IconButton(
                                    onClick = {
                                        saveProfile(profile.copy(socials = profile.socials.filterNot { it.id == social.id }))
                                    }
                                ) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Remove social", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        FilledTonalButton(
                            onClick = { isEditMode = false },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Preview Visible Card")
                        }
                    }
                }
            }
        }
    }

    // Full-screen crisp scannable QR Dialog
    if (showFullQrDialog) {
        val qrBmp = remember(profile) {
            TheDropeNfcManager.generateQrBitmap(profile.toVCard(includePhoto = false), 720)
        }
        Dialog(onDismissRequest = { showFullQrDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = profile.name.ifBlank { "The-Drope Card" },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A1D21)
                    )
                    if (qrBmp != null) {
                        Image(
                            bitmap = qrBmp.asImageBitmap(),
                            contentDescription = "Full QR Code",
                            modifier = Modifier
                                .size(250.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                        )
                    } else {
                        Text("Add your name or phone to generate QR", color = Color(0xFF5D6570), fontSize = 13.sp)
                    }
                    Text(
                        text = "Scan with any phone camera to save contact",
                        fontSize = 12.sp,
                        color = Color(0xFF5D6570)
                    )
                    OutlinedButton(onClick = { showFullQrDialog = false }) {
                        Text("Close", color = Color(0xFF1A1D21))
                    }
                }
            }
        }
    }

    // Incoming Drop Receive Preview Sheet
    receivedCard?.let { card ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { receivedCard = null },
            sheetState = sheetState
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = sheetContentVisible,
                enter = slideInVertically(
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    initialOffsetY = { it / 4 }
                ) + fadeIn(tween(220))
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Received Drop", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(card.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (card.nickname.isNotBlank()) {
                    Text(card.nickname, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (card.phoneNumber.isNotBlank()) Text("Phone: ${card.phoneNumber}", fontSize = 13.sp)
                    if (card.email.isNotBlank()) Text("Email: ${card.email}", fontSize = 13.sp)
                    if (card.birthday.isNotBlank()) Text("Birthday: ${card.birthday}", fontSize = 13.sp)
                    if (card.address.isNotBlank()) Text("Address: ${card.address}", fontSize = 13.sp)
                    card.socials.forEach { s ->
                        Text("${s.platform}: ${s.handle}", fontSize = 13.sp)
                    }
                    if (card.notes.isNotBlank()) {
                        HorizontalDivider(thickness = 0.5.dp)
                        Text(card.notes, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            insertReceivedCardToContacts(context, card)
                            receivedCard = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (card.phoneNumber.isNotBlank()) {
                        FilledTonalButton(
                            onClick = {
                                makeCall(context, card.phoneNumber)
                                receivedCard = null
                            }
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = "Call", modifier = Modifier.size(16.dp))
                        }
                        FilledTonalButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(card.phoneNumber)}")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(intent) }
                                receivedCard = null
                            }
                        ) {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Message", modifier = Modifier.size(16.dp))
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("The-Drope Card", card.rawPayload.ifBlank { card.name }))
                            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                    }
                }
            }
            }
        }
    }
}

private fun insertReceivedCardToContacts(context: Context, card: ReceivedDropCard) {
    val combinedNote = buildList {
        if (card.nickname.isNotBlank()) add("Nickname: ${card.nickname}")
        if (card.birthday.isNotBlank()) add("Birthday: ${card.birthday}")
        if (card.socials.isNotEmpty()) {
            add(card.socials.joinToString(", ") { "${it.platform}: ${it.handle}" })
        }
        if (card.notes.isNotBlank()) add(card.notes)
    }.joinToString("\n")

    val intent = Intent(Intent.ACTION_INSERT).apply {
        type = ContactsContract.Contacts.CONTENT_TYPE
        putExtra(ContactsContract.Intents.Insert.NAME, card.name)
        if (card.phoneNumber.isNotBlank()) putExtra(ContactsContract.Intents.Insert.PHONE, card.phoneNumber)
        if (card.email.isNotBlank()) putExtra(ContactsContract.Intents.Insert.EMAIL, card.email)
        if (card.address.isNotBlank()) putExtra(ContactsContract.Intents.Insert.POSTAL, card.address)
        if (combinedNote.isNotBlank()) putExtra(ContactsContract.Intents.Insert.NOTES, combinedNote)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
