package com.modiprincekr.thedialer.view.components

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.modiprincekr.thedialer.controller.util.ParsedQrContact
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.QrCodeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import java.io.File
import java.io.FileOutputStream
import java.util.EnumMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

data class QrThemeSwatch(
    val name: String,
    val gradientColors: List<Color>,
    val qrAccent: Color
)

private val QrStudioSwatches: List<QrThemeSwatch> = listOf(
    QrThemeSwatch("Charcoal", listOf(Color(0xFF34343A), Color(0xFF1C1C1E), Color(0xFF0E0E10)), Color(0xFF1C1C1E)),
    QrThemeSwatch("Ruby Crimson", listOf(Color(0xFFD93B4E), Color(0xFF8E2430), Color(0xFF4F1018)), Color(0xFF8E2430)),
    QrThemeSwatch("Sunset Amber", listOf(Color(0xFFF59E3D), Color(0xFFB85A1A), Color(0xFF6B2D0B)), Color(0xFFB85A1A)),
    QrThemeSwatch("Forest Emerald", listOf(Color(0xFF35B86E), Color(0xFF1E7E48), Color(0xFF0E4527)), Color(0xFF1E7E48)),
    QrThemeSwatch("Ocean Cobalt", listOf(Color(0xFF3A94EA), Color(0xFF1A65B8), Color(0xFF0C346D)), Color(0xFF1A65B8)),
    QrThemeSwatch("Royal Violet", listOf(Color(0xFF9E66DC), Color(0xFF6B3FA0), Color(0xFF3C1C63)), Color(0xFF6B3FA0)),
    QrThemeSwatch("Coral Flame", listOf(Color(0xFFFF6E5C), Color(0xFFD13A34), Color(0xFF7B1B1B)), Color(0xFFC4332E)),
    QrThemeSwatch("Golden Honey", listOf(Color(0xFFF6C445), Color(0xFFC47A14), Color(0xFF703F05)), Color(0xFFAD680B)),
    QrThemeSwatch("Teal Lagoon", listOf(Color(0xFF2CC5B8), Color(0xFF0F7C75), Color(0xFF07423E)), Color(0xFF0E766F)),
    QrThemeSwatch("Midnight Indigo", listOf(Color(0xFF5D6FE8), Color(0xFF2D3A9C), Color(0xFF151C59)), Color(0xFF2D3A9C)),
    QrThemeSwatch("Plum Rose", listOf(Color(0xFFE05995), Color(0xFF9C2961), Color(0xFF561235)), Color(0xFF9C2961)),
    QrThemeSwatch("Berry Magenta", listOf(Color(0xFFD946EF), Color(0xFF8E1CA6), Color(0xFF4C0A5B)), Color(0xFF86199E)),
    QrThemeSwatch("Mint Breeze", listOf(Color(0xFF56D9A5), Color(0xFF1B8A63), Color(0xFF0D4E38)), Color(0xFF177D59)),
    QrThemeSwatch("Electric Cyan", listOf(Color(0xFF34CBE8), Color(0xFF0E7B9C), Color(0xFF074458)), Color(0xFF0D7594)),
    QrThemeSwatch("Deep Mocha", listOf(Color(0xFF966B54), Color(0xFF5E3C2B), Color(0xFF311E15)), Color(0xFF5E3C2B)),
    QrThemeSwatch("Terracotta", listOf(Color(0xFFE57B52), Color(0xFFA84423), Color(0xFF60210E)), Color(0xFFA34121)),
    QrThemeSwatch("Lime Moss", listOf(Color(0xFF92CE46), Color(0xFF548A18), Color(0xFF2D4D09)), Color(0xFF4E8015)),
    QrThemeSwatch("Sakura Pink", listOf(Color(0xFFF48FB1), Color(0xFFC23B72), Color(0xFF711B40)), Color(0xFFB53368)),
    QrThemeSwatch("Sapphire Night", listOf(Color(0xFF3B82F6), Color(0xFF1E40AF), Color(0xFF0F1F5C)), Color(0xFF1E40AF)),
    QrThemeSwatch("Graphite Steel", listOf(Color(0xFF6B7785), Color(0xFF3B4552), Color(0xFF1D232B)), Color(0xFF38424F)),
    QrThemeSwatch("Peach Glow", listOf(Color(0xFFFF9878), Color(0xFFD45233), Color(0xFF7D2714)), Color(0xFFC4492C)),
    QrThemeSwatch("Pine Woods", listOf(Color(0xFF4F9D76), Color(0xFF226345), Color(0xFF0F3524)), Color(0xFF215E42)),
    QrThemeSwatch("Orchid Bloom", listOf(Color(0xFFBC74EB), Color(0xFF7E32B5), Color(0xFF451668)), Color(0xFF7A2FB0)),
    QrThemeSwatch("Tangerine", listOf(Color(0xFFFF8833), Color(0xFFCC4E08), Color(0xFF752803)), Color(0xFFC24906)),
    QrThemeSwatch("Turquoise Sea", listOf(Color(0xFF2DD4BF), Color(0xFF0D7C72), Color(0xFF05423D)), Color(0xFF0C746B)),
    QrThemeSwatch("Mulberry Wine", listOf(Color(0xFFA84C78), Color(0xFF6C2248), Color(0xFF390D24)), Color(0xFF6C2248)),
    QrThemeSwatch("Obsidian Gold", listOf(Color(0xFF453B28), Color(0xFF282115), Color(0xFF120F09)), Color(0xFF3B301C)),
    QrThemeSwatch("Sky Cerulean", listOf(Color(0xFF5EB5F7), Color(0xFF2274B8), Color(0xFF0F406B)), Color(0xFF1F6DAE)),
    QrThemeSwatch("Velvet Bordeaux", listOf(Color(0xFFB83B5E), Color(0xFF741B38), Color(0xFF3E0A1B)), Color(0xFF741B38)),
    QrThemeSwatch("Copper Rust", listOf(Color(0xFFD67C49), Color(0xFF93431C), Color(0xFF52210B)), Color(0xFF8C3F19))
)

private enum class QrStudioSheetMode {
    NONE,
    COLORS,
    EMOJIS
}

private data class EmojiPreset(
    val name: String,
    val emojis: List<String>
)

private val QrEmojiPresets = listOf(
    EmojiPreset("Sparkle", listOf("✨", "💛", "🌟", "💫")),
    EmojiPreset("Cosmic", listOf("🪐", "✨", "🌙", "⚡", "🔮")),
    EmojiPreset("Bloom", listOf("🌸", "🌺", "🦋", "🌿", "☀️", "🍓")),
    EmojiPreset("Ocean", listOf("🌊", "🐬", "🐚", "💎")),
    EmojiPreset("Flame", listOf("🔥", "⚡", "👑")),
    EmojiPreset("Treats", listOf("🍩", "🍓", "🧁", "🍯", "🍒"))
)

private val QrEmojiCategories: List<Pair<String, List<String>>> = listOf(
    "Recent" to emptyList(), // Populated dynamically from PreferenceManager
    "Smileys" to listOf("😀", "😎", "🤩", "🥳", "😍", "🥰", "😇", "🤗", "😜", "🤪", "😌", "😏", "🥺", "🥹", "🤠", "🤖", "👽", "👻", "🎭", "😈"),
    "Animals" to listOf("🦋", "🐬", "🦊", "🦁", "🐼", "🐨", "🦄", "🐝", "🐙", "🐢", "🦉", "🦚", "🦩", "🐾", "🐳", "🦈", "🐉", "🦅", "🦜", "🐞"),
    "Nature" to listOf("✨", "🌟", "💫", "🌙", "☀️", "🌈", "🌊", "🔥", "⚡", "❄️", "🌸", "🌺", "🌻", "🌹", "🌿", "🍀", "🍁", "🪴", "🪐", "☁️"),
    "Food" to listOf("🍓", "🍒", "🍑", "🍋", "🍉", "🥑", "🍩", "🧁", "🍪", "🍫", "🍯", "☕", "🧋", "🍕", "🌮", "🍣", "🍿", "🥂", "🍦", "🥐"),
    "Activities" to listOf("🎵", "🎶", "🎧", "🎸", "🎹", "🎨", "🎬", "📸", "🎮", "🚀", "🛸", "⚽", "🏀", "🏆", "🎯", "🎪", "🎡", "✈️", "⛵", "🏔️"),
    "Objects" to listOf("💎", "👑", "🔮", "💡", "🔑", "📱", "☎️", "💌", "🎁", "🎈", "🪩", "🕯️", "📚", "🧭", "⏳", "🧲", "🪁", "🎀", "🧸", "🪞"),
    "Symbols" to listOf("💛", "❤️", "🩵", "💜", "🩷", "🤍", "🖤", "💯", "♾️", "☮️", "☯️", "✴️", "✳️", "💠", "🔷", "🔶", "⭐", "💥", "💢", "〰️")
)

private class EmojiParticle(
    val ringIndex: Int,
    val depthLayer: Float,
    val baseNormX: Float,
    val baseNormY: Float,
    val freq: Float,
    val phase: Float,
    val swayFreq: Float,
    val swayPhase: Float,
    val baseSizeSp: Float,
    var offsetX: Float = 0f,
    var offsetY: Float = 0f,
    var velX: Float = 0f,
    var velY: Float = 0f
)

private fun buildOrbitalEmojiParticles(): List<EmojiParticle> {
    // 28 particles across 3 concentric/organic orbital rings framing the center QR card
    val ringConfigs = listOf(
        // (count, rx, ry, depthLayer, baseSizeSp, phaseOffset)
        Triple(8, 0.43f to 0.305f, 1.45f to 25f),
        Triple(10, 0.46f to 0.370f, 1.00f to 22f),
        Triple(10, 0.475f to 0.430f, 0.55f to 19f)
    )
    val list = ArrayList<EmojiParticle>(28)
    var globalIdx = 0
    ringConfigs.forEachIndexed { ringIdx, (count, radii, depthAndSize) ->
        val (rx, ry) = radii
        val (depthLayer, baseSize) = depthAndSize
        for (i in 0 until count) {
            val angle = ((i.toFloat() / count.toFloat()) * 2f * PI.toFloat()) + ringIdx * 0.31f
            var nx = 0.50f + cos(angle) * rx
            var ny = 0.475f + sin(angle) * ry
            // Push any particle away from the central QR card safe box so emojis stay visible around it
            val dx = nx - 0.50f
            val dy = ny - 0.475f
            if (kotlin.math.abs(dx) < 0.34f && kotlin.math.abs(dy) < 0.22f) {
                val scaleOut = maxOf(0.35f / kotlin.math.abs(dx).coerceAtLeast(0.05f), 0.23f / kotlin.math.abs(dy).coerceAtLeast(0.05f))
                nx = (0.50f + dx * minOf(scaleOut, 1.45f)).coerceIn(0.06f, 0.94f)
                ny = (0.475f + dy * minOf(scaleOut, 1.45f)).coerceIn(0.10f, 0.85f)
            } else {
                nx = nx.coerceIn(0.06f, 0.94f)
                ny = ny.coerceIn(0.09f, 0.86f)
            }
            val jitter = ((globalIdx * 37) % 11 - 5) * 0.0045f
            list.add(
                EmojiParticle(
                    ringIndex = ringIdx,
                    depthLayer = depthLayer,
                    baseNormX = (nx + jitter).coerceIn(0.05f, 0.95f),
                    baseNormY = (ny - jitter).coerceIn(0.08f, 0.87f),
                    freq = 1.45f + ((globalIdx * 19) % 9) * 0.14f,
                    phase = (globalIdx * 0.83f) % (2f * PI.toFloat()),
                    swayFreq = 0.9f + ((globalIdx * 13) % 7) * 0.12f,
                    swayPhase = (globalIdx * 1.17f) % (2f * PI.toFloat()),
                    baseSizeSp = baseSize + ((globalIdx % 3) - 1) * 2f
                )
            )
            globalIdx++
        }
    }
    return list
}

@Composable
fun ContactQrStudioOverlay(
    visible: Boolean,
    name: String,
    phone: String?,
    email: String?,
    onDismiss: () -> Unit,
    onSaveContact: (name: String?, phone: String?, email: String?) -> Unit,
    onCallNumber: (String) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.92f, animationSpec = tween(280, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.92f, animationSpec = tween(200))
    ) {
        ContactQrStudioContent(
            name = name,
            phone = phone,
            email = email,
            onDismiss = onDismiss,
            onSaveContact = onSaveContact,
            onCallNumber = onCallNumber
        )
    }
}

@Composable
private fun ContactQrStudioContent(
    name: String,
    phone: String?,
    email: String?,
    onDismiss: () -> Unit,
    onSaveContact: (name: String?, phone: String?, email: String?) -> Unit,
    onCallNumber: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var swatchIndex by remember { mutableIntStateOf(prefs.getContactQrSwatchIndex()) }
    var activeEmojis by remember { mutableStateOf(prefs.getContactQrEmojis()) }
    var recentEmojis by remember { mutableStateOf(prefs.getContactQrRecentEmojis()) }
    var qrStyle by remember { mutableIntStateOf(prefs.getContactQrStyle()) }
    var payloadMode by remember { mutableStateOf(prefs.getContactQrPayloadMode()) }
    var activeSheet by remember { mutableStateOf(QrStudioSheetMode.NONE) }
    var showScanner by remember { mutableStateOf(false) }
    var selectedEmojiCategory by remember { mutableStateOf("Smileys") }
    var isExporting by remember { mutableStateOf(false) }

    val activeSwatch = QrStudioSwatches[swatchIndex.coerceIn(0, QrStudioSwatches.lastIndex)]
    val bgTopColor by animateColorAsState(activeSwatch.gradientColors[0], tween(360), label = "qrBgTop")
    val bgMidColor by animateColorAsState(activeSwatch.gradientColors[1], tween(360), label = "qrBgMid")
    val bgBotColor by animateColorAsState(activeSwatch.gradientColors[2], tween(360), label = "qrBgBot")
    val qrTintColor by animateColorAsState(activeSwatch.qrAccent, tween(340), label = "qrTint")

    val hasValidPhone = !phone.isNullOrBlank() && phone != "Unknown"
    val effectivePayloadMode = if (payloadMode == "tel" && hasValidPhone) "tel" else "vcard"
    val qrPayload = remember(name, phone, email, effectivePayloadMode) {
        if (effectivePayloadMode == "tel" && hasValidPhone) {
            "tel:${phone!!.trim()}"
        } else {
            QrCodeUtils.generateVCard(name, phone, email)
        }
    }
    val qrMatrix = remember(qrPayload) {
        QrCodeUtils.encodeQrMatrix(qrPayload, highErrorCorrection = true)
    }

    val particles = remember { buildOrbitalEmojiParticles() }
    var isDraggingBg by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

    // Continuous organic size breathing + fluid particle velocity/spring integration
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        val startNanos = System.nanoTime()
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) lastNanos = frameNanos
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.033f)
                lastNanos = frameNanos
                elapsedSec = (frameNanos - startNanos) / 1_000_000_000f

                val damp = exp((-4.2f * dt).toDouble()).toFloat()
                val springK = if (isDraggingBg) 1.2f else 5.4f
                for (p in particles) {
                    p.velX = (p.velX - p.offsetX * springK * dt) * damp
                    p.velY = (p.velY - p.offsetY * springK * dt) * damp
                    p.offsetX = (p.offsetX + p.velX * dt).coerceIn(-220f, 220f)
                    p.offsetY = (p.offsetY + p.velY * dt).coerceIn(-220f, 220f)
                }
                frameTick = frameNanos
            }
        }
    }

    BackHandler {
        when {
            showScanner -> showScanner = false
            activeSheet != QrStudioSheetMode.NONE -> activeSheet = QrStudioSheetMode.NONE
            else -> onDismiss()
        }
    }

    fun selectSwatch(index: Int) {
        val clamped = index.coerceIn(0, QrStudioSwatches.lastIndex)
        swatchIndex = clamped
        prefs.setContactQrSwatchIndex(clamped)
    }

    fun toggleEmojiInPattern(emoji: String) {
        val clean = emoji.trim()
        if (clean.isEmpty()) return
        val next = if (activeEmojis.contains(clean)) {
            activeEmojis - clean
        } else {
            (activeEmojis + clean).take(6)
        }
        activeEmojis = next
        prefs.setContactQrEmojis(next)
        prefs.recordContactQrRecentEmoji(clean)
        recentEmojis = prefs.getContactQrRecentEmojis()
    }

    fun applyEmojiPreset(emojis: List<String>) {
        val next = emojis.take(6)
        activeEmojis = next
        prefs.setContactQrEmojis(next)
    }

    fun cycleQrStyle() {
        val next = (qrStyle + 1) % 3
        qrStyle = next
        prefs.setContactQrStyle(next)
        val label = when (next) {
            0 -> "QR Style: Rounded Dots"
            1 -> "QR Style: Soft Squares"
            else -> "QR Style: Diamond Matrix"
        }
        Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
    }

    fun togglePayloadMode() {
        if (!hasValidPhone) {
            Toast.makeText(context, "Contact has no phone number", Toast.LENGTH_SHORT).show()
            return
        }
        val next = if (effectivePayloadMode == "vcard") "tel" else "vcard"
        payloadMode = next
        prefs.setContactQrPayloadMode(next)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(120f)
            .background(Brush.verticalGradient(listOf(bgTopColor, bgMidColor, bgBotColor)))
            .pointerInput(Unit) {
                val influenceRadius = size.width * 0.55f
                detectDragGestures(
                    onDragStart = { isDraggingBg = true },
                    onDragEnd = { isDraggingBg = false },
                    onDragCancel = { isDraggingBg = false },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val touch = change.position
                        val dragSpeed = hypot(dragAmount.x, dragAmount.y)
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        for (p in particles) {
                            val px = p.baseNormX * w + p.offsetX
                            val py = p.baseNormY * h + p.offsetY
                            val toPx = px - touch.x
                            val toPy = py - touch.y
                            val dist = hypot(toPx, toPy).coerceAtLeast(24f)
                            val prox = (1f / (1f + (dist / influenceRadius).pow(1.35f))).coerceIn(0.18f, 1f)
                            val perpX = -toPy / dist
                            val perpY = toPx / dist
                            val crossSign = sign(dragAmount.x * toPy - dragAmount.y * toPx)
                            val radialSign = if (dist < influenceRadius * 0.45f) 1f else 0f
                            val swirlImpulse = dragSpeed * crossSign * p.depthLayer * prox * 3.8f
                            val radialImpulse = dragSpeed * radialSign * p.depthLayer * prox * 1.4f
                            p.velX = (p.velX + dragAmount.x * p.depthLayer * prox * 9.5f + perpX * swirlImpulse + (toPx / dist) * radialImpulse)
                                .coerceIn(-1600f, 1600f)
                            p.velY = (p.velY + dragAmount.y * p.depthLayer * prox * 9.5f + perpY * swirlImpulse + (toPy / dist) * radialImpulse)
                                .coerceIn(-1600f, 1600f)
                            p.offsetX = (p.offsetX + dragAmount.x * p.depthLayer * prox * 0.25f).coerceIn(-220f, 220f)
                            p.offsetY = (p.offsetY + dragAmount.y * p.depthLayer * prox * 0.25f).coerceIn(-220f, 220f)
                        }
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (activeSheet != QrStudioSheetMode.NONE) {
                    activeSheet = QrStudioSheetMode.NONE
                }
            }
    ) {
        val emojiPaint = remember(density) {
            Paint().apply {
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
            }
        }

        // Multi-ring floating emojis layer behind the center QR card
        if (activeEmojis.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_EXPRESSION")
                frameTick // Subscribe draw phase to frame tick
                val w = size.width
                val h = size.height
                particles.forEachIndexed { idx, p ->
                    val emoji = activeEmojis[idx % activeEmojis.size]
                    val pulse = 0.72f + 0.56f * ((sin(elapsedSec * p.freq + p.phase) + 1f) * 0.5f)
                    val swayDeg = 9f * sin(elapsedSec * p.swayFreq + p.swayPhase)
                    val px = p.baseNormX * w + p.offsetX
                    val py = p.baseNormY * h + p.offsetY
                    emojiPaint.textSize = with(density) { p.baseSizeSp.sp.toPx() }
                    emojiPaint.alpha = (210 + (p.depthLayer * 28f).toInt()).coerceIn(180, 255)
                    val baselineOffset = -(emojiPaint.descent() + emojiPaint.ascent()) / 2f
                    drawIntoCanvas { canvas ->
                        val nc = canvas.nativeCanvas
                        nc.save()
                        nc.translate(px, py)
                        nc.rotate(swayDeg)
                        nc.scale(pulse, pulse)
                        nc.drawText(emoji, 0f, baselineOffset, emojiPaint)
                        nc.restore()
                    }
                }
            }
        }

        // Top Floating Glass Controls (Close + Scan QR)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            QrGlassIconButton(
                onClick = onDismiss,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close QR Studio",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.12f))
                        ),
                        shape = CircleShape
                    )
                    .clickable {
                        activeSheet = QrStudioSheetMode.NONE
                        showScanner = true
                    }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Scan QR",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Center Theme-Tinted Contact QR Card
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp)
                .padding(bottom = if (activeSheet != QrStudioSheetMode.NONE) 120.dp else 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .widthIn(max = 316.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* Prevent tapping card from closing sheet unexpectedly or swallow */ }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (qrMatrix != null) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawStyledQrMatrix(
                                    matrix = qrMatrix,
                                    color = qrTintColor,
                                    style = qrStyle
                                )
                            }
                        }
                        // Center Emblem Badge with clean white quiet-zone padding
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(qrTintColor.copy(alpha = 0.14f))
                                .border(1.5.dp, qrTintColor.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = qrTintColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = name.uppercase(),
                        color = qrTintColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )

                    if (hasValidPhone) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = phone!!,
                            color = qrTintColor.copy(alpha = 0.85f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Compact Frosted Payload + Style Indicator Pill
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                    .clickable { togglePayloadMode() }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val styleLabel = when (qrStyle) {
                    0 -> "Dots"
                    1 -> "Squares"
                    else -> "Diamonds"
                }
                Text(
                    text = if (effectivePayloadMode == "tel") "Phone QR • $styleLabel" else "vCard QR • $styleLabel",
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Bottom Floating Control Bar (Share · 3-Icon Glass Mode Dock · Save)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            QrGlassIconButton(
                onClick = {
                    if (isExporting || qrMatrix == null) return@QrGlassIconButton
                    isExporting = true
                    scope.launch {
                        val uri = withContext(Dispatchers.IO) {
                            val bmp = renderExportQrCardBitmap(
                                matrix = qrMatrix,
                                swatch = activeSwatch,
                                name = name,
                                phone = phone?.takeIf { it != "Unknown" },
                                emojis = activeEmojis,
                                particles = particles,
                                qrStyle = qrStyle
                            )
                            saveShareBitmapToCache(context, bmp)
                        }
                        isExporting = false
                        if (uri != null) {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Contact QR"))
                        } else {
                            Toast.makeText(context, "Unable to export QR image", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share QR Card",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }

            // Bottom-Center 3-Icon Glass Mode Dock
            Row(
                modifier = Modifier
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.14f))
                        ),
                        shape = CircleShape
                    )
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QrDockModeButton(
                    selected = activeSheet == QrStudioSheetMode.COLORS,
                    onClick = {
                        activeSheet = if (activeSheet == QrStudioSheetMode.COLORS) QrStudioSheetMode.NONE else QrStudioSheetMode.COLORS
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = "Color Swatches",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                QrDockModeButton(
                    selected = activeSheet == QrStudioSheetMode.EMOJIS,
                    onClick = {
                        activeSheet = if (activeSheet == QrStudioSheetMode.EMOJIS) QrStudioSheetMode.NONE else QrStudioSheetMode.EMOJIS
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEmotions,
                        contentDescription = "Floating Emojis",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                QrDockModeButton(
                    selected = false,
                    onClick = { cycleQrStyle() }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesomeMosaic,
                        contentDescription = "Cycle QR Style",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            QrGlassIconButton(
                onClick = {
                    if (isExporting || qrMatrix == null) return@QrGlassIconButton
                    isExporting = true
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            val bmp = renderExportQrCardBitmap(
                                matrix = qrMatrix,
                                swatch = activeSwatch,
                                name = name,
                                phone = phone?.takeIf { it != "Unknown" },
                                emojis = activeEmojis,
                                particles = particles,
                                qrStyle = qrStyle
                            )
                            saveQrCardToPictures(context, bmp, name)
                        }
                        isExporting = false
                        Toast.makeText(
                            context,
                            if (saved) "Saved to Pictures/The-Dialer" else "Failed to save QR card",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "Save QR Card",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Frosted-Glass Bottom Customization Sheets (Swatches / Emoji Picker)
        AnimatedVisibility(
            visible = activeSheet != QrStudioSheetMode.NONE,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(220)),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color(0xFF14151A).copy(alpha = 0.88f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)
                        ),
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* Absorb clicks inside sheet */ }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(top = 12.dp, bottom = 14.dp)
                ) {
                    // Sheet Header + Close Handle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (activeSheet == QrStudioSheetMode.COLORS) "Theme Colors" else "Floating Emojis",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        QrGlassIconButton(
                            onClick = { activeSheet = QrStudioSheetMode.NONE },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Done",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    AnimatedContent(
                        targetState = activeSheet,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                        label = "qrSheetContent"
                    ) { mode ->
                        when (mode) {
                            QrStudioSheetMode.COLORS -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(5),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 290.dp),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    itemsIndexed(QrStudioSwatches) { idx, swatch ->
                                        val isSelected = idx == swatchIndex
                                        Box(
                                            modifier = Modifier
                                                .aspectRatio(1f)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(swatch.gradientColors))
                                                .then(
                                                    if (isSelected) {
                                                        Modifier.border(2.5.dp, Color.White, CircleShape)
                                                    } else {
                                                        Modifier.border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                                    }
                                                )
                                                .clickable { selectSwatch(idx) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = swatch.name,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            QrStudioSheetMode.EMOJIS -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 390.dp)
                                ) {
                                    // Category Tabs
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(QrEmojiCategories) { (catName, _) ->
                                            val selected = selectedEmojiCategory == catName
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (selected) Color.White.copy(alpha = 0.26f)
                                                        else Color.White.copy(alpha = 0.08f)
                                                    )
                                                    .clickable { selectedEmojiCategory = catName }
                                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = catName,
                                                    color = Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    // Presets Row with top-right count badges
                                    Text(
                                        text = "Presets",
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(QrEmojiPresets) { preset ->
                                            val isPresetActive = activeEmojis == preset.emojis
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(
                                                        if (isPresetActive) Color.White.copy(alpha = 0.24f)
                                                        else Color.White.copy(alpha = 0.10f)
                                                    )
                                                    .border(
                                                        width = 1.dp,
                                                        color = if (isPresetActive) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f),
                                                        shape = RoundedCornerShape(16.dp)
                                                    )
                                                    .clickable { applyEmojiPreset(preset.emojis) }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = preset.emojis.take(3).joinToString(""),
                                                            fontSize = 16.sp
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(CircleShape)
                                                                .background(Color.White.copy(alpha = 0.24f))
                                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                                        ) {
                                                            Text(
                                                                text = "${preset.emojis.size}",
                                                                color = Color.White,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = preset.name,
                                                        color = Color.White.copy(alpha = 0.88f),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    // Recently Used Row
                                    if (recentEmojis.isNotEmpty() && selectedEmojiCategory != "Recent") {
                                        Text(
                                            text = "Recently Used",
                                            color = Color.White.copy(alpha = 0.72f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 20.dp)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(recentEmojis.take(10)) { emoji ->
                                                val isChosen = activeEmojis.contains(emoji)
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isChosen) Color.White.copy(alpha = 0.26f)
                                                            else Color.White.copy(alpha = 0.08f)
                                                        )
                                                        .clickable { toggleEmojiInPattern(emoji) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(text = emoji, fontSize = 19.sp)
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                    }

                                    // Scrollable Category Emoji Grid
                                    val gridEmojis = remember(selectedEmojiCategory, recentEmojis) {
                                        if (selectedEmojiCategory == "Recent") {
                                            recentEmojis
                                        } else {
                                            QrEmojiCategories.firstOrNull { it.first == selectedEmojiCategory }?.second.orEmpty()
                                        }
                                    }
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(6),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f, fill = false)
                                            .heightIn(min = 100.dp, max = 148.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(gridEmojis) { emoji ->
                                            val isChosen = activeEmojis.contains(emoji)
                                            Box(
                                                modifier = Modifier
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (isChosen) Color.White.copy(alpha = 0.26f)
                                                        else Color.Transparent
                                                    )
                                                    .then(
                                                        if (isChosen) Modifier.border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                                        else Modifier
                                                    )
                                                    .clickable { toggleEmojiInPattern(emoji) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(text = emoji, fontSize = 22.sp)
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(8.dp))

                                    // Pinned Bottom Active Pattern Pill (up to 6 active emojis; tap to remove)
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .padding(horizontal = 16.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Active:",
                                            color = Color.White.copy(alpha = 0.72f),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (activeEmojis.isEmpty()) {
                                            Text(
                                                text = "Tap emojis above to add",
                                                color = Color.White.copy(alpha = 0.6f),
                                                fontSize = 12.sp
                                            )
                                        } else {
                                            activeEmojis.forEach { emoji ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White.copy(alpha = 0.18f))
                                                        .clickable {
                                                            val next = activeEmojis - emoji
                                                            activeEmojis = next
                                                            prefs.setContactQrEmojis(next)
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(text = emoji, fontSize = 16.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            QrStudioSheetMode.NONE -> Unit
                        }
                    }
                }
            }
        }

        // Integrated Full-Screen Camera QR Scanner Overlay
        AnimatedVisibility(
            visible = showScanner,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            ContactQrScannerScreen(
                onDismiss = { showScanner = false },
                onSaveContact = { parsedName, parsedPhone, parsedEmail ->
                    showScanner = false
                    onDismiss()
                    onSaveContact(parsedName, parsedPhone, parsedEmail)
                },
                onCallNumber = { number ->
                    showScanner = false
                    onDismiss()
                    onCallNumber(number)
                }
            )
        }
    }
}

@Composable
private fun QrGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.12f))
                ),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun QrDockModeButton(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (selected) Color.White.copy(alpha = 0.26f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun isFinderModule(x: Int, y: Int, n: Int): Boolean {
    val inTopLeft = x < 7 && y < 7
    val inTopRight = x >= n - 7 && y < 7
    val inBottomLeft = x < 7 && y >= n - 7
    return inTopLeft || inTopRight || inBottomLeft
}

private fun isCenterQuietZone(x: Int, y: Int, n: Int): Boolean {
    val cx = n / 2f
    val cy = n / 2f
    val dx = (x + 0.5f) - cx
    val dy = (y + 0.5f) - cy
    val radiusModules = n * 0.145f
    return (dx * dx + dy * dy) <= (radiusModules * radiusModules)
}

private fun DrawScope.drawStyledQrMatrix(
    matrix: Array<BooleanArray>,
    color: Color,
    style: Int
) {
    val n = matrix.size
    if (n <= 0) return
    val cell = size.minDimension / n.toFloat()

    // Draw 3 rounded finder eyes
    val finderOrigins = listOf(0 to 0, (n - 7) to 0, 0 to (n - 7))
    finderOrigins.forEach { (fx, fy) ->
        val left = fx * cell
        val top = fy * cell
        val outerSize = 7f * cell
        val outerStroke = cell
        val outerCorner = if (style == 1) cell * 1.4f else cell * 2.1f
        drawRoundRect(
            color = color,
            topLeft = Offset(left + outerStroke * 0.5f, top + outerStroke * 0.5f),
            size = Size(outerSize - outerStroke, outerSize - outerStroke),
            cornerRadius = CornerRadius(outerCorner, outerCorner),
            style = Stroke(width = outerStroke)
        )
        val innerSize = 3f * cell
        val innerLeft = left + 2f * cell
        val innerTop = top + 2f * cell
        val innerCorner = if (style == 0) cell * 1.5f else cell * 0.9f
        drawRoundRect(
            color = color,
            topLeft = Offset(innerLeft, innerTop),
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(innerCorner, innerCorner)
        )
    }

    // Draw data modules
    for (y in 0 until n) {
        for (x in 0 until n) {
            if (!matrix[y][x]) continue
            if (isFinderModule(x, y, n) || isCenterQuietZone(x, y, n)) continue
            val cx = (x + 0.5f) * cell
            val cy = (y + 0.5f) * cell
            when (style) {
                0 -> {
                    // Rounded Dots
                    drawCircle(
                        color = color,
                        radius = cell * 0.43f,
                        center = Offset(cx, cy)
                    )
                }
                1 -> {
                    // Soft Squares
                    val inset = cell * 0.08f
                    val boxSize = cell - inset * 2f
                    val r = cell * 0.28f
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x * cell + inset, y * cell + inset),
                        size = Size(boxSize, boxSize),
                        cornerRadius = CornerRadius(r, r)
                    )
                }
                else -> {
                    // Diamond Matrix
                    val half = cell * 0.48f
                    val path = Path().apply {
                        moveTo(cx, cy - half)
                        lineTo(cx + half, cy)
                        lineTo(cx, cy + half)
                        lineTo(cx - half, cy)
                        close()
                    }
                    drawPath(path = path, color = color)
                }
            }
        }
    }
}

private fun renderExportQrCardBitmap(
    matrix: Array<BooleanArray>,
    swatch: QrThemeSwatch,
    name: String,
    phone: String?,
    emojis: List<String>,
    particles: List<EmojiParticle>,
    qrStyle: Int
): Bitmap {
    val width = 1080
    val height = 1920
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)

    // 1. Background gradient
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f,
            0f,
            0f,
            height.toFloat(),
            swatch.gradientColors.map { it.toArgb() }.toIntArray(),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    // 2. Floating orbital emojis
    if (emojis.isNotEmpty()) {
        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }
        particles.forEachIndexed { idx, p ->
            val emoji = emojis[idx % emojis.size]
            val px = p.baseNormX * width
            val py = p.baseNormY * height
            emojiPaint.textSize = p.baseSizeSp * 2.85f
            emojiPaint.alpha = (210 + (p.depthLayer * 28f).toInt()).coerceIn(180, 255)
            val baselineOffset = -(emojiPaint.descent() + emojiPaint.ascent()) / 2f
            canvas.drawText(emoji, px, py + baselineOffset, emojiPaint)
        }
    }

    // 3. White card with soft drop shadow
    val cardW = 860f
    val cardH = 1060f
    val cardLeft = (width - cardW) / 2f
    val cardTop = (height - cardH) / 2f
    val cardRect = RectF(cardLeft, cardTop, cardLeft + cardW, cardTop + cardH)
    val cardRadius = 78f

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        setShadowLayer(42f, 0f, 18f, android.graphics.Color.argb(80, 0, 0, 0))
    }
    canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardPaint)

    // 4. Styled QR matrix inside card
    val qrColorInt = swatch.qrAccent.toArgb()
    val qrSize = 680f
    val qrLeft = (width - qrSize) / 2f
    val qrTop = cardTop + 88f
    val n = matrix.size
    if (n > 0) {
        val cell = qrSize / n.toFloat()
        val qrStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = qrColorInt
            style = Paint.Style.STROKE
            strokeWidth = cell
        }
        val qrFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = qrColorInt
            style = Paint.Style.FILL
        }

        val finderOrigins = listOf(0 to 0, (n - 7) to 0, 0 to (n - 7))
        finderOrigins.forEach { (fx, fy) ->
            val left = qrLeft + fx * cell
            val top = qrTop + fy * cell
            val outerSize = 7f * cell
            val outerCorner = if (qrStyle == 1) cell * 1.4f else cell * 2.1f
            canvas.drawRoundRect(
                RectF(left + cell * 0.5f, top + cell * 0.5f, left + outerSize - cell * 0.5f, top + outerSize - cell * 0.5f),
                outerCorner,
                outerCorner,
                qrStrokePaint
            )
            val innerSize = 3f * cell
            val innerLeft = left + 2f * cell
            val innerTop = top + 2f * cell
            val innerCorner = if (qrStyle == 0) cell * 1.5f else cell * 0.9f
            canvas.drawRoundRect(
                RectF(innerLeft, innerTop, innerLeft + innerSize, innerTop + innerSize),
                innerCorner,
                innerCorner,
                qrFillPaint
            )
        }

        for (y in 0 until n) {
            for (x in 0 until n) {
                if (!matrix[y][x]) continue
                if (isFinderModule(x, y, n) || isCenterQuietZone(x, y, n)) continue
                val cx = qrLeft + (x + 0.5f) * cell
                val cy = qrTop + (y + 0.5f) * cell
                when (qrStyle) {
                    0 -> canvas.drawCircle(cx, cy, cell * 0.43f, qrFillPaint)
                    1 -> {
                        val inset = cell * 0.08f
                        val r = cell * 0.28f
                        canvas.drawRoundRect(
                            RectF(qrLeft + x * cell + inset, qrTop + y * cell + inset, qrLeft + (x + 1) * cell - inset, qrTop + (y + 1) * cell - inset),
                            r,
                            r,
                            qrFillPaint
                        )
                    }
                    else -> {
                        val half = cell * 0.48f
                        val dPath = android.graphics.Path().apply {
                            moveTo(cx, cy - half)
                            lineTo(cx + half, cy)
                            lineTo(cx, cy + half)
                            lineTo(cx - half, cy)
                            close()
                        }
                        canvas.drawPath(dPath, qrFillPaint)
                    }
                }
            }
        }
    }

    // 5. Center emblem disc + phone glyph
    val emblemCx = width / 2f
    val emblemCy = qrTop + qrSize / 2f
    val whiteDiscPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    canvas.drawCircle(emblemCx, emblemCy, 66f, whiteDiscPaint)
    val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = swatch.qrAccent.copy(alpha = 0.14f).toArgb()
    }
    canvas.drawCircle(emblemCx, emblemCy, 56f, badgeBgPaint)
    val badgeRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = swatch.qrAccent.copy(alpha = 0.38f).toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    canvas.drawCircle(emblemCx, emblemCy, 56f, badgeRingPaint)

    // Simple crisp handset silhouette in the center badge
    val phonePath = android.graphics.Path().apply {
        val s = 22f
        moveTo(emblemCx - s * 0.65f, emblemCy - s * 0.78f)
        cubicTo(
            emblemCx - s * 0.92f, emblemCy - s * 0.35f,
            emblemCx - s * 0.35f, emblemCy + s * 0.85f,
            emblemCx + s * 0.72f, emblemCy + s * 0.72f
        )
        lineTo(emblemCx + s * 0.88f, emblemCy + s * 0.42f)
        lineTo(emblemCx + s * 0.46f, emblemCy + s * 0.22f)
        lineTo(emblemCx + s * 0.22f, emblemCy + s * 0.38f)
        cubicTo(
            emblemCx - s * 0.08f, emblemCy + s * 0.22f,
            emblemCx - s * 0.26f, emblemCy - s * 0.05f,
            emblemCx - s * 0.34f, emblemCy - s * 0.30f
        )
        lineTo(emblemCx - s * 0.16f, emblemCy - s * 0.52f)
        lineTo(emblemCx - s * 0.36f, emblemCy - s * 0.88f)
        close()
    }
    val phonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = qrColorInt
        style = Paint.Style.FILL
    }
    canvas.drawPath(phonePath, phonePaint)

    // 6. Uppercase Name & Phone below QR
    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = qrColorInt
        textAlign = Paint.Align.CENTER
        textSize = 52f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        letterSpacing = 0.05f
    }
    val upperName = name.uppercase()
    val maxTextW = cardW - 96f
    var drawnName = upperName
    while (drawnName.length > 3 && namePaint.measureText(drawnName) > maxTextW) {
        drawnName = drawnName.dropLast(2) + "…"
    }
    canvas.drawText(drawnName, width / 2f, qrTop + qrSize + 104f, namePaint)

    if (!phone.isNullOrBlank()) {
        val phoneTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = swatch.qrAccent.copy(alpha = 0.86f).toArgb()
            textAlign = Paint.Align.CENTER
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(phone, width / 2f, qrTop + qrSize + 166f, phoneTextPaint)
    }

    return bmp
}

private fun saveShareBitmapToCache(context: Context, bitmap: Bitmap): Uri? {
    return try {
        val dir = File(context.cacheDir, "qr_share").apply { mkdirs() }
        val file = File(dir, "contact_qr_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    } catch (_: Exception) {
        null
    }
}

private fun saveQrCardToPictures(context: Context, bitmap: Bitmap, contactName: String): Boolean {
    val safeName = contactName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24).ifBlank { "Contact" }
    val fileName = "TheDialer_QR_${safeName}_${System.currentTimeMillis()}.png"
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/The-Dialer")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: return false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            @Suppress("DEPRECATION")
            val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val appDir = File(picturesDir, "The-Dialer").apply { mkdirs() }
            val outFile = File(appDir, fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/png"), null)
            true
        }
    } catch (_: Exception) {
        false
    }
}

@Composable
fun ContactQrScannerScreen(
    onDismiss: () -> Unit,
    onSaveContact: (name: String?, phone: String?, email: String?) -> Unit,
    onCallNumber: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var scannedResult by remember { mutableStateOf<ParsedQrContact?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val decoded = withContext(Dispatchers.IO) {
                try {
                    val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val src = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                    }
                    QrCodeUtils.decodeQrFromBitmap(bmp)
                } catch (_: Exception) {
                    null
                }
            }
            val parsed = decoded?.let { QrCodeUtils.parseQrContactPayload(it) }
            if (parsed != null) {
                scannedResult = parsed
            } else {
                Toast.makeText(context, "No QR code found in image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val scanTransition = rememberInfiniteTransition(label = "qrLaserScan")
    val laserProgress by scanTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserLine"
    )

    val isPausedForResult by rememberUpdatedState(scannedResult != null)

    BackHandler {
        if (scannedResult != null) {
            scannedResult = null
        } else {
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCameraPermission) {
            val previewView = remember {
                PreviewView(context).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }
            val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

            DisposableEffect(lifecycleOwner, hasCameraPermission) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val reader = MultiFormatReader().apply {
                    setHints(
                        EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
                            put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
                        }
                    )
                }
                val mainExecutor = ContextCompat.getMainExecutor(context)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                            try {
                                if (!isPausedForResult) {
                                    val plane = imageProxy.planes.firstOrNull()
                                    if (plane != null) {
                                        val w = imageProxy.width
                                        val h = imageProxy.height
                                        val rowStride = plane.rowStride
                                        val buffer = plane.buffer
                                        val raw = ByteArray(buffer.remaining())
                                        buffer.get(raw)
                                        val yData = if (rowStride == w) {
                                            raw
                                        } else {
                                            ByteArray(w * h).also { dst ->
                                                for (row in 0 until h) {
                                                    val srcStart = row * rowStride
                                                    if (srcStart + w <= raw.size) {
                                                        System.arraycopy(raw, srcStart, dst, row * w, w)
                                                    }
                                                }
                                            }
                                        }
                                        val source = PlanarYUVLuminanceSource(
                                            yData, w, h, 0, 0, w, h, false
                                        )
                                        val text = try {
                                            reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
                                        } catch (_: Exception) {
                                            null
                                        } finally {
                                            reader.reset()
                                        }
                                        if (!text.isNullOrBlank()) {
                                            val parsed = QrCodeUtils.parseQrContactPayload(text)
                                            if (parsed != null) {
                                                mainExecutor.execute {
                                                    if (scannedResult == null) {
                                                        scannedResult = parsed
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } catch (_: Exception) {
                            } finally {
                                imageProxy.close()
                            }
                        }
                        cameraProvider.unbindAll()
                        boundCamera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                    } catch (_: Exception) {
                    }
                }, mainExecutor)

                onDispose {
                    try {
                        boundCamera?.cameraControl?.enableTorch(false)
                        cameraProviderFuture.get().unbindAll()
                    } catch (_: Exception) {
                    }
                    analysisExecutor.shutdown()
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "Camera permission is needed to scan contact QR codes, or pick an image from your gallery below.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    shape = CircleShape
                ) {
                    Text("Allow Camera")
                }
            }
        }

        // Viewfinder Scrim + 4 Crisp White Rounded Corner Brackets + Laser Scan Line
        Canvas(modifier = Modifier.fillMaxSize()) {
            val boxSize = minOf(size.width, size.height) * 0.66f
            val left = (size.width - boxSize) / 2f
            val top = (size.height - boxSize) / 2f - size.height * 0.04f
            val right = left + boxSize
            val bottom = top + boxSize
            val cornerRadius = 36f

            // Dimmed overlay outside viewfinder square
            val cutoutPath = Path().apply {
                addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = left,
                        top = top,
                        right = right,
                        bottom = bottom,
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius)
                    )
                )
                fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
            }
            drawPath(cutoutPath, Color.Black.copy(alpha = 0.56f))

            // 4 crisp white rounded corner brackets
            val arm = boxSize * 0.16f
            val strokePx = 4.dp.toPx()
            val bracketPaths = listOf(
                Path().apply {
                    moveTo(left, top + arm)
                    lineTo(left, top + cornerRadius)
                    quadraticTo(left, top, left + cornerRadius, top)
                    lineTo(left + arm, top)
                },
                Path().apply {
                    moveTo(right - arm, top)
                    lineTo(right - cornerRadius, top)
                    quadraticTo(right, top, right, top + cornerRadius)
                    lineTo(right, top + arm)
                },
                Path().apply {
                    moveTo(left, bottom - arm)
                    lineTo(left, bottom - cornerRadius)
                    quadraticTo(left, bottom, left + cornerRadius, bottom)
                    lineTo(left + arm, bottom)
                },
                Path().apply {
                    moveTo(right - arm, bottom)
                    lineTo(right - cornerRadius, bottom)
                    quadraticTo(right, bottom, right, bottom - cornerRadius)
                    lineTo(right, bottom - arm)
                }
            )
            bracketPaths.forEach { bp ->
                drawPath(
                    path = bp,
                    color = Color.White,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Smooth animated laser scan line
            val laserY = top + 24f + (boxSize - 48f) * laserProgress
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color(0xFF4ADE80), Color.White, Color(0xFF4ADE80), Color.Transparent),
                    startX = left + 16f,
                    endX = right - 16f
                ),
                start = Offset(left + 16f, laserY),
                end = Offset(right - 16f, laserY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Top Bar (Close + Centered Title)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            QrGlassIconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close Scanner",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "Scan QR Code",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Bottom Circular Glass Buttons: Gallery Picker & Flashlight Torch
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 38.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QrGlassIconButton(
                onClick = { galleryLauncher.launch("image/*") },
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = "Pick QR from Gallery",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            QrGlassIconButton(
                onClick = {
                    val next = !torchEnabled
                    torchEnabled = next
                    boundCamera?.cameraControl?.enableTorch(next)
                },
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = if (torchEnabled) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                    contentDescription = "Toggle Flashlight",
                    tint = if (torchEnabled) Color(0xFFFDE047) else Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Immediate Action Card when a QR Code is Scanned
        val result = scannedResult
        AnimatedVisibility(
            visible = result != null,
            enter = fadeIn(tween(200)) + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { it / 2 }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            if (result != null) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = result.name ?: if (result.phone != null) "Scanned Phone Number" else "Scanned QR Code",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Scan Again",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable { scannedResult = null }
                            )
                        }

                        if (!result.phone.isNullOrBlank()) {
                            Text(
                                text = result.phone,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (!result.email.isNullOrBlank()) {
                            Text(
                                text = result.email,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (result.name.isNullOrBlank() && result.phone.isNullOrBlank()) {
                            Text(
                                text = result.rawPayload,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!result.phone.isNullOrBlank() || !result.name.isNullOrBlank()) {
                                Button(
                                    onClick = { onSaveContact(result.name, result.phone, result.email) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Contact", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (!result.phone.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { onCallNumber(result.phone) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors()
                                ) {
                                    Icon(Icons.Default.Call, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Call", maxLines = 1)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { scannedResult = null },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Scan Again")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
