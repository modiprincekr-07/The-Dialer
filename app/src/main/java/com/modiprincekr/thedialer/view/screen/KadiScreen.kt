package com.modiprincekr.thedialer.view.screen

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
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
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.controller.ContactsViewModel
import com.modiprincekr.thedialer.liquidglass.glass3dSurface
import com.modiprincekr.thedialer.view.components.RivoAvatar
import com.modiprincekr.thedialer.view.components.rememberMasterGlass3dState
import org.koin.compose.viewmodel.koinActivityViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private data class PickedContactData(
    val displayName: String,
    val contactId: String?,
    val lookupKey: String?,
    val phoneNumber: String?,
    val photoUri: String?
)

private data class CachedPillLayout(
    val keySignature: Int,
    val labelLayout: TextLayoutResult,
    val subLayout: TextLayoutResult?,
    val baseW: Float,
    val baseH: Float,
    val textW: Float,
    val labelH: Float,
    val subH: Float
)

/**
 * Reusable zero-allocation per-frame solver buffers for Layer 2 camera-space label placement,
 * hysteresis back-hemisphere transitions, temporal damping, and inverse painter-order hit testing.
 */
private class KadiSolverState {
    var capacity: Int = 0
    var count: Int = 0

    var nodeIds = arrayOfNulls<String>(0)
    var nodeInfos = arrayOfNulls<KadiNodeInfo>(0)
    var parentIdx = IntArray(0)
    var branchColor = IntArray(0) // index into branch palette

    var baseDirX = FloatArray(0)
    var baseDirY = FloatArray(0)
    var baseDirZ = FloatArray(0)
    var radialDist = FloatArray(0)

    var rotX = FloatArray(0)
    var rotY = FloatArray(0)
    var rotZ = FloatArray(0)

    var anchorX = FloatArray(0)
    var anchorY = FloatArray(0)
    var idealX = FloatArray(0)
    var idealY = FloatArray(0)
    var solvedX = FloatArray(0)
    var solvedY = FloatArray(0)
    var smoothX = FloatArray(0)
    var smoothY = FloatArray(0)

    var pillW = FloatArray(0)
    var pillH = FloatArray(0)
    var scaleArr = FloatArray(0)
    var alphaArr = FloatArray(0)
    var isBack = BooleanArray(0)
    var showBackPill = BooleanArray(0)
    var hasSmoothInit = BooleanArray(0)

    var isRecent = BooleanArray(0)
    var isDormant = BooleanArray(0)
    var isWaOnly = BooleanArray(0)
    var isFocused = BooleanArray(0)
    var isDirectL1 = BooleanArray(0)

    var drawOrder = IntArray(0)
    var fgIndices = IntArray(0)
    var fgCount = 0

    // Exact rendered hit-boxes in painter order (frontmost last)
    var hitCount = 0
    var hitNodeIds = arrayOfNulls<String>(0)
    var hitLeft = FloatArray(0)
    var hitTop = FloatArray(0)
    var hitRight = FloatArray(0)
    var hitBottom = FloatArray(0)

    // Reusable 3-float scratch for zero-alloc quaternion rotation + 2-float clip result
    val rotScratch = FloatArray(3)
    val clipStart = FloatArray(2)
    val clipEnd = FloatArray(2)

    val layoutCache = HashMap<String, CachedPillLayout>(64)
    val indexById = HashMap<String, Int>(64)
    var cachedMeLayout: TextLayoutResult? = null
    var cachedMeFontPx: Float = -1f
    var cachedMeIsDark: Boolean? = null

    var lastSnapshot: KadiGraphSnapshot? = null
    var lastSelectedId: String? = null
    var lastQuat: KadiQuat? = null
    var lastZoom = -1f
    var lastPanX = Float.NaN
    var lastPanY = Float.NaN
    var lastW = -1f
    var lastH = -1f
    var lastShowRecency = true
    @Volatile var isSettled = true

    val focusNodeIds = HashSet<String>(16)

    fun ensureCapacity(n: Int) {
        if (n <= capacity) return
        val newCap = max(n, max(16, capacity * 2))
        nodeIds = arrayOfNulls(newCap)
        nodeInfos = arrayOfNulls(newCap)
        parentIdx = IntArray(newCap)
        branchColor = IntArray(newCap)
        baseDirX = FloatArray(newCap)
        baseDirY = FloatArray(newCap)
        baseDirZ = FloatArray(newCap)
        radialDist = FloatArray(newCap)
        rotX = FloatArray(newCap)
        rotY = FloatArray(newCap)
        rotZ = FloatArray(newCap)
        anchorX = FloatArray(newCap)
        anchorY = FloatArray(newCap)
        idealX = FloatArray(newCap)
        idealY = FloatArray(newCap)
        solvedX = FloatArray(newCap)
        solvedY = FloatArray(newCap)
        smoothX = FloatArray(newCap)
        smoothY = FloatArray(newCap)
        pillW = FloatArray(newCap)
        pillH = FloatArray(newCap)
        scaleArr = FloatArray(newCap)
        alphaArr = FloatArray(newCap)
        isBack = BooleanArray(newCap)
        showBackPill = BooleanArray(newCap)
        hasSmoothInit = BooleanArray(newCap)
        isRecent = BooleanArray(newCap)
        isDormant = BooleanArray(newCap)
        isWaOnly = BooleanArray(newCap)
        isFocused = BooleanArray(newCap)
        isDirectL1 = BooleanArray(newCap)
        drawOrder = IntArray(newCap)
        fgIndices = IntArray(newCap)
        hitNodeIds = arrayOfNulls(newCap)
        hitLeft = FloatArray(newCap)
        hitTop = FloatArray(newCap)
        hitRight = FloatArray(newCap)
        hitBottom = FloatArray(newCap)
        capacity = newCap
    }

    fun findHitNode(pos: Offset): String? {
        for (k in hitCount - 1 downTo 0) {
            if (pos.x >= hitLeft[k] && pos.x <= hitRight[k] &&
                pos.y >= hitTop[k] && pos.y <= hitBottom[k]
            ) {
                return hitNodeIds[k]
            }
        }
        return null
    }
}

private val KADI_BRANCH_LIGHT = listOf(
    Color(0xFF4A6FA5), // slate blue
    Color(0xFF558574), // sage
    Color(0xFFA0784D), // warm ochre
    Color(0xFF886485), // dusty mauve
    Color(0xFFA8625C), // muted terracotta
    Color(0xFF4B7F8C)  // cool teal
)

private val KADI_BRANCH_DARK = listOf(
    Color(0xFF7CA3CE),
    Color(0xFF7CB49F),
    Color(0xFFC8A072),
    Color(0xFFB38DB0),
    Color(0xFFCE8881),
    Color(0xFF72ABB8)
)

private const val RECENCY_7_DAYS_MS = 7L * 24L * 3_600_000L
private const val DORMANT_30_DAYS_MS = 30L * 24L * 3_600_000L
private const val HYSTERESIS_Z = 0.06f

/**
 * Clips segment from box center `(cxBox, cyBox)` toward external `(x0, y0)` against the
 * box `[cxBox - halfW, cxBox + halfW] x [cyBox - halfH, cyBox + halfH]`, writing exit point to `out`.
 */
private fun clipToPillBorder(
    x0: Float,
    y0: Float,
    cxBox: Float,
    cyBox: Float,
    halfW: Float,
    halfH: Float,
    out: FloatArray
) {
    val dx = x0 - cxBox
    val dy = y0 - cyBox
    val adx = abs(dx)
    val ady = abs(dy)
    if (adx < 1e-3f && ady < 1e-3f) {
        out[0] = cxBox
        out[1] = cyBox
        return
    }
    val tx = if (adx > 1e-3f) halfW / adx else Float.MAX_VALUE
    val ty = if (ady > 1e-3f) halfH / ady else Float.MAX_VALUE
    val t = min(tx, ty).coerceAtMost(1f)
    out[0] = cxBox + dx * t
    out[1] = cyBox + dy * t
}

@OptIn(ExperimentalLayoutApi::class)
@Destination<RootGraph>(style = TabTransitionStyle::class)
@Composable
fun KadiScreen(
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    LaunchedEffect(Unit) {
        com.modiprincekr.thedialer.view.components.PostUpdateGuidanceRegistry.markVisited(prefs, "kadi")
    }
    val scope = rememberCoroutineScope()
    val settingsVersion by prefs.settingsChanged.collectAsState()

    val hideHidden = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_KADI_HIDE_HIDDEN, true) }
    val showRecencyTint = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_KADI_SHOW_RECENCY_TINT, true) }
    val inertiaEnabled = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_KADI_INERTIA, true) }

    val palette = rememberKadiPalette()
    val rawGraphPair by remember {
        KadiGraphRepository.observeNodes(context).combine(
            KadiGraphRepository.observeEdges(context)
        ) { nodes, edges -> nodes to edges }
    }.collectAsState(initial = null)

    var snapshot by remember { mutableStateOf<KadiGraphSnapshot?>(null) }
    var isListView by remember { mutableStateOf(false) }
    var listSearch by remember { mutableStateOf("") }

    // Camera state (unit quaternion + zoom + unbounded pan)
    var cameraQuat by remember { mutableStateOf(KadiQuat.IDENTITY) }
    var autoFitZoom by remember { mutableFloatStateOf(0.86f) }
    var zoom by remember { mutableFloatStateOf(0.86f) }
    var targetZoom by remember { mutableStateOf<Float?>(null) }
    var hasUserAdjustedView by remember { mutableStateOf(false) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var velX by remember { mutableFloatStateOf(0f) }
    var velY by remember { mutableFloatStateOf(0f) }
    var isInteracting by remember { mutableStateOf(false) }
    var targetQuat by remember { mutableStateOf<KadiQuat?>(null) }

    // UI dialog/sheet states
    var selectedNodeId by remember { mutableStateOf<String?>(null) }
    var addParentNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPickedContact by remember { mutableStateOf<PickedContactData?>(null) }
    var showAddManualDialog by rememberSaveable { mutableStateOf(false) }
    var showContactPickerDialog by rememberSaveable { mutableStateOf(false) }
    var contactPickerQuery by rememberSaveable { mutableStateOf("") }
    val contactsViewModel: ContactsViewModel = koinActivityViewModel()
    val allContacts by contactsViewModel.allContacts.collectAsState()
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

    LaunchedEffect(Unit) {
        KadiGraphRepository.ensureCenterNode(context)
    }

    LaunchedEffect(rawGraphPair, settingsVersion) {
        val pair = rawGraphPair ?: return@LaunchedEffect
        snapshot = KadiGraphRepository.buildSnapshot(
            context = context,
            prefs = prefs,
            rawNodes = pair.first,
            rawEdges = pair.second
        )
    }

    // Gentle inertia decay, slerp camera/zoom focus, and label-solver temporal damping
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

                val tz = targetZoom
                if (tz != null && !isInteracting) {
                    val nextZ = zoom + (tz - zoom) * 0.18f
                    if (abs(nextZ - tz) < 0.004f) {
                        zoom = tz
                        targetZoom = null
                    } else {
                        zoom = nextZ
                    }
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
            hasUserAdjustedView = true
            isListView = false
        }
    }

    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTopPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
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
                selectedNodeId = selectedNodeId,
                showRecencyTint = showRecencyTint,
                statusTopPx = with(LocalDensity.current) { (statusTopPad + 64.dp).toPx() },
                navBottomPx = with(LocalDensity.current) { (navBottomPad + 86.dp).toPx() },
                onComputedFitZoom = { idealZoom ->
                    autoFitZoom = idealZoom
                    if (!hasUserAdjustedView && !isInteracting && targetZoom == null) {
                        zoom = idealZoom
                    }
                },
                onGestureStart = {
                    isInteracting = true
                    targetQuat = null
                    targetZoom = null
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
                    hasUserAdjustedView = true
                    zoom = (zoom * zoomFactor).coerceIn(0.28f, 3.5f)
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
                },
                onEmptySpaceTap = {
                    if (selectedNodeId != null) {
                        selectedNodeId = null
                    }
                }
            )
        } else {
            // Clean searchable List view grouped by hop depth
            val branchPalette = if (palette.isDark) KADI_BRANCH_DARK else KADI_BRANCH_LIGHT
            val l1IndexMap = remember(currentSnapshot) {
                val l1s = currentSnapshot?.nodes.orEmpty()
                    .filter { !it.isCenter && currentSnapshot?.nodeInfoById?.get(it.nodeId)?.hopDepth == 1 }
                    .sortedWith(compareBy({ it.createdAt }, { it.nodeId }))
                l1s.mapIndexed { idx, n -> n.nodeId to idx }.toMap()
            }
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
                            val branchIdx = info.rootBranchId?.let { l1IndexMap[it] } ?: 0
                            val dotColor = parseHexColorOrNull(info.node.accentColorHex)
                                ?: branchPalette[branchIdx % branchPalette.size]
                            val pathSubtitle = when {
                                info.hopDepth == 1 -> "Me → ${info.node.displayLabel}"
                                info.hopDepth > 1 -> info.pathBreadcrumb
                                info.isHiddenBridge -> "Me → … → ${info.node.displayLabel}"
                                else -> "Unlinked • ${info.node.displayLabel}"
                            }
                            val depthBadge = when {
                                info.hopDepth >= 1 -> "L${info.hopDepth}"
                                info.isHiddenBridge -> "Hidden"
                                else -> "Unlinked"
                            }
                            val relationMeta = listOf(info.node.relationLabel, info.node.contextTag)
                                .filter { it.isNotBlank() && !it.equals(info.node.displayLabel, ignoreCase = true) }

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
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = info.node.displayLabel,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = depthBadge,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textSecondary
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = pathSubtitle,
                                    fontSize = 12.sp,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (relationMeta.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        relationMeta.forEach { badgeText ->
                                            Surface(
                                                shape = CircleShape,
                                                color = palette.cardBg,
                                                border = BorderStroke(0.5.dp, palette.divider)
                                            ) {
                                                Text(
                                                    text = badgeText,
                                                    fontSize = 10.sp,
                                                    color = palette.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                val ts = info.callSummary?.lastCallTimestamp ?: 0L
                                if (ts > 0L) {
                                    Spacer(Modifier.height(3.dp))
                                    val src = info.callSummary?.lastCallSourceLabel?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                                    Text(
                                        text = "Last call: ${formatKadiDateTime(ts)}$src",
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
            val kadiFabGlass = rememberMasterGlass3dState(backdrop = null)
            val useKadiFabGlass = kadiFabGlass.isFeatureToggledOn
            FloatingActionButton(
                onClick = {
                    targetQuat = KadiQuat.IDENTITY
                    targetZoom = autoFitZoom
                    hasUserAdjustedView = false
                    panOffset = Offset.Zero
                    velX = 0f
                    velY = 0f
                },
                shape = CircleShape,
                containerColor = if (useKadiFabGlass) Color.Transparent else palette.pillBg,
                contentColor = palette.textPrimary,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = if (useKadiFabGlass) 0.dp else 2.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = navBottomPad + 96.dp)
                    .size(46.dp)
                    .then(
                        if (useKadiFabGlass) {
                            Modifier.glass3dSurface(
                                shape = CircleShape,
                                config = kadiFabGlass.glass3dConfig,
                                isDark = kadiFabGlass.isDark
                            )
                        } else Modifier
                    )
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
                contactPickerQuery = ""
                if (allContacts.isEmpty() &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                ) {
                    contactsViewModel.fetchContacts()
                }
                if (allContacts.isNotEmpty() || ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                    showContactPickerDialog = true
                } else {
                    runCatching { contactPickerLauncher.launch(null) }.onFailure {
                        Toast.makeText(context, "Grant Contacts permission or add manually", Toast.LENGTH_SHORT).show()
                        showAddManualDialog = true
                    }
                }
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

    // Safe In-App Contact Picker Dialog (avoids external PickContact ActivityNotFound / lifecycle crashes)
    if (showContactPickerDialog && addParentNodeId != null) {
        val filteredContacts = remember(allContacts, contactPickerQuery) {
            val q = contactPickerQuery.trim().lowercase()
            if (q.isEmpty()) allContacts
            else allContacts.filter { c ->
                c.name.lowercase().contains(q) || c.phoneNumbers.any { it.lowercase().contains(q) }
            }
        }
        AlertDialog(
            onDismissRequest = {
                showContactPickerDialog = false
                addParentNodeId = null
            },
            title = { Text("Select Contact", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = contactPickerQuery,
                        onValueChange = { contactPickerQuery = it },
                        placeholder = { Text("Search name or number") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    if (filteredContacts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (allContacts.isEmpty()) "No contacts loaded" else "No matching contacts",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filteredContacts.take(150), key = { it.id }) { contact ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            pendingPickedContact = PickedContactData(
                                                displayName = contact.name.ifBlank {
                                                    contact.phoneNumbers.firstOrNull() ?: "Contact"
                                                },
                                                contactId = contact.id,
                                                lookupKey = null,
                                                phoneNumber = contact.phoneNumbers.firstOrNull(),
                                                photoUri = contact.photoUri
                                            )
                                            showContactPickerDialog = false
                                            showAddManualDialog = true
                                        }
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RivoAvatar(
                                        name = contact.name,
                                        photoUri = contact.photoUri,
                                        size = 38.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.name.ifBlank { "Unnamed" },
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val primaryNum = contact.phoneNumbers.firstOrNull()
                                        if (!primaryNum.isNullOrBlank()) {
                                            Text(
                                                text = primaryNum,
                                                fontSize = 12.sp,
                                                color = palette.textSecondary,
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
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = {
                        showContactPickerDialog = false
                        addParentNodeId = null
                    }
                ) { Text("Cancel") }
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
            onRelayout = {
                scope.launch {
                    val count = KadiGraphRepository.relayoutGraph(context)
                    if (count > 0) {
                        targetQuat = KadiQuat.IDENTITY
                        targetZoom = autoFitZoom
                        hasUserAdjustedView = false
                        panOffset = Offset.Zero
                        Toast.makeText(context, "Orb branches re-arranged", Toast.LENGTH_SHORT).show()
                    }
                }
            },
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
    selectedNodeId: String?,
    showRecencyTint: Boolean,
    statusTopPx: Float,
    navBottomPx: Float,
    onComputedFitZoom: (Float) -> Unit,
    onGestureStart: () -> Unit,
    onRotateDelta: (dxRad: Float, dyRad: Float) -> Unit,
    onZoomAndPan: (zoomFactor: Float, panDelta: Offset) -> Unit,
    onGestureEnd: () -> Unit,
    onNodeTap: (nodeId: String) -> Unit,
    onEmptySpaceTap: () -> Unit
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val baseRadiusPx = with(density) { 114.dp.toPx() }
    val maxLabelWidthPx = with(density) { 142.dp.roundToPx() }
    val pillGapPx = with(density) { 9.dp.toPx() }
    val sphereExclPadPx = with(density) { 16.dp.toPx() }
    val safeMarginHPx = with(density) { 12.dp.toPx() }
    val panRelaxThresholdPx = with(density) { 24.dp.toPx() }
    val padHPx = with(density) { 10.dp.toPx() }
    val padVPx = with(density) { 5.5.dp.toPx() }
    val dotDiameterPx = with(density) { 6.5.dp.toPx() }
    val dotGapPx = with(density) { 5.5.dp.toPx() }
    val subLineGapPx = with(density) { 1.dp.toPx() }
    val leaderThresholdPx = with(density) { 3.dp.toPx() }
    val backClearMarginPx = with(density) { 6.dp.toPx() }
    val hitPadPx = with(density) { 5.dp.toPx() }

    val fibDots = remember { KadiPlacement.fibonacciSpherePoints(42) }
    val nowMs = remember(snapshot) { System.currentTimeMillis() }
    val waDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(9f, 6f), 0f) }

    val solver = remember { KadiSolverState() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var dampingTick by remember { mutableIntStateOf(0) }
    val lastCenterRef = remember { mutableStateOf(Offset.Zero) }
    val lastSphereRadiusRef = remember { mutableFloatStateOf(baseRadiusPx) }
    val currentZoom by rememberUpdatedState(zoom)
    val branchColors = if (palette.isDark) KADI_BRANCH_DARK else KADI_BRANCH_LIGHT

    val labelStyle = remember(palette.isDark) {
        TextStyle(
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary
        )
    }
    val subStyle = remember(palette.isDark) {
        TextStyle(
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Normal,
            color = palette.textSecondary
        )
    }

    // Temporal damping driver: ticks only while pill offsets are converging toward solved targets
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos {
                if (!solver.isSettled) {
                    dampingTick++
                }
            }
        }
    }

    // Auto-compute viewport-fit launch zoom outside DrawScope
    LaunchedEffect(snapshot, canvasSize, statusTopPx, navBottomPx) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) return@LaunchedEffect
        val maxRad = snapshot?.nodes.orEmpty()
            .filterNot { it.isCenter }
            .maxOfOrNull { it.radialDistance }
            ?.coerceAtLeast(1.75f) ?: 1.75f
        val usableHalfW = (canvasSize.width * 0.5f - maxLabelWidthPx * 0.55f - safeMarginHPx)
            .coerceAtLeast(baseRadiusPx * 0.7f)
        val usableHalfH = ((canvasSize.height - statusTopPx - navBottomPx) * 0.5f - 28f)
            .coerceAtLeast(baseRadiusPx * 0.7f)
        val fitLimit = min(usableHalfW, usableHalfH)
        val ideal = (fitLimit / (baseRadiusPx * maxRad)).coerceIn(0.46f, 0.96f)
        onComputedFitZoom(ideal)
    }

    // Sync solver node metadata & cached pill measurements synchronously during composition
    remember(snapshot, palette.isDark, showRecencyTint, selectedNodeId) {
        val snap = snapshot
        val nodes = snap?.nodes.orEmpty()
        val infoMap = snap?.nodeInfoById.orEmpty()

        val nonCenterList = ArrayList<KadiNodeEntity>(nodes.size)
        for (n in nodes) {
            if (!n.isCenter && n.nodeId in infoMap) nonCenterList.add(n)
        }
        val count = nonCenterList.size
        solver.ensureCapacity(count)

        solver.indexById.clear()
        for (i in 0 until count) {
            solver.indexById[nonCenterList[i].nodeId] = i
        }

        val l1Order = nonCenterList
            .filter { infoMap[it.nodeId]?.hopDepth == 1 }
            .sortedWith(compareBy({ it.createdAt }, { it.nodeId }))
        val branchIdxMap = HashMap<String, Int>(l1Order.size)
        l1Order.forEachIndexed { idx, n -> branchIdxMap[n.nodeId] = idx % branchColors.size }

        solver.focusNodeIds.clear()
        val selId = selectedNodeId
        if (selId != null && selId != KadiGraphRepository.CENTER_NODE_ID) {
            solver.focusNodeIds.add(selId)
            infoMap[selId]?.pathNodes?.forEach { solver.focusNodeIds.add(it.nodeId) }
            for (edge in snap?.edges.orEmpty()) {
                if (edge.fromNodeId == selId) solver.focusNodeIds.add(edge.toNodeId)
                if (edge.toNodeId == selId) solver.focusNodeIds.add(edge.fromNodeId)
            }
        } else if (selId == KadiGraphRepository.CENTER_NODE_ID) {
            solver.focusNodeIds.add(KadiGraphRepository.CENTER_NODE_ID)
            l1Order.forEach { solver.focusNodeIds.add(it.nodeId) }
        }

        val prevSmoothX = HashMap<String, Float>(solver.count)
        val prevSmoothY = HashMap<String, Float>(solver.count)
        val prevIsBack = HashMap<String, Boolean>(solver.count)
        for (i in 0 until solver.count) {
            val id = solver.nodeIds[i] ?: continue
            if (solver.hasSmoothInit[i]) {
                prevSmoothX[id] = solver.smoothX[i]
                prevSmoothY[id] = solver.smoothY[i]
                prevIsBack[id] = solver.isBack[i]
            }
        }

        solver.count = count
        for (i in 0 until count) {
            val node = nonCenterList[i]
            val info = infoMap[node.nodeId]!!
            solver.nodeIds[i] = node.nodeId
            solver.nodeInfos[i] = info
            val pId = info.parentNodeId
            solver.parentIdx[i] = if (pId != null && pId != KadiGraphRepository.CENTER_NODE_ID) {
                solver.indexById[pId] ?: -1
            } else {
                -1
            }
            solver.isDirectL1[i] = (pId == KadiGraphRepository.CENTER_NODE_ID || pId == null)
            solver.branchColor[i] = info.rootBranchId?.let { branchIdxMap[it] } ?: (i % branchColors.size)

            solver.baseDirX[i] = node.dirX
            solver.baseDirY[i] = node.dirY
            solver.baseDirZ[i] = node.dirZ
            solver.radialDist[i] = node.radialDistance.coerceAtLeast(KadiPlacement.L1_RADIAL)

            val lastCallTs = info.callSummary?.lastCallTimestamp ?: 0L
            solver.isRecent[i] = showRecencyTint && lastCallTs > 0L && (nowMs - lastCallTs) <= RECENCY_7_DAYS_MS
            solver.isDormant[i] = lastCallTs == 0L || (nowMs - lastCallTs) > DORMANT_30_DAYS_MS
            solver.isWaOnly[i] = info.callSummary?.isWhatsAppOnly == true
            solver.isFocused[i] = selId == null || node.nodeId in solver.focusNodeIds

            val prevX = prevSmoothX[node.nodeId]
            val prevY = prevSmoothY[node.nodeId]
            if (prevX != null && prevY != null) {
                solver.smoothX[i] = prevX
                solver.smoothY[i] = prevY
                solver.hasSmoothInit[i] = true
                solver.isBack[i] = prevIsBack[node.nodeId] ?: false
            } else {
                solver.hasSmoothInit[i] = false
                solver.isBack[i] = false
            }

            val subText = info.node.relationLabel.trim()
                .takeIf { it.isNotBlank() && !it.equals(node.displayLabel.trim(), ignoreCase = true) }
            val sig = (node.displayLabel.hashCode() * 31 + (subText?.hashCode() ?: 0)) * 31 + (if (palette.isDark) 1 else 0)
            val cached = solver.layoutCache[node.nodeId]
            if (cached == null || cached.keySignature != sig) {
                val labelLayout = textMeasurer.measure(
                    text = node.displayLabel,
                    style = labelStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(maxWidth = maxLabelWidthPx)
                )
                val subLayout = if (subText != null) {
                    textMeasurer.measure(
                        text = subText,
                        style = subStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        constraints = Constraints(maxWidth = (maxLabelWidthPx - dotDiameterPx.toInt()).coerceAtLeast(48))
                    )
                } else null
                val textW = max(
                    labelLayout.size.width.toFloat(),
                    subLayout?.size?.width?.toFloat() ?: 0f
                )
                val labelH = labelLayout.size.height.toFloat()
                val subH = subLayout?.size?.height?.toFloat() ?: 0f
                val contentH = if (subLayout != null) labelH + subLineGapPx + subH else labelH
                val baseW = textW + padHPx * 2f + dotDiameterPx + dotGapPx
                val baseH = contentH + padVPx * 2f
                solver.layoutCache[node.nodeId] = CachedPillLayout(
                    keySignature = sig,
                    labelLayout = labelLayout,
                    subLayout = subLayout,
                    baseW = baseW,
                    baseH = baseH,
                    textW = textW,
                    labelH = labelH,
                    subH = subH
                )
            }
        }
        solver.lastSnapshot = null
        solver.isSettled = false
        true
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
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

                    // Drag > touchSlop NEVER triggers a node tap; hit-test exact solved pill rects
                    if (!usedMultiTouch && movedTotal <= touchSlop) {
                        val hitNodeId = solver.findHitNode(downPos)
                        if (hitNodeId != null) {
                            onNodeTap(hitNodeId)
                        } else {
                            val distToCenter = (downPos - lastCenterRef.value).getDistance()
                            if (distToCenter <= lastSphereRadiusRef.floatValue) {
                                onNodeTap(KadiGraphRepository.CENTER_NODE_ID)
                            } else {
                                onEmptySpaceTap()
                            }
                        }
                    }
                }
            }
    ) {
        // Touch dampingTick so Compose redraws smoothly only while temporal damping is active
        @Suppress("UNUSED_EXPRESSION")
        dampingTick

        val w = size.width
        val h = size.height
        val cx = w * 0.5f + panOffset.x
        val cy = h * 0.5f + panOffset.y
        val center = Offset(cx, cy)
        val sphereR = baseRadiusPx * zoom
        lastCenterRef.value = center
        lastSphereRadiusRef.floatValue = sphereR

        val count = solver.count
        val camChanged = solver.lastSnapshot !== snapshot ||
            solver.lastQuat != cameraQuat ||
            solver.lastZoom != zoom ||
            solver.lastPanX != panOffset.x ||
            solver.lastPanY != panOffset.y ||
            solver.lastW != w ||
            solver.lastH != h ||
            solver.lastSelectedId != selectedNodeId ||
            solver.lastShowRecency != showRecencyTint

        val exclR = sphereR + sphereExclPadPx
        val panDist = hypot(panOffset.x, panOffset.y)
        val clampToViewport = panDist < panRelaxThresholdPx

        if (camChanged && count > 0) {
            solver.lastSnapshot = snapshot
            solver.lastQuat = cameraQuat
            solver.lastZoom = zoom
            solver.lastPanX = panOffset.x
            solver.lastPanY = panOffset.y
            solver.lastW = w
            solver.lastH = h
            solver.lastSelectedId = selectedNodeId
            solver.lastShowRecency = showRecencyTint

            val scratch = solver.rotScratch
            val zoomScale = zoom.coerceIn(0.65f, 1.32f)
            var fgIdx = 0

            for (i in 0 until count) {
                cameraQuat.rotateInto(solver.baseDirX[i], solver.baseDirY[i], solver.baseDirZ[i], scratch, 0)
                val rx = scratch[0]
                val ry = scratch[1]
                val rz = scratch[2]
                solver.rotX[i] = rx
                solver.rotY[i] = ry
                solver.rotZ[i] = rz

                // Hysteresis around z = 0 prevents horizon flickering during rotation
                val wasBack = solver.isBack[i]
                val nowBack = when {
                    !wasBack && rz < -HYSTERESIS_Z -> true
                    wasBack && rz > HYSTERESIS_Z -> false
                    else -> wasBack
                }
                solver.isBack[i] = nowBack

                val depthNorm = ((rz + 1f) * 0.5f).coerceIn(0f, 1f)
                // Gentle clamped depth scaling (0.86f to 1.06f)
                val depthScale = if (nowBack) 0.86f + depthNorm * 0.08f else 0.92f + depthNorm * 0.14f
                solver.scaleArr[i] = depthScale

                val baseAlpha = if (nowBack) 0.24f + depthNorm * 0.24f else 0.86f + depthNorm * 0.14f
                val focusFactor = if (selectedNodeId == null || solver.isFocused[i]) 1f else 0.26f
                solver.alphaArr[i] = (baseAlpha * focusFactor).coerceIn(0.08f, 1f)

                val nodeId = solver.nodeIds[i]!!
                val cached = solver.layoutCache[nodeId]
                val pScale = depthScale * zoomScale
                solver.pillW[i] = (cached?.baseW ?: 80f) * pScale
                solver.pillH[i] = (cached?.baseH ?: 32f) * pScale

                // Anchor pin stays strictly locked to projected 3D coordinate
                if (solver.isDirectL1[i]) {
                    solver.anchorX[i] = cx + rx * sphereR
                    solver.anchorY[i] = cy + ry * sphereR
                } else {
                    val branchR = sphereR * solver.radialDist[i]
                    solver.anchorX[i] = cx + rx * branchR
                    solver.anchorY[i] = cy + ry * branchR
                }

                val pillDist = sphereR * solver.radialDist[i]
                val ix = cx + rx * pillDist
                val iy = cy + ry * pillDist
                solver.idealX[i] = ix
                solver.idealY[i] = iy
                solver.solvedX[i] = ix
                solver.solvedY[i] = iy

                if (!nowBack) {
                    solver.fgIndices[fgIdx++] = i
                }
            }
            solver.fgCount = fgIdx

            // Helper: keep pill AABB strictly outside central Me exclusion circle (sphereR + 16dp)
            fun enforceMeExclusion(idx: Int) {
                val hw = solver.pillW[idx] * 0.5f
                val hh = solver.pillH[idx] * 0.5f
                val px = solver.solvedX[idx]
                val py = solver.solvedY[idx]
                val nearX = cx.coerceIn(px - hw, px + hw)
                val nearY = cy.coerceIn(py - hh, py + hh)
                val dxNear = nearX - cx
                val dyNear = nearY - cy
                val distNear = hypot(dxNear, dyNear)
                if (distNear < exclR) {
                    var ux = px - cx
                    var uy = py - cy
                    var uLen = hypot(ux, uy)
                    if (uLen < 1f) {
                        val angle = idx * 2.3999632f
                        ux = cos(angle)
                        uy = sin(angle)
                        uLen = 1f
                    }
                    val nx = ux / uLen
                    val ny = uy / uLen
                    val push = (exclR - distNear) + 1.5f
                    solver.solvedX[idx] = px + nx * push
                    solver.solvedY[idx] = py + ny * push
                }
            }

            // Initial exclusion push for all foreground pills
            for (a in 0 until fgIdx) {
                enforceMeExclusion(solver.fgIndices[a])
            }

            // Layer 2: Fast zero-alloc 2D soft repulsion solver (12 passes over foreground pills)
            for (pass in 0 until 12) {
                for (a in 0 until fgIdx) {
                    val i = solver.fgIndices[a]
                    for (b in a + 1 until fgIdx) {
                        val j = solver.fgIndices[b]
                        val dx = solver.solvedX[j] - solver.solvedX[i]
                        val dy = solver.solvedY[j] - solver.solvedY[i]
                        val minW = (solver.pillW[i] + solver.pillW[j]) * 0.5f + pillGapPx
                        val minH = (solver.pillH[i] + solver.pillH[j]) * 0.5f + pillGapPx
                        val ox = minW - abs(dx)
                        val oy = minH - abs(dy)
                        if (ox > 0f && oy > 0f) {
                            if (oy <= ox * 1.15f) {
                                val signY = if (dy > 0f || (dy == 0f && i < j)) 1f else -1f
                                val pushY = oy * 0.52f
                                solver.solvedY[i] -= signY * pushY
                                solver.solvedY[j] += signY * pushY
                            } else {
                                val signX = if (dx > 0f || (dx == 0f && i < j)) 1f else -1f
                                val pushX = ox * 0.52f
                                solver.solvedX[i] -= signX * pushX
                                solver.solvedX[j] += signX * pushX
                            }
                        }
                    }
                }

                // Gentle spring toward ideal projected coordinate on early passes so pills hug their anchors
                if (pass < 8) {
                    val spring = 0.10f * (1f - pass / 9f)
                    for (a in 0 until fgIdx) {
                        val i = solver.fgIndices[a]
                        solver.solvedX[i] += (solver.idealX[i] - solver.solvedX[i]) * spring
                        solver.solvedY[i] += (solver.idealY[i] - solver.solvedY[i]) * spring
                    }
                }

                if (clampToViewport) {
                    for (a in 0 until fgIdx) {
                        val i = solver.fgIndices[a]
                        val hw = solver.pillW[i] * 0.5f
                        val hh = solver.pillH[i] * 0.5f
                        val minX = safeMarginHPx + hw
                        val maxX = w - safeMarginHPx - hw
                        if (minX <= maxX) {
                            solver.solvedX[i] = solver.solvedX[i].coerceIn(minX, maxX)
                        }
                        val minY = statusTopPx + hh
                        val maxY = h - navBottomPx - hh
                        if (minY <= maxY) {
                            solver.solvedY[i] = solver.solvedY[i].coerceIn(minY, maxY)
                        }
                    }
                }

                for (a in 0 until fgIdx) {
                    enforceMeExclusion(solver.fgIndices[a])
                }
            }

            // Final clean separation sweep without spring so zero overlaps remain
            for (a in 0 until fgIdx) {
                val i = solver.fgIndices[a]
                for (b in a + 1 until fgIdx) {
                    val j = solver.fgIndices[b]
                    val dx = solver.solvedX[j] - solver.solvedX[i]
                    val dy = solver.solvedY[j] - solver.solvedY[i]
                    val minW = (solver.pillW[i] + solver.pillW[j]) * 0.5f + pillGapPx
                    val minH = (solver.pillH[i] + solver.pillH[j]) * 0.5f + pillGapPx
                    val ox = minW - abs(dx)
                    val oy = minH - abs(dy)
                    if (ox > 0f && oy > 0f) {
                        if (oy <= ox * 1.15f) {
                            val signY = if (dy >= 0f) 1f else -1f
                            solver.solvedY[i] -= signY * oy * 0.5f
                            solver.solvedY[j] += signY * oy * 0.5f
                        } else {
                            val signX = if (dx >= 0f) 1f else -1f
                            solver.solvedX[i] -= signX * ox * 0.5f
                            solver.solvedX[j] += signX * ox * 0.5f
                        }
                    }
                }
                enforceMeExclusion(i)
            }

            // Insertion-sort indices back-to-front by rotated Z (zero allocation)
            for (i in 0 until count) solver.drawOrder[i] = i
            for (i in 1 until count) {
                val key = solver.drawOrder[i]
                val keyZ = solver.rotZ[key]
                var j = i - 1
                while (j >= 0 && solver.rotZ[solver.drawOrder[j]] > keyZ) {
                    solver.drawOrder[j + 1] = solver.drawOrder[j]
                    j--
                }
                solver.drawOrder[j + 1] = key
            }
        }

        // Temporal damping toward solved target coordinates
        var maxDelta = 0f
        if (count > 0) {
            for (i in 0 until count) {
                if (!solver.hasSmoothInit[i]) {
                    solver.smoothX[i] = solver.solvedX[i]
                    solver.smoothY[i] = solver.solvedY[i]
                    solver.hasSmoothInit[i] = true
                } else {
                    val dx = solver.solvedX[i] - solver.smoothX[i]
                    val dy = solver.solvedY[i] - solver.smoothY[i]
                    val d = max(abs(dx), abs(dy))
                    if (d < 0.35f) {
                        solver.smoothX[i] = solver.solvedX[i]
                        solver.smoothY[i] = solver.solvedY[i]
                    } else {
                        solver.smoothX[i] += dx * 0.32f
                        solver.smoothY[i] += dy * 0.32f
                        if (d > maxDelta) maxDelta = d
                    }
                }
            }
        }
        val settledNow = maxDelta < 0.35f
        solver.isSettled = settledNow

        // Determine which back-hemisphere pills are clear of Me AND don't collide with foreground pills
        if (count > 0) {
            for (i in 0 until count) {
                if (!solver.isBack[i]) {
                    solver.showBackPill[i] = false
                    continue
                }
                val bx = solver.smoothX[i]
                val by = solver.smoothY[i]
                val bhw = solver.pillW[i] * 0.5f + backClearMarginPx
                val bhh = solver.pillH[i] * 0.5f + backClearMarginPx
                val nearX = cx.coerceIn(bx - bhw, bx + bhw)
                val nearY = cy.coerceIn(by - bhh, by + bhh)
                val distMe = hypot(nearX - cx, nearY - cy)
                if (distMe < exclR) {
                    solver.showBackPill[i] = false
                    continue
                }
                var overlapsFg = false
                for (a in 0 until solver.fgCount) {
                    val f = solver.fgIndices[a]
                    val fhw = solver.pillW[f] * 0.5f
                    val fhh = solver.pillH[f] * 0.5f
                    if (abs(bx - solver.smoothX[f]) < (bhw + fhw) &&
                        abs(by - solver.smoothY[f]) < (bhh + fhh)
                    ) {
                        overlapsFg = true
                        break
                    }
                }
                solver.showBackPill[i] = !overlapsFg
            }
        }

        solver.hitCount = 0
        val zoomScale = zoom.coerceIn(0.65f, 1.32f)

        fun drawBranchConnectorAndPin(idx: Int, drawPin: Boolean) {
            val ax = solver.anchorX[idx]
            val ay = solver.anchorY[idx]
            val px = solver.smoothX[idx]
            val py = solver.smoothY[idx]
            val phw = solver.pillW[idx] * 0.5f
            val phh = solver.pillH[idx] * 0.5f
            val pIdx = solver.parentIdx[idx]
            val alpha = solver.alphaArr[idx]
            val back = solver.isBack[idx]
            val isFocus = selectedNodeId != null && solver.isFocused[idx]

            val branchCol = parseHexColorOrNull(solver.nodeInfos[idx]?.node?.accentColorHex)
                ?: branchColors[solver.branchColor[idx] % branchColors.size]
            val lineCol = when {
                isFocus -> branchCol
                solver.isRecent[idx] && !back -> palette.recentTint
                else -> palette.lineColor
            }
            val dormancyFactor = if (solver.isDormant[idx] && !isFocus) 0.72f else 1f
            val strokeAlpha = (alpha * (if (back) 0.65f else 0.86f) * dormancyFactor).coerceIn(0.08f, 1f)
            val strokeW = when {
                isFocus -> 1.85.dp.toPx() * zoomScale
                solver.isRecent[idx] && !back -> 1.45.dp.toPx() * zoomScale
                else -> 1.05.dp.toPx() * zoomScale
            }
            val dashEffect = if (solver.isWaOnly[idx]) waDashEffect else null

            if (pIdx >= 0) {
                // Edge from parent pill edge -> child 3D anchor pin
                val parentPx = solver.smoothX[pIdx]
                val parentPy = solver.smoothY[pIdx]
                val parentHw = solver.pillW[pIdx] * 0.5f
                val parentHh = solver.pillH[pIdx] * 0.5f
                clipToPillBorder(ax, ay, parentPx, parentPy, parentHw, parentHh, solver.clipStart)
                drawLine(
                    color = lineCol.copy(alpha = strokeAlpha),
                    start = Offset(solver.clipStart[0], solver.clipStart[1]),
                    end = Offset(ax, ay),
                    strokeWidth = strokeW,
                    pathEffect = dashEffect
                )
                // Leader line from 3D anchor pin -> child pill border (never slices through text!)
                val showPill = !back || solver.showBackPill[idx]
                if (showPill) {
                    clipToPillBorder(ax, ay, px, py, phw, phh, solver.clipEnd)
                    val leaderDist = hypot(solver.clipEnd[0] - ax, solver.clipEnd[1] - ay)
                    if (leaderDist > leaderThresholdPx) {
                        drawLine(
                            color = lineCol.copy(alpha = strokeAlpha * 0.85f),
                            start = Offset(ax, ay),
                            end = Offset(solver.clipEnd[0], solver.clipEnd[1]),
                            strokeWidth = strokeW * 0.85f
                        )
                    }
                }
            } else {
                // L1 direct connection from Me sphere surface anchor -> L1 pill border
                val showPill = !back || solver.showBackPill[idx]
                val endX: Float
                val endY: Float
                if (showPill) {
                    clipToPillBorder(ax, ay, px, py, phw, phh, solver.clipEnd)
                    endX = solver.clipEnd[0]
                    endY = solver.clipEnd[1]
                } else {
                    endX = ax
                    endY = ay
                }
                drawLine(
                    color = lineCol.copy(alpha = strokeAlpha),
                    start = Offset(ax, ay),
                    end = Offset(endX, endY),
                    strokeWidth = strokeW,
                    pathEffect = dashEffect
                )
            }

            if (drawPin) {
                val pinR = if (solver.isDirectL1[idx]) 3.8.dp.toPx() * zoomScale else 2.7.dp.toPx() * zoomScale
                val pinCol = if (isFocus) branchCol else if (back) palette.lineColor else palette.pinColor
                drawCircle(
                    color = pinCol.copy(alpha = (alpha * (if (back) 0.72f else 0.96f)).coerceIn(0.1f, 1f)),
                    radius = pinR,
                    center = Offset(ax, ay)
                )
            }
        }

        fun drawPillAt(idx: Int, recordHit: Boolean) {
            val nodeId = solver.nodeIds[idx] ?: return
            val info = solver.nodeInfos[idx] ?: return
            val cached = solver.layoutCache[nodeId] ?: return

            val back = solver.isBack[idx]
            val pScale = solver.scaleArr[idx] * zoomScale
            val pw = solver.pillW[idx]
            val ph = solver.pillH[idx]
            val px = solver.smoothX[idx]
            val py = solver.smoothY[idx]
            val left = px - pw * 0.5f
            val top = py - ph * 0.5f
            val alpha = solver.alphaArr[idx]
            val isFocus = selectedNodeId != null && solver.isFocused[idx]
            val branchCol = parseHexColorOrNull(info.node.accentColorHex)
                ?: branchColors[solver.branchColor[idx] % branchColors.size]

            val cornerR = if (cached.subLayout != null) 13.dp.toPx() * pScale else ph * 0.5f
            val corner = CornerRadius(cornerR, cornerR)

            val bgAlpha = when {
                back -> (alpha * 0.78f).coerceIn(0.10f, 0.45f)
                selectedNodeId != null && !solver.isFocused[idx] -> 0.42f
                else -> 0.96f
            }
            drawRoundRect(
                color = palette.pillBg.copy(alpha = bgAlpha),
                topLeft = Offset(left, top),
                size = Size(pw, ph),
                cornerRadius = corner
            )

            val borderColor = when {
                isFocus -> branchCol
                solver.isRecent[idx] && !back -> palette.recentTint
                else -> palette.pillBorder
            }
            val borderW = when {
                isFocus -> 1.75.dp.toPx()
                solver.isRecent[idx] && !back -> 1.3.dp.toPx()
                else -> 0.9.dp.toPx()
            }
            drawRoundRect(
                color = borderColor.copy(alpha = alpha),
                topLeft = Offset(left, top),
                size = Size(pw, ph),
                cornerRadius = corner,
                style = Stroke(width = borderW)
            )

            val dotR = (dotDiameterPx * 0.5f) * pScale
            val curPadH = padHPx * pScale
            val curPadV = padVPx * pScale
            val curDotGap = dotGapPx * pScale
            drawCircle(
                color = branchCol.copy(alpha = alpha),
                radius = dotR,
                center = Offset(left + curPadH + dotR, py)
            )

            val textX = left + curPadH + dotR * 2f + curDotGap
            val textY = top + curPadV
            withTransform({
                translate(left = textX, top = textY)
                scale(scaleX = pScale, scaleY = pScale, pivot = Offset.Zero)
            }) {
                drawText(
                    textLayoutResult = cached.labelLayout,
                    color = palette.textPrimary.copy(alpha = alpha),
                    topLeft = Offset.Zero
                )
                val sub = cached.subLayout
                if (sub != null) {
                    drawText(
                        textLayoutResult = sub,
                        color = palette.textSecondary.copy(alpha = (alpha * 0.9f).coerceIn(0.1f, 1f)),
                        topLeft = Offset(0f, cached.labelH + subLineGapPx)
                    )
                }
            }

            if (recordHit && !back) {
                val hk = solver.hitCount
                if (hk < solver.hitNodeIds.size) {
                    solver.hitNodeIds[hk] = nodeId
                    solver.hitLeft[hk] = left - hitPadPx
                    solver.hitTop[hk] = top - hitPadPx
                    solver.hitRight[hk] = left + pw + hitPadPx
                    solver.hitBottom[hk] = top + ph + hitPadPx
                    solver.hitCount = hk + 1
                }
            }
        }

        // PAINTER ORDER 1: Back-hemisphere (z < 0) connectors, muted pins, & clear low-opacity pills
        for (k in 0 until count) {
            val idx = solver.drawOrder[k]
            if (!solver.isBack[idx]) continue
            drawBranchConnectorAndPin(idx, drawPin = true)
            if (solver.showBackPill[idx]) {
                drawPillAt(idx, recordHit = false)
            }
        }

        // Secondary cross-edges (subtle, dimmed when focused on unrelated nodes)
        val indexById = solver.indexById
        for (edge in snapshot?.edges.orEmpty()) {
            if (edge.fromNodeId == KadiGraphRepository.CENTER_NODE_ID ||
                edge.toNodeId == KadiGraphRepository.CENTER_NODE_ID
            ) continue
            val ia = indexById[edge.fromNodeId] ?: continue
            val ib = indexById[edge.toNodeId] ?: continue
            val infA = solver.nodeInfos[ia] ?: continue
            val infB = solver.nodeInfos[ib] ?: continue
            if (infB.parentNodeId == edge.fromNodeId || infA.parentNodeId == edge.toNodeId) continue

            clipToPillBorder(
                solver.smoothX[ib], solver.smoothY[ib],
                solver.smoothX[ia], solver.smoothY[ia],
                solver.pillW[ia] * 0.5f, solver.pillH[ia] * 0.5f,
                solver.clipStart
            )
            clipToPillBorder(
                solver.smoothX[ia], solver.smoothY[ia],
                solver.smoothX[ib], solver.smoothY[ib],
                solver.pillW[ib] * 0.5f, solver.pillH[ib] * 0.5f,
                solver.clipEnd
            )
            val focusDim = if (selectedNodeId != null && !(solver.isFocused[ia] && solver.isFocused[ib])) 0.25f else 1f
            val avgAlpha = ((solver.alphaArr[ia] + solver.alphaArr[ib]) * 0.5f * 0.52f * focusDim).coerceIn(0.06f, 0.52f)
            drawLine(
                color = palette.secondaryLineColor.copy(alpha = avgAlpha),
                start = Offset(solver.clipStart[0], solver.clipStart[1]),
                end = Offset(solver.clipEnd[0], solver.clipEnd[1]),
                strokeWidth = 0.9.dp.toPx()
            )
        }

        // PAINTER ORDER 2: Central shaded 3D "Me" sphere + Fibonacci dots + cached "Me" label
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
            style = Stroke(width = 1.2.dp.toPx() * zoom.coerceIn(0.7f, 1.4f))
        )
        val fibDotR = 2.0.dp.toPx() * zoom.coerceIn(0.6f, 1.4f)
        val dotScratch = solver.rotScratch
        for (pt in fibDots) {
            cameraQuat.rotateInto(pt.x, pt.y, pt.z, dotScratch, 0)
            val rz = dotScratch[2]
            if (rz > -0.05f) {
                val dotAlpha = ((rz + 0.05f) / 1.05f * 0.34f).coerceIn(0.05f, 0.34f)
                drawCircle(
                    color = palette.sphereDot.copy(alpha = dotAlpha),
                    radius = fibDotR,
                    center = Offset(cx + dotScratch[0] * sphereR * 0.98f, cy + dotScratch[1] * sphereR * 0.98f)
                )
            }
        }

        val meFontPx = (20f * zoom.coerceIn(0.65f, 1.35f)).coerceIn(13f, 28f)
        val meLayout = if (solver.cachedMeLayout != null &&
            abs(solver.cachedMeFontPx - meFontPx) < 0.4f &&
            solver.cachedMeIsDark == palette.isDark
        ) {
            solver.cachedMeLayout!!
        } else {
            textMeasurer.measure(
                text = "Me",
                style = TextStyle(
                    fontSize = meFontPx.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textPrimary.copy(alpha = 0.88f)
                )
            ).also {
                solver.cachedMeLayout = it
                solver.cachedMeFontPx = meFontPx
                solver.cachedMeIsDark = palette.isDark
            }
        }
        drawText(
            textLayoutResult = meLayout,
            topLeft = Offset(cx - meLayout.size.width * 0.5f, cy - meLayout.size.height * 0.5f)
        )

        // PAINTER ORDER 3: Front-hemisphere (z >= 0) connectors, 3D pins, and collision-solved pills
        for (k in 0 until count) {
            val idx = solver.drawOrder[k]
            if (solver.isBack[idx]) continue
            drawBranchConnectorAndPin(idx, drawPin = true)
            drawPillAt(idx, recordHit = true)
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
