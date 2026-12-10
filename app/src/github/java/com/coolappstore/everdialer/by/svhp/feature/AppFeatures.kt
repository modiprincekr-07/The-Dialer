package com.coolappstore.everdialer.by.svhp.feature

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.coolappstore.evercallrecorder.by.svhp.data.AppPreferences
import com.coolappstore.evercallrecorder.by.svhp.data.recordings.RecordingDirection
import com.coolappstore.evercallrecorder.by.svhp.data.recordings.RecordingMetadata
import com.coolappstore.evercallrecorder.by.svhp.integrations.shizuku.ShizukuConnectionManager
import com.coolappstore.evercallrecorder.by.svhp.onboarding.OnboardingSession
import com.coolappstore.evercallrecorder.by.svhp.services.call.CallRecordingComponentGuard
import com.coolappstore.evercallrecorder.by.svhp.services.call.CallSessionManager
import com.coolappstore.evercallrecorder.by.svhp.services.recording.RecordingForegroundService
import com.coolappstore.evercallrecorder.by.svhp.services.recording.RecordingNotificationHelper
import com.coolappstore.evercallrecorder.by.svhp.system.storage.SafHelper
import com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.HomeViewModel
import com.coolappstore.evercallrecorder.by.svhp.utils.AppLogger
import com.coolappstore.evercallrecorder.by.svhp.utils.RecordingFileNameFormatter
import com.modiprincekr.thedialer.controller.ShizukuPcmStream
import com.modiprincekr.thedialer.controller.VideoRecordingOutput
import com.modiprincekr.thedialer.controller.util.UpdateNotificationManager
import com.modiprincekr.thedialer.modal.data.RecordingItem
import kotlinx.coroutines.delay

object AppFeatures {
    val isCallRecorderAvailable: Boolean = true
    val isNetworkSwitchAvailable: Boolean = true
    val isVolumeDndAvailable: Boolean = true
    val isUpdaterAvailable: Boolean = true
    val showAndroid14WelcomeDialog: Boolean = true
    val installedBuildName: String = "GitHub"
    val isFdroidOrPlay: Boolean = false
    val isDonationAvailable: Boolean = true
    val isPlayStore: Boolean = false

    fun init(application: Application) {
        try {
            AppLogger.init(application.applicationContext)
            OnboardingSession.skipped = false
            CallRecordingComponentGuard.sync(application.applicationContext)
        } catch (_: Throwable) {}
    }

    fun onCallAnswered(context: Context) {
        try {
            CallSessionManager.getInstance(context).notifyCallAnsweredInDialer()
        } catch (_: Throwable) {}
    }

    fun updateMultiCall(context: Context, number2: String, isMerged: Boolean) {
        try {
            CallSessionManager.getInstance(context).updateMultiCall(number2, isMerged)
        } catch (_: Throwable) {}
    }

    fun toggleManualRecording(context: Context, isCurrentlyRecording: Boolean = false) {
        try {
            val action = if (isCurrentlyRecording) {
                RecordingForegroundService.ACTION_STOP_RECORDING
            } else {
                RecordingForegroundService.ACTION_MANUAL_START
            }
            context.startService(Intent(context, RecordingForegroundService::class.java).setAction(action))
        } catch (_: Throwable) {}
    }

    fun startVoiceRecording(context: Context, callerName: String = "WhatsApp Call") {
        try {
            ensurePrivateStorageMode(context)
            val intent = Intent(context, RecordingForegroundService::class.java).apply {
                action = RecordingForegroundService.ACTION_START_RECORDING
                val meta = RecordingMetadata(
                    rawPhoneNumber = callerName.ifBlank { "WhatsApp Call" },
                    direction = RecordingDirection.OUTGOING,
                    isEnriched = true,
                    isCrossCountry = false,
                    sourceApp = "WhatsApp"
                )
                putExtra(RecordingMetadata.EXTRA_METADATA, meta)
                putExtra(RecordingForegroundService.EXTRA_ALLOW_MANUAL_BUBBLE_RECORD, true)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (_: Throwable) {}
    }

    suspend fun startShizukuVoipPcmStream(
        context: Context,
        preferredSampleRate: Int = 48000
    ): ShizukuPcmStream? {
        if (!ShizukuConnectionManager.isAvailable() || !ShizukuConnectionManager.hasPermission(context)) {
            return null
        }
        val manager = ShizukuConnectionManager(context.applicationContext)
        return try {
            val service = manager.getShellService()
            val debug = AppPreferences(context).isDebugEnabled()
            var pfd = runCatching {
                service.startPcmCapture(preferredSampleRate, true, debug, AppLogger.callback)
            }.getOrNull()
            if (pfd == null && runCatching { service.isPcmCapturing() }.getOrDefault(false)) {
                delay(300)
                pfd = runCatching {
                    service.startPcmCapture(preferredSampleRate, true, debug, AppLogger.callback)
                }.getOrNull()
            }
            if (pfd == null) {
                runCatching { manager.unbind() }
                null
            } else {
                ShizukuPcmStream(pfd) {
                    runCatching { service.stopPcmCapture() }
                    runCatching { manager.unbind() }
                }
            }
        } catch (t: Throwable) {
            AppLogger.w("AppFeatures", "Failed to start Shizuku VoIP PCM stream: ${t.message}")
            runCatching { manager.unbind() }
            null
        }
    }

    fun createVideoRecordingOutput(context: Context, callerName: String): VideoRecordingOutput? {
        return try {
            ensurePrivateStorageMode(context)
            val prefs = AppPreferences(context)
            val meta = RecordingMetadata(
                rawPhoneNumber = callerName.ifBlank { "WhatsApp Video" },
                direction = RecordingDirection.OUTGOING,
                isEnriched = true,
                isCrossCountry = false,
                sourceApp = "WhatsApp"
            )
            val fileName = RecordingFileNameFormatter.formatFileNameWithExtension(
                context = context,
                metadata = meta,
                extension = ".mp4"
            )
            val safResult = SafHelper.createAudioFile(context, prefs, fileName, "video/mp4") ?: return null
            val directFile = SafHelper.privateFileFromUri(context, safResult.uri)
            VideoRecordingOutput(
                uri = safResult.uri,
                descriptor = safResult.descriptor,
                displayName = safResult.displayName,
                directFile = directFile
            )
        } catch (t: Throwable) {
            AppLogger.e("AppFeatures", "Failed to create video recording output: ${t.message}", t)
            null
        }
    }

    fun deleteVideoRecordingOutput(context: Context, output: VideoRecordingOutput) {
        runCatching { output.descriptor.close() }
        runCatching { SafHelper.deleteRecording(context, output.uri) }
        runCatching {
            val f = output.directFile
            if (f != null && f.exists()) f.delete()
        }
    }

    fun notifyPostVideoRecording(context: Context, output: VideoRecordingOutput, callerName: String) {
        runCatching {
            val meta = RecordingMetadata(
                rawPhoneNumber = callerName.ifBlank { "WhatsApp Video" },
                direction = RecordingDirection.OUTGOING,
                isEnriched = true,
                isCrossCountry = false,
                sourceApp = "WhatsApp"
            )
            RecordingNotificationHelper(context).showPostCallNotification(output.uri, meta)
        }
    }

    fun stopVoiceRecording(context: Context) {
        try {
            val intent = Intent(context, RecordingForegroundService::class.java).apply {
                action = RecordingForegroundService.ACTION_STOP_RECORDING
            }
            context.startService(intent)
        } catch (_: Throwable) {}
    }

    fun isCurrentlyRecordingFlow(): kotlinx.coroutines.flow.StateFlow<Boolean> =
        RecordingForegroundService.isRecordingActiveFlow

    fun openRecorderMainActivity(context: Context) {
        try {
            context.startActivity(Intent(context, com.coolappstore.evercallrecorder.by.svhp.MainActivity::class.java))
        } catch (_: Throwable) {}
    }

    fun syncCallRecordingComponentGuard(context: Context) {
        try {
            CallRecordingComponentGuard.sync(context)
        } catch (_: Throwable) {}
    }

    fun isCallRecordingEnabled(context: Context): Boolean =
        runCatching { AppPreferences(context).isCallRecordingEnabled() }.getOrDefault(false)

    fun setCallRecordingEnabled(context: Context, enabled: Boolean) {
        runCatching {
            val appPrefs = AppPreferences(context)
            if (enabled) {
                appPrefs.setDisclaimerAccepted(true)
            }
            appPrefs.setCallRecordingEnabled(enabled)
        }
    }

    fun isShizukuInstalled(context: Context): Boolean =
        runCatching { ShizukuConnectionManager.getPackageName(context) != null }.getOrDefault(false)

    fun isShizukuRunning(): Boolean =
        runCatching { ShizukuConnectionManager.isAvailable() }.getOrDefault(false)

    fun hasShizukuPermission(context: Context): Boolean =
        runCatching { ShizukuConnectionManager.hasPermission(context) }.getOrDefault(false)

    fun requestShizukuPermission(context: Context): Boolean {
        if (!isShizukuRunning()) return false
        return runCatching {
            if (!ShizukuConnectionManager.hasPermission(context)) {
                ShizukuConnectionManager.requestPermission()
            }
            true
        }.getOrDefault(false)
    }

    fun observeShizukuPermissionResult(onResult: (Boolean) -> Unit): () -> Unit {
        val holder = runCatching {
            val shizukuCls = Class.forName("rikka.shizuku.Shizuku")
            val listenerCls = Class.forName("rikka.shizuku.Shizuku\$OnRequestPermissionResultListener")
            val proxy = java.lang.reflect.Proxy.newProxyInstance(
                listenerCls.classLoader,
                arrayOf(listenerCls)
            ) { _, method, args ->
                if (method.name == "onRequestPermissionResult" && args != null && args.size >= 2) {
                    val grantResult = args[1] as? Int ?: -1
                    onResult(grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED)
                }
                null
            }
            shizukuCls.getMethod("addRequestPermissionResultListener", listenerCls).invoke(null, proxy)
            Triple(shizukuCls, listenerCls, proxy)
        }.getOrNull()
        return {
            if (holder != null) {
                runCatching {
                    holder.first.getMethod("removeRequestPermissionResultListener", holder.second)
                        .invoke(null, holder.third)
                }
            }
        }
    }

    fun openShizukuApp(context: Context): Boolean {
        val pkg = runCatching { ShizukuConnectionManager.getPackageName(context) }.getOrNull() ?: return false
        return runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } ?: return false
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    // Recorder notifications preferences
    fun isRecordingNotificationsEnabled(context: Context): Boolean = AppPreferences(context).isRecordingNotificationsEnabled()
    fun setRecordingNotificationsEnabled(context: Context, enabled: Boolean) = AppPreferences(context).setRecordingNotificationsEnabled(enabled)
    fun isPostRecordingNotificationEnabled(context: Context): Boolean = AppPreferences(context).isPostRecordingFileActionsNotificationEnabled()
    fun setPostRecordingNotificationEnabled(context: Context, enabled: Boolean) = AppPreferences(context).setPostRecordingFileActionsNotificationEnabled(enabled)
    fun isShowToastsEnabled(context: Context): Boolean = AppPreferences(context).isShowToastsEnabled()
    fun setShowToastsEnabled(context: Context, enabled: Boolean) = AppPreferences(context).setShowToastsEnabled(enabled)

    // Network switcher
    fun openNetworkSwitch(context: Context) {
        try {
            context.startActivity(Intent(context, com.supernova.networkswitch.presentation.ui.activity.MainActivity::class.java))
        } catch (_: Throwable) {}
    }

    fun reloadNetworkSwitchStores(context: Context) {
        try {
            com.supernova.networkswitch.util.MasterSwitchStore.reload(context)
            com.supernova.networkswitch.util.AutomationSwitchStore.reload(context)
        } catch (_: Throwable) {}
    }

    fun updateNetworkSwitchNotification(context: Context) {
        try {
            com.supernova.networkswitch.service.AutomationService.updateNotification(context)
        } catch (_: Throwable) {}
    }

    fun isNetworkSwitchNotificationsEnabled(context: Context): Boolean = com.supernova.networkswitch.util.AutomationSwitchStore.areNotificationsEnabled(context)
    fun setNetworkSwitchNotificationsEnabled(context: Context, enabled: Boolean) {
        try {
            com.supernova.networkswitch.util.AutomationSwitchStore.setNotificationsEnabled(context, enabled)
            com.supernova.networkswitch.service.AutomationService.updateNotification(context)
        } catch (_: Throwable) {}
    }

    // Updater
    fun checkUpdatesAndNotify(context: Context) {
        try {
            UpdateNotificationManager.checkUpdatesAndNotify(context)
        } catch (_: Throwable) {}
    }

    fun scheduleUpdateCheck(context: Context) {
        try {
            UpdateNotificationManager.scheduleUpdateCheck(context)
        } catch (_: Throwable) {}
    }

    fun cancelUpdateCheck(context: Context) {
        try {
            UpdateNotificationManager.cancelUpdateCheck(context)
        } catch (_: Throwable) {}
    }

    fun getPrivateStorageDir(context: Context): java.io.File =
        com.coolappstore.evercallrecorder.by.svhp.system.storage.SafHelper.getPrivateStorageDir(context)

    fun getPrivateStorageAuthority(context: Context): String =
        com.coolappstore.evercallrecorder.by.svhp.system.storage.SafHelper.getPrivateStorageAuthority(context)

    fun getRecordingFolderUri(context: Context): android.net.Uri? =
        AppPreferences(context).getRecordingFolderUri()

    fun ensurePrivateStorageMode(context: Context) {
        try {
            val prefs = AppPreferences(context)
            if (prefs.getStorageMode() == null) {
                prefs.setStorageMode(AppPreferences.StorageMode.PRIVATE)
            }
        } catch (_: Throwable) {}
    }

    @Composable
    fun rememberRecordings(): State<List<RecordingItem>> {
        val vm: HomeViewModel = viewModel()
        val rawState = vm.allRecordings.collectAsState()
        return androidx.compose.runtime.remember(rawState.value) {
            val list = rawState.value.map { item ->
                RecordingItem(
                    uri = item.uri,
                    displayName = item.displayName,
                    phoneNumber = item.phoneNumber,
                    contactName = item.contactName,
                    direction = item.direction,
                    date = item.date,
                    sizeBytes = item.sizeBytes,
                    durationMs = item.durationMs,
                    extension = item.extension,
                    isFavourite = item.isFavourite,
                    noteText = item.noteText,
                    contactId = item.contactId,
                    photoUri = item.photoUri,
                    secondPhoneNumber = item.secondPhoneNumber,
                    secondContactName = item.secondContactName,
                    secondPhotoUri = item.secondPhotoUri,
                    secondContactId = item.secondContactId,
                    isMultiCall = item.isMultiCall,
                    isMergedCall = item.isMergedCall
                )
            }
            androidx.compose.runtime.mutableStateOf(list)
        }
    }
}
