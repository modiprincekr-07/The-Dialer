package com.modiprincekr.thedialer.view.screen

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.kadi.KadiGraphRepository
import com.modiprincekr.thedialer.kadi.KadiGraphSnapshot
import com.modiprincekr.thedialer.kadi.KadiNodeEntity
import com.modiprincekr.thedialer.kadi.KadiNodeInfo
import com.modiprincekr.thedialer.kadi.KadiPlacement
import com.modiprincekr.thedialer.kadi.KadiQaAnswer
import com.modiprincekr.thedialer.kadi.KadiQuat
import com.modiprincekr.thedialer.kadi.KadiVec3
import com.modiprincekr.thedialer.view.theme.TabTransitionStyle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

private data class PickedContactData(
    val displayName: String,
    val contactId: String?,
    val lookupKey: String?,
    val phoneNumber: String?,
    val photoUri: String?
)

private data class ProjectedKadiNode(
    val node: KadiNodeEntity,
    val info: KadiNodeInfo,
    val anchorX: Float,
    val anchorY: Float,
    val anchorZ: Float,
    val pillCenterX: Float,
    val pillCenterY: Float,
    val pillZ: Float,
    val scale: Float,
    val alpha: Float,
    val isBackHemisphere: Boolean,
    val hasRecentCall: Boolean
)

private data class PillHitBox(
    val nodeId: String,
    val rect: Rect,
    val z: Float
)

private const val RECENCY_7_DAYS_MS = 7L * 24L * 3_600_000L

@Destination<RootGraph>(style = TabTransitionStyle::class)
@Composable
fun KadiScreen(
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val scope = rememberCoroutineScope()
    val settingsVersion by prefs.settingsChanged.collectAsState()

    val hideHidden = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_KADI_HIDE_HIDDEN, true) }
    val showRecencyTint = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_KADI_SHOW_RECENCY_TINT, true) }
    val inertiaEnabled = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_KADI_INERTIA, true) }

    val palette = rememberKadiPalette()
    val rawNodes by remember { KadiGraphRepository.observeNodes(context) }.collectAsState(initial = emptyList())
    val rawEdges by remember { KadiGraphRepository.observeEdges(context) }.collectAsState(initial = emptyList())

    var snapshot by remember { mutableStateOf<KadiGraphSnapshot?>(null) }
    var isListView by remember { mutableStateOf(false) }
    var listSearch by remember { mutableStateOf("") }

    // Camera state (unit quaternion + zoom + unbounded pan)
    var cameraQuat by remember { mutableStateOf(KadiQuat.IDENTITY) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var velX by remember { mutableFloatStateOf(0f) }
    var velY by remember { mutableFloatStateOf(0f) }
    var isInteracting by remember { mutableStateOf(false) }
    var targetQuat by remember { mutableStateOf<KadiQuat?>(null) }

    // UI dialog/sheet states
    var selectedNodeId by remember { mutableStateOf<String?>(null) }
    var addParentNodeId by remember { mutableStateOf<String?>(null) }
    var pendingPickedContact by remember { mutableStateOf<PickedContactData?>(null) }
    var showAddManualDialog by remember { mutableStateOf(false) }
    var editNode by remember { mutableStateOf<KadiNodeEntity?>(null) }
    var linkSourceNode by remember { mutableStateOf<KadiNodeEntity?>(null) }
    var deleteTargetInfo by remember { mutableStateOf<KadiNodeInfo?>(null) }
    var showAskSheet by remember { mutableStateOf(false) }
    var askLoading by remember { mutableStateOf(false) }
    var askAnswer by remember { mutableStateOf<KadiQaAnswer?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    // Track last tap for double-tap focus detection on pills
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }
    var lastTapNodeId by remember { mutableStateOf<String?>(null) }

    // Ensure central "Me" node exists on first launch (NO fabricated contacts!)
    LaunchedEffect(Unit) {
        KadiGraphRepository.ensureCenterNode(context)
    }

    LaunchedEffect(rawNodes, rawEdges, settingsVersion) {
        snapshot = KadiGraphRepository.buildSnapshot(
            context = context,
            prefs = prefs,
            rawNodes = rawNodes,
            rawEdges = rawEdges
        )
    }

    // Gentle inertia decay & slerp camera focus loop
    LaunchedEffect(inertiaEnabled) {
        while (true) {
            withFrameNanos {
                val focusTarget = targetQuat
                if (focusTarget != null && !isInteracting) {
                    val next = cameraQuat.slerp(focusTarget, 0.16f)
                    cameraQuat = next
                    val diff = abs(next.w * focusTarget.w + next.x * focusTarget.x + next.y * focusTarget.y + next.z * focusTarget.z)
                    if (diff > 0.9994f) {
                        cameraQuat = focusTarget
                        targetQuat = null
                    }
                } else if (inertiaEnabled && !isInteracting && (abs(velX) > 0.0008f || abs(velY) > 0.0008f)) {
                    val qY = KadiQuat.fromAxisAngle(KadiVec3(0f, 1f, 0f), velX)
                    val qX = KadiQuat.fromAxisAngle(KadiVec3(1f, 0f, 0f), -velY)
                    cameraQuat = (qY * qX * cameraQuat).normalized()
                    velX *= 0.92f
                    velY *= 0.92f
                }
            }
        }
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri: Uri? ->
        if (uri != null) {
            val picked = readPickedContact(context, uri)
            if (picked != null) {
                pendingPickedContact = picked
                showAddManualDialog = true
            } else {
                Toast.makeText(context, "Could not read selected contact", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val focusOnNode: (String) -> Unit = { nodeId ->
        val node = snapshot?.nodes?.firstOrNull { it.nodeId == nodeId }
        if (node != null && !node.isCenter) {
            val dir = KadiVec3(node.dirX, node.dirY, node.dirZ)
            targetQuat = KadiQuat.lookAtFront(dir)
            panOffset = Offset.Zero
            isListView = false
        }
    }

    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val currentSnapshot = snapshot

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        if (!isListView) {
            KadiOrbCanvas(
                snapshot = currentSnapshot,
                palette = palette,
                cameraQuat = cameraQuat,
                zoom = zoom,
                panOffset = panOffset,
                showRecencyTint = showRecencyTint,
                onGestureStart = {
                    isInteracting = true
                    targetQuat = null
                    velX = 0f
                    velY = 0f
                },
                onRotateDelta = { dxRad, dyRad ->
                    val qY = KadiQuat.fromAxisAngle(KadiVec3(0f, 1f, 0f), dxRad)
                    val qX = KadiQuat.fromAxisAngle(KadiVec3(1f, 0f, 0f), -dyRad)
                    cameraQuat = (qY * qX * cameraQuat).normalized()
                    velX = dxRad * 0.65f
                    velY = dyRad * 0.65f
                },
                onZoomAndPan = { zoomFactor, panDelta ->
                    zoom = (zoom * zoomFactor).coerceIn(0.25f, 3.5f)
                    panOffset += panDelta
                },
                onGestureEnd = {
                    isInteracting = false
                },
                onNodeTap = { nodeId ->
                    val now = System.currentTimeMillis()
                    if (nodeId != KadiGraphRepository.CENTER_NODE_ID &&
                        nodeId == lastTapNodeId &&
                        (now - lastTapTimeMs) <= 320L
                    ) {
                        focusOnNode(nodeId)
                        lastTapNodeId = null
                        lastTapTimeMs = 0L
                    } else {
                        lastTapNodeId = nodeId
                        lastTapTimeMs = now
                        selectedNodeId = nodeId
                    }
                }
            )
        } else {
            // Clean searchable List view grouped by hop depth
            val allNonCenter = remember(currentSnapshot, listSearch) {
                val q = listSearch.trim().lowercase()
                currentSnapshot?.nodes.orEmpty()
                    .filterNot { it.isCenter }
                    .mapNotNull { currentSnapshot?.nodeInfoById?.get(it.nodeId) }
                    .filter { info ->
                        q.isEmpty() ||
                            info.node.displayLabel.lowercase().contains(q) ||
                            info.node.relationLabel.lowercase().contains(q) ||
                            info.node.contextTag.lowercase().contains(q) ||
                            info.pathBreadcrumb.lowercase().contains(q)
                    }
                    .sortedWith(compareBy<KadiNodeInfo> { if (it.hopDepth < 0) 99 else it.hopDepth }.thenBy { it.node.displayLabel })
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(top = 62.dp)
            ) {
                OutlinedTextField(
                    value = listSearch,
                    onValueChange = { listSearch = it },
                    placeholder = { Text("Search people or relations…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
                if (allNonCenter.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = navBottomPad + 80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (listSearch.isBlank()) "No people added yet. Switch to Orb and tap Me." else "No matches found.",
                            color = palette.textSecondary,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = navBottomPad + 96.dp)
                    ) {
                        items(allNonCenter, key = { it.node.nodeId }) { info ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedNodeId = info.node.nodeId }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = info.node.displayLabel,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "L${info.hopDepth.coerceAtLeast(1)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textSecondary
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = info.pathBreadcrumb,
                                    fontSize = 12.sp,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val ts = info.callSummary?.lastCallTimestamp ?: 0L
                                if (ts > 0L) {
                                    Text(
                                        text = "Last call: ${formatKadiDateTime(ts)}",
                                        fontSize = 11.sp,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            HorizontalDivider(
                                color = palette.divider,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Minimal Top Floating Bar: Kadi | Orb/List | Ask | Settings
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Kadi",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.cardBg,
                    border = BorderStroke(0.5.dp, palette.pillBorder)
                ) {
                    Row(modifier = Modifier.padding(2.dp)) {
                        listOf(false to "Orb", true to "List").forEach { (isList, label) ->
                            val selected = isListView == isList
                            Surface(
                                onClick = { isListView = isList },
                                shape = CircleShape,
                                color = if (selected) palette.textPrimary else Color.Transparent
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) palette.canvas else palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = { showAskSheet = true }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = "Ask Kadi", tint = palette.textPrimary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { showSettingsSheet = true }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Outlined.Tune, contentDescription = "Kadi settings", tint = palette.textPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Subtle empty hint on first launch (only "Me" sphere exists)
        if (!isListView && currentSnapshot != null && currentSnapshot.nodes.count { !it.isCenter } == 0) {
            Surface(
                shape = CircleShape,
                color = palette.cardBg.copy(alpha = 0.92f),
                border = BorderStroke(0.5.dp, palette.pillBorder),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBottomPad + 100.dp)
            ) {
                Text(
                    text = "Tap Me to add your first person",
                    fontSize = 12.sp,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // Floating Re-center button (bottom-right)
        if (!isListView) {
            FloatingActionButton(
                onClick = {
                    targetQuat = KadiQuat.IDENTITY
                    zoom = 1f
                    panOffset = Offset.Zero
                    velX = 0f
                    velY = 0f
                },
                shape = CircleShape,
                containerColor = palette.pillBg,
                contentColor = palette.textPrimary,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = navBottomPad + 96.dp)
                    .size(46.dp)
            ) {
                Icon(Icons.Outlined.CenterFocusWeak, contentDescription = "Re-center orb", modifier = Modifier.size(21.dp))
            }
        }
    }

    // Node Action Sheet
    val selectedInfo = selectedNodeId?.let { currentSnapshot?.nodeInfoById?.get(it) }
    if (selectedInfo != null) {
        KadiNodeActionSheet(
            info = selectedInfo,
            palette = palette,
            context = context,
            onDismiss = { selectedNodeId = null },
            onAddFromContacts = {
                addParentNodeId = selectedInfo.node.nodeId
                selectedNodeId = null
                contactPickerLauncher.launch(null)
            },
            onAddManually = {
                addParentNodeId = selectedInfo.node.nodeId
                pendingPickedContact = null
                selectedNodeId = null
                showAddManualDialog = true
            },
            onFocus = {
                val id = selectedInfo.node.nodeId
                selectedNodeId = null
                focusOnNode(id)
            },
            onEdit = {
                editNode = selectedInfo.node
                selectedNodeId = null
            },
            onAddSecondaryLink = {
                linkSourceNode = selectedInfo.node
                selectedNodeId = null
            },
            onDelete = {
                deleteTargetInfo = selectedInfo
                selectedNodeId = null
            }
        )
    }

    // Add Person Dialog (from Contacts or Manual)
    if (showAddManualDialog && addParentNodeId != null) {
        val picked = pendingPickedContact
        KadiPersonEditorDialog(
            title = if (picked != null) "Add ${picked.displayName}" else "Add Person",
            initialLabel = picked?.displayName.orEmpty(),
            initialPhone = picked?.phoneNumber.orEmpty(),
            isPhoneEditable = true,
            onDismiss = {
                showAddManualDialog = false
                pendingPickedContact = null
                addParentNodeId = null
            },
            onSave = { label, relation, tag, phone, note, accentHex ->
                val parentId = addParentNodeId ?: KadiGraphRepository.CENTER_NODE_ID
                showAddManualDialog = false
                val pickedRef = pendingPickedContact
                pendingPickedContact = null
                addParentNodeId = null
                scope.launch {
                    KadiGraphRepository.addPerson(
                        context = context,
                        parentNodeId = parentId,
                        displayLabel = label,
                        relationLabel = relation,
                        contextTag = tag,
                        note = note,
                        accentColorHex = accentHex,
                        contactId = pickedRef?.contactId,
                        lookupKey = pickedRef?.lookupKey,
                        phoneNumber = phone,
                        photoUri = pickedRef?.photoUri
                    )
                }
            }
        )
    }

    // Edit Person Dialog
    editNode?.let { target ->
        KadiPersonEditorDialog(
            title = "Edit ${target.displayLabel}",
            initialLabel = target.displayLabel,
            initialRelation = target.relationLabel,
            initialContextTag = target.contextTag,
            initialPhone = target.phoneNumber.orEmpty(),
            initialNote = target.note,
            initialAccentHex = target.accentColorHex,
            onDismiss = { editNode = null },
            onSave = { label, relation, tag, phone, note, accentHex ->
                editNode = null
                scope.launch {
                    KadiGraphRepository.updatePerson(
                        context = context,
                        nodeId = target.nodeId,
                        displayLabel = label,
                        relationLabel = relation,
                        contextTag = tag,
                        note = note,
                        accentColorHex = accentHex,
                        phoneNumber = phone
                    )
                }
            }
        )
    }

    // Secondary Link Dialog
    linkSourceNode?.let { source ->
        val candidates = currentSnapshot?.nodes.orEmpty()
            .filter { !it.isCenter && it.nodeId != source.nodeId }
        KadiSecondaryLinkDialog(
            sourceNode = source,
            candidateNodes = candidates,
            onDismiss = { linkSourceNode = null },
            onCreateLink = { targetId, relation ->
                linkSourceNode = null
                scope.launch {
                    KadiGraphRepository.addSecondaryLink(context, source.nodeId, targetId, relation)
                    Toast.makeText(context, "Secondary link added", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Delete Confirm Dialog
    deleteTargetInfo?.let { target ->
        KadiDeleteConfirmDialog(
            info = target,
            onDismiss = { deleteTargetInfo = null },
            onConfirm = { reparent ->
                deleteTargetInfo = null
                scope.launch {
                    KadiGraphRepository.deletePerson(context, target.node.nodeId, reparent)
                }
            }
        )
    }

    // Ask Kadi Sheet
    if (showAskSheet) {
        KadiAskSheet(
            palette = palette,
            isLoading = askLoading,
            lastAnswer = askAnswer,
            onAsk = { q ->
                val snap = currentSnapshot ?: return@KadiAskSheet
                askLoading = true
                scope.launch {
                    askAnswer = KadiGraphRepository.answerQuery(context, snap, q)
                    askLoading = false
                }
            },
            onFocusNode = focusOnNode,
            onDismiss = { showAskSheet = false }
        )
    }

    // Kadi Settings Sheet
    if (showSettingsSheet) {
        KadiSettingsSheet(
            palette = palette,
            hideHidden = hideHidden,
            showRecencyTint = showRecencyTint,
            inertiaEnabled = inertiaEnabled,
            context = context,
            onToggleHideHidden = { prefs.setBoolean(PreferenceManager.KEY_KADI_HIDE_HIDDEN, it) },
            onToggleRecencyTint = { prefs.setBoolean(PreferenceManager.KEY_KADI_SHOW_RECENCY_TINT, it) },
            onToggleInertia = { prefs.setBoolean(PreferenceManager.KEY_KADI_INERTIA, it) },
            onExportJson = {
                scope.launch {
                    val json = KadiGraphRepository.exportGraphJson(context)
                    copyJsonToClipboard(context, json)
                }
            },
            onResetGraph = {
                scope.launch {
                    KadiGraphRepository.resetGraph(context)
                    Toast.makeText(context, "Kadi graph reset", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showSettingsSheet = false }
        )
    }
}

@Composable
private fun KadiOrbCanvas(
    snapshot: KadiGraphSnapshot?,
    palette: KadiPalette,
    cameraQuat: KadiQuat,
    zoom: Float,
    panOffset: Offset,
    showRecencyTint: Boolean,
    onGestureStart: () -> Unit,
    onRotateDelta: (dxRad: Float, dyRad: Float) -> Unit,
    onZoomAndPan: (zoomFactor: Float, panDelta: Offset) -> Unit,
    onGestureEnd: () -> Unit,
    onNodeTap: (nodeId: String) -> Unit
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val baseRadiusPx = with(density) { 122.dp.toPx() }
    val fibDots = remember { KadiPlacement.fibonacciSpherePoints(42) }
    val nowMs = remember(snapshot) { System.currentTimeMillis() }

    // Mutable hit-box lists & refs updated each draw pass for exact inverse painter's-order hit testing
    val renderedHitBoxes = remember { mutableListOf<PillHitBox>() }
    val lastCenterRef = remember { mutableStateOf(Offset.Zero) }
    val lastSphereRadiusRef = remember { mutableFloatStateOf(baseRadiusPx) }
    val currentZoom by rememberUpdatedState(zoom)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    val downPos = firstDown.position
                    var movedTotal = 0f
                    var usedMultiTouch = false
                    var lastPos = downPos
                    onGestureStart()

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break

                        if (pressed.size >= 2) {
                            usedMultiTouch = true
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            if (abs(zoomChange - 1f) > 0.002f || panChange.getDistance() > 0.2f) {
                                onZoomAndPan(zoomChange, panChange)
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else if (!usedMultiTouch) {
                            val ch = pressed.first()
                            val delta = ch.position - lastPos
                            lastPos = ch.position
                            movedTotal += hypot(delta.x, delta.y)
                            if (movedTotal > touchSlop) {
                                val rotScale = 0.0062f / currentZoom.coerceIn(0.6f, 2.0f)
                                onRotateDelta(delta.x * rotScale, delta.y * rotScale)
                                ch.consume()
                            }
                        }
                    }

                    onGestureEnd()

                    if (!usedMultiTouch && movedTotal <= touchSlop) {
                        // Inverse painter's-order hit-testing: frontmost visible pill -> center Me sphere
                        val hitPill = renderedHitBoxes
                            .asReversed()
                            .firstOrNull { it.rect.contains(downPos) }
                        if (hitPill != null) {
                            onNodeTap(hitPill.nodeId)
                        } else {
                            val distToCenter = (downPos - lastCenterRef.value).getDistance()
                            if (distToCenter <= lastSphereRadiusRef.floatValue) {
                                onNodeTap(KadiGraphRepository.CENTER_NODE_ID)
                            }
                        }
                    }
                }
            }
    ) {
        val cx = size.width * 0.5f + panOffset.x
        val cy = size.height * 0.5f + panOffset.y
        val center = Offset(cx, cy)
        val sphereR = baseRadiusPx * zoom
        lastCenterRef.value = center
        lastSphereRadiusRef.floatValue = sphereR
        renderedHitBoxes.clear()

        val snap = snapshot
        val nodes = snap?.nodes.orEmpty()
        val edges = snap?.edges.orEmpty()
        val infoMap = snap?.nodeInfoById.orEmpty()

        // Project all non-center nodes into 3D rotated camera space
        val projectedMap = HashMap<String, ProjectedKadiNode>(nodes.size)
        for (node in nodes) {
            if (node.isCenter) continue
            val info = infoMap[node.nodeId] ?: continue
            val rotatedDir = cameraQuat.rotate(KadiVec3(node.dirX, node.dirY, node.dirZ)).normalized()
            val anchorX = cx + rotatedDir.x * sphereR
            val anchorY = cy + rotatedDir.y * sphereR
            val pillDist = sphereR * node.radialDistance.coerceAtLeast(1.45f)
            val pillX = cx + rotatedDir.x * pillDist
            val pillY = cy + rotatedDir.y * pillDist
            val depthNorm = ((rotatedDir.z + 1f) * 0.5f).coerceIn(0f, 1f)
            val isBack = rotatedDir.z < 0f
            val scale = if (isBack) 0.78f + depthNorm * 0.14f else 0.90f + depthNorm * 0.14f
            val alpha = if (isBack) 0.22f + depthNorm * 0.26f else 0.86f + depthNorm * 0.14f
            val lastCallTs = info.callSummary?.lastCallTimestamp ?: 0L
            val isRecent = showRecencyTint && lastCallTs > 0L && (nowMs - lastCallTs) <= RECENCY_7_DAYS_MS

            projectedMap[node.nodeId] = ProjectedKadiNode(
                node = node,
                info = info,
                anchorX = anchorX,
                anchorY = anchorY,
                anchorZ = rotatedDir.z,
                pillCenterX = pillX,
                pillCenterY = pillY,
                pillZ = rotatedDir.z,
                scale = scale,
                alpha = alpha,
                isBackHemisphere = isBack,
                hasRecentCall = isRecent
            )
        }

        val backNodes = projectedMap.values.filter { it.isBackHemisphere }.sortedBy { it.pillZ }
        val frontNodes = projectedMap.values.filterNot { it.isBackHemisphere }.sortedBy { it.pillZ }

        fun drawConnectorForNode(p: ProjectedKadiNode, strokeAlpha: Float) {
            val parentId = p.info.parentNodeId
            val start = if (parentId == null || parentId == KadiGraphRepository.CENTER_NODE_ID) {
                Offset(p.anchorX, p.anchorY)
            } else {
                val parentProj = projectedMap[parentId]
                if (parentProj != null) Offset(parentProj.pillCenterX, parentProj.pillCenterY)
                else Offset(p.anchorX, p.anchorY)
            }
            val lineCol = if (p.hasRecentCall) palette.recentTint else palette.lineColor
            drawLine(
                color = lineCol.copy(alpha = strokeAlpha),
                start = start,
                end = Offset(p.pillCenterX, p.pillCenterY),
                strokeWidth = (1.2.dp.toPx() * zoom.coerceIn(0.6f, 1.4f))
            )
        }

        fun drawPillNode(p: ProjectedKadiNode, recordHit: Boolean) {
            val fontSize = (13f * p.scale * zoom.coerceIn(0.65f, 1.35f)).coerceIn(9f, 19f).sp
            val textStyle = TextStyle(
                fontSize = fontSize,
                fontWeight = if (p.isBackHemisphere) FontWeight.Normal else FontWeight.Medium,
                color = palette.textPrimary.copy(alpha = p.alpha)
            )
            val measured = textMeasurer.measure(
                text = p.node.displayLabel,
                style = textStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val hasDot = p.node.accentColorHex != null || p.hasRecentCall
            val dotSize = if (hasDot) (7.dp.toPx() * p.scale * zoom.coerceIn(0.65f, 1.3f)) else 0f
            val dotGap = if (hasDot) (6.dp.toPx() * p.scale) else 0f
            val padH = 11.dp.toPx() * p.scale * zoom.coerceIn(0.7f, 1.3f)
            val padV = 6.dp.toPx() * p.scale * zoom.coerceIn(0.7f, 1.3f)

            val pillW = measured.size.width + padH * 2f + dotSize + dotGap
            val pillH = measured.size.height + padV * 2f
            val left = p.pillCenterX - pillW / 2f
            val top = p.pillCenterY - pillH / 2f
            val corner = CornerRadius(pillH / 2f, pillH / 2f)

            drawRoundRect(
                color = palette.pillBg.copy(alpha = if (p.isBackHemisphere) p.alpha * 0.85f else 0.96f),
                topLeft = Offset(left, top),
                size = Size(pillW, pillH),
                cornerRadius = corner
            )
            val borderColor = if (p.hasRecentCall && !p.isBackHemisphere) palette.recentTint else palette.pillBorder
            drawRoundRect(
                color = borderColor.copy(alpha = p.alpha),
                topLeft = Offset(left, top),
                size = Size(pillW, pillH),
                cornerRadius = corner,
                style = Stroke(width = if (p.hasRecentCall && !p.isBackHemisphere) 1.4.dp.toPx() else 1.dp.toPx())
            )
            if (hasDot) {
                val dotColor = parseHexColorOrNull(p.node.accentColorHex)
                    ?: if (p.hasRecentCall) palette.recentTint else palette.pinColor
                drawCircle(
                    color = dotColor.copy(alpha = p.alpha),
                    radius = dotSize / 2f,
                    center = Offset(left + padH + dotSize / 2f, p.pillCenterY)
                )
            }
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    left + padH + dotSize + dotGap,
                    top + padV
                )
            )
            if (recordHit && !p.isBackHemisphere) {
                renderedHitBoxes.add(
                    PillHitBox(
                        nodeId = p.node.nodeId,
                        rect = Rect(left - 6f, top - 6f, left + pillW + 6f, top + pillH + 6f),
                        z = p.pillZ
                    )
                )
            }
        }

        // LAYER 1: Back-hemisphere connectors & pills (occluded behind sphere)
        for (p in backNodes) {
            drawConnectorForNode(p, strokeAlpha = p.alpha * 0.85f)
            drawPillNode(p, recordHit = false)
        }

        // LAYER 2: Secondary cross-edges behind sphere when both endpoints are behind
        edges.forEach { edge ->
            if (edge.fromNodeId == KadiGraphRepository.CENTER_NODE_ID || edge.toNodeId == KadiGraphRepository.CENTER_NODE_ID) return@forEach
            val a = projectedMap[edge.fromNodeId] ?: return@forEach
            val b = projectedMap[edge.toNodeId] ?: return@forEach
            // Skip primary parent-child edge already drawn
            if (b.info.parentNodeId == a.node.nodeId || a.info.parentNodeId == b.node.nodeId) return@forEach
            val avgAlpha = ((a.alpha + b.alpha) * 0.5f * 0.55f).coerceIn(0.12f, 0.55f)
            drawLine(
                color = palette.secondaryLineColor.copy(alpha = avgAlpha),
                start = Offset(a.pillCenterX, a.pillCenterY),
                end = Offset(b.pillCenterX, b.pillCenterY),
                strokeWidth = 0.9.dp.toPx()
            )
        }

        // LAYER 3: Central Shaded 3D "Me" Sphere + subtle Fibonacci surface dots
        val highlightCenter = Offset(cx - sphereR * 0.34f, cy - sphereR * 0.34f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.sphereHighlight, palette.sphereMid, palette.sphereShadow),
                center = highlightCenter,
                radius = sphereR * 1.42f
            ),
            radius = sphereR,
            center = center
        )
        drawCircle(
            color = palette.sphereRim,
            radius = sphereR,
            center = center,
            style = Stroke(width = (1.2.dp.toPx() * zoom.coerceIn(0.7f, 1.4f)))
        )

        // Subtle Fibonacci 3D dots on front hemisphere of the sphere
        for (pt in fibDots) {
            val rpt = cameraQuat.rotate(pt)
            if (rpt.z > -0.05f) {
                val dotAlpha = ((rpt.z + 0.05f) / 1.05f * 0.34f).coerceIn(0.05f, 0.34f)
                drawCircle(
                    color = palette.sphereDot.copy(alpha = dotAlpha),
                    radius = (2.1.dp.toPx() * zoom.coerceIn(0.6f, 1.4f)),
                    center = Offset(cx + rpt.x * sphereR * 0.98f, cy + rpt.y * sphereR * 0.98f)
                )
            }
        }

        // Centered "Me" label inside the sphere
        val meStyle = TextStyle(
            fontSize = (20f * zoom.coerceIn(0.65f, 1.35f)).coerceIn(13f, 28f).sp,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary.copy(alpha = 0.88f)
        )
        val meLayout = textMeasurer.measure("Me", style = meStyle)
        drawText(
            textLayoutResult = meLayout,
            topLeft = Offset(cx - meLayout.size.width / 2f, cy - meLayout.size.height / 2f)
        )

        // LAYER 4: Front-hemisphere surface pins, crisp connectors & foreground pills
        for (p in frontNodes) {
            val isDirectL1 = p.info.parentNodeId == KadiGraphRepository.CENTER_NODE_ID
            drawConnectorForNode(p, strokeAlpha = p.alpha * 0.88f)
            if (isDirectL1) {
                drawCircle(
                    color = palette.pinColor.copy(alpha = p.alpha),
                    radius = (4.2.dp.toPx() * zoom.coerceIn(0.65f, 1.35f)),
                    center = Offset(p.anchorX, p.anchorY)
                )
            }
            drawPillNode(p, recordHit = true)
        }
    }
}

private fun readPickedContact(context: Context, uri: Uri): PickedContactData? {
    return runCatching {
        val resolver = context.contentResolver
        resolver.query(
            uri,
            arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.LOOKUP_KEY,
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.Contacts.PHOTO_THUMBNAIL_URI
            ),
            null,
            null,
            null
        )?.use { c ->
            if (!c.moveToFirst()) return@runCatching null
            val id = c.getLong(0).toString()
            val lookupKey = c.getString(1)
            val name = c.getString(2)?.takeIf { it.isNotBlank() } ?: "Contact"
            val photoUri = c.getString(3)
            var phone: String? = null
            resolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(id),
                null
            )?.use { pc ->
                if (pc.moveToFirst()) {
                    phone = pc.getString(0)?.trim()
                }
            }
            PickedContactData(
                displayName = name,
                contactId = id,
                lookupKey = lookupKey,
                phoneNumber = phone,
                photoUri = photoUri
            )
        }
    }.getOrNull()
}
