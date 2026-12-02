package com.modiprincekr.thedialer.view.components

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.modiprincekr.thedialer.controller.util.AnimatedGifGenerator
import com.modiprincekr.thedialer.controller.util.BuiltInGifReaction
import com.modiprincekr.thedialer.controller.util.BuiltInSticker
import com.modiprincekr.thedialer.controller.util.CustomStickerItem
import com.modiprincekr.thedialer.controller.util.SmsStickerRepository
import com.modiprincekr.thedialer.controller.util.StickerCaptionPlacement
import com.modiprincekr.thedialer.controller.util.StickerCutoutShape
import com.modiprincekr.thedialer.controller.util.StickerOutlineStyle
import com.modiprincekr.thedialer.controller.util.StickerPack
import kotlinx.coroutines.launch
import java.io.File

private enum class StickerSheetTab(val title: String) {
    STICKERS("Stickers"),
    GIFS("GIFs"),
    CREATE("+ Create Sticker")
}

/**
 * Peeled-corner square sticker icon matching the SMS composer bar design.
 */
@Composable
fun StickerPeeledSquareIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.10f
        val r = w * 0.22f
        val peel = w * 0.28f

        val outlinePath = Path().apply {
            moveTo(pad + r, pad)
            lineTo(w - pad - r, pad)
            quadraticTo(w - pad, pad, w - pad, pad + r)
            lineTo(w - pad, h - pad - peel)
            lineTo(w - pad - peel, h - pad)
            lineTo(pad + r, h - pad)
            quadraticTo(pad, h - pad, pad, h - pad - r)
            lineTo(pad, pad + r)
            quadraticTo(pad, pad, pad + r, pad)
            close()
        }
        val stroke = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(outlinePath, color = tint, style = stroke)

        val foldPath = Path().apply {
            moveTo(w - pad - peel, h - pad)
            lineTo(w - pad - peel, h - pad - peel + r * 0.2f)
            quadraticTo(w - pad - peel, h - pad - peel, w - pad - peel + r * 0.2f, h - pad - peel)
            lineTo(w - pad, h - pad - peel)
        }
        drawPath(foldPath, color = tint, style = stroke)

        // Subtle smile face inside sticker
        val eyeY = h * 0.41f
        val eyeR = w * 0.048f
        drawCircle(color = tint, radius = eyeR, center = Offset(w * 0.38f, eyeY))
        drawCircle(color = tint, radius = eyeR, center = Offset(w * 0.60f, eyeY))
        drawArc(
            color = tint,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.34f, h * 0.44f),
            size = Size(w * 0.30f, h * 0.22f),
            style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SmsStickerGifSheet(
    gifImageLoader: ImageLoader,
    onDismiss: () -> Unit,
    onAttachMedia: (uri: Uri, mimeType: String) -> Unit,
    onSendMediaNow: (uri: Uri, mimeType: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by remember { mutableStateOf(StickerSheetTab.STICKERS) }
    var builtInStickerFiles by remember { mutableStateOf<Map<String, File>>(emptyMap()) }
    var customStickers by remember { mutableStateOf<List<CustomStickerItem>>(emptyList()) }
    var builtInGifFiles by remember { mutableStateOf<Map<String, File>>(emptyMap()) }
    var isLoadingStickers by remember { mutableStateOf(true) }
    var isLoadingGifs by remember { mutableStateOf(true) }
    var customStickerToDelete by remember { mutableStateOf<CustomStickerItem?>(null) }

    LaunchedEffect(Unit) {
        isLoadingStickers = true
        customStickers = SmsStickerRepository.loadCustomStickers(context)
        builtInStickerFiles = SmsStickerRepository.ensureAllBuiltInStickers(context)
        isLoadingStickers = false
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == StickerSheetTab.GIFS && builtInGifFiles.isEmpty()) {
            isLoadingGifs = true
            builtInGifFiles = AnimatedGifGenerator.ensureAllGenerated(context)
            isLoadingGifs = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 560.dp)
                .navigationBarsPadding()
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = Color.Transparent
            ) {
                StickerSheetTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = {
                            performAppHaptic(context, "tick")
                            selectedTab = tab
                        },
                        text = {
                            Text(
                                text = tab.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                StickerSheetTab.STICKERS -> {
                    StickersTabContent(
                        builtInStickers = SmsStickerRepository.builtInStickers,
                        builtInFiles = builtInStickerFiles,
                        customStickers = customStickers,
                        isLoading = isLoadingStickers,
                        onCreateNewClick = { selectedTab = StickerSheetTab.CREATE },
                        onSelectStickerFile = { file ->
                            performAppHaptic(context, "light")
                            onAttachMedia(Uri.fromFile(file), "image/png")
                            onDismiss()
                        },
                        onLongPressCustomSticker = { item ->
                            performAppHaptic(context, "medium")
                            customStickerToDelete = item
                        }
                    )
                }

                StickerSheetTab.GIFS -> {
                    GifsTabContent(
                        reactions = AnimatedGifGenerator.reactions,
                        gifFiles = builtInGifFiles,
                        gifImageLoader = gifImageLoader,
                        isLoading = isLoadingGifs,
                        onSelectGif = { file ->
                            performAppHaptic(context, "light")
                            onAttachMedia(Uri.fromFile(file), "image/gif")
                            onDismiss()
                        }
                    )
                }

                StickerSheetTab.CREATE -> {
                    CreateStickerTabContent(
                        onStickerSaved = { newItem ->
                            customStickers = listOf(newItem) + customStickers.filterNot { it.id == newItem.id }
                        },
                        onSaveAndSend = { savedItem ->
                            customStickers = listOf(savedItem) + customStickers.filterNot { it.id == savedItem.id }
                            onSendMediaNow(Uri.fromFile(savedItem.file), "image/png")
                            onDismiss()
                        }
                    )
                }
            }
        }
    }

    customStickerToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { customStickerToDelete = null },
            icon = {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Delete custom sticker?") },
            text = { Text("This custom sticker will be permanently removed from your device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = item
                        customStickerToDelete = null
                        scope.launch {
                            SmsStickerRepository.deleteCustomSticker(target.file)
                            customStickers = SmsStickerRepository.loadCustomStickers(context)
                        }
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { customStickerToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StickersTabContent(
    builtInStickers: List<BuiltInSticker>,
    builtInFiles: Map<String, File>,
    customStickers: List<CustomStickerItem>,
    isLoading: Boolean,
    onCreateNewClick: () -> Unit,
    onSelectStickerFile: (File) -> Unit,
    onLongPressCustomSticker: (CustomStickerItem) -> Unit
) {
    var selectedPack by remember { mutableStateOf<StickerPack?>(null) }

    val filteredStickers = remember(builtInStickers, selectedPack) {
        if (selectedPack == null) builtInStickers
        else builtInStickers.filter { it.pack == selectedPack }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // My Stickers Row
        Text(
            text = "My Stickers",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(6.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "create_new_card") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onCreateNewClick)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Create sticker",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "New",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            if (customStickers.isEmpty()) {
                item(key = "empty_custom_hint") {
                    Text(
                        text = "Turn any photo into a custom sticker ->",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            } else {
                items(customStickers, key = { it.id }) { custom ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = { onSelectStickerFile(custom.file) },
                                onLongClick = { onLongPressCustomSticker(custom) }
                            )
                    ) {
                        AsyncImage(
                            model = custom.file,
                            contentDescription = "Custom sticker",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Pack Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedPack == null,
                onClick = { selectedPack = null },
                label = { Text("All") }
            )
            StickerPack.entries.forEach { pack ->
                FilterChip(
                    selected = selectedPack == pack,
                    onClick = { selectedPack = pack },
                    label = { Text(pack.label) }
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        if (isLoading && builtInFiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredStickers, key = { it.id }) { sticker ->
                    val file = builtInFiles[sticker.id]
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = file != null) {
                                file?.let(onSelectStickerFile)
                            }
                    ) {
                        if (file != null) {
                            AsyncImage(
                                model = file,
                                contentDescription = sticker.label,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GifsTabContent(
    reactions: List<BuiltInGifReaction>,
    gifFiles: Map<String, File>,
    gifImageLoader: ImageLoader,
    isLoading: Boolean,
    onSelectGif: (File) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Outlined.GifBox,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Animated Reaction GIFs",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(8.dp))

        if (isLoading && gifFiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(modifier = Modifier.size(30.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Preparing animated GIFs...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(reactions, key = { it.id }) { reaction ->
                    val file = gifFiles[reaction.id]
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = file != null) {
                                file?.let(onSelectGif)
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (file != null) {
                                    val req = remember(file) {
                                        ImageRequest.Builder(context)
                                            .data(file)
                                            .crossfade(false)
                                            .build()
                                    }
                                    AsyncImage(
                                        model = req,
                                        imageLoader = gifImageLoader,
                                        contentDescription = reaction.title,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = reaction.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateStickerTabContent(
    onStickerSaved: (CustomStickerItem) -> Unit,
    onSaveAndSend: (CustomStickerItem) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val primaryAccentArgb = MaterialTheme.colorScheme.primary.toArgb()

    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var cutoutShape by remember { mutableStateOf(StickerCutoutShape.SQUIRCLE) }
    var outlineStyle by remember { mutableStateOf(StickerOutlineStyle.WHITE_CLASSIC) }
    var captionText by remember { mutableStateOf("") }
    var captionPlacement by remember { mutableStateOf(StickerCaptionPlacement.BOTTOM) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
        }
    }

    LaunchedEffect(pickedPhotoUri, cutoutShape, outlineStyle, captionText, captionPlacement, primaryAccentArgb) {
        val uri = pickedPhotoUri
        if (uri == null) {
            previewBitmap = null
            return@LaunchedEffect
        }
        previewBitmap = SmsStickerRepository.renderCustomStickerBitmap(
            context = context,
            photoUri = uri,
            shape = cutoutShape,
            outlineStyle = outlineStyle,
            primaryAccentArgb = primaryAccentArgb,
            captionText = captionText,
            captionPlacement = captionPlacement,
            sizePx = 512
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Preview + Pick Photo
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .size(124.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        TransparencyCheckerboard(modifier = Modifier.fillMaxSize())
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Custom sticker preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.AddPhotoAlternate,
                                contentDescription = "Pick photo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Pick Photo",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Custom Sticker Studio",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Pick any photo, choose a cutout shape, outline border, and optional caption.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedPhotoUri == null) "Choose Photo" else "Change Photo", fontSize = 12.sp)
                }
            }
        }

        // Cutout Shape
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Cutout Shape",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StickerCutoutShape.entries.forEach { shapeOption ->
                    FilterChip(
                        selected = cutoutShape == shapeOption,
                        onClick = { cutoutShape = shapeOption },
                        label = { Text(shapeOption.label) }
                    )
                }
            }
        }

        // Sticker Outline Border
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Sticker Outline Border",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StickerOutlineStyle.entries.forEach { borderOption ->
                    FilterChip(
                        selected = outlineStyle == borderOption,
                        onClick = { outlineStyle = borderOption },
                        label = { Text(borderOption.label) }
                    )
                }
            }
        }

        // Optional Caption + Placement
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = captionText,
                onValueChange = { if (it.length <= 20) captionText = it },
                label = { Text("Caption (optional)") },
                placeholder = { Text("LOL, OMG, ❤️") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StickerCaptionPlacement.entries.forEach { pos ->
                    val selected = captionPlacement == pos
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { captionPlacement = pos }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = pos.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Save / Save & Send Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                enabled = pickedPhotoUri != null && !isSaving,
                onClick = {
                    val uri = pickedPhotoUri ?: return@OutlinedButton
                    isSaving = true
                    scope.launch {
                        val saved = SmsStickerRepository.saveCustomSticker(
                            context = context,
                            photoUri = uri,
                            shape = cutoutShape,
                            outlineStyle = outlineStyle,
                            primaryAccentArgb = primaryAccentArgb,
                            captionText = captionText,
                            captionPlacement = captionPlacement
                        )
                        isSaving = false
                        if (saved != null) {
                            onStickerSaved(saved)
                            performAppHaptic(context, "light")
                            Toast.makeText(context, "Saved to My Stickers", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Could not save sticker", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save")
            }

            Button(
                enabled = pickedPhotoUri != null && !isSaving,
                onClick = {
                    val uri = pickedPhotoUri ?: return@Button
                    isSaving = true
                    scope.launch {
                        val saved = SmsStickerRepository.saveCustomSticker(
                            context = context,
                            photoUri = uri,
                            shape = cutoutShape,
                            outlineStyle = outlineStyle,
                            primaryAccentArgb = primaryAccentArgb,
                            captionText = captionText,
                            captionPlacement = captionPlacement
                        )
                        isSaving = false
                        if (saved != null) {
                            performAppHaptic(context, "light")
                            onSaveAndSend(saved)
                        } else {
                            Toast.makeText(context, "Could not create sticker", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.weight(1.3f)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text("Save & Send")
            }
        }
    }
}

@Composable
private fun TransparencyCheckerboard(modifier: Modifier = Modifier) {
    val light = Color(0x22FFFFFF)
    val dark = Color(0x16000000)
    Canvas(modifier = modifier) {
        val cell = 12.dp.toPx()
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) light else dark,
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell, cell)
                )
            }
        }
    }
}
