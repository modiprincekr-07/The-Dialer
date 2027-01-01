package com.modiprincekr.thedialer.view.screen

import android.Manifest
import androidx.compose.ui.unit.sp
import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.media.RingtoneManager
import java.io.File
import java.io.FileOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import com.modiprincekr.thedialer.view.components.rememberBottomSheetGlassState
import com.modiprincekr.thedialer.view.components.rivoGlassSheetSurface
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.modiprincekr.thedialer.modal.data.getPhoneTypeLabel
import com.modiprincekr.thedialer.modal.data.ContactAccountInfo
import com.modiprincekr.thedialer.modal.data.ContactPhone
import com.modiprincekr.thedialer.view.theme.expressive.PfpShapeRegistry
import com.modiprincekr.thedialer.view.theme.expressive.RotatingPfpShapeContainer
import com.modiprincekr.thedialer.view.components.PfpCropDialog
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.ramcosta.composedestinations.generated.destinations.ContactEditScreenDestination
import com.ramcosta.composedestinations.generated.destinations.CustomBackgroundPickerScreenDestination
import com.ramcosta.composedestinations.generated.destinations.RecordingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsChatScreenDestination
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ramcosta.composedestinations.generated.destinations.ContactInfoSettingsScreenDestination
import com.coolappstore.everdialer.by.svhp.feature.AppFeatures
import com.modiprincekr.thedialer.liquidglass.LocalLiquidGlassBackdrop
import com.modiprincekr.thedialer.liquidglass.backdrops.layerBackdrop
import com.modiprincekr.thedialer.liquidglass.backdrops.rememberLayerBackdrop
import com.modiprincekr.thedialer.view.components.ContactPfpPreviewDialog
import com.modiprincekr.thedialer.view.components.DialpadBackgroundLayer
import com.modiprincekr.thedialer.view.components.applyElementLiquidBlur
import com.modiprincekr.thedialer.view.components.rememberMasterGlass3dState
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.modiprincekr.thedialer.controller.util.getPhoneAccountForSimSlot
import com.modiprincekr.thedialer.view.components.findMatchingRecording
import com.modiprincekr.thedialer.view.components.NavBarVisibilityState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.modiprincekr.thedialer.controller.CallLogViewModel
import com.modiprincekr.thedialer.controller.ContactsViewModel
import com.modiprincekr.thedialer.controller.util.NoteManager
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.EyeOsColors
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.LocalEyeOsLiquidGlass
import com.modiprincekr.thedialer.view.theme.eyeOsGlassCircle
import com.modiprincekr.thedialer.view.theme.eyeOsGlassPill
import com.modiprincekr.thedialer.view.theme.eyeOsGlassSurface
import com.modiprincekr.thedialer.view.theme.eyeOsIsDark
import com.modiprincekr.thedialer.view.theme.eyeOsScreenCanvas
import com.modiprincekr.thedialer.controller.util.QrCodeUtils
import com.modiprincekr.thedialer.controller.util.makeCall
import com.modiprincekr.thedialer.controller.util.placeCallWithSimPreference
import com.modiprincekr.thedialer.controller.util.placeCallWithContactSimPreference
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.WHATSAPP_PACKAGES
import com.modiprincekr.thedialer.controller.util.isAnyPackageInstalled
import com.modiprincekr.thedialer.controller.util.isWhatsAppInstalled
import com.modiprincekr.thedialer.controller.util.isWhatsAppBusinessInstalled
import com.modiprincekr.thedialer.controller.util.isTelegramInstalled
import com.modiprincekr.thedialer.controller.util.isGoogleMeetInstalled
import com.modiprincekr.thedialer.controller.util.isTruecallerInstalled
import com.modiprincekr.thedialer.controller.util.getWhatsAppIcon
import com.modiprincekr.thedialer.controller.util.getWhatsAppBusinessIcon
import com.modiprincekr.thedialer.controller.util.getTelegramIcon
import com.modiprincekr.thedialer.controller.util.getTelegramLabel
import com.modiprincekr.thedialer.controller.util.getGoogleMeetIcon
import com.modiprincekr.thedialer.controller.util.getTruecallerIcon
import com.modiprincekr.thedialer.controller.util.openWhatsAppChat
import com.modiprincekr.thedialer.controller.util.openWhatsAppBusinessChat
import com.modiprincekr.thedialer.controller.util.openTelegramChat
import com.modiprincekr.thedialer.controller.util.openTruecaller
import com.modiprincekr.thedialer.controller.util.startWhatsAppVoiceCall
import com.modiprincekr.thedialer.controller.util.startWhatsAppBusinessVoiceCall
import com.modiprincekr.thedialer.controller.util.startWhatsAppVideoCall
import com.modiprincekr.thedialer.controller.util.startWhatsAppBusinessVideoCall
import com.modiprincekr.thedialer.controller.util.startTelegramVoiceCall
import com.modiprincekr.thedialer.controller.util.startTelegramVideoCall
import com.modiprincekr.thedialer.controller.util.startGoogleMeetVoiceCall
import com.modiprincekr.thedialer.controller.util.startGoogleMeetVideoCall
import com.modiprincekr.thedialer.view.components.*
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import androidx.activity.compose.BackHandler
import androidx.navigation.NavController
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinActivityViewModel
import org.koin.compose.koinInject
import com.modiprincekr.thedialer.controller.util.numbersLikelyMatch
import com.modiprincekr.thedialer.controller.util.deduplicatePhoneNumbers
import com.modiprincekr.thedialer.controller.util.ContactRingtoneUtils
import com.modiprincekr.thedialer.controller.util.BlockedNumbersManager
import androidx.compose.material.icons.outlined.Block
import com.modiprincekr.thedialer.controller.util.ContactMediaManager
import com.modiprincekr.thedialer.controller.util.ContactMediaBackground
import com.modiprincekr.thedialer.controller.util.rememberGifImageLoader

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun ContactDetailsScreen(
    contactId: String? = null,
    phoneNumber: String? = null,
    navController: NavController,
    navigator: DestinationsNavigator
) {
    val contactsViewModel: ContactsViewModel = koinActivityViewModel()
    val callLogViewModel: CallLogViewModel = koinActivityViewModel()

    val contacts by contactsViewModel.allContacts.collectAsState()
    val allLogs by callLogViewModel.allCallLogs.collectAsState()
    val allRecordings by AppFeatures.rememberRecordings()

    val contact = remember(contactId, phoneNumber, contacts) {
        if (contactId != null && contactId != "null") contacts.find { it.id == contactId }
        else if (phoneNumber != null) {
            // numbersLikelyMatch: exact digit match always counts, and a suffix match (needed so
            // a contact saved with a country code, e.g. "+917875551234", still resolves from the
            // plain call-log number "7875551234", including across a contact's other saved
            // numbers) is only trusted when both numbers are long enough to be real phone
            // numbers. A previous `.contains()` check here matched any saved number that merely
            // contained the dialed digits as a substring anywhere — e.g. dialing the short code
            // "787" or "875" would wrongly match a saved contact like "7875XXXXXX".
            contacts.find { c ->
                c.phoneNumbers.any { n -> numbersLikelyMatch(phoneNumber, n) }
            }
        }
        else null
    }

    val displayPhone = phoneNumber ?: contact?.phoneNumbers?.firstOrNull() ?: "Unknown"
    val displayName = contact?.name ?: phoneNumber ?: "Unknown"
    val context = LocalContext.current
    val telecomManager = remember { context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager }
    val prefs = koinInject<PreferenceManager>()
    val simPref = remember { prefs.getInt(PreferenceManager.KEY_DEFAULT_SIM, prefs.getDefaultSimIndexDefault()) }

    var showSimPicker by remember { mutableStateOf(false) }
    var showNumberPicker by remember { mutableStateOf(false) }
    var pendingNumber by remember { mutableStateOf<String?>(null) }
    var showQrDialog by remember { mutableStateOf(false) }
    // "Add to Home Screen": pick-a-number step (only shown when the contact has 2+ numbers),
    // then the open-info-vs-call-directly step, before actually pinning the shortcut.
    var showShortcutNumberPicker by remember { mutableStateOf(false) }
    var showShortcutActionPicker by remember { mutableStateOf(false) }
    var pendingShortcutNumber by remember { mutableStateOf<String?>(null) }
    var showDescriptionEditor by remember { mutableStateOf(false) }
    var editingTargetAccount by remember { mutableStateOf<ContactAccountInfo?>(null) }
    var editingInitialDescription by remember { mutableStateOf("") }
    var contactAccounts by remember { mutableStateOf<List<ContactAccountInfo>>(emptyList()) }
    var accountsRefreshTrigger by remember { mutableStateOf(0) }
    var selectedVisibilityAccount by remember { mutableStateOf<ContactAccountInfo?>(null) }
    var showVisibilityDialog by remember { mutableStateOf(false) }
    var showDescriptionOverflowMenu by remember { mutableStateOf(false) }

    LaunchedEffect(contact?.id, accountsRefreshTrigger) {
        val cid = contact?.id
        if (cid != null && cid != "0" && cid != "null") {
            contactAccounts = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                contactsViewModel.getContactAccounts(cid)
            }
        } else {
            contactAccounts = emptyList()
        }
    }
    var showNoteEditor by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }
    var showChooseSimDialog by remember { mutableStateOf(false) }
    var showBackgroundPfpChoiceDialog by remember { mutableStateOf(false) }
    var showPfpPreview by remember { mutableStateOf(false) }
    var pfpTransformOrigin by remember { mutableStateOf(TransformOrigin(0.5f, 0.28f)) }
    // Contact Info → "Ringtone" — per-contact custom ringtone (ContactsContract CUSTOM_RINGTONE),
    // same mechanism the system Contacts app and Telecom's incoming-call ringer use. Bumped after
    // the ringtone picker returns so the current-value query below re-runs.
    var ringtoneVersion by remember { mutableStateOf(0) }
    var showChooseDefaultNumberDialog by remember { mutableStateOf(false) }
    // "chat_app" for the Social card's WhatsApp/Telegram quick-action popup: null when hidden,
    // otherwise "whatsapp" or "telegram" to say which app's Chat/Voice Call/Video Call sheet to show.
    var showAppQuickActions by remember { mutableStateOf<String?>(null) }
    // Respect Settings → Appearance → "Context Menu Elements" (Contacts section) customization
    // so the actions shown here always match what's configured for the contact's context menu.
    val settingsVer by prefs.settingsChanged.collectAsState()
    val pfpSizeFraction = remember(settingsVer) {
        prefs.getContactInfoPfpSize()
    }
    val rawPfpShapeSetting = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_CONTACT_INFO_PFP_SHAPE, null)?.takeIf { it.isNotBlank() }
            ?: prefs.getPfpShapeForScreen("contacts")
    }
    val pfpShapeSetting = remember(rawPfpShapeSetting, displayName, contact?.photoUri) {
        val keys = PfpShapeRegistry.parseShapeKeys(rawPfpShapeSetting)
        if (keys.size <= 1) {
            keys.firstOrNull() ?: "circle"
        } else {
            val hashKey = if (displayName.isNotBlank()) displayName else (contact?.photoUri ?: "unknown_caller")
            keys[kotlin.math.abs(hashKey.hashCode()) % keys.size]
        }
    }
    val animatePfpShape = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_PFP_SHAPE_ANIMATE, true)
    }
    val contactAvatarConfig = com.modiprincekr.thedialer.view.components.rememberAvatarDisplayConfig(
        prefs,
        settingsVer,
        PreferenceManager.KEY_CONTACT_INFO_PFP_SHAPE,
        PreferenceManager.KEY_CONTACT_INFO_PFP_SHAPE_ANIMATE
    )
    val pfpShape = remember(pfpShapeSetting, pfpSizeFraction) {
        when (pfpShapeSetting) {
            "square" -> RoundedCornerShape((28 * (pfpSizeFraction / 0.50f).coerceIn(0.5f, 1.5f)).dp)
            "circle" -> CircleShape
            else -> PfpShapeRegistry.getShape(pfpShapeSetting)
        }
    }
    val compactPfpShape = remember(pfpShapeSetting) {
        when (pfpShapeSetting) {
            "square" -> RoundedCornerShape(10.dp)
            "circle" -> CircleShape
            else -> PfpShapeRegistry.getShape(pfpShapeSetting)
        }
    }
    val headerBgType = remember(settingsVer) { prefs.getString(PreferenceManager.KEY_CONTACT_HEADER_BG_TYPE, "none") ?: "none" }
    val headerBgPath = remember(settingsVer) { prefs.getString(PreferenceManager.KEY_CONTACT_HEADER_BG_PATH, "") ?: "" }
    val headerBgFile = remember(headerBgPath) { if (headerBgPath.isNotEmpty()) File(headerBgPath) else null }
    val hasCustomHeader = (headerBgType == "wallpaper") || ((headerBgType == "picture" || headerBgType == "video") && headerBgFile != null && headerBgFile.exists())
    val headerBgZoom = remember(settingsVer) { prefs.getFloat(PreferenceManager.KEY_CONTACT_HEADER_BG_ZOOM, 1f) }
    val headerBgPanX = remember(settingsVer) { prefs.getFloat(PreferenceManager.KEY_CONTACT_HEADER_BG_PAN_X, 0f) }
    val headerBgPanY = remember(settingsVer) { prefs.getFloat(PreferenceManager.KEY_CONTACT_HEADER_BG_PAN_Y, 0f) }
    val headerBgDim = remember(settingsVer) { prefs.getFloat(PreferenceManager.KEY_CONTACT_HEADER_BG_DIM, 0f) }
    val headerBgBlur = remember(settingsVer) { prefs.getFloat(PreferenceManager.KEY_CONTACT_HEADER_BG_BLUR, 0f) }
    val headerBgVideoSpeed = remember(settingsVer) { prefs.getFloat(PreferenceManager.KEY_CONTACT_HEADER_BG_VIDEO_SPEED, 1.0f) }

    val infoBgType = remember(settingsVer) { prefs.getString(PreferenceManager.KEY_CONTACT_INFO_BG_TYPE, "none") ?: "none" }
    val infoBgPath = remember(settingsVer) { prefs.getString(PreferenceManager.KEY_CONTACT_INFO_BG_PATH, "") ?: "" }
    val infoBgFile = remember(infoBgPath) { if (infoBgPath.isNotEmpty()) File(infoBgPath) else null }
    val hasCustomPageBg = (infoBgType == "wallpaper") || ((infoBgType == "picture" || infoBgType == "video") && infoBgFile != null && infoBgFile.exists())
    val infoBgZoom = remember(settingsVer) { prefs.getFloat(PreferenceManager.KEY_CONTACT_INFO_BG_ZOOM, 1f) }
    val infoBgPanX = remember(settingsVer) { prefs.getFloat(PreferenceManager.KEY_CONTACT_INFO_BG_PAN_X, 0f) }
    val infoBgPanY = remember(settingsVer) { prefs.getFloat(PreferenceManager.KEY_CONTACT_INFO_BG_PAN_Y, 0f) }
    val infoBgDim = remember(settingsVer) { prefs.getFloat(PreferenceManager.KEY_CONTACT_INFO_BG_DIM, 0f) }
    val infoBgBlur = remember(settingsVer) { prefs.getFloat(PreferenceManager.KEY_CONTACT_INFO_BG_BLUR, 0f) }
    val infoBgVideoSpeed = remember(settingsVer) { prefs.getFloat(PreferenceManager.KEY_CONTACT_INFO_BG_VIDEO_SPEED, 1.0f) }

    val view = LocalView.current
    val isPageWallpaper = (hasCustomPageBg && infoBgType == "wallpaper") || (hasCustomHeader && headerBgType == "wallpaper")
    DisposableEffect(isPageWallpaper) {
        val activity = view.context as? Activity
        com.modiprincekr.thedialer.controller.util.WallpaperWindowManager.setWallpaperActive(
            activity,
            "ContactDetails",
            isPageWallpaper
        )
        onDispose {
            com.modiprincekr.thedialer.controller.util.WallpaperWindowManager.setWallpaperActive(
                activity,
                "ContactDetails",
                false
            )
        }
    }
    val showContactInfoSettings = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_SHOW_CONTACT_INFO_SETTINGS, true) }
    val sim1Color = remember(settingsVer) { Color(prefs.getInt(PreferenceManager.KEY_SIM1_COLOR, PreferenceManager.DEFAULT_SIM1_COLOR)) }
    val sim2Color = remember(settingsVer) { Color(prefs.getInt(PreferenceManager.KEY_SIM2_COLOR, PreferenceManager.DEFAULT_SIM2_COLOR)) }
    val hasTwoSims = remember(settingsVer) {
        prefs.getActiveSimCount() >= 2 || run {
            val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            try { (tm?.callCapablePhoneAccounts?.size ?: 0) >= 2 } catch (_: Throwable) { false }
        }
    }
    var showCallLongPressMenu by remember { mutableStateOf(false) }
    var showTextLongPressMenu by remember { mutableStateOf(false) }
    var pendingTextAction by remember { mutableStateOf<String?>(null) }
    var pendingSimSlotToCall by remember { mutableStateOf<Int?>(null) }
    val hideDuplicateNumbers = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_HIDE_DUPLICATE_NUMBERS_IN_CONTACT, true)
    }
    val contactSimKey = contact?.id ?: phoneNumber ?: displayPhone
    val contactSimChoice = remember(settingsVer, contactSimKey) { prefs.getContactSimChoice(contactSimKey) }
    // Contact Info → "Choose Default Number" — per-contact override of which saved number the
    // header call button dials directly, for contacts saved with 2+ numbers (skips the number
    // picker once set). Same keying as contactSimKey, so it travels with the same contact.
    val contactDefaultNumber = remember(settingsVer, contactSimKey) { prefs.getContactDefaultNumber(contactSimKey) }
        .takeIf { number -> contact != null && number != null && contact.phoneNumbers.contains(number) }

    val contactPhoneNumbers = remember(contact, hideDuplicateNumbers, contactDefaultNumber) {
        val raw = contact?.phoneNumbers?.filter { it.isNotBlank() } ?: emptyList()
        val list = if (hideDuplicateNumbers) deduplicatePhoneNumbers(raw) else raw
        if (contactDefaultNumber != null && contactDefaultNumber in list) {
            listOf(contactDefaultNumber) + (list - contactDefaultNumber)
        } else {
            list
        }
    }

    val contactInfoOrder = remember(settingsVer) {
        prefs.getContactInfoOrder()
    }
    val showQuickActions = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_SHOW_QUICK_ACTIONS, true) }
    val showContactInfo = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_SHOW_CONTACT_INFO, true) }
    val showSocial = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_SHOW_SOCIAL, true) }
    val showDescription = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_SHOW_DESCRIPTION, true) }
    val showNotes = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_SHOW_NOTES, true) }
    val showEvents = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_SHOW_EVENTS, true) }
    val showRecentActivity = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_SHOW_RECENT_ACTIVITY, true) }
    val showChooseSim = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_SHOW_CHOOSE_SIM, true) }
    val showRingtone = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_SHOW_RINGTONE, true) }
    val showChooseDefaultNumber = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_SHOW_CHOOSE_DEFAULT_NUMBER, true) }
    val showSavedIn = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_CONTACT_INFO_SHOW_SAVED_IN, true) }

    // All this contact's saved numbers, so the Social card can offer a choice when there's more
    // than one (e.g. one saved with a country code, one without) instead of always defaulting to
    // the first saved number — which could be one that isn't actually registered on that app.
    val socialNumbers = remember(contactPhoneNumbers, phoneNumber) {
        contactPhoneNumbers.takeIf { it.isNotEmpty() }
            ?: listOfNotNull(phoneNumber?.takeIf { it.isNotBlank() })
    }
    // App tapped in the Social card but still awaiting a number pick (only used when the contact
    // has 2+ numbers); null once a number has been picked (or there was only one to begin with).
    var pendingSocialApp by remember { mutableStateOf<String?>(null) }
    var socialSelectedNumber by remember { mutableStateOf<String?>(null) }

    val whatsAppInstalled = remember(context) { isWhatsAppInstalled(context) }
    val whatsAppBusinessInstalled = remember(context) { isWhatsAppBusinessInstalled(context) }
    val telegramInstalled = remember(context) { isTelegramInstalled(context) }
    val meetInstalled = remember(context) { isGoogleMeetInstalled(context) }
    val truecallerInstalled = remember(context) { isTruecallerInstalled(context) }
    val hasAnySocialApp = whatsAppInstalled || whatsAppBusinessInstalled || telegramInstalled || meetInstalled || truecallerInstalled

    val whatsAppIcon = remember(context, whatsAppInstalled) { if (whatsAppInstalled) getWhatsAppIcon(context) else null }
    val whatsAppBusinessIcon = remember(context, whatsAppBusinessInstalled) { if (whatsAppBusinessInstalled) getWhatsAppBusinessIcon(context) else null }
    val telegramIcon = remember(context, telegramInstalled) { if (telegramInstalled) getTelegramIcon(context) else null }
    val telegramLabel = remember(context, telegramInstalled) { if (telegramInstalled) getTelegramLabel(context) else "Telegram" }
    val meetIcon = remember(context, meetInstalled) { if (meetInstalled) getGoogleMeetIcon(context) else null }
    val truecallerIcon = remember(context, truecallerInstalled) { if (truecallerInstalled) getTruecallerIcon(context) else null }

    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(settingsVer, isDark) { prefs.isSaturatedForTheme(isDark) }
    val hasCustomBg = hasCustomPageBg || hasCustomHeader
    val customBgLuminance = remember(settingsVer, hasCustomPageBg, hasCustomHeader, infoBgType, headerBgType, infoBgFile, headerBgFile, infoBgDim, headerBgDim, isDark) {
        if (hasCustomBg) {
            val effectiveDim = if (hasCustomPageBg) infoBgDim else headerBgDim
            val effectiveType = if (hasCustomPageBg) infoBgType else headerBgType
            val effectiveFile = if (hasCustomPageBg) infoBgFile else headerBgFile
            if (effectiveType == "wallpaper") {
                com.modiprincekr.thedialer.controller.util.BackgroundMediaManager.getWallpaperLuminance(context, effectiveDim)
            } else if (effectiveFile != null && effectiveFile.exists()) {
                com.modiprincekr.thedialer.controller.util.BackgroundMediaManager.getOrCalculateDialpadLuminance(prefs, effectiveFile, effectiveType == "video", effectiveDim)
            } else {
                if (isDark) 0.15f else 0.85f
            }
        } else {
            if (isDark) 0.15f else 0.85f
        }
    }
    val isCustomBgBright = hasCustomBg && customBgLuminance > 0.48f
    val contactInfoActionKeys = remember(settingsVer) {
        com.modiprincekr.thedialer.controller.util.ContextMenuPrefs.resolvedKeys(
            prefs,
            com.modiprincekr.thedialer.controller.util.ContextMenuPrefs.SECTION_CONTACTS,
            listOf("select", "view_contact", "edit_contact", "copy_number", "share_contact", "move_contact", "toggle_favorite", "fake_call", "delete_contact")
        ).filter { it in setOf("copy_number", "share_contact", "move_contact", "delete_contact") }
    }

    val contactLogs = remember(contact, phoneNumber, allLogs) {
        // Same numbersLikelyMatch rule as the contact lookup above — plain `.contains()` would
        // pull in call log entries for unrelated short numbers/codes that merely appear as a
        // substring of this contact's/number's digits.
        allLogs.filter { log ->
            (contact != null && (log.contactId == contact.id ||
                contact.phoneNumbers.any { n -> numbersLikelyMatch(log.number, n) })) ||
            (phoneNumber != null && numbersLikelyMatch(log.number, phoneNumber))
        }
    }

    val isFavorite = contact?.isFavorite ?: false
    val isContactBlocked = remember(settingsVer, contact, phoneNumber) {
        if (contact != null) {
            contact.phoneNumbers.any { BlockedNumbersManager.isBlocked(context, prefs, it) }
        } else if (phoneNumber != null && phoneNumber != "Unknown") {
            BlockedNumbersManager.isBlocked(context, prefs, phoneNumber)
        } else false
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var selectedNumberForMenu by remember { mutableStateOf<String?>(null) }
    var selectedEmailForMenu by remember { mutableStateOf<String?>(null) }
    var selectedAddressForMenu by remember { mutableStateOf<String?>(null) }
    var showAddContactChoiceDialog by remember { mutableStateOf(false) }

    var editingNumberValue by remember { mutableStateOf<String?>(null) }
    var originalNumberValue by remember { mutableStateOf<String?>(null) }
    var editingEmailValue by remember { mutableStateOf<String?>(null) }
    var originalEmailValue by remember { mutableStateOf<String?>(null) }
    var editingAddressValue by remember { mutableStateOf<String?>(null) }
    var originalAddressValue by remember { mutableStateOf<String?>(null) }

    // Contact Info → "Ringtone" — per-contact custom ringtone, read straight from Contacts
    // provider so it always reflects reality (including changes made from the system Contacts
    // app), re-queried whenever ringtoneVersion is bumped after the picker returns.
    val contactRingtoneUri = remember(contact?.id, ringtoneVersion) {
        contact?.id?.let { ContactRingtoneUtils.getCustomRingtoneUri(context, it) }
    }
    val contactRingtoneLabel = remember(contactRingtoneUri) { ContactRingtoneUtils.ringtoneLabel(context, contactRingtoneUri) }
    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val hasPickedExtra = result.data?.hasExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI) == true
            @Suppress("DEPRECATION")
            val pickedUri = if (hasPickedExtra) result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI) else null
            val toStore: Uri? = when {
                !hasPickedExtra -> Uri.EMPTY // "Silent" chosen → explicitly silent
                pickedUri == null || pickedUri == defaultUri -> null // "Default" chosen → clear custom ringtone
                else -> pickedUri
            }
            contact?.let { c ->
                ContactRingtoneUtils.setCustomRingtoneUri(context, c.id, toStore)
                ringtoneVersion++
            }
        }
    }

    val gifImageLoader = rememberGifImageLoader()
    var showTopActionMenu by remember { mutableStateOf(false) }
    BackHandler(enabled = showTopActionMenu) { showTopActionMenu = false }
    var showMediaOptionsDialog by remember { mutableStateOf(false) }
    var showPfpOptionsDialog by remember { mutableStateOf(false) }
    var contactMediaPath by remember(contactSimKey, settingsVer) {
        mutableStateOf(ContactMediaManager.getContactMedia(context, contact?.id ?: contactSimKey, phoneNumber))
    }

    LaunchedEffect(contact?.id, contactSimKey, phoneNumber, settingsVer) {
        contactMediaPath = ContactMediaManager.getContactMedia(context, contact?.id ?: contactSimKey, phoneNumber)
    }

    var pendingCropImageUri by remember { mutableStateOf<Uri?>(null) }
    var showCropDialog by remember { mutableStateOf(false) }

    val pfpPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && contact != null) {
            pendingCropImageUri = uri
            showCropDialog = true
        }
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val key = contact?.id ?: contactSimKey
                val phones = contactPhoneNumbers.ifEmpty { listOfNotNull(phoneNumber) }
                val result = ContactMediaManager.saveContactMedia(context, key, phones, uri)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    result.fold(
                        onSuccess = { savedPath ->
                            contactMediaPath = savedPath
                            val isVid = ContactMediaManager.isVideo(savedPath)
                            val isGf = savedPath.lowercase().endsWith(".gif")
                            val label = if (isVid) "Video" else if (isGf) "GIF" else "Image"
                            android.widget.Toast.makeText(context, "$label background set successfully", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        onFailure = { error ->
                            android.widget.Toast.makeText(context, error.message ?: "Failed to set background", android.widget.Toast.LENGTH_LONG).show()
                        }
                    )
                }
            }
        }
    }

    fun openRingtonePicker() {
        val id = contact?.id ?: return
        val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val existingUri = when (contactRingtoneUri) {
            null -> defaultUri // nothing custom set yet → highlight "Default" instead of "Silent"
            Uri.EMPTY -> Uri.EMPTY // explicitly silent → highlight "Silent"
            else -> contactRingtoneUri
        }
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, defaultUri)
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
        }
        ringtonePickerLauncher.launch(intent)
    }

    fun launchSocialApp(app: String, number: String) {
        if (app == "truecaller") {
            val opened = openTruecaller(context, number)
            if (!opened) android.widget.Toast.makeText(context, "Truecaller isn't installed", android.widget.Toast.LENGTH_SHORT).show()
        } else {
            socialSelectedNumber = number
            showAppQuickActions = app
        }
    }

    fun chooseSocialApp(app: String) {
        if (socialNumbers.isEmpty()) return
        val default = contactDefaultNumber?.takeIf { it in socialNumbers }
        if (default != null) {
            launchSocialApp(app, default)
        } else if (socialNumbers.size > 1) {
            pendingSocialApp = app
        } else {
            launchSocialApp(app, socialNumbers.first())
        }
    }

    fun launchTextApp(action: String, number: String) {
        when (action) {
            "sms" -> {
                if (number.isNotBlank() && number != "Unknown") {
                    if (com.modiprincekr.thedialer.controller.util.DefaultSmsManager.isDefaultSms(context)) {
                        navigator.navigate(
                            SmsChatScreenDestination(
                                threadId = -1L,
                                address = number,
                                contactName = contact?.name,
                                photoUri = contact?.photoUri
                            )
                        )
                    } else {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("sms:$number")))
                        } catch (_: Exception) {}
                    }
                }
            }
            "whatsapp" -> {
                val opened = openWhatsAppChat(context, number)
                if (!opened) android.widget.Toast.makeText(context, "WhatsApp isn't installed", android.widget.Toast.LENGTH_SHORT).show()
            }
            "whatsapp_business" -> {
                val opened = openWhatsAppBusinessChat(context, number)
                if (!opened) android.widget.Toast.makeText(context, "WhatsApp Business isn't installed", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun chooseTextApp(action: String) {
        val numbers = socialNumbers
        if (numbers.isEmpty()) return
        val default = contactDefaultNumber?.takeIf { it in numbers }
        if (default != null) {
            launchTextApp(action, default)
        } else if (numbers.size > 1) {
            pendingTextAction = action
        } else {
            launchTextApp(action, numbers.first())
        }
    }

    // Most recent SIM slot used on a call with this contact, for the "last used SIM for this
    // contact" option — derived straight from this contact's call log history.
    val recentSimSlotForContact = remember(contactLogs) {
        contactLogs.maxByOrNull { it.date }?.simSlot?.takeIf { it >= 0 }
    }

    val initiateCall = { number: String ->
        placeCallWithContactSimPreference(
            context, number, contactSimChoice, simPref, recentSimSlotForContact
        ) {
            pendingNumber = number; showSimPicker = true
        }
    }

    val callWithSimSlot: (Int) -> Unit = { slot ->
        val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        val accounts = try { tm?.callCapablePhoneAccounts } catch (_: Throwable) { null } ?: emptyList()
        val targetAccount = if (accounts.size > slot) accounts[slot] else accounts.firstOrNull()

        val targetNumber = when {
            contactDefaultNumber != null -> contactDefaultNumber
            contact != null && contactPhoneNumbers.size == 1 -> contactPhoneNumbers.first()
            contact != null && contactPhoneNumbers.size > 1 -> null
            displayPhone != "Unknown" -> displayPhone
            else -> null
        }
        if (targetNumber != null) {
            makeCall(context, targetNumber, targetAccount)
        } else if (contact != null && contactPhoneNumbers.size > 1) {
            pendingSimSlotToCall = slot
        }
    }

    if (pendingSimSlotToCall != null && contact != null) {
        NumberPickerDialog(
            numbers = contactPhoneNumbers,
            onDismissRequest = { pendingSimSlotToCall = null },
            onNumberSelected = { num ->
                val slot = pendingSimSlotToCall!!
                pendingSimSlotToCall = null
                val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                val accounts = try { tm?.callCapablePhoneAccounts } catch (_: Throwable) { null } ?: emptyList()
                val targetAccount = if (accounts.size > slot) accounts[slot] else accounts.firstOrNull()
                makeCall(context, num, targetAccount)
            }
        )
    }

    if (showNumberPicker && contact != null) {
        NumberPickerDialog(numbers = contactPhoneNumbers, onDismissRequest = { showNumberPicker = false }, onNumberSelected = { showNumberPicker = false; initiateCall(it) })
    }
    if (showSimPicker && pendingNumber != null) {
        SimPickerDialog(onDismissRequest = { showSimPicker = false }, onSimSelected = { handle -> makeCall(context, pendingNumber!!, handle); showSimPicker = false })
    }
    if (showChooseSimDialog) {
        ChooseSimDialog(
            currentChoice = contactSimChoice,
            onSelect = { choice ->
                prefs.setContactSimChoice(contactSimKey, choice)
                showChooseSimDialog = false
            },
            onDismiss = { showChooseSimDialog = false }
        )
    }
    if (showChooseDefaultNumberDialog && contact != null) {
        ChooseDefaultNumberDialog(
            numbers = contactPhoneNumbers,
            currentChoice = contactDefaultNumber,
            onSelect = { number ->
                prefs.setContactDefaultNumber(contactSimKey, number)
                showChooseDefaultNumberDialog = false
            },
            onDismiss = { showChooseDefaultNumberDialog = false }
        )
    }
    if (pendingSocialApp != null) {
        val app = pendingSocialApp!!
        NumberPickerDialog(
            numbers = socialNumbers,
            onDismissRequest = { pendingSocialApp = null },
            onNumberSelected = { number ->
                pendingSocialApp = null
                launchSocialApp(app, number)
            }
        )
    }
    if (pendingTextAction != null) {
        val action = pendingTextAction!!
        NumberPickerDialog(
            numbers = socialNumbers,
            onDismissRequest = { pendingTextAction = null },
            onNumberSelected = { number ->
                pendingTextAction = null
                launchTextApp(action, number)
            }
        )
    }
    if (showAppQuickActions != null && socialSelectedNumber != null) {
        val app = showAppQuickActions!!
        val socialPhone = socialSelectedNumber!!
        val appLabel = when (app) {
            "whatsapp" -> "WhatsApp"
            "whatsapp_business" -> "WhatsApp Business"
            "telegram" -> telegramLabel
            else -> "Google Meet"
        }
        AppQuickActionsDialog(
            appName = appLabel,
            contactId = contact?.id,
            phoneNumber = socialPhone,
            onChat = if (app == "googlemeet") null else {
                {
                    showAppQuickActions = null
                    val opened = when (app) {
                        "whatsapp" -> openWhatsAppChat(context, socialPhone)
                        "whatsapp_business" -> openWhatsAppBusinessChat(context, socialPhone)
                        else -> openTelegramChat(context, socialPhone)
                    }
                    if (!opened) android.widget.Toast.makeText(context, "$appLabel isn't installed", android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            onVoiceCall = {
                showAppQuickActions = null
                val started = when (app) {
                    "whatsapp" -> startWhatsAppVoiceCall(context, socialPhone)
                    "whatsapp_business" -> startWhatsAppBusinessVoiceCall(context, socialPhone)
                    "telegram" -> startTelegramVoiceCall(context, socialPhone)
                    else -> startGoogleMeetVoiceCall(context, socialPhone)
                }
                if (!started) android.widget.Toast.makeText(context, "$appLabel isn't installed", android.widget.Toast.LENGTH_SHORT).show()
            },
            onVideoCall = {
                showAppQuickActions = null
                val started = when (app) {
                    "whatsapp" -> startWhatsAppVideoCall(context, socialPhone)
                    "whatsapp_business" -> startWhatsAppBusinessVideoCall(context, socialPhone)
                    "telegram" -> startTelegramVideoCall(context, socialPhone)
                    else -> startGoogleMeetVideoCall(context, socialPhone)
                }
                if (!started) android.widget.Toast.makeText(context, "$appLabel isn't installed", android.widget.Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showAppQuickActions = null }
        )
    }
    val shortcutNumbers = remember(contactPhoneNumbers, phoneNumber) {
        contactPhoneNumbers.takeIf { it.isNotEmpty() }
            ?: listOfNotNull(phoneNumber?.takeIf { it.isNotBlank() && it != "Unknown" })
    }
    if (showShortcutNumberPicker) {
        NumberPickerDialog(
            numbers = shortcutNumbers,
            onDismissRequest = { showShortcutNumberPicker = false },
            onNumberSelected = { number ->
                showShortcutNumberPicker = false
                pendingShortcutNumber = number
                showShortcutActionPicker = true
            }
        )
    }
    if (showShortcutActionPicker && pendingShortcutNumber != null) {
        val shortcutNumber = pendingShortcutNumber!!
        val shortcutKeyId = contact?.id ?: shortcutNumber
        ShortcutActionDialog(
            onOpenContactInfo = {
                showShortcutActionPicker = false
                if (contact != null) {
                    com.modiprincekr.thedialer.controller.util.ContactShortcutUtils.pinOpenContactShortcut(
                        context, contact.id, displayName, contact.photoUri
                    )
                } else {
                    android.widget.Toast.makeText(context, "Save this number as a contact first", android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            onCallDirectly = {
                showShortcutActionPicker = false
                com.modiprincekr.thedialer.controller.util.ContactShortcutUtils.pinCallShortcut(
                    context, shortcutKeyId, displayName, shortcutNumber, contact?.photoUri
                )
            },
            onDismiss = { showShortcutActionPicker = false }
        )
    }
    if (showDescriptionEditor && contact != null) {
        DescriptionEditorDialog(
            contactName = displayName,
            initialDescription = editingInitialDescription,
            accounts = contactAccounts,
            initialSelectedAccount = editingTargetAccount,
            onSave = { newNote, targetAccount, updateAll ->
                showDescriptionEditor = false
                contactsViewModel.updateContactNote(
                    contactId = contact.id,
                    note = newNote.ifBlank { null },
                    targetRawContactId = targetAccount?.rawContactId,
                    updateAllAccounts = updateAll,
                    oldNote = editingInitialDescription.ifBlank { null }
                )
                accountsRefreshTrigger++
            },
            onDelete = { targetAccount, updateAll ->
                showDescriptionEditor = false
                contactsViewModel.updateContactNote(
                    contactId = contact.id,
                    note = null,
                    targetRawContactId = targetAccount?.rawContactId,
                    updateAllAccounts = updateAll,
                    oldNote = editingInitialDescription.ifBlank { null }
                )
                accountsRefreshTrigger++
            },
            onDismiss = { showDescriptionEditor = false }
        )
    }
    if (showVisibilityDialog) {
        Dialog(onDismissRequest = { showVisibilityDialog = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        "Visibility",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                    )

                    val distinctVisibilityAccounts = remember(contactAccounts) {
                        contactAccounts.distinctBy { (it.accountType ?: "") to (it.accountName ?: "") }
                    }

                    if (distinctVisibilityAccounts.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedVisibilityAccount = null
                                    showVisibilityDialog = false
                                }
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "All locations (${distinctVisibilityAccounts.size})",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Show across all accounts by default (Recommended)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selectedVisibilityAccount == null) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }

                    distinctVisibilityAccounts.forEach { acc ->
                        val isSelected = selectedVisibilityAccount?.let {
                            it.rawContactId == acc.rawContactId ||
                            ((it.accountType ?: "") == (acc.accountType ?: "") && (it.accountName ?: "") == (acc.accountName ?: ""))
                        } == true
                        val icon: androidx.compose.ui.graphics.vector.ImageVector = when {
                            acc.isSim -> Icons.Default.SimCard
                            acc.accountType?.contains("google", ignoreCase = true) == true -> Icons.Default.AccountCircle
                            acc.accountType != null -> Icons.Default.Sync
                            else -> Icons.Default.PhoneAndroid
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedVisibilityAccount = acc
                                    showVisibilityDialog = false
                                }
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(acc.displayName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                if (!acc.accountName.isNullOrBlank()) {
                                    Text(
                                        acc.accountName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
    if (showNoteEditor) {
        NoteEditorDialog(contactName = displayName, phoneNumber = displayPhone, onDismiss = { showNoteEditor = false })
    }
    if (showMoveDialog && contact != null) {
        val moveTargets = remember { contactsViewModel.getSaveTargets() }
        MoveContactDialog(
            contactName = displayName,
            targets = moveTargets,
            onSelect = { target ->
                showMoveDialog = false
                contactsViewModel.moveContact(contact, target) { success ->
                    android.widget.Toast.makeText(
                        context,
                        if (success) "Moved to ${target.label}" else "Couldn't move contact",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDismiss = { showMoveDialog = false }
        )
    }
    if (showDeleteConfirm && contact != null) {
        DeleteContactDialog(
            contactName = displayName,
            contactId = contact.id,
            contactsViewModel = contactsViewModel,
            onDeleted = {
                showDeleteConfirm = false
                navigator.navigateUp()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
    if (showBlockConfirm) {
        com.modiprincekr.thedialer.view.theme.ProvideScaledDensity {
            AlertDialog(
                onDismissRequest = { showBlockConfirm = false },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                icon = {
                    Surface(
                        shape = CircleShape,
                        color = if (isContactBlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Block,
                                contentDescription = null,
                                tint = if (isContactBlocked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = if (isContactBlocked) "Unblock $displayName?" else "Block $displayName?",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Text(
                        text = if (isContactBlocked) "You will start receiving incoming calls and messages from this contact again."
                        else "You will no longer receive incoming calls or messages from this contact. Calls from blocked numbers will be declined automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showBlockConfirm = false
                            val numbersToToggle = if (contact != null) contact.phoneNumbers else listOfNotNull(phoneNumber).filter { it != "Unknown" }
                            numbersToToggle.forEach { num ->
                                if (isContactBlocked) {
                                    BlockedNumbersManager.unblock(context, prefs, num)
                                } else {
                                    BlockedNumbersManager.block(context, prefs, num)
                                }
                            }
                        },
                        shape = RoundedCornerShape(100),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isContactBlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            contentColor = if (isContactBlocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(if (isContactBlocked) "Unblock" else "Block", fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    FilledTonalButton(
                        onClick = { showBlockConfirm = false },
                        shape = RoundedCornerShape(100),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }
    }

    if (showBackgroundPfpChoiceDialog) {
        com.modiprincekr.thedialer.view.theme.ProvideScaledDensity {
            AlertDialog(
                onDismissRequest = { showBackgroundPfpChoiceDialog = false },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                icon = {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Wallpaper,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                },
                title = {
                    Text(
                        "Background & PFP",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Choose which call screen to customize for this contact:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            onClick = {
                                showBackgroundPfpChoiceDialog = false
                                if (contact == null) {
                                    android.widget.Toast.makeText(context, "Save this number as a contact first", android.widget.Toast.LENGTH_SHORT).show()
                                } else if (contact.photoUri != null) {
                                    showPfpOptionsDialog = true
                                } else {
                                    pfpPickerLauncher.launch(
                                        androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.AccountCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Contact Profile Picture (PFP)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("Add, change, or remove contact photo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Surface(
                            onClick = {
                                showBackgroundPfpChoiceDialog = false
                                navigator.navigate(
                                    CustomBackgroundPickerScreenDestination(
                                        isIncoming = true,
                                        contactKey = contactSimKey,
                                        contactDisplayName = contact?.name ?: displayName
                                    )
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.AutoMirrored.Filled.CallReceived, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Incoming Call", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("Background & Contact PFP", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Surface(
                            onClick = {
                                showBackgroundPfpChoiceDialog = false
                                navigator.navigate(
                                    CustomBackgroundPickerScreenDestination(
                                        isIncoming = false,
                                        contactKey = contactSimKey,
                                        contactDisplayName = contact?.name ?: displayName
                                    )
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.PhoneInTalk, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Ongoing Call", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("Background & Contact PFP", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            onClick = {
                                showBackgroundPfpChoiceDialog = false
                                if (contactMediaPath != null) {
                                    showMediaOptionsDialog = true
                                } else {
                                    mediaPickerLauncher.launch(arrayOf("image/*", "video/*"))
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Animation, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Contact Background Media", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        if (contactMediaPath != null) "Custom media active • Tap to manage" else "Image, GIF, or looping video for header (max 30s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    FilledTonalButton(
                        onClick = { showBackgroundPfpChoiceDialog = false },
                        shape = RoundedCornerShape(100)
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }
    }

    if (showPfpOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showPfpOptionsDialog = false },
            title = { Text("Contact Profile Picture (PFP)") },
            text = { Text("Add, change, or remove contact photo for this contact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPfpOptionsDialog = false
                        pfpPickerLauncher.launch(
                            androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Text("Change Photo")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showPfpOptionsDialog = false
                            if (contact != null) {
                                contactsViewModel.saveContact(
                                    contact = contact.copy(photoUri = null),
                                    originalContact = contact
                                )
                                android.widget.Toast.makeText(context, "Profile photo removed", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Text("Remove Photo", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { showPfpOptionsDialog = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    if (showCropDialog && pendingCropImageUri != null && contact != null) {
        PfpCropDialog(
            imageUri = pendingCropImageUri!!,
            contactId = contact.id,
            initialShapeKey = pfpShapeSetting,
            onDismiss = {
                showCropDialog = false
                pendingCropImageUri = null
            },
            onCropSaved = { savedUri, _, _ ->
                showCropDialog = false
                pendingCropImageUri = null
                scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        contactsViewModel.saveContact(
                            contact = contact.copy(photoUri = savedUri.toString()),
                            originalContact = contact
                        )
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            android.widget.Toast.makeText(context, "Contact photo updated", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            android.widget.Toast.makeText(context, e.message ?: "Failed to update photo", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        )
    }

    if (showMediaOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showMediaOptionsDialog = false },
            title = { Text("Contact Background Media") },
            text = { Text("Manage the background image, looping GIF, or video (up to 30s) for this contact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showMediaOptionsDialog = false
                        mediaPickerLauncher.launch(arrayOf("image/*", "video/*"))
                    }
                ) {
                    Text("Change Media")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showMediaOptionsDialog = false
                            val key = contact?.id ?: contactSimKey
                            val phones = contactPhoneNumbers.ifEmpty { listOfNotNull(phoneNumber) }
                            ContactMediaManager.removeContactMedia(context, key, phones)
                            contactMediaPath = null
                            android.widget.Toast.makeText(context, "Background media removed", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { showMediaOptionsDialog = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    com.modiprincekr.thedialer.view.theme.ExpandingScreenContainer(onClose = { navigator.navigateUp() }) { closeWithAnimation ->
        val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
        val isDefaultCompactLook = LocalAppLook.current == AppLook.THE_DIALER
        val isEyeOsLiquidGlass = isEyeOsGlass && LocalEyeOsLiquidGlass.current
        val isEyeOsDark = eyeOsIsDark()
        val hasContactBackdrop = hasCustomPageBg || hasCustomHeader || !contactMediaPath.isNullOrBlank()
        val isHeaderWallpaperOnly = hasCustomHeader && headerBgType == "wallpaper" && !hasCustomPageBg
        val eyeOsCanvas = EyeOsColors.canvasColor(isEyeOsDark)
        val density = LocalDensity.current
        val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val bannerExpandAnim = remember(contactId, phoneNumber) { Animatable(0f) }
        var isBannerPhotoExpanded by remember(contactId, phoneNumber) { mutableStateOf(false) }
        var bannerExpandJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
        var bannerDragActive by remember { mutableStateOf(false) }

        val tapMergeAnim = remember(contactId, phoneNumber) { Animatable(0f) }
        var isTapMerged by remember(contactId, phoneNumber) { mutableStateOf(false) }
        var tapMergeJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

        fun triggerTapMerge(merge: Boolean) {
            if (isTapMerged == merge) return
            isTapMerged = merge
            tapMergeJob?.cancel()
            tapMergeJob = scope.launch {
                tapMergeAnim.animateTo(
                    targetValue = if (merge) 1f else 0f,
                    animationSpec = tween(
                        durationMillis = 540,
                        easing = FastOutSlowInEasing
                    )
                )
            }
        }

        val expandRangePx = remember(density) { with(density) { 160.dp.toPx() } }
        val collapseRangePx = remember(density) { with(density) { 156.dp.toPx() } }
        val heroRestingSpacerHeightDp = statusBarTopDp + 212.dp

        fun settleBannerExpand(flingVelocityY: Float = 0f) {
            bannerDragActive = false
            val shouldLatch = when {
                flingVelocityY < -250f -> false
                flingVelocityY > 350f -> true
                isBannerPhotoExpanded -> bannerExpandAnim.value > 0.72f
                else -> bannerExpandAnim.value >= 0.32f
            }
            isBannerPhotoExpanded = shouldLatch
            val target = if (shouldLatch) 1f else 0f
            if (abs(bannerExpandAnim.value - target) < 0.002f) {
                scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                    bannerExpandAnim.snapTo(target)
                }
                return
            }
            bannerExpandJob?.cancel()
            bannerExpandJob = scope.launch {
                bannerExpandAnim.animateTo(
                    targetValue = target,
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }

        val rawScrollPx by remember(collapseRangePx) {
            derivedStateOf {
                if (listState.firstVisibleItemIndex == 0) {
                    listState.firstVisibleItemScrollOffset.toFloat()
                } else {
                    collapseRangePx + 1000f
                }
            }
        }

        val expandProgress = bannerExpandAnim.value.coerceIn(0f, 1f)
        val easeExpand = FastOutSlowInEasing.transform(expandProgress)
        val overscrollPx = expandProgress * expandRangePx
        val collapseProgress = if (expandProgress > 0.002f) 0f else (rawScrollPx / collapseRangePx).coerceIn(0f, 1f)
        val scrollMergeProgress = if (expandProgress > 0.002f) 0f else ((collapseProgress - 0.40f) / 0.60f).coerceIn(0f, 1f)
        val mergeProgress = maxOf(scrollMergeProgress, tapMergeAnim.value).coerceIn(0f, 1f)

        var prevScrollMerge by remember(contactId, phoneNumber) { mutableStateOf(0f) }
        LaunchedEffect(scrollMergeProgress) {
            if (scrollMergeProgress < prevScrollMerge && scrollMergeProgress <= 0.05f && isTapMerged) {
                triggerTapMerge(false)
            }
            prevScrollMerge = scrollMergeProgress
        }

        val currentTapMerged by rememberUpdatedState(isTapMerged)
        val currentBannerExpanded by rememberUpdatedState(isBannerPhotoExpanded)
        val heroNestedScrollConnection = remember(listState, bannerExpandAnim, tapMergeAnim, expandRangePx, collapseRangePx) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (source == NestedScrollSource.UserInput && available.y < 0f && (bannerExpandAnim.value > 0f || currentBannerExpanded)) {
                        bannerExpandJob?.cancel()
                        bannerExpandJob = null
                        val currentPx = bannerExpandAnim.value * expandRangePx
                        val consumeY = available.y.coerceAtLeast(-currentPx)
                        val target = ((currentPx + consumeY) / expandRangePx).coerceIn(0f, 1f)
                        scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                            bannerExpandAnim.snapTo(target)
                        }
                        bannerDragActive = target > 0.002f
                        if (target <= 0.002f) {
                            isBannerPhotoExpanded = false
                        }
                        return Offset(0f, consumeY)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (source == NestedScrollSource.UserInput &&
                        available.y > 0f &&
                        listState.firstVisibleItemIndex == 0 &&
                        listState.firstVisibleItemScrollOffset == 0
                    ) {
                        if (currentTapMerged || tapMergeAnim.value > 0.10f) {
                            triggerTapMerge(false)
                            return Offset(0f, available.y)
                        }
                        bannerExpandJob?.cancel()
                        bannerExpandJob = null
                        val next = (bannerExpandAnim.value + available.y / expandRangePx).coerceIn(0f, 1f)
                        scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                            bannerExpandAnim.snapTo(next)
                        }
                        bannerDragActive = true
                        if (next >= 0.999f) {
                            isBannerPhotoExpanded = true
                        }
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (bannerDragActive || (bannerExpandAnim.value > 0.002f && bannerExpandAnim.value < 0.998f)) {
                        settleBannerExpand(available.y)
                        return available
                    }
                    if (currentBannerExpanded && available.y < -250f) {
                        settleBannerExpand(available.y)
                        return available
                    }
                    return Velocity.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (bannerDragActive || (bannerExpandAnim.value > 0.002f && bannerExpandAnim.value < 0.998f)) {
                        settleBannerExpand(available.y)
                    }
                    return Velocity.Zero
                }
            }
        }

        LaunchedEffect(listState.isScrollInProgress) {
            if (!listState.isScrollInProgress && bannerDragActive) {
                settleBannerExpand(0f)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(heroNestedScrollConnection)
                .then(
                    if (isEyeOsGlass) Modifier.eyeOsScreenCanvas(hasCustomBackground = hasCustomPageBg || isHeaderWallpaperOnly)
                    else Modifier.background(if (hasCustomPageBg || isHeaderWallpaperOnly) Color.Transparent else MaterialTheme.colorScheme.surface)
                )
        ) {
            val screenWidthDp = maxWidth
            val expandedHeroHeightDp = maxOf(340.dp, statusBarTopDp + 284.dp)
            val heroExpandedSpacerHeightDp = expandedHeroHeightDp + 16.dp
            val heroSpacerHeightDp = androidx.compose.ui.unit.lerp(heroRestingSpacerHeightDp, heroExpandedSpacerHeightDp, easeExpand)
            val surfaceBgColor = if (isEyeOsGlass) eyeOsCanvas else MaterialTheme.colorScheme.surface
            val contactHeroBackdrop = rememberLayerBackdrop()
            val contactTopBarGlass = rememberMasterGlass3dState(backdrop = contactHeroBackdrop)
            val useContactHeroBackdrop = contactTopBarGlass.isFeatureToggledOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

            val avatarGlowColor = remember(displayName, contactAvatarConfig) {
                when {
                    contactAvatarConfig.colorfulAvatars -> com.modiprincekr.thedialer.view.components.avatarColors[kotlin.math.abs(displayName.hashCode()) % com.modiprincekr.thedialer.view.components.avatarColors.size]
                    contactAvatarConfig.solidIcons -> contactAvatarConfig.solidBgColor
                    else -> com.modiprincekr.thedialer.view.components.avatarColors[kotlin.math.abs(displayName.hashCode()) % com.modiprincekr.thedialer.view.components.avatarColors.size]
                }
            }
            val contactNameColor = if (hasCustomBg) {
                if (isCustomBgBright) Color(0xFF1C1B1F) else Color.White
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            val headerNumber = (contactDefaultNumber ?: contactPhoneNumbers.firstOrNull() ?: displayPhone)
                .takeIf { it != "Unknown" && it.isNotBlank() }
            val heroSubtitle = if (headerNumber != null && headerNumber != displayName) {
                val phoneEntry = contact?.phones?.firstOrNull { it.number == headerNumber || numbersLikelyMatch(it.number, headerNumber) }
                val typeLabel = if (phoneEntry != null) getPhoneTypeLabel(phoneEntry.type, phoneEntry.label).lowercase() else "mobile"
                "$typeLabel • $headerNumber"
            } else null

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (useContactHeroBackdrop) Modifier.layerBackdrop(contactHeroBackdrop) else Modifier)
            ) {
            if (isHeaderWallpaperOnly) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = expandedHeroHeightDp)
                        .background(surfaceBgColor)
                )
            }
            if (hasCustomPageBg) {
                if (infoBgType == "wallpaper") {
                    if (infoBgDim > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = infoBgDim))
                        )
                    }
                } else if (infoBgFile != null && infoBgFile.exists()) {
                    DialpadBackgroundLayer(
                        bgType = infoBgType,
                        bgFile = infoBgFile,
                        bgZoom = infoBgZoom,
                        bgPanX = infoBgPanX,
                        bgPanY = infoBgPanY,
                        bgDim = infoBgDim,
                        bgBlur = infoBgBlur,
                        bgVideoSpeed = infoBgVideoSpeed,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Background image layer sits behind the whole column so it shows through
            // the transparent header instead of a solid banner (when custom page bg is off).
            if (!hasCustomPageBg) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(expandedHeroHeightDp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            translationY = if (overscrollPx > 1f) 0f else (-rawScrollPx * 0.45f)
                            val stretchY = 1f + easeExpand * 0.18f
                            scaleY = stretchY
                            alpha = if (overscrollPx > 1f) (1f - easeExpand * 0.30f) else (1f - collapseProgress * 0.85f).coerceIn(0f, 1f)
                        }
                ) {
                    if (!contactMediaPath.isNullOrBlank()) {
                        ContactMediaBackground(
                            mediaPath = contactMediaPath,
                            contentDescription = "Contact media background",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (hasCustomHeader) {
                        if (headerBgType == "wallpaper") {
                            if (headerBgDim > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = headerBgDim))
                                )
                            }
                        } else if (headerBgFile != null && headerBgFile.exists()) {
                            DialpadBackgroundLayer(
                                bgType = headerBgType,
                                bgFile = headerBgFile,
                                bgZoom = headerBgZoom,
                                bgPanX = headerBgPanX,
                                bgPanY = headerBgPanY,
                                bgDim = headerBgDim,
                                bgBlur = headerBgBlur,
                                bgVideoSpeed = headerBgVideoSpeed,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        AsyncImage(
                            model = contact?.photoUri,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().blur(50.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    surfaceBgColor
                                )
                            )
                        )
                    )
                }
            }

            val cardBg = if (hasCustomPageBg) (if (isDark) Color.Black.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.70f)) else null

            CompositionLocalProvider(LocalCompactDetailsDensity provides isDefaultCompactLook) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isDefaultCompactLook) 8.dp else 12.dp)
            ) {
                item(key = "telegram_hero_spacer") {
                    val pfpHitInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(heroSpacerHeightDp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = statusBarTopDp + 24.dp)
                                .size(108.dp)
                                .combinedClickable(
                                    enabled = expandProgress < 0.08f && collapseProgress < 0.40f,
                                    interactionSource = pfpHitInteraction,
                                    indication = null,
                                    onClick = {
                                        showPfpPreview = true
                                    },
                                    onLongClick = {
                                        showPfpPreview = true
                                    }
                                )
                        )
                    }
                }

            contactInfoOrder.forEach { elementKey ->
                when (elementKey) {
                    "quick_actions" -> {
                        if (showQuickActions) {
                            item {
                                val triggerCallAction: () -> Unit = {
                                    if (contact != null && contactPhoneNumbers.size > 1) {
                                        if (contactDefaultNumber != null) initiateCall(contactDefaultNumber)
                                        else showNumberPicker = true
                                    }
                                    else if (contact != null && contactPhoneNumbers.isNotEmpty()) initiateCall(contactPhoneNumbers.first())
                                    else if (displayPhone != "Unknown") initiateCall(displayPhone)
                                }
                                val renderCallLongPressMenu: @Composable () -> Unit = {
                                    RivoDropdownMenu(
                                        expanded = showCallLongPressMenu,
                                        onDismissRequest = { showCallLongPressMenu = false }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                onClick = {
                                                    showCallLongPressMenu = false
                                                    callWithSimSlot(0)
                                                },
                                                modifier = Modifier.weight(1f).height(48.dp),
                                                shape = RoundedCornerShape(16.dp),
                                                color = sim1Color,
                                                contentColor = Color.White
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxSize(),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.SimCard, contentDescription = "SIM 1", modifier = Modifier.size(20.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("SIM 1", fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                            if (hasTwoSims) {
                                                Surface(
                                                    onClick = {
                                                        showCallLongPressMenu = false
                                                        callWithSimSlot(1)
                                                    },
                                                    modifier = Modifier.weight(1f).height(48.dp),
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = sim2Color,
                                                    contentColor = Color.White
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxSize(),
                                                        horizontalArrangement = Arrangement.Center,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(Icons.Default.SimCard, contentDescription = "SIM 2", modifier = Modifier.size(20.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("SIM 2", fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                        }
                                        if (whatsAppInstalled) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                            RivoDropdownMenuItem(
                                                text = "Call via WhatsApp",
                                                iconBitmap = whatsAppIcon,
                                                onClick = {
                                                    showCallLongPressMenu = false
                                                    chooseSocialApp("whatsapp")
                                                }
                                            )
                                        }
                                        if (whatsAppBusinessInstalled) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                            RivoDropdownMenuItem(
                                                text = "Call via WhatsApp Business",
                                                iconBitmap = whatsAppBusinessIcon,
                                                onClick = {
                                                    showCallLongPressMenu = false
                                                    chooseSocialApp("whatsapp_business")
                                                }
                                            )
                                        }
                                        if (meetInstalled) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                            RivoDropdownMenuItem(
                                                text = "Call via Google Meet",
                                                iconBitmap = meetIcon,
                                                onClick = {
                                                    showCallLongPressMenu = false
                                                    chooseSocialApp("googlemeet")
                                                }
                                            )
                                        }
                                    }
                                }
                                val renderTextLongPressMenu: @Composable () -> Unit = {
                                    RivoDropdownMenu(
                                        expanded = showTextLongPressMenu,
                                        onDismissRequest = { showTextLongPressMenu = false }
                                    ) {
                                        RivoDropdownMenuItem(
                                            text = "SMS",
                                            icon = Icons.AutoMirrored.Filled.Message,
                                            onClick = {
                                                showTextLongPressMenu = false
                                                chooseTextApp("sms")
                                            }
                                        )
                                        if (whatsAppInstalled) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                            RivoDropdownMenuItem(
                                                text = "Chat on WhatsApp",
                                                iconBitmap = whatsAppIcon,
                                                onClick = {
                                                    showTextLongPressMenu = false
                                                    chooseTextApp("whatsapp")
                                                }
                                            )
                                        }
                                        if (whatsAppBusinessInstalled) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                            RivoDropdownMenuItem(
                                                text = "Chat on WhatsApp Business",
                                                iconBitmap = whatsAppBusinessIcon,
                                                onClick = {
                                                    showTextLongPressMenu = false
                                                    chooseTextApp("whatsapp_business")
                                                }
                                            )
                                        }
                                    }
                                }
                                if (isEyeOsGlass) {
                                    val tileShape = RoundedCornerShape(14.dp)
                                    val targetPhone = (contactDefaultNumber ?: contactPhoneNumbers.firstOrNull() ?: displayPhone).takeIf { it != "Unknown" }
                                    val firstEmail = contact?.emails?.firstOrNull()
                                    val overWall = hasCustomPageBg || hasCustomBg
                                    val eyeOsAccent = EyeOsColors.accentBlue(isEyeOsDark)
                                    val tileSurfaceMod: Modifier = if (isEyeOsLiquidGlass) {
                                        Modifier.eyeOsGlassSurface(
                                            shape = tileShape,
                                            overWallpaper = overWall,
                                            elevated = true,
                                            borderWidth = 0.75.dp,
                                            useLiquidGlass = true
                                        )
                                    } else {
                                        Modifier
                                            .clip(tileShape)
                                            .background(
                                                if (overWall) EyeOsColors.cardColor(isEyeOsDark).copy(alpha = 0.88f)
                                                else EyeOsColors.cardColor(isEyeOsDark)
                                            )
                                    }

                                    @Composable
                                    fun EyeOsActionTile(
                                        icon: androidx.compose.ui.graphics.vector.ImageVector,
                                        label: String,
                                        enabled: Boolean = true,
                                        contentColor: Color = if (enabled) eyeOsAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        clickModifier: Modifier
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(64.dp)
                                                .alpha(if (enabled) 1f else 0.45f)
                                                .then(tileSurfaceMod)
                                                .then(clickModifier),
                                            shape = tileShape,
                                            color = Color.Transparent,
                                            contentColor = contentColor
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                                verticalArrangement = Arrangement.Center,
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Icon(icon, contentDescription = label, modifier = Modifier.size(21.dp))
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = label,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            EyeOsActionTile(
                                                icon = Icons.AutoMirrored.Filled.Message,
                                                label = "message",
                                                clickModifier = Modifier.combinedClickable(
                                                    onClick = { chooseTextApp("sms") },
                                                    onLongClick = { showTextLongPressMenu = true }
                                                )
                                            )
                                            renderTextLongPressMenu()
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            EyeOsActionTile(
                                                icon = Icons.Default.Call,
                                                label = "call",
                                                clickModifier = Modifier.combinedClickable(
                                                    onClick = triggerCallAction,
                                                    onLongClick = { showCallLongPressMenu = true }
                                                )
                                            )
                                            renderCallLongPressMenu()
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            val videoAvailable = !targetPhone.isNullOrBlank()
                                            EyeOsActionTile(
                                                icon = Icons.Default.Videocam,
                                                label = "video",
                                                enabled = videoAvailable,
                                                clickModifier = Modifier.clickable(enabled = videoAvailable) {
                                                    val num = targetPhone ?: return@clickable
                                                    if (whatsAppInstalled) {
                                                        com.modiprincekr.thedialer.controller.util.launchDirectWhatsAppVideoCall(context, num)
                                                    } else {
                                                        val videoIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:${Uri.encode(num)}")).apply {
                                                            putExtra(TelecomManager.EXTRA_START_CALL_WITH_VIDEO_STATE, android.telecom.VideoProfile.STATE_BIDIRECTIONAL)
                                                        }
                                                        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
                                                        runCatching {
                                                            if (hasPerm) context.startActivity(videoIntent)
                                                            else context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(num)}")))
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            val mailAvailable = !firstEmail.isNullOrBlank()
                                            EyeOsActionTile(
                                                icon = Icons.Default.Email,
                                                label = "mail",
                                                enabled = mailAvailable,
                                                clickModifier = Modifier.clickable {
                                                    if (!firstEmail.isNullOrBlank()) {
                                                        runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$firstEmail"))) }
                                                    } else {
                                                        android.widget.Toast.makeText(context, "No email saved for this contact", android.widget.Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            )
                                        }
                                    }
                                } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = if (isDefaultCompactLook) 4.dp else 8.dp,
                                            vertical = if (isDefaultCompactLook) 6.dp else 0.dp
                                        ),
                                    horizontalArrangement = Arrangement.spacedBy(if (isDefaultCompactLook) 10.dp else 12.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(if (isDefaultCompactLook) 44.dp else 64.dp)
                                                .clip(RoundedCornerShape(50))
                                                .combinedClickable(
                                                    onClick = triggerCallAction,
                                                    onLongClick = {
                                                        showCallLongPressMenu = true
                                                    }
                                                ),
                                            shape = RoundedCornerShape(50),
                                            color = if (isSaturatedActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = if (isSaturatedActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.Call,
                                                    contentDescription = "Call",
                                                    modifier = Modifier.size(if (isDefaultCompactLook) 20.dp else 26.dp)
                                                )
                                                Spacer(modifier = Modifier.width(if (isDefaultCompactLook) 8.dp else 10.dp))
                                                Text(
                                                    "Call",
                                                    style = if (isDefaultCompactLook) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }

                                        renderCallLongPressMenu()
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(if (isDefaultCompactLook) 44.dp else 64.dp)
                                                .clip(RoundedCornerShape(50))
                                                .combinedClickable(
                                                    onClick = {
                                                        chooseTextApp("sms")
                                                    },
                                                    onLongClick = {
                                                        showTextLongPressMenu = true
                                                    }
                                                ),
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.Message,
                                                    contentDescription = "Text",
                                                    modifier = Modifier.size(if (isDefaultCompactLook) 20.dp else 26.dp)
                                                )
                                                Spacer(modifier = Modifier.width(if (isDefaultCompactLook) 8.dp else 10.dp))
                                                Text(
                                                    "Text",
                                                    style = if (isDefaultCompactLook) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }

                                        renderTextLongPressMenu()
                                    }
                                }
                                }
                            }
                        }
                    }

                    // Contact Info
                    "contact_info" -> {
                        if (showContactInfo) {
                            item {
                                RivoExpressiveCard(title = "Contact Info", icon = Icons.Default.Info, containerColor = cardBg, frostedGlass = isEyeOsGlass, overWallpaper = hasContactBackdrop) {
                                    if (contact != null) {
                                        contactPhoneNumbers.forEachIndexed { index, number ->
                                            val isPrimary = contactDefaultNumber == number
                                            val phoneEntry = contact.phones.firstOrNull { it.number == number || numbersLikelyMatch(it.number, number) }
                                            val typeLabel = if (phoneEntry != null) getPhoneTypeLabel(phoneEntry.type, phoneEntry.label) else "Mobile"
                                            RivoListItem(
                                                headline = number,
                                                supporting = if (isPrimary) "$typeLabel • Primary" else typeLabel,
                                                leadingIcon = Icons.Default.Phone,
                                                compact = contactPhoneNumbers.size > 1,
                                                onClick = { initiateCall(number) },
                                                onLongClick = {
                                                    selectedNumberForMenu = number
                                                }
                                            )
                                            if (index < contactPhoneNumbers.size - 1 || contact.emails.isNotEmpty() || contact.addresses.isNotEmpty()) {
                                                HorizontalDivider(
                                                    Modifier.padding(horizontal = 16.dp),
                                                    color = if (isEyeOsGlass) EyeOsColors.dividerColor(isEyeOsDark) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                    thickness = if (isEyeOsGlass) 0.5.dp else 1.dp
                                                )
                                            }
                                        }
                                        contact.emails.forEachIndexed { index, email ->
                                            RivoListItem(
                                                headline = email,
                                                supporting = "Email",
                                                leadingIcon = Icons.Default.Email,
                                                onClick = {
                                                    context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
                                                },
                                                onLongClick = {
                                                    selectedEmailForMenu = email
                                                }
                                            )
                                            if (index < contact.emails.size - 1 || contact.addresses.isNotEmpty()) {
                                                HorizontalDivider(
                                                    Modifier.padding(horizontal = 16.dp),
                                                    color = if (isEyeOsGlass) EyeOsColors.dividerColor(isEyeOsDark) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                    thickness = if (isEyeOsGlass) 0.5.dp else 1.dp
                                                )
                                            }
                                        }
                                        contact.addresses.forEachIndexed { index, address ->
                                            RivoListItem(
                                                headline = address,
                                                supporting = "Address",
                                                leadingIcon = Icons.Default.LocationOn,
                                                onClick = {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$address")))
                                                },
                                                onLongClick = {
                                                    selectedAddressForMenu = address
                                                }
                                            )
                                            if (index < contact.addresses.size - 1) {
                                                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                            }
                                        }

                                        val birthdayEvents = contact.events.filter { it.type == ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY }
                                        if (birthdayEvents.isNotEmpty()) {
                                            if (contactPhoneNumbers.isNotEmpty() || contact.emails.isNotEmpty() || contact.addresses.isNotEmpty()) {
                                                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                            }
                                            birthdayEvents.forEachIndexed { bIndex, bEvent ->
                                                RivoListItem(
                                                    headline = bEvent.date,
                                                    supporting = bEvent.label ?: "Birthday",
                                                    leadingIcon = Icons.Outlined.Cake,
                                                    onClick = {}
                                                )
                                                if (bIndex < birthdayEvents.size - 1) {
                                                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                                }
                                            }
                                        }
                                    } else if (phoneNumber != null && phoneNumber != "Unknown") {
                                        RivoListItem(
                                            headline = phoneNumber,
                                            supporting = "Unknown Number",
                                            leadingIcon = Icons.Default.Phone,
                                            onClick = { initiateCall(phoneNumber) },
                                            onLongClick = {
                                                selectedNumberForMenu = phoneNumber
                                            }
                                        )
                                    }

                                    RivoDropdownMenu(
                                        expanded = selectedNumberForMenu != null,
                                        onDismissRequest = { selectedNumberForMenu = null }
                                    ) {
                                        val menuNum = selectedNumberForMenu ?: return@RivoDropdownMenu
                                        val isPrimaryNum = contactDefaultNumber == menuNum
                                        RivoDropdownMenuItem(
                                            text = "Send message",
                                            icon = Icons.AutoMirrored.Filled.Message,
                                            iconTint = Color(0xFF4CAF50),
                                            onClick = {
                                                selectedNumberForMenu = null
                                                if (com.modiprincekr.thedialer.controller.util.DefaultSmsManager.isDefaultSms(context)) {
                                                    navigator.navigate(
                                                        SmsChatScreenDestination(
                                                            threadId = -1L,
                                                            address = menuNum,
                                                            contactName = contact?.name,
                                                            photoUri = contact?.photoUri
                                                        )
                                                    )
                                                } else {
                                                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$menuNum")).apply {
                                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                                    }
                                                    try {
                                                        context.startActivity(intent)
                                                    } catch (_: Throwable) {}
                                                }
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Copy",
                                            icon = Icons.Default.ContentCopy,
                                            iconTint = Color(0xFF2196F3),
                                            onClick = {
                                                selectedNumberForMenu = null
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Phone number", menuNum))
                                                android.widget.Toast.makeText(context, "Number copied", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        if (contact != null) {
                                            RivoDropdownMenuItem(
                                                text = "Edit contact",
                                                icon = Icons.Default.Edit,
                                                iconTint = Color(0xFF9C27B0),
                                                onClick = {
                                                    selectedNumberForMenu = null
                                                    navigator.navigate(ContactEditScreenDestination(contactId = contact.id))
                                                }
                                            )
                                        } else {
                                            RivoDropdownMenuItem(
                                                text = "Add contact",
                                                icon = Icons.Default.PersonAdd,
                                                iconTint = Color(0xFF4CAF50),
                                                onClick = {
                                                    selectedNumberForMenu = null
                                                    showAddContactChoiceDialog = true
                                                }
                                            )
                                        }
                                        RivoDropdownMenuItem(
                                            text = "Edit number",
                                            icon = Icons.Default.Edit,
                                            iconTint = Color(0xFF9C27B0),
                                            onClick = {
                                                val numToEdit = menuNum
                                                selectedNumberForMenu = null
                                                editingNumberValue = numToEdit
                                                originalNumberValue = numToEdit
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Share",
                                            icon = Icons.Default.Share,
                                            iconTint = Color(0xFFFF9800),
                                            onClick = {
                                                selectedNumberForMenu = null
                                                val shareText = if (contact != null && displayName.isNotBlank() && displayName != "Unknown") {
                                                    "$displayName\n$menuNum"
                                                } else {
                                                    menuNum
                                                }
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share contact"))
                                            }
                                        )
                                        if (contact != null) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                            if (isPrimaryNum) {
                                                RivoDropdownMenuItem(
                                                    text = "Unset as primary",
                                                    icon = Icons.Outlined.StarOutline,
                                                    iconTint = Color(0xFFFF9800),
                                                    onClick = {
                                                        selectedNumberForMenu = null
                                                        prefs.setContactDefaultNumber(contactSimKey, null)
                                                        android.widget.Toast.makeText(context, "Unset as primary number", android.widget.Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            } else {
                                                RivoDropdownMenuItem(
                                                    text = "Set as primary",
                                                    icon = Icons.Default.Star,
                                                    iconTint = Color(0xFFFF9800),
                                                    onClick = {
                                                        selectedNumberForMenu = null
                                                        prefs.setContactDefaultNumber(contactSimKey, menuNum)
                                                        android.widget.Toast.makeText(context, "Set as primary number", android.widget.Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            }
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                            RivoDropdownMenuItem(
                                                text = "Delete number",
                                                icon = Icons.Default.Delete,
                                                isDestructive = true,
                                                onClick = {
                                                    selectedNumberForMenu = null
                                                    if (isPrimaryNum) {
                                                        prefs.setContactDefaultNumber(contactSimKey, null)
                                                    }
                                                    contactsViewModel.deletePhoneNumber(contact.id, menuNum) { success ->
                                                        if (success) {
                                                            android.widget.Toast.makeText(context, "Number deleted", android.widget.Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            android.widget.Toast.makeText(context, "Failed to delete number", android.widget.Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    RivoDropdownMenu(
                                        expanded = selectedEmailForMenu != null,
                                        onDismissRequest = { selectedEmailForMenu = null }
                                    ) {
                                        val menuEmail = selectedEmailForMenu ?: return@RivoDropdownMenu
                                        RivoDropdownMenuItem(
                                            text = "Send email",
                                            icon = Icons.Default.Email,
                                            iconTint = Color(0xFF4CAF50),
                                            onClick = {
                                                selectedEmailForMenu = null
                                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$menuEmail")).apply {
                                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                                }
                                                try {
                                                    context.startActivity(intent)
                                                } catch (_: Throwable) {}
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Copy",
                                            icon = Icons.Default.ContentCopy,
                                            iconTint = Color(0xFF2196F3),
                                            onClick = {
                                                selectedEmailForMenu = null
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Email", menuEmail))
                                                android.widget.Toast.makeText(context, "Email copied", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Edit contact",
                                            icon = Icons.Default.Edit,
                                            iconTint = Color(0xFF9C27B0),
                                            onClick = {
                                                selectedEmailForMenu = null
                                                if (contact != null) {
                                                    navigator.navigate(ContactEditScreenDestination(contactId = contact.id))
                                                }
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Edit email",
                                            icon = Icons.Default.Edit,
                                            iconTint = Color(0xFF9C27B0),
                                            onClick = {
                                                val emailToEdit = menuEmail
                                                selectedEmailForMenu = null
                                                editingEmailValue = emailToEdit
                                                originalEmailValue = emailToEdit
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Share",
                                            icon = Icons.Default.Share,
                                            iconTint = Color(0xFFFF9800),
                                            onClick = {
                                                selectedEmailForMenu = null
                                                val shareText = if (contact != null && displayName.isNotBlank() && displayName != "Unknown") {
                                                    "$displayName\n$menuEmail"
                                                } else {
                                                    menuEmail
                                                }
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share contact"))
                                            }
                                        )
                                    }

                                    RivoDropdownMenu(
                                        expanded = selectedAddressForMenu != null,
                                        onDismissRequest = { selectedAddressForMenu = null }
                                    ) {
                                        val menuAddress = selectedAddressForMenu ?: return@RivoDropdownMenu
                                        RivoDropdownMenuItem(
                                            text = "View on map",
                                            icon = Icons.Default.LocationOn,
                                            iconTint = Color(0xFF4CAF50),
                                            onClick = {
                                                selectedAddressForMenu = null
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$menuAddress")).apply {
                                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                                }
                                                try {
                                                    context.startActivity(intent)
                                                } catch (_: Throwable) {}
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Copy",
                                            icon = Icons.Default.ContentCopy,
                                            iconTint = Color(0xFF2196F3),
                                            onClick = {
                                                selectedAddressForMenu = null
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Address", menuAddress))
                                                android.widget.Toast.makeText(context, "Address copied", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Edit contact",
                                            icon = Icons.Default.Edit,
                                            iconTint = Color(0xFF9C27B0),
                                            onClick = {
                                                selectedAddressForMenu = null
                                                if (contact != null) {
                                                    navigator.navigate(ContactEditScreenDestination(contactId = contact.id))
                                                }
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Edit location",
                                            icon = Icons.Default.Edit,
                                            iconTint = Color(0xFF9C27B0),
                                            onClick = {
                                                val addressToEdit = menuAddress
                                                selectedAddressForMenu = null
                                                editingAddressValue = addressToEdit
                                                originalAddressValue = addressToEdit
                                            }
                                        )
                                        RivoDropdownMenuItem(
                                            text = "Share",
                                            icon = Icons.Default.Share,
                                            iconTint = Color(0xFFFF9800),
                                            onClick = {
                                                selectedAddressForMenu = null
                                                val shareText = if (contact != null && displayName.isNotBlank() && displayName != "Unknown") {
                                                    "$displayName\n$menuAddress"
                                                } else {
                                                    menuAddress
                                                }
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share contact"))
                                            }
                                        )
                                    }

                                    if (editingNumberValue != null) {
                                        var editedNumber by remember(editingNumberValue) { mutableStateOf(editingNumberValue ?: "") }
                                        AlertDialog(
                                            onDismissRequest = {
                                                editingNumberValue = null
                                                originalNumberValue = null
                                            },
                                            shape = RoundedCornerShape(28.dp),
                                            title = { Text("Edit number") },
                                            text = {
                                                OutlinedTextField(
                                                    value = editedNumber,
                                                    onValueChange = { editedNumber = it },
                                                    label = { Text("Phone number") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            },
                                            confirmButton = {
                                                TextButton(
                                                    onClick = {
                                                        val oldNum = originalNumberValue ?: ""
                                                        val newNum = editedNumber.trim()
                                                        editingNumberValue = null
                                                        originalNumberValue = null
                                                        if (newNum.isNotBlank() && newNum != oldNum) {
                                                            if (contact != null) {
                                                                val updatedPhones = if (contact.phones.isNotEmpty()) {
                                                                    contact.phones.map { phone ->
                                                                        if (phone.number == oldNum || numbersLikelyMatch(phone.number, oldNum)) {
                                                                            phone.copy(number = newNum)
                                                                        } else phone
                                                                    }
                                                                } else {
                                                                    listOf(ContactPhone(number = newNum))
                                                                }
                                                                val updatedPhoneNumbers = contact.phoneNumbers.map { num ->
                                                                    if (num == oldNum || numbersLikelyMatch(num, oldNum)) newNum else num
                                                                }.let { if (newNum !in it) it + newNum else it }
                                                                val updatedContact = contact.copy(
                                                                    phones = updatedPhones,
                                                                    phoneNumbers = updatedPhoneNumbers
                                                                )
                                                                contactsViewModel.saveContact(
                                                                    contact = updatedContact,
                                                                    originalContact = contact,
                                                                    updateAllAccounts = true
                                                                )
                                                                if (contactDefaultNumber == oldNum) {
                                                                    prefs.setContactDefaultNumber(contactSimKey, newNum)
                                                                }
                                                                android.widget.Toast.makeText(context, "Number updated", android.widget.Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                navigator.navigate(ContactEditScreenDestination(initialPhone = newNum))
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    Text("Save")
                                                }
                                            },
                                            dismissButton = {
                                                TextButton(
                                                    onClick = {
                                                        editingNumberValue = null
                                                        originalNumberValue = null
                                                    }
                                                ) {
                                                    Text("Cancel")
                                                }
                                            }
                                        )
                                    }

                                    if (editingEmailValue != null) {
                                        var editedEmail by remember(editingEmailValue) { mutableStateOf(editingEmailValue ?: "") }
                                        AlertDialog(
                                            onDismissRequest = {
                                                editingEmailValue = null
                                                originalEmailValue = null
                                            },
                                            shape = RoundedCornerShape(28.dp),
                                            title = { Text("Edit email") },
                                            text = {
                                                OutlinedTextField(
                                                    value = editedEmail,
                                                    onValueChange = { editedEmail = it },
                                                    label = { Text("Email") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            },
                                            confirmButton = {
                                                TextButton(
                                                    onClick = {
                                                        val oldEmail = originalEmailValue ?: ""
                                                        val newEmail = editedEmail.trim()
                                                        editingEmailValue = null
                                                        originalEmailValue = null
                                                        if (newEmail.isNotBlank() && newEmail != oldEmail) {
                                                            if (contact != null) {
                                                                val updatedEmails = contact.emails.map { email ->
                                                                    if (email == oldEmail) newEmail else email
                                                                }.let { if (newEmail !in it) it + newEmail else it }
                                                                val updatedContact = contact.copy(emails = updatedEmails)
                                                                contactsViewModel.saveContact(
                                                                    contact = updatedContact,
                                                                    originalContact = contact,
                                                                    updateAllAccounts = true
                                                                )
                                                                android.widget.Toast.makeText(context, "Email updated", android.widget.Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    Text("Save")
                                                }
                                            },
                                            dismissButton = {
                                                TextButton(
                                                    onClick = {
                                                        editingEmailValue = null
                                                        originalEmailValue = null
                                                    }
                                                ) {
                                                    Text("Cancel")
                                                }
                                            }
                                        )
                                    }

                                    if (editingAddressValue != null) {
                                        var editedAddress by remember(editingAddressValue) { mutableStateOf(editingAddressValue ?: "") }
                                        AlertDialog(
                                            onDismissRequest = {
                                                editingAddressValue = null
                                                originalAddressValue = null
                                            },
                                            shape = RoundedCornerShape(28.dp),
                                            title = { Text("Edit location") },
                                            text = {
                                                OutlinedTextField(
                                                    value = editedAddress,
                                                    onValueChange = { editedAddress = it },
                                                    label = { Text("Location") },
                                                    singleLine = false,
                                                    maxLines = 3,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            },
                                            confirmButton = {
                                                TextButton(
                                                    onClick = {
                                                        val oldAddress = originalAddressValue ?: ""
                                                        val newAddress = editedAddress.trim()
                                                        editingAddressValue = null
                                                        originalAddressValue = null
                                                        if (newAddress.isNotBlank() && newAddress != oldAddress) {
                                                            if (contact != null) {
                                                                val updatedAddresses = contact.addresses.map { addr ->
                                                                    if (addr == oldAddress) newAddress else addr
                                                                }.let { if (newAddress !in it) it + newAddress else it }
                                                                val updatedContact = contact.copy(addresses = updatedAddresses)
                                                                contactsViewModel.saveContact(
                                                                    contact = updatedContact,
                                                                    originalContact = contact,
                                                                    updateAllAccounts = true
                                                                )
                                                                android.widget.Toast.makeText(context, "Location updated", android.widget.Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    Text("Save")
                                                }
                                            },
                                            dismissButton = {
                                                TextButton(
                                                    onClick = {
                                                        editingAddressValue = null
                                                        originalAddressValue = null
                                                    }
                                                ) {
                                                    Text("Cancel")
                                                }
                                            }
                                        )
                                    }

                                    // Copy / Share / Move / Delete — the same actions available from the
                                    // contact's long-press context menu, surfaced here too since a contact
                                    // opened straight from search/details had no way to reach them otherwise.
                                    // Visibility follows Settings → Appearance → Context Menu Elements (Contacts).
                                    if (contact != null && contactInfoActionKeys.isNotEmpty()) {
                                        val actionBtnSize = if (isDefaultCompactLook) 40.dp else 52.dp
                                        val actionIconSize = if (isDefaultCompactLook) 18.dp else 20.dp
                                        HorizontalDivider(
                                            Modifier.padding(
                                                horizontal = if (isDefaultCompactLook) 8.dp else 16.dp,
                                                vertical = if (isDefaultCompactLook) 2.dp else 4.dp
                                            ),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = if (isDefaultCompactLook) 4.dp else 8.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            contactInfoActionKeys.forEach { key ->
                                                when (key) {
                                                    "copy_number" -> RivoExpressiveButton(
                                                        icon = Icons.Default.ContentCopy,
                                                        label = "Copy",
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                                        size = actionBtnSize,
                                                        iconSize = actionIconSize,
                                                        onClick = {
                                                            val number = contact.phoneNumbers.firstOrNull() ?: displayPhone
                                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Phone number", number))
                                                            android.widget.Toast.makeText(context, "Number copied", android.widget.Toast.LENGTH_SHORT).show()
                                                        }
                                                    )
                                                    "share_contact" -> RivoExpressiveButton(
                                                        icon = Icons.Default.Share,
                                                        label = "Share",
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                                        size = actionBtnSize,
                                                        iconSize = actionIconSize,
                                                        onClick = {
                                                            val numbersToShare = if (contactPhoneNumbers.isNotEmpty()) contactPhoneNumbers else contact.phoneNumbers
                                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                                type = "text/plain"
                                                                putExtra(Intent.EXTRA_TEXT, "$displayName\n${numbersToShare.joinToString(", ")}")
                                                            }
                                                            context.startActivity(Intent.createChooser(shareIntent, "Share contact"))
                                                        }
                                                    )
                                                    "move_contact" -> RivoExpressiveButton(
                                                        icon = Icons.Default.DriveFileMove,
                                                        label = "Move",
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                                        size = actionBtnSize,
                                                        iconSize = actionIconSize,
                                                        onClick = { showMoveDialog = true }
                                                    )
                                                    "delete_contact" -> RivoExpressiveButton(
                                                        icon = Icons.Default.Delete,
                                                        label = "Delete",
                                                        containerColor = if (isSaturatedActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.errorContainer,
                                                        contentColor = if (isSaturatedActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onErrorContainer,
                                                        size = actionBtnSize,
                                                        iconSize = actionIconSize,
                                                        onClick = { showDeleteConfirm = true }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Social — contact through WhatsApp / WA Business / Telegram / Meet / Truecaller. Only displayed when at least
                    // one social app is installed and enabled on the device. Individual apps are only shown if installed/enabled.
                    "social" -> {
                        if (showSocial && hasAnySocialApp) {
                            item {
                                RivoExpressiveCard(title = "Social", icon = Icons.Default.Share, containerColor = cardBg, frostedGlass = isEyeOsGlass, overWallpaper = hasContactBackdrop) {
                                    val socialScrollState = rememberScrollState()
                                    val isScrollable = socialScrollState.maxValue > 0
                                    val socialBtnSize = if (isDefaultCompactLook) 46.dp else 56.dp
                                    val socialIconSize = if (isDefaultCompactLook) 20.dp else 22.dp
                                    val socialMinWidth = if (isDefaultCompactLook) 64.dp else 76.dp
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(socialScrollState)
                                                .padding(vertical = if (isDefaultCompactLook) 2.dp else 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(if (isDefaultCompactLook) 10.dp else 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (whatsAppInstalled) {
                                                RivoExpressiveButton(
                                                    modifier = Modifier.widthIn(min = socialMinWidth),
                                                    icon = Icons.Default.Chat, iconBitmap = whatsAppIcon, label = "WhatsApp", size = socialBtnSize, iconSize = socialIconSize, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface, onClick = {
                                                        if (displayPhone == "Unknown") return@RivoExpressiveButton
                                                        chooseSocialApp("whatsapp")
                                                    }
                                                )
                                            }
                                            if (whatsAppBusinessInstalled) {
                                                RivoExpressiveButton(
                                                    modifier = Modifier.widthIn(min = socialMinWidth),
                                                    icon = Icons.Default.Chat, iconBitmap = whatsAppBusinessIcon, label = "WA Business", size = socialBtnSize, iconSize = socialIconSize, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface, onClick = {
                                                        if (displayPhone == "Unknown") return@RivoExpressiveButton
                                                        chooseSocialApp("whatsapp_business")
                                                    }
                                                )
                                            }
                                            if (telegramInstalled) {
                                                RivoExpressiveButton(
                                                    modifier = Modifier.widthIn(min = socialMinWidth),
                                                    icon = Icons.Default.Send, iconBitmap = telegramIcon, label = telegramLabel, size = socialBtnSize, iconSize = socialIconSize, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface, onClick = {
                                                        if (displayPhone == "Unknown") return@RivoExpressiveButton
                                                        chooseSocialApp("telegram")
                                                    }
                                                )
                                            }
                                            if (meetInstalled) {
                                                RivoExpressiveButton(
                                                    modifier = Modifier.widthIn(min = socialMinWidth),
                                                    icon = Icons.Default.VideoCall, iconBitmap = meetIcon, label = "Meet", size = socialBtnSize, iconSize = socialIconSize, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface, onClick = {
                                                        if (displayPhone == "Unknown") return@RivoExpressiveButton
                                                        chooseSocialApp("googlemeet")
                                                    }
                                                )
                                            }
                                            if (truecallerInstalled) {
                                                RivoExpressiveButton(
                                                    modifier = Modifier.widthIn(min = socialMinWidth),
                                                    icon = Icons.Default.Search, iconBitmap = truecallerIcon, label = "Truecaller", size = socialBtnSize, iconSize = socialIconSize, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface, onClick = {
                                                        if (displayPhone == "Unknown") return@RivoExpressiveButton
                                                        chooseSocialApp("truecaller")
                                                    }
                                                )
                                            }
                                        }
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = isScrollable && socialScrollState.canScrollForward,
                                            enter = fadeIn(),
                                            exit = fadeOut(),
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .padding(end = 4.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                                shadowElevation = 3.dp,
                                                modifier = Modifier.size(7.dp)
                                            ) {}
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Description section (synced with Microsoft Exchange / Gmail contact notes via ContactsContract)
                    "description" -> {
                        if (showDescription) {
                            item {
                                val accountsForDescription = remember(contactAccounts, selectedVisibilityAccount) {
                                    val sel = selectedVisibilityAccount
                                    if (sel != null) {
                                        contactAccounts.filter {
                                            it.rawContactId == sel.rawContactId ||
                                            ((it.accountType ?: "") == (sel.accountType ?: "") && (it.accountName ?: "") == (sel.accountName ?: ""))
                                        }
                                    } else {
                                        contactAccounts
                                    }
                                }

                                data class UniqueDescItem(
                                    val text: String,
                                    val accounts: List<ContactAccountInfo>,
                                    val primaryAccount: ContactAccountInfo
                                )

                                val uniqueDescriptions = remember(accountsForDescription, contact?.note) {
                                    val list = mutableListOf<UniqueDescItem>()
                                    for (acc in accountsForDescription) {
                                        val desc = acc.description?.trim()
                                        if (!desc.isNullOrBlank()) {
                                            val existingIndex = list.indexOfFirst { it.text == desc }
                                            if (existingIndex >= 0) {
                                                val existing = list[existingIndex]
                                                list[existingIndex] = existing.copy(accounts = existing.accounts + acc)
                                            } else {
                                                list.add(UniqueDescItem(text = desc, accounts = listOf(acc), primaryAccount = acc))
                                            }
                                        }
                                    }
                                    if (list.isEmpty() && selectedVisibilityAccount == null && !contact?.note.isNullOrBlank()) {
                                        val fallbackAcc = contactAccounts.firstOrNull() ?: ContactAccountInfo(
                                            rawContactId = 0L,
                                            accountType = null,
                                            accountName = null,
                                            displayName = "Device Storage",
                                            isReadOnly = false,
                                            isSim = false
                                        )
                                        list.add(UniqueDescItem(text = contact.note!!.trim(), accounts = listOf(fallbackAcc), primaryAccount = fallbackAcc))
                                    }
                                    list
                                }

                                RivoExpressiveCard(
                                    title = "Description (Synced Notes)",
                                    icon = Icons.Default.Description,
                                    containerColor = cardBg,
                                    frostedGlass = isEyeOsGlass,
                                    overWallpaper = hasContactBackdrop,
                                    trailingContent = {
                                        if (contact != null) {
                                            Box {
                                                IconButton(
                                                    onClick = { showDescriptionOverflowMenu = true },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.MoreVert,
                                                        contentDescription = "Description options",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                RivoDropdownMenu(
                                                    expanded = showDescriptionOverflowMenu,
                                                    onDismissRequest = { showDescriptionOverflowMenu = false }
                                                ) {
                                                    RivoDropdownMenuItem(
                                                        text = "Visibility",
                                                        icon = Icons.Default.Visibility,
                                                        onClick = {
                                                            showDescriptionOverflowMenu = false
                                                            showVisibilityDialog = true
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                ) {
                                    if (selectedVisibilityAccount != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.FilterList,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Visibility: ${selectedVisibilityAccount!!.displayName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { selectedVisibilityAccount = null },
                                                modifier = Modifier.size(18.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Clear visibility filter",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (uniqueDescriptions.isNotEmpty()) {
                                        uniqueDescriptions.forEachIndexed { index, item ->
                                            var isExpanded by remember(item.text) { mutableStateOf(false) }
                                            var hasMoreThan5Lines by remember(item.text) {
                                                mutableStateOf(item.text.lines().size > 5)
                                            }

                                            if (contactAccounts.size > 1 || selectedVisibilityAccount != null) {
                                                val locationNames = item.accounts.map { it.displayName }.distinct().joinToString(", ")
                                                val locationIcon: androidx.compose.ui.graphics.vector.ImageVector = when {
                                                    item.accounts.all { it.isSim } -> Icons.Default.SimCard
                                                    item.accounts.all { it.accountType?.contains("google", ignoreCase = true) == true } -> Icons.Default.AccountCircle
                                                    item.accounts.all { it.accountType != null } -> Icons.Default.Sync
                                                    else -> Icons.Default.PhoneAndroid
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(
                                                        locationIcon,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = locationNames,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }

                                            val annotated = buildClickableAnnotatedString(item.text)
                                            SelectionContainer {
                                                Text(
                                                    text = annotated,
                                                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                                                    maxLines = if (isExpanded) Int.MAX_VALUE else 5,
                                                    overflow = TextOverflow.Ellipsis,
                                                    onTextLayout = { textLayoutResult ->
                                                        if ((textLayoutResult.lineCount > 5 || textLayoutResult.hasVisualOverflow) && !hasMoreThan5Lines) {
                                                            hasMoreThan5Lines = true
                                                        }
                                                    }
                                                )
                                            }

                                            val compactBtnMod = if (isDefaultCompactLook) Modifier.fillMaxWidth().heightIn(min = 34.dp) else Modifier.fillMaxWidth()
                                            val compactBtnPad = if (isDefaultCompactLook) PaddingValues(horizontal = 12.dp, vertical = 4.dp) else ButtonDefaults.TextButtonContentPadding

                                            if (hasMoreThan5Lines) {
                                                TextButton(
                                                    onClick = { isExpanded = !isExpanded },
                                                    modifier = compactBtnMod,
                                                    contentPadding = compactBtnPad
                                                ) {
                                                    Icon(
                                                        if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(if (isExpanded) "Show less" else "Show more")
                                                }
                                            }

                                            if (contact != null) {
                                                TextButton(
                                                    onClick = {
                                                        editingTargetAccount = if (item.accounts.size == contactAccounts.size) null else item.primaryAccount
                                                        editingInitialDescription = item.text
                                                        showDescriptionEditor = true
                                                    },
                                                    modifier = compactBtnMod,
                                                    contentPadding = compactBtnPad
                                                ) {
                                                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    val editLabel = if (uniqueDescriptions.size > 1) {
                                                        val names = item.accounts.map { it.displayName }.distinct().joinToString(", ")
                                                        "Edit description ($names)"
                                                    } else {
                                                        "Edit description"
                                                    }
                                                    Text(editLabel)
                                                }
                                            }

                                            if (index < uniqueDescriptions.size - 1) {
                                                HorizontalDivider(
                                                    Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                )
                                            }
                                        }

                                        if (selectedVisibilityAccount == null && contact != null) {
                                            val accountsWithoutDesc = contactAccounts.filter { it.description.isNullOrBlank() && !it.isReadOnly }
                                            if (accountsWithoutDesc.isNotEmpty()) {
                                                HorizontalDivider(
                                                    Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                                )
                                                TextButton(
                                                    onClick = {
                                                        editingTargetAccount = accountsWithoutDesc.firstOrNull()
                                                        editingInitialDescription = ""
                                                        showDescriptionEditor = true
                                                    },
                                                    modifier = if (isDefaultCompactLook) Modifier.fillMaxWidth().heightIn(min = 34.dp) else Modifier.fillMaxWidth(),
                                                    contentPadding = if (isDefaultCompactLook) PaddingValues(horizontal = 12.dp, vertical = 4.dp) else ButtonDefaults.TextButtonContentPadding
                                                ) {
                                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Add description for another location...")
                                                }
                                            }
                                        }
                                    } else {
                                        if (contact != null) {
                                            if (selectedVisibilityAccount != null) {
                                                Text(
                                                    text = "No description in ${selectedVisibilityAccount!!.displayName}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                                )
                                            }
                                            TextButton(
                                                onClick = {
                                                    editingTargetAccount = selectedVisibilityAccount
                                                    editingInitialDescription = ""
                                                    showDescriptionEditor = true
                                                },
                                                modifier = if (isDefaultCompactLook) Modifier.fillMaxWidth().heightIn(min = 34.dp) else Modifier.fillMaxWidth(),
                                                contentPadding = if (isDefaultCompactLook) PaddingValues(horizontal = 12.dp, vertical = 4.dp) else ButtonDefaults.TextButtonContentPadding
                                            ) {
                                                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    if (selectedVisibilityAccount != null) "Add description for ${selectedVisibilityAccount!!.displayName}..."
                                                    else "Add description..."
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "Save contact to sync description with Google & Exchange",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Notes section (between Contact Info and Recent Activity)
                    "notes" -> {
                        if (showNotes) {
                            item {
                                var currentNote by remember(displayName, displayPhone) {
                                    mutableStateOf(NoteManager.readNote(context, displayName, displayPhone))
                                }
                                LaunchedEffect(showNoteEditor) {
                                    if (!showNoteEditor) currentNote = NoteManager.readNote(context, displayName, displayPhone)
                                }
                                var isNoteExpanded by remember(currentNote) { mutableStateOf(false) }
                                var hasNoteMoreThan5Lines by remember(currentNote) {
                                    mutableStateOf(currentNote.lines().size > 5)
                                }

                                RivoExpressiveCard(title = "Note (Phone Only)", icon = Icons.Default.Note, containerColor = cardBg, frostedGlass = isEyeOsGlass, overWallpaper = hasContactBackdrop) {
                                    if (currentNote.isNotBlank()) {
                                        // Inline preview with selectable text and clickable links
                                        val annotated = buildClickableAnnotatedString(currentNote)
                                        SelectionContainer {
                                            Text(
                                                text = annotated,
                                                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                                                maxLines = if (isNoteExpanded) Int.MAX_VALUE else 5,
                                                overflow = TextOverflow.Ellipsis,
                                                onTextLayout = { textLayoutResult ->
                                                    if ((textLayoutResult.lineCount > 5 || textLayoutResult.hasVisualOverflow) && !hasNoteMoreThan5Lines) {
                                                        hasNoteMoreThan5Lines = true
                                                    }
                                                }
                                            )
                                        }
                                        val noteBtnMod = if (isDefaultCompactLook) Modifier.fillMaxWidth().heightIn(min = 34.dp) else Modifier.fillMaxWidth()
                                        val noteBtnPad = if (isDefaultCompactLook) PaddingValues(horizontal = 12.dp, vertical = 4.dp) else ButtonDefaults.TextButtonContentPadding
                                        if (hasNoteMoreThan5Lines) {
                                            TextButton(
                                                onClick = { isNoteExpanded = !isNoteExpanded },
                                                modifier = noteBtnMod,
                                                contentPadding = noteBtnPad
                                            ) {
                                                Icon(
                                                    if (isNoteExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (isNoteExpanded) "Show less" else "Show more")
                                            }
                                        }
                                        HorizontalDivider(Modifier.padding(horizontal = 4.dp, vertical = if (isDefaultCompactLook) 2.dp else 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                    TextButton(
                                        onClick = { showNoteEditor = true },
                                        modifier = if (isDefaultCompactLook) Modifier.fillMaxWidth().heightIn(min = 34.dp) else Modifier.fillMaxWidth(),
                                        contentPadding = if (isDefaultCompactLook) PaddingValues(horizontal = 12.dp, vertical = 4.dp) else ButtonDefaults.TextButtonContentPadding
                                    ) {
                                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (currentNote.isBlank()) "Add note..." else "Edit note")
                                    }

                                    // When "Integrate Notes Section" is turned OFF in Settings → Calls & System,
                                    // this app Notes section and the call recording notes (kept inside Ever Call
                                    // Recorder's playback screen) are merged: surface a quick link here so both
                                    // notes live in one place from the user's perspective. When the toggle is ON
                                    // (default) the two notes sections stay fully separate, as before.
                                    val integrateNotes = remember(settingsVer) {
                                        prefs.getBoolean(PreferenceManager.KEY_INTEGRATE_NOTES, true)
                                    }
                                    if (AppFeatures.isCallRecorderAvailable && !integrateNotes) {
                                        HorizontalDivider(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        TextButton(
                                            onClick = {
                                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                                                    AppFeatures.openRecorderMainActivity(context)
                                                } else {
                                                    android.widget.Toast.makeText(context, "Call Recording requires Android 11 or newer", android.widget.Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.FiberManualRecord, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                            Spacer(Modifier.width(6.dp))
                                            Text("View call recording notes for this contact")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Events & More
                    "events" -> {
                        if (showEvents && contact != null && (contact.events.isNotEmpty() || contact.addresses.isNotEmpty())) {
                            item {
                                RivoExpressiveCard(title = "Events & More", icon = Icons.Default.Event, containerColor = cardBg, frostedGlass = isEyeOsGlass, overWallpaper = hasContactBackdrop) {
                                    contact.events.forEachIndexed { index, event ->
                                        val isBirthday = event.type == ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY
                                        RivoListItem(headline = event.date, supporting = event.label ?: if (isBirthday) "Birthday" else "Event", leadingIcon = if (isBirthday) Icons.Outlined.Cake else Icons.Outlined.Event, onClick = {})
                                        if (index < contact.events.size - 1 || contact.addresses.isNotEmpty()) {
                                            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        }
                                    }
                                    contact.addresses.forEachIndexed { index, address ->
                                        RivoListItem(headline = address, supporting = "Address", leadingIcon = Icons.Default.LocationOn, onClick = {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$address")))
                                        })
                                        if (index < contact.addresses.size - 1) {
                                            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Recent Activity
                    "recent_activity" -> {
                        if (showRecentActivity && contactLogs.isNotEmpty()) {
                            item {
                                RivoExpressiveCard(
                                    title = "Recent Activity",
                                    icon = Icons.Default.History,
                                    containerColor = cardBg,
                                    frostedGlass = isEyeOsGlass,
                                    overWallpaper = hasContactBackdrop,
                                    trailingContent = {
                                        val targetNum = contactLogs.firstOrNull()?.number ?: displayPhone
                                        if (targetNum.isNotBlank() && targetNum != "Unknown") {
                                            IconButton(
                                                onClick = { initiateCall(targetNum) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Call,
                                                    contentDescription = "Call",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Column(modifier = Modifier.animateContentSize()) {
                                        val isNewCallLogsLogic = prefs.getBoolean(PreferenceManager.KEY_NEW_CALL_LOGS_LOGIC, false)
                                        contactLogs.take(3).forEachIndexed { index, log ->
                                            if (isNewCallLogsLogic) {
                                                CallLogTileSimple(
                                                    log = log,
                                                    onCallClick = { initiateCall(it.number) }
                                                )
                                            } else {
                                                val matchingRecording = remember(log, allRecordings, contactPhoneNumbers) {
                                                    findMatchingRecording(log, allRecordings, contactPhoneNumbers)
                                                }
                                                CallLogTileSimple(
                                                    log = log,
                                                    matchingRecording = matchingRecording,
                                                    onRecordingClick = { rec ->
                                                        NavBarVisibilityState.hideForSettingsEntry = true
                                                        navigator.navigate(
                                                            RecordingsScreenDestination(
                                                                openedFromSettings = true,
                                                                openedRecordingUri = rec.uri.toString()
                                                            )
                                                        )
                                                    },
                                                    onCallClick = { initiateCall(it.number) }
                                                )
                                            }
                                            if (index < 2 && index < contactLogs.size - 1) {
                                                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                            }
                                        }
                                        if (contactLogs.size > 3) {
                                            TextButton(
                                                onClick = { navController.navigate("call_log_detail_screen?contactId=${contactId ?: "null"}&phoneNumber=${phoneNumber ?: "null"}") },
                                                modifier = if (isDefaultCompactLook) Modifier.fillMaxWidth().heightIn(min = 34.dp) else Modifier.fillMaxWidth(),
                                                contentPadding = if (isDefaultCompactLook) PaddingValues(horizontal = 12.dp, vertical = 4.dp) else ButtonDefaults.TextButtonContentPadding
                                            ) {
                                                Text("Show full history")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Choose Sim — per-contact override of which SIM is used to call this contact
                    // (saved or unsaved), defaulting to "According to Settings". Available for every
                    // contact, so it always shows here regardless of whether Recent Activity or
                    // Saved In end up rendering around it.
                    "choose_sim" -> {
                        if (showChooseSim) {
                            item {
                                RivoExpressiveCard(title = "Choose Sim", icon = Icons.Default.SimCard, containerColor = cardBg, frostedGlass = isEyeOsGlass, overWallpaper = hasContactBackdrop) {
                                    RivoListItem(
                                        headline = simChoiceLabel(contactSimChoice),
                                        supporting = "Sim used to call this contact",
                                        leadingIcon = Icons.Default.SimCard,
                                        trailingIcon = Icons.Default.ChevronRight,
                                        onClick = { showChooseSimDialog = true }
                                    )
                                }
                            }
                        }
                    }

                    // Calling Backgrounds — moved into the expandable 3-dot pill; hidden from scrollable list
                    "calling_backgrounds" -> Unit

                    // Ringtone — per-contact custom ringtone, defaulting to the system ringtone.
                    // Only meaningful for a saved contact (writes to ContactsContract by contact id).
                    "ringtone" -> {
                        if (showRingtone && contact != null) {
                            item {
                                RivoExpressiveCard(title = "Ringtone", icon = Icons.Default.MusicNote, containerColor = cardBg, frostedGlass = isEyeOsGlass, overWallpaper = hasContactBackdrop) {
                                    RivoListItem(
                                        headline = contactRingtoneLabel,
                                        supporting = "Ringtone for calls from this contact",
                                        leadingIcon = Icons.Default.MusicNote,
                                        trailingIcon = Icons.Default.ChevronRight,
                                        onClick = { openRingtonePicker() }
                                    )
                                }
                            }
                        }
                    }

                    // Choose Default Number — only meaningful (and only shown) when the contact has
                    // 2+ saved numbers, e.g. one saved with a country code and one without.
                    "choose_default_number" -> {
                        if (showChooseDefaultNumber && contact != null && contactPhoneNumbers.size > 1) {
                            item {
                                RivoExpressiveCard(title = "Choose Default Number", icon = Icons.Default.Numbers, containerColor = cardBg, frostedGlass = isEyeOsGlass, overWallpaper = hasContactBackdrop) {
                                    RivoListItem(
                                        headline = contactDefaultNumber ?: "Ask Every Time",
                                        supporting = "Number used when calling this contact",
                                        leadingIcon = Icons.Default.Numbers,
                                        trailingIcon = Icons.Default.ChevronRight,
                                        onClick = { showChooseDefaultNumberDialog = true }
                                    )
                                }
                            }
                        }
                    }

                    // Saved In — shows the user which account(s) this contact actually lives in
                    // (Google account(s), SIM, phone storage, etc.), since a contact merged across
                    // multiple sources can be stored in more than one place at once.
                    "saved_in" -> {
                        if (showSavedIn && contact != null && contact.sourceAccounts.isNotEmpty()) {
                            item {
                                RivoExpressiveCard(title = "Saved In", icon = Icons.Default.Storage, containerColor = cardBg, frostedGlass = isEyeOsGlass, overWallpaper = hasContactBackdrop) {
                                    contact.sourceAccounts.forEachIndexed { index, source ->
                                        val icon = when {
                                            source.startsWith("SIM", ignoreCase = true) -> Icons.Default.SimCard
                                            source.equals("Device Storage", ignoreCase = true) -> Icons.Default.PhoneAndroid
                                            source.equals("WhatsApp", ignoreCase = true) -> Icons.Default.Chat
                                            else -> Icons.Default.AccountCircle
                                        }
                                        RivoListItem(headline = source, leadingIcon = icon, onClick = {})
                                        if (index < contact.sourceAccounts.size - 1) {
                                            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // Contact Info Settings — quick shortcut to Settings → Appearance → Contact Info Settings
                    "contact_info_settings" -> {
                        if (showContactInfoSettings) {
                            item {
                                RivoExpressiveCard(containerColor = cardBg, frostedGlass = isEyeOsGlass, overWallpaper = hasContactBackdrop) {
                                    RivoListItem(
                                        headline = "Contact Info Settings",
                                        supporting = "Customize contact display, profile picture size, and element order",
                                        leadingIcon = Icons.Default.Settings,
                                        iconContainerColor = Color(0xFF673AB7),
                                        trailingIcon = Icons.Default.ChevronRight,
                                        onClick = {
                                            navigator.navigate(ContactInfoSettingsScreenDestination())
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(100.dp)) }
        }
        }
        }

        // Universal 3-stage Telegram-style elastic PFP hero & magnetic tuck header (all App Look skins)
        CompositionLocalProvider(
            LocalLiquidGlassBackdrop provides if (useContactHeroBackdrop) contactHeroBackdrop else null
        ) {
        TelegramContactHeader(
            screenWidthDp = screenWidthDp,
            statusBarTopDp = statusBarTopDp,
            expandedHeroHeightDp = expandedHeroHeightDp,
            rawScrollPx = rawScrollPx,
            overscrollPx = overscrollPx,
            expandRangePx = expandRangePx,
            collapseRangePx = collapseRangePx,
            pfpShapeSetting = pfpShapeSetting,
            pfpShape = pfpShape,
            compactPfpShape = compactPfpShape,
            animatePfpShape = animatePfpShape,
            contactAvatarConfig = contactAvatarConfig,
            displayName = displayName,
            subtitleText = heroSubtitle,
            photoUri = contact?.photoUri,
            avatarGlowColor = avatarGlowColor,
            restingNameColor = contactNameColor,
            isEyeOsGlass = isEyeOsGlass,
            isEyeOsLiquidGlass = isEyeOsLiquidGlass,
            isEyeOsDark = isEyeOsDark,
            hasCustomBg = hasCustomBg,
            isCustomBgBright = isCustomBgBright,
            isSaturatedActive = isSaturatedActive,
            showTopActionMenu = showTopActionMenu,
            mergeProgress = mergeProgress,
            onToggleAvatarMerge = { merge ->
                if (merge) {
                    triggerTapMerge(true)
                } else {
                    triggerTapMerge(false)
                    if (scrollMergeProgress > 0.05f) {
                        scope.launch { listState.animateScrollToItem(0) }
                    }
                }
            },
            onBackClick = { closeWithAnimation() },
            onToggleActionMenu = { showTopActionMenu = !showTopActionMenu },
            onPfpPositioned = { origin -> pfpTransformOrigin = origin },
            topActionMenuContent = {
                AnimatedVisibility(
                    visible = showTopActionMenu,
                    enter = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn() + expandHorizontally(expandFrom = Alignment.End),
                    exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.End)
                ) {
                    val actionPillShape = RoundedCornerShape(50)
                    Surface(
                        shape = actionPillShape,
                        color = if (contactTopBarGlass.isFeatureToggledOn || isEyeOsGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = if (contactTopBarGlass.isFeatureToggledOn || isEyeOsGlass) 0.dp else 6.dp,
                        shadowElevation = if (contactTopBarGlass.isFeatureToggledOn || isEyeOsGlass) 0.dp else 8.dp,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .then(
                                if (contactTopBarGlass.isFeatureToggledOn) {
                                    Modifier.applyElementLiquidBlur(
                                        state = contactTopBarGlass,
                                        shape = actionPillShape,
                                        shadow = { com.modiprincekr.thedialer.liquidglass.shadow.Shadow.Default },
                                        showOuterShadow = true
                                    )
                                } else if (isEyeOsGlass) {
                                    Modifier.eyeOsGlassPill(
                                        overWallpaper = hasCustomBg,
                                        elevated = true
                                    )
                                } else Modifier
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    showTopActionMenu = false
                                    showBackgroundPfpChoiceDialog = true
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Wallpaper,
                                    contentDescription = "Background and contact PFP customization",
                                    tint = if (contactMediaPath != null) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    showTopActionMenu = false
                                    if (shortcutNumbers.isEmpty()) {
                                        android.widget.Toast.makeText(context, "No phone number to add", android.widget.Toast.LENGTH_SHORT).show()
                                    } else if (shortcutNumbers.size > 1) {
                                        showShortcutNumberPicker = true
                                    } else {
                                        pendingShortcutNumber = shortcutNumbers.first()
                                        showShortcutActionPicker = true
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.AddToHomeScreen, "Add to Home Screen", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = {
                                    showTopActionMenu = false
                                    showQrDialog = true
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Outlined.QrCode2, "QR Code", modifier = Modifier.size(20.dp))
                            }
                            if (contact != null) {
                                IconButton(
                                    onClick = {
                                        showTopActionMenu = false
                                        contactsViewModel.toggleFavorite(contact)
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        "Favorite",
                                        tint = if (isFavorite) Color.Red else LocalContentColor.current,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        showTopActionMenu = false
                                        showBlockConfirm = true
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        if (isContactBlocked) Icons.Default.Block else Icons.Outlined.Block,
                                        contentDescription = if (isContactBlocked) "Unblock" else "Block",
                                        tint = if (isContactBlocked) MaterialTheme.colorScheme.error else LocalContentColor.current,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        showTopActionMenu = false
                                        navigator.navigate(ContactEditScreenDestination(contactId = contact.id))
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Edit, "Edit", modifier = Modifier.size(20.dp))
                                }
                            } else if (phoneNumber != null && phoneNumber != "Unknown") {
                                IconButton(
                                    onClick = {
                                        showTopActionMenu = false
                                        showBlockConfirm = true
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        if (isContactBlocked) Icons.Default.Block else Icons.Outlined.Block,
                                        contentDescription = if (isContactBlocked) "Unblock" else "Block",
                                        tint = if (isContactBlocked) MaterialTheme.colorScheme.error else LocalContentColor.current,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        showTopActionMenu = false
                                        showAddContactChoiceDialog = true
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.PersonAdd, "Add Contact", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        )

        }

        ContactPfpPreviewDialog(
            visible = showPfpPreview,
            displayName = displayName,
            photoUri = contact?.photoUri,
            transformOrigin = pfpTransformOrigin,
            shape = pfpShape,
            onDismissRequest = { showPfpPreview = false }
        )

        ContactQrStudioOverlay(
            visible = showQrDialog,
            name = displayName,
            phone = headerNumber ?: displayPhone.takeIf { it != "Unknown" },
            email = contact?.emails?.firstOrNull(),
            onDismiss = { showQrDialog = false },
            onSaveContact = { scannedName, scannedPhone, _ ->
                navigator.navigate(
                    ContactEditScreenDestination(
                        initialName = scannedName,
                        initialPhone = scannedPhone
                    )
                )
            },
            onCallNumber = { number ->
                placeCallWithSimPreference(context, number, simPref) {
                    pendingNumber = number
                    showSimPicker = true
                }
            }
        )
    }
    }

    if (showAddContactChoiceDialog) {
        val phoneToAdd = phoneNumber ?: selectedNumberForMenu ?: displayPhone.takeIf { it != "Unknown" } ?: ""
        AddContactChoiceDialog(
            visible = showAddContactChoiceDialog,
            phoneNumber = phoneToAdd,
            onDismissRequest = { showAddContactChoiceDialog = false },
            navigator = navigator
        )
    }
}

/**
 * Reusable 3-stage Telegram-inspired elastic profile header overlay (shared across all AppLook skins):
 * - Stage A (resting): 108.dp shaped & animated hero PFP + centered Name/subtitle below.
 * - Stage B (pull-down overscroll > 0): expands PFP edge-to-edge up to 340.dp with bottom legibility scrim.
 * - Stage C (scroll-up magnetic tuck): shrinks & elongates PFP via GPU graphicsLayer into the top-center
 *   status-bar / cutout region while fading in the compact sticky top bar (Back + 32.dp PFP + Name + More).
 */
@Composable
private fun TelegramContactHeader(
    screenWidthDp: Dp,
    statusBarTopDp: Dp,
    expandedHeroHeightDp: Dp,
    rawScrollPx: Float,
    overscrollPx: Float,
    expandRangePx: Float,
    collapseRangePx: Float,
    pfpShapeSetting: String,
    pfpShape: Shape,
    compactPfpShape: Shape,
    animatePfpShape: Boolean,
    contactAvatarConfig: AvatarDisplayConfig,
    displayName: String,
    subtitleText: String?,
    photoUri: String?,
    avatarGlowColor: Color,
    restingNameColor: Color,
    isEyeOsGlass: Boolean,
    isEyeOsLiquidGlass: Boolean,
    isEyeOsDark: Boolean,
    hasCustomBg: Boolean,
    isCustomBgBright: Boolean,
    isSaturatedActive: Boolean,
    showTopActionMenu: Boolean,
    mergeProgress: Float = 0f,
    onToggleAvatarMerge: (Boolean) -> Unit = {},
    onBackClick: () -> Unit,
    onToggleActionMenu: () -> Unit,
    onPfpPositioned: (TransformOrigin) -> Unit,
    topActionMenuContent: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val displayCutoutTopDp = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    var headerLeftInWindowPx by remember { mutableStateOf(0f) }
    var headerTopInWindowPx by remember { mutableStateOf(0f) }

    val expandProgress = (overscrollPx / expandRangePx).coerceIn(0f, 1f)
    val easeExpand = FastOutSlowInEasing.transform(expandProgress)
    val collapseProgress = if (expandProgress > 0.002f) 0f else (rawScrollPx / collapseRangePx).coerceIn(0f, 1f)

    val titleFade = (1f - (collapseProgress / 0.55f)).coerceIn(0f, 1f)
    val stickyProgress = ((collapseProgress - 0.55f) / 0.45f).coerceIn(0f, 1f)

    val restingPfpTopDp = statusBarTopDp + 24.dp
    val restingPfpSizeDp = 108.dp
    val screenWidthPx = with(density) { screenWidthDp.toPx() }
    val statusBarTopPx = with(density) { statusBarTopDp.toPx() }
    val restingPfpTopPx = with(density) { restingPfpTopDp.toPx() }
    val restingPfpSizePx = with(density) { restingPfpSizeDp.toPx() }

    val cutoutGeometry = remember(
        view,
        displayCutoutTopDp,
        statusBarTopDp,
        screenWidthPx,
        headerLeftInWindowPx,
        headerTopInWindowPx
    ) {
        val defaultCenterX = screenWidthPx / 2f
        val fallbackCutoutCenterY = with(density) { (statusBarTopDp + 18.dp).toPx() }
        val fallbackRadiusPx = with(density) { 14.dp.toPx() }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val cutout = view.rootWindowInsets?.displayCutout
            val topCutoutLimit = (statusBarTopPx + with(density) { 28.dp.toPx() }).toInt().coerceAtLeast(120)
            val topRect = cutout?.boundingRects
                ?.filter { !it.isEmpty && it.top <= topCutoutLimit }
                ?.minByOrNull { kotlin.math.abs(it.exactCenterX() - defaultCenterX) }
            if (topRect != null) {
                val center = Offset(
                    x = defaultCenterX,
                    y = (topRect.exactCenterY() - headerTopInWindowPx).coerceAtLeast(with(density) { 8.dp.toPx() })
                )
                val radius = (minOf(topRect.width(), topRect.height()) / 2f)
                    .coerceIn(with(density) { 11.dp.toPx() }, with(density) { 22.dp.toPx() })
                center to radius
            } else {
                Offset(defaultCenterX, fallbackCutoutCenterY) to fallbackRadiusPx
            }
        } else {
            Offset(defaultCenterX, fallbackCutoutCenterY) to fallbackRadiusPx
        }
    }
    val metaballCutoutCenter = cutoutGeometry.first
    val cutoutRadiusPx = cutoutGeometry.second

    val topFloatingBg = if (hasCustomBg) {
        if (isCustomBgBright) Color.White.copy(alpha = 0.85f)
        else Color.Black.copy(alpha = 0.50f)
    } else if (isSaturatedActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val baseFloatingTint = if (hasCustomBg) {
        if (isCustomBgBright) Color(0xFF1C1B1F) else Color.White
    } else if (isSaturatedActive) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val topIconTint = androidx.compose.ui.graphics.lerp(
        androidx.compose.ui.graphics.lerp(baseFloatingTint, Color.White, easeExpand),
        MaterialTheme.colorScheme.onSurface,
        stickyProgress
    )
    val effectiveNameColor = androidx.compose.ui.graphics.lerp(restingNameColor, Color.White, easeExpand)
    val effectiveSubtitleColor = androidx.compose.ui.graphics.lerp(
        if (hasCustomBg) restingNameColor.copy(alpha = 0.82f)
        else if (isEyeOsGlass) EyeOsColors.MutedGray
        else MaterialTheme.colorScheme.onSurfaceVariant,
        Color.White.copy(alpha = 0.86f),
        easeExpand
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (!coords.isAttached) return@onGloballyPositioned
                val winPos = coords.positionInWindow()
                headerLeftInWindowPx = winPos.x
                headerTopInWindowPx = winPos.y
            }
    ) {
        // ── Stage B: Full-Bleed Pull-Down Overscroll Hero Photo/Avatar Expansion ──
        if (expandProgress > 0.002f) {
            val safeEase = easeExpand.coerceIn(0f, 1f)
            val expandW = androidx.compose.ui.unit.lerp(restingPfpSizeDp, screenWidthDp.coerceAtLeast(restingPfpSizeDp), safeEase).coerceAtLeast(1.dp)
            val expandH = androidx.compose.ui.unit.lerp(restingPfpSizeDp, expandedHeroHeightDp.coerceAtLeast(restingPfpSizeDp), safeEase).coerceAtLeast(1.dp)
            val expandTop = androidx.compose.ui.unit.lerp(restingPfpTopDp, 0.dp, safeEase).coerceAtLeast(0.dp)
            val topCorner = androidx.compose.ui.unit.lerp(54.dp, 0.dp, safeEase).coerceAtLeast(0.dp)
            val botCorner = androidx.compose.ui.unit.lerp(54.dp, 24.dp, safeEase).coerceAtLeast(0.dp)
            val morphShape = RoundedCornerShape(
                topStart = topCorner,
                topEnd = topCorner,
                bottomStart = botCorner,
                bottomEnd = botCorner
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = expandTop)
                    .size(width = expandW, height = expandH)
                    .zIndex(1f)
                    .clip(morphShape)
                    .graphicsLayer {
                        alpha = (expandProgress / 0.18f).coerceIn(0f, 1f)
                    }
            ) {
                if (!photoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val expandedAvatarSize = androidx.compose.ui.unit.lerp(restingPfpSizeDp, 136.dp, easeExpand.coerceIn(0f, 1f)).coerceAtLeast(1.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        avatarGlowColor,
                                        avatarGlowColor.copy(alpha = 0.72f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(
                            com.modiprincekr.thedialer.view.components.LocalAvatarDisplayConfig provides contactAvatarConfig
                        ) {
                            RivoAvatar(
                                name = displayName,
                                photoUri = null,
                                forcePersonIcon = false,
                                modifier = Modifier.size(expandedAvatarSize),
                                size = expandedAvatarSize,
                                shape = CircleShape
                            )
                        }
                    }
                }
                // Top scrim for Back/More icons + Bottom gradient scrim for white Name/subtitle
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.36f * easeExpand),
                                0.28f to Color.Transparent,
                                0.48f to Color.Transparent,
                                0.74f to Color.Black.copy(alpha = 0.44f * easeExpand),
                                1.0f to Color.Black.copy(alpha = 0.82f * easeExpand)
                            )
                        )
                )
            }
        }

        // ── Stage A Soft Radial Glow Behind Shaped PFP at Rest ──────────────────────
        if (collapseProgress < 0.55f && expandProgress < 0.28f && mergeProgress < 0.85f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = (restingPfpTopDp - 18.dp).coerceAtLeast(0.dp))
                    .size(144.dp)
                    .zIndex(2f)
                    .graphicsLayer {
                        alpha = (1f - collapseProgress * 2.0f).coerceIn(0f, 1f) *
                            (1f - (expandProgress / 0.24f).coerceIn(0f, 1f)) *
                            (1f - (mergeProgress / 0.5f).coerceIn(0f, 1f))
                    }
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(avatarGlowColor.copy(alpha = 0.38f), Color.Transparent)
                        )
                    )
                    .blur(36.dp)
            )
        }

        // ── Stage A: Shaped & Animated 108.dp Hero PFP (hands off to Sand-Clock Merge at collapse >= 0.40f or tap) ──
        if (collapseProgress < 0.995f && expandProgress < 0.32f && mergeProgress <= 0.001f) {
            val preMergeFrac = (collapseProgress / 0.40f).coerceIn(0f, 1f)
            val prePullLiftPx = preMergeFrac * with(density) { 18.dp.toPx() }
            val expandFadeOut = (1f - (expandProgress / 0.24f)).coerceIn(0f, 1f)
            val morphCornerPercent = (preMergeFrac * 50f).toInt().coerceIn(0, 50)

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = restingPfpTopDp)
                    .zIndex(18f)
            ) {
                CompositionLocalProvider(
                    com.modiprincekr.thedialer.view.components.LocalAvatarDisplayConfig provides contactAvatarConfig
                ) {
                    RotatingPfpShapeContainer(
                        shapeKey = pfpShapeSetting,
                        shape = pfpShape,
                        animateRotation = animatePfpShape,
                        modifier = Modifier
                            .size(restingPfpSizeDp)
                            .graphicsLayer {
                                val expandGrow = androidx.compose.ui.util.lerp(1f, 1.18f, (expandProgress / 0.24f).coerceIn(0f, 1f))
                                val sx = if (expandProgress > 0.002f) expandGrow else 1f
                                val sy = if (expandProgress > 0.002f) expandGrow else 1f
                                scaleX = sx
                                scaleY = sy
                                translationX = 0f
                                translationY = if (expandProgress > 0.002f) {
                                    -(restingPfpSizePx * (sy - 1f)) * 0.5f
                                } else {
                                    -prePullLiftPx
                                }
                                alpha = if (expandProgress > 0.002f) expandFadeOut else 1f
                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                                if (morphCornerPercent > 0 && expandProgress <= 0.002f) {
                                    clip = true
                                    shape = RoundedCornerShape(percent = morphCornerPercent)
                                }
                            }
                            .onGloballyPositioned { coordinates ->
                                if (coordinates.isAttached && collapseProgress < 0.02f && expandProgress < 0.02f) {
                                    val root = coordinates.findRootCoordinates()
                                    if (root.isAttached) {
                                        val rootSize = root.size
                                        if (rootSize.width > 0 && rootSize.height > 0) {
                                            val pos = coordinates.positionInRoot()
                                            val cx = (pos.x + coordinates.size.width / 2f) / rootSize.width.toFloat()
                                            val cy = (pos.y + coordinates.size.height / 2f) / rootSize.height.toFloat()
                                            onPfpPositioned(TransformOrigin(cx.coerceIn(0f, 1f), cy.coerceIn(0f, 1f)))
                                        }
                                    }
                                }
                            }
                    ) {
                        RivoAvatar(
                            name = displayName,
                            photoUri = photoUri,
                            forcePersonIcon = false,
                            size = restingPfpSizeDp,
                            modifier = Modifier.fillMaxSize(),
                            shape = androidx.compose.ui.graphics.RectangleShape
                        )
                    }
                }
            }
        }

        // ── Magnetic Sand-Clock / Hourglass Merge into Camera Punch-Hole (Scroll-Up AND Tap) ──
        if (mergeProgress > 0.001f && expandProgress <= 0.002f) {
            if (mergeProgress < 0.96f) {
                val restCenterX = screenWidthPx / 2f
                val restCenterY = restingPfpTopPx + restingPfpSizePx / 2f
                val preMergeFrac = (collapseProgress / 0.40f).coerceIn(0f, 1f)
                val startCenterY = restCenterY - preMergeFrac * with(density) { 18.dp.toPx() }
                val restRadiusPx = restingPfpSizePx / 2f

                // Magnetic acceleration & vertical hourglass stretch (locked centered horizontally)
                val magT = mergeProgress.pow(1.45f).coerceIn(0f, 1f)
                val avatarCenter = Offset(
                    x = restCenterX,
                    y = androidx.compose.ui.util.lerp(startCenterY, metaballCutoutCenter.y, magT)
                )
                val pullBell = sin(mergeProgress * PI).toFloat().coerceIn(0f, 1f)
                val stretchY = 1f + 0.42f * pullBell
                val pinchX = 1f - 0.28f * pullBell

                val avatarRadiusPx = if (mergeProgress <= 0.78f) {
                    androidx.compose.ui.util.lerp(restRadiusPx, cutoutRadiusPx * 0.62f, mergeProgress / 0.78f)
                } else {
                    androidx.compose.ui.util.lerp(cutoutRadiusPx * 0.62f, 0f, (mergeProgress - 0.78f) / 0.18f)
                }.coerceAtLeast(0f)

                val cutoutNeckRadiusPx = cutoutRadiusPx * 0.95f
                val bridgeStrength = when {
                    mergeProgress < 0.04f -> 0f
                    mergeProgress < 0.16f -> (mergeProgress - 0.04f) / 0.12f
                    mergeProgress <= 0.88f -> 1f
                    else -> 1f - ((mergeProgress - 0.88f) / 0.08f)
                }.coerceIn(0f, 1f)

                val sandClockPath = buildSandClockMetaballPath(
                    cA = metaballCutoutCenter,
                    rA = cutoutNeckRadiusPx,
                    cB = avatarCenter,
                    rB = avatarRadiusPx,
                    pinchX = pinchX,
                    stretchY = stretchY,
                    bridgeStrength = bridgeStrength
                )
                val sandClockShape = GenericShape { _, _ ->
                    addPath(sandClockPath)
                }

                // Stationary black camera punch-hole droplet anchor during active bridge
                if (bridgeStrength > 0.01f) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(18f)
                    ) {
                        drawCircle(
                            color = Color.Black.copy(alpha = bridgeStrength),
                            radius = cutoutNeckRadiusPx,
                            center = metaballCutoutCenter
                        )
                    }
                }

                // Unified hourglass liquid silhouette clipping the contact photo/monogram itself
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(19f)
                        .clip(sandClockShape)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Black,
                                0.44f to Color.Black.copy(alpha = 0.88f),
                                1.0f to avatarGlowColor.copy(alpha = 0.80f),
                                startY = (metaballCutoutCenter.y - cutoutNeckRadiusPx).coerceAtLeast(0f),
                                endY = (avatarCenter.y + avatarRadiusPx * stretchY).coerceAtLeast(metaballCutoutCenter.y + 1f)
                            )
                        )
                    }
                    val diameterRatio = (avatarRadiusPx * 2f / restingPfpSizePx).coerceIn(0f, 1.1f)
                    val photoAlpha = if (mergeProgress <= 0.78f) 1f else (1f - (mergeProgress - 0.78f) / 0.18f).coerceIn(0f, 1f)
                    if (photoAlpha > 0.01f && diameterRatio > 0.01f) {
                        CompositionLocalProvider(
                            com.modiprincekr.thedialer.view.components.LocalAvatarDisplayConfig provides contactAvatarConfig
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .size(restingPfpSizeDp)
                                    .graphicsLayer {
                                        scaleX = diameterRatio * pinchX
                                        scaleY = diameterRatio * stretchY
                                        translationX = 0f
                                        translationY = avatarCenter.y - (restingPfpSizePx / 2f)
                                        alpha = photoAlpha
                                    }
                            ) {
                                RivoAvatar(
                                    name = displayName,
                                    photoUri = photoUri,
                                    forcePersonIcon = false,
                                    size = restingPfpSizeDp,
                                    modifier = Modifier.fillMaxSize(),
                                    shape = androidx.compose.ui.graphics.RectangleShape
                                )
                            }
                        }
                    }
                }
            }

            // Reverse-emergence tap hit-zone over the camera punch-hole when merged
            if (mergeProgress > 0.80f) {
                val hitSizeDp = 48.dp
                val hitHalfPx = with(density) { (hitSizeDp / 2f).toPx() }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (metaballCutoutCenter.x - hitHalfPx).roundToInt(),
                                (metaballCutoutCenter.y - hitHalfPx).roundToInt()
                            )
                        }
                        .size(hitSizeDp)
                        .zIndex(25f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onToggleAvatarMerge(false)
                        }
                )
            }
        }

        // ── Contact Name & Subtitle (Stage A centered -> Stage B bottom scrim -> Stage C fade) ──
        if (titleFade > 0.01f) {
            val restingNameTopDp = restingPfpTopDp + restingPfpSizeDp + 10.dp
            val expandedNameTopDp = expandedHeroHeightDp - 74.dp
            val nameTopDp = androidx.compose.ui.unit.lerp(restingNameTopDp, expandedNameTopDp, easeExpand)
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .zIndex(5f)
                    .padding(top = nameTopDp, start = 24.dp, end = 24.dp)
                    .graphicsLayer {
                        alpha = titleFade
                        translationY = if (expandProgress > 0.002f) 0f else (-rawScrollPx * 0.68f)
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = effectiveNameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (!subtitleText.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = effectiveSubtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        val headerGlassState = rememberMasterGlass3dState(backdrop = LocalLiquidGlassBackdrop.current)
        val isDarkHeader = headerGlassState.isDark
        val effectiveHeaderIconTint = if (headerGlassState.isFeatureToggledOn) {
            androidx.compose.ui.graphics.lerp(
                MaterialTheme.colorScheme.onSurface,
                Color.White,
                easeExpand
            )
        } else {
            androidx.compose.ui.graphics.lerp(baseFloatingTint, Color.White, easeExpand)
        }
        val scrolledFallbackBorderColor = if (isDarkHeader) {
            Color.White.copy(alpha = 0.14f)
        } else {
            Color.Black.copy(alpha = 0.08f)
        }

        // ── Pinned Top Controls: 3 separate floating elements (← Circle, Center PFP+Name Pill, ⋮ Circle) ──
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .zIndex(20f)
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 16.dp)
        ) {
            // 1. Top-left Circular Back Button
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (headerGlassState.isFeatureToggledOn) {
                                Modifier.applyElementLiquidBlur(
                                    state = headerGlassState,
                                    shape = CircleShape,
                                    shadow = { com.modiprincekr.thedialer.liquidglass.shadow.Shadow.Default },
                                    showOuterShadow = true
                                )
                            } else if (isEyeOsGlass) {
                                Modifier.eyeOsGlassCircle(
                                    overWallpaper = hasCustomBg || expandProgress > 0.25f || stickyProgress > 0.2f
                                )
                            } else {
                                Modifier
                                    .shadow(elevation = if (stickyProgress > 0.1f) 4.dp else 0.dp, shape = CircleShape)
                                    .clip(CircleShape)
                                    .background(topFloatingBg)
                                    .then(
                                        if (stickyProgress > 0.1f) {
                                            Modifier.border(0.5.dp, scrolledFallbackBorderColor, CircleShape)
                                        } else Modifier
                                    )
                            }
                        )
                )
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = effectiveHeaderIconTint
                    )
                }
            }

            // 2. Center Compact 32.dp PFP + Single-line Contact Name Pill (fades/slides in over 0.55f..1.0f)
            if (stickyProgress > 0.01f) {
                val centerPillShape = RoundedCornerShape(percent = 50)
                val centerPillSolidBg = when {
                    headerGlassState.isFeatureToggledOn || isEyeOsGlass -> Color.Transparent
                    isSaturatedActive -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val centerPillTextColor = when {
                    headerGlassState.isFeatureToggledOn || isEyeOsGlass -> MaterialTheme.colorScheme.onSurface
                    isSaturatedActive -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Surface(
                    shape = centerPillShape,
                    color = centerPillSolidBg,
                    tonalElevation = 0.dp,
                    shadowElevation = if (headerGlassState.isFeatureToggledOn || isEyeOsGlass) 0.dp else 4.dp,
                    border = if (!headerGlassState.isFeatureToggledOn && !isEyeOsGlass) {
                        BorderStroke(0.5.dp, scrolledFallbackBorderColor)
                    } else null,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 54.dp)
                        .heightIn(min = 44.dp)
                        .graphicsLayer {
                            alpha = stickyProgress * (if (showTopActionMenu) 0.15f else 1f)
                            translationY = (1f - stickyProgress) * with(density) { 10.dp.toPx() }
                        }
                        .then(
                            if (headerGlassState.isFeatureToggledOn) {
                                Modifier.applyElementLiquidBlur(
                                    state = headerGlassState,
                                    shape = centerPillShape,
                                    shadow = { com.modiprincekr.thedialer.liquidglass.shadow.Shadow.Default },
                                    showOuterShadow = true
                                )
                            } else if (isEyeOsGlass) {
                                Modifier.eyeOsGlassPill(
                                    overWallpaper = hasCustomBg || stickyProgress > 0.2f,
                                    elevated = true
                                )
                            } else Modifier
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CompositionLocalProvider(
                            com.modiprincekr.thedialer.view.components.LocalAvatarDisplayConfig provides contactAvatarConfig
                        ) {
                            RotatingPfpShapeContainer(
                                shapeKey = pfpShapeSetting,
                                shape = compactPfpShape,
                                animateRotation = animatePfpShape,
                                modifier = Modifier.size(32.dp)
                            ) {
                                RivoAvatar(
                                    name = displayName,
                                    photoUri = photoUri,
                                    forcePersonIcon = false,
                                    size = 32.dp,
                                    modifier = Modifier.fillMaxSize(),
                                    shape = androidx.compose.ui.graphics.RectangleShape
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = centerPillTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. Top-right Expandable Action Pill + Circular 3-Dot Overflow Button
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .zIndex(30f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                topActionMenuContent()
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .then(
                                if (headerGlassState.isFeatureToggledOn) {
                                    Modifier.applyElementLiquidBlur(
                                        state = headerGlassState,
                                        shape = CircleShape,
                                        shadow = { com.modiprincekr.thedialer.liquidglass.shadow.Shadow.Default },
                                        showOuterShadow = true
                                    )
                                } else if (isEyeOsGlass) {
                                    Modifier.eyeOsGlassCircle(
                                        overWallpaper = hasCustomBg || expandProgress > 0.25f || stickyProgress > 0.2f
                                    )
                                } else {
                                    Modifier
                                        .shadow(elevation = if (stickyProgress > 0.1f) 4.dp else 0.dp, shape = CircleShape)
                                        .clip(CircleShape)
                                        .background(topFloatingBg)
                                        .then(
                                            if (stickyProgress > 0.1f) {
                                                Modifier.border(0.5.dp, scrolledFallbackBorderColor, CircleShape)
                                            } else Modifier
                                        )
                                }
                            )
                    )
                    IconButton(onClick = onToggleActionMenu) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More actions",
                            tint = effectiveHeaderIconTint
                        )
                    }
                }
            }
        }
    }
}

/**
 * Builds a watertight concave hourglass / sand-clock cubic-Bezier silhouette connecting
 * the stationary camera punch-hole [cA] (radius [rA]) and the rising, elongated
 * avatar droplet [cB] (radius [rB], scaled by [pinchX] / [stretchY]).
 */
private fun buildSandClockMetaballPath(
    cA: Offset,
    rA: Float,
    cB: Offset,
    rB: Float,
    pinchX: Float,
    stretchY: Float,
    bridgeStrength: Float
): Path {
    val path = Path()
    val safeRa = rA.coerceAtLeast(0f)
    val rxB = (rB * pinchX).coerceAtLeast(0f)
    val ryB = (rB * stretchY).coerceAtLeast(0f)

    if (safeRa <= 0.5f && (rxB <= 0.5f || ryB <= 0.5f)) return path
    if (safeRa <= 0.5f) {
        path.addOval(Rect(cB.x - rxB, cB.y - ryB, cB.x + rxB, cB.y + ryB))
        return path
    }
    if (rxB <= 0.5f || ryB <= 0.5f) {
        path.addOval(Rect(cA.x - safeRa, cA.y - safeRa, cA.x + safeRa, cA.y + safeRa))
        return path
    }
    if (bridgeStrength <= 0.01f) {
        path.addOval(Rect(cB.x - rxB, cB.y - ryB, cB.x + rxB, cB.y + ryB))
        return path
    }

    val dx = cB.x - cA.x
    val dy = cB.y - cA.y
    val d = hypot(dx, dy)
    if (d <= 0.5f || d <= abs(safeRa - rxB) + 1.5f || d <= safeRa + ryB * 0.45f) {
        val bigRx = maxOf(safeRa, rxB)
        val bigRy = maxOf(safeRa, ryB)
        val cx = if (safeRa >= rxB) cA.x else cB.x
        val cy = if (safeRa >= rxB) cA.y else cB.y
        path.addOval(Rect(cx - bigRx, cy - bigRy, cx + bigRx, cy + bigRy))
        return path
    }

    val ux = dx / d
    val uy = dy / d
    val nx = -uy
    val ny = ux
    val piF = PI.toFloat()
    val radToDeg = 180f / piF
    val axisAngle = atan2(dy, dx)

    val thetaA = (0.76f + 0.28f * bridgeStrength).coerceIn(0.68f, 1.12f)
    val thetaB = (0.82f + 0.36f * bridgeStrength).coerceIn(0.72f, 1.24f)

    val aR = axisAngle + thetaA
    val aL = axisAngle - thetaA
    val pAR = Offset(cA.x + cos(aR) * rA, cA.y + sin(aR) * rA)
    val pAL = Offset(cA.x + cos(aL) * rA, cA.y + sin(aL) * rA)

    val bR = axisAngle + piF - thetaB
    val bL = axisAngle - piF + thetaB
    val pBR = Offset(cB.x + cos(bR) * rxB, cB.y + sin(bR) * ryB)
    val pBL = Offset(cB.x + cos(bL) * rxB, cB.y + sin(bL) * ryB)

    // Pinched hourglass waist width narrowing like sand flowing through an hourglass
    val gap = (d - safeRa - ryB).coerceAtLeast(0f)
    val gapRatio = (gap / (safeRa + ryB).coerceAtLeast(1f)).coerceIn(0f, 1.5f)
    val maxWaistW = (minOf(safeRa, rxB) * 0.90f).coerceAtLeast(0.5f)
    val minWaistW = minOf(safeRa * 0.26f, maxWaistW)
    val waistHalfW = (minOf(safeRa, rxB) * (0.30f + 0.50f * (1f - (gapRatio / 1.5f).coerceIn(0f, 1f))))
        .coerceIn(minWaistW, maxWaistW)

    val midFrac = 0.44f
    val midCenter = Offset(cA.x + dx * midFrac, cA.y + dy * midFrac)
    val wR = Offset(midCenter.x + nx * waistHalfW, midCenter.y + ny * waistHalfW)
    val wL = Offset(midCenter.x - nx * waistHalfW, midCenter.y - ny * waistHalfW)

    fun ellipseDecTangent(angle: Float, rx: Float, ry: Float): Offset {
        val tx = rx * sin(angle)
        val ty = -ry * cos(angle)
        val len = hypot(tx, ty).coerceAtLeast(1e-4f)
        return Offset(tx / len, ty / len)
    }

    val tanAR = Offset(cos(aR - piF * 0.5f), sin(aR - piF * 0.5f))
    val tanAL = Offset(cos(aL - piF * 0.5f), sin(aL - piF * 0.5f))
    val tanBR = ellipseDecTangent(bR, rxB, ryB)
    val tanBL = ellipseDecTangent(bL, rxB, ryB)

    val seg1R = hypot(wR.x - pAR.x, wR.y - pAR.y)
    val seg2R = hypot(pBR.x - wR.x, pBR.y - wR.y)
    val seg1L = hypot(wL.x - pAL.x, wL.y - pAL.y)
    val seg2L = hypot(pBL.x - wL.x, pBL.y - wL.y)

    val rCp1 = Offset(pAR.x + tanAR.x * (seg1R * 0.24f), pAR.y + tanAR.y * (seg1R * 0.24f))
    val rCp2 = Offset(wR.x - ux * (seg1R * 0.42f), wR.y - uy * (seg1R * 0.42f))
    val rCp3 = Offset(wR.x + ux * (seg2R * 0.42f), wR.y + uy * (seg2R * 0.42f))
    val rCp4 = Offset(pBR.x - tanBR.x * (seg2R * 0.30f), pBR.y - tanBR.y * (seg2R * 0.30f))

    val lCp1 = Offset(pBL.x + tanBL.x * (seg2L * 0.30f), pBL.y + tanBL.y * (seg2L * 0.30f))
    val lCp2 = Offset(wL.x + ux * (seg2L * 0.42f), wL.y + uy * (seg2L * 0.42f))
    val lCp3 = Offset(wL.x - ux * (seg1L * 0.42f), wL.y - uy * (seg1L * 0.42f))
    val lCp4 = Offset(pAL.x - tanAL.x * (seg1L * 0.24f), pAL.y - tanAL.y * (seg1L * 0.24f))

    val startB = bR * radToDeg
    val sweepB = (-2f * (piF - thetaB) * radToDeg).coerceIn(-359.5f, -0.5f)
    val startA = aL * radToDeg
    val sweepA = (-2f * (piF - thetaA) * radToDeg).coerceIn(-359.5f, -0.5f)

    path.moveTo(pAR.x, pAR.y)
    path.cubicTo(rCp1.x, rCp1.y, rCp2.x, rCp2.y, wR.x, wR.y)
    path.cubicTo(rCp3.x, rCp3.y, rCp4.x, rCp4.y, pBR.x, pBR.y)
    path.arcTo(
        rect = Rect(cB.x - rxB, cB.y - ryB, cB.x + rxB, cB.y + ryB),
        startAngleDegrees = startB,
        sweepAngleDegrees = sweepB,
        forceMoveTo = false
    )
    path.cubicTo(lCp1.x, lCp1.y, lCp2.x, lCp2.y, wL.x, wL.y)
    path.cubicTo(lCp3.x, lCp3.y, lCp4.x, lCp4.y, pAL.x, pAL.y)
    path.arcTo(
        rect = Rect(cA.x - rA, cA.y - rA, cA.x + rA, cA.y + rA),
        startAngleDegrees = startA,
        sweepAngleDegrees = sweepA,
        forceMoveTo = false
    )
    path.close()
    return path
}

private fun buildClickableAnnotatedString(text: String): AnnotatedString {
    val urlPattern = android.util.Patterns.WEB_URL
    return buildAnnotatedString {
        var lastIdx = 0
        val matcher = urlPattern.matcher(text)
        while (matcher.find()) {
            val start = matcher.start()
            val end = matcher.end()
            append(text.substring(lastIdx, start))
            val rawUrl = matcher.group()
            val fullUrl = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl else "https://$rawUrl"
            val link = LinkAnnotation.Url(
                url = fullUrl,
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = Color(0xFF1E88E5),
                        textDecoration = TextDecoration.Underline
                    )
                )
            )
            withLink(link) {
                append(rawUrl)
            }
            lastIdx = end
        }
        append(text.substring(lastIdx))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DescriptionEditorDialog(
    contactName: String,
    initialDescription: String,
    accounts: List<ContactAccountInfo> = emptyList(),
    initialSelectedAccount: ContactAccountInfo? = null,
    onSave: (note: String, targetAccount: ContactAccountInfo?, updateAll: Boolean) -> Unit,
    onDelete: (targetAccount: ContactAccountInfo?, updateAll: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialDescription) { mutableStateOf(initialDescription) }
    val writableAccounts = remember(accounts) { accounts.filter { !it.isReadOnly } }
    var updateAllLinkedAccounts by remember(initialSelectedAccount) {
        mutableStateOf(initialSelectedAccount == null)
    }
    var selectedTarget by remember(initialSelectedAccount) {
        mutableStateOf(initialSelectedAccount)
    }
    var showAccountPickerDialog by remember { mutableStateOf(false) }

    val sheetGlass = rememberBottomSheetGlassState()
    ModalBottomSheet(
        onDismissRequest = {
            onSave(text.trim(), selectedTarget, updateAllLinkedAccounts)
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (sheetGlass.isFeatureToggledOn) Color.Transparent else MaterialTheme.colorScheme.surface
    ) {
        com.modiprincekr.thedialer.view.theme.ProvideScaledDensity {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .rivoGlassSheetSurface(sheetGlass)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Description (Synced Notes)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Syncs with Gmail & Microsoft Exchange",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (initialDescription.isNotBlank()) {
                            IconButton(onClick = { onDelete(selectedTarget, updateAllLinkedAccounts) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete Description",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        Button(
                            onClick = { onSave(text.trim(), selectedTarget, updateAllLinkedAccounts) },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Save") }
                    }
                }

                if (writableAccounts.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    val (storageTitle, storageSubtitle, storageIcon) = remember(
                        writableAccounts,
                        selectedTarget,
                        updateAllLinkedAccounts
                    ) {
                        val locationNames = writableAccounts.map { it.displayName }.distinct()
                        val allLocationsText = if (locationNames.isNotEmpty()) locationNames.joinToString(", ") else "Device Storage"
                        if (updateAllLinkedAccounts || selectedTarget == null) {
                            Triple("Edit Location", "Present in: $allLocationsText", Icons.Default.Storage)
                        } else {
                            Triple("Edit Location", "Editing only in: ${selectedTarget?.displayName ?: ""}", Icons.Default.Edit)
                        }
                    }

                    RivoExpressiveCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAccountPickerDialog = true }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    storageIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = storageTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = storageSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { showAccountPickerDialog = true },
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Change")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp),
                    placeholder = { Text("Enter contact description / notes...") },
                    shape = RoundedCornerShape(16.dp),
                    minLines = 6
                )
            }
        }
    }

    if (showAccountPickerDialog) {
        Dialog(onDismissRequest = { showAccountPickerDialog = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        "Edit location",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                    )

                    val distinctWritableAccounts = remember(writableAccounts) {
                        writableAccounts.distinctBy { (it.accountType ?: "") to (it.accountName ?: "") }
                    }

                    if (distinctWritableAccounts.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    updateAllLinkedAccounts = true
                                    selectedTarget = null
                                    showAccountPickerDialog = false
                                }
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "All locations (${distinctWritableAccounts.size})",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Edit across all accounts by default (Recommended)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (updateAllLinkedAccounts && selectedTarget == null) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }

                    distinctWritableAccounts.forEach { acc ->
                        val isSelected = !updateAllLinkedAccounts && selectedTarget?.let {
                            it.rawContactId == acc.rawContactId ||
                            ((it.accountType ?: "") == (acc.accountType ?: "") && (it.accountName ?: "") == (acc.accountName ?: ""))
                        } == true
                        val icon: androidx.compose.ui.graphics.vector.ImageVector = when {
                            acc.isSim -> Icons.Default.SimCard
                            acc.accountType?.contains("google", ignoreCase = true) == true -> Icons.Default.AccountCircle
                            acc.accountType != null -> Icons.Default.Sync
                            else -> Icons.Default.PhoneAndroid
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedTarget = acc
                                    updateAllLinkedAccounts = false
                                    showAccountPickerDialog = false
                                    if (text.isBlank() && !acc.description.isNullOrBlank()) {
                                        text = acc.description
                                    }
                                }
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(acc.displayName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                if (!acc.accountName.isNullOrBlank()) {
                                    Text(
                                        acc.accountName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}