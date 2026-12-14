package com.modiprincekr.thedialer.controller.util

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.SystemClock
import androidx.annotation.RawRes
import com.modiprincekr.thedialer.R
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLongArray
import kotlin.math.pow

/**
 * Distinct tactile UI sound channels ported from Orion Store's SFX architecture.
 */
enum class UiSoundEvent(
    val prefKey: String?,
    @RawRes val rawRes: Int,
    val minGapMs: Long
) {
    CLICK_TAP(PreferenceManager.KEY_UI_SOUND_CLICK_TAP, R.raw.orion_sfx_click, 95L),
    TAB_PILL_SWITCH(PreferenceManager.KEY_UI_SOUND_TAB_PILL_SWITCH, R.raw.orion_sfx_tab_tick, 55L),
    CAROUSEL_SWIPE(PreferenceManager.KEY_UI_SOUND_CAROUSEL_SWIPE, R.raw.orion_sfx_carousel_swipe, 130L),
    PULL_TO_REFRESH(PreferenceManager.KEY_UI_SOUND_PULL_TO_REFRESH, R.raw.orion_sfx_pull_refresh, 160L),
    SEARCH_FOCUS(PreferenceManager.KEY_UI_SOUND_SEARCH_FOCUS, R.raw.orion_sfx_search_focus, 350L),
    SHEET_DIALOG_POP(PreferenceManager.KEY_UI_SOUND_SHEET_DIALOG_POP, R.raw.orion_sfx_sheet_pop, 140L),
    FAVORITE_STAR(PreferenceManager.KEY_UI_SOUND_FAVORITE_STAR, R.raw.orion_sfx_favorite_star, 160L),
    ACTION_FEEDBACK(PreferenceManager.KEY_UI_SOUND_ACTION_FEEDBACK, R.raw.orion_sfx_action_feedback, 150L),
    VOLUME_TICK(null, R.raw.orion_sfx_volume_tick, 65L),
}

/**
 * Low-latency UI sound effects engine backed by a preloaded [SoundPool] using
 * [AudioAttributes.USAGE_ASSISTANCE_SONIFICATION] and [AudioAttributes.CONTENT_TYPE_SONIFICATION].
 */
object UiSoundManager {
    /** Delay non-tap preloads slightly so cold-start frame rendering stays uncontended. */
    private const val SFX_PRELOAD_DELAY_MS = 1500L
    private val IS_ROBOLECTRIC = "robolectric".equals(Build.FINGERPRINT, ignoreCase = true)

    private val loader = Executors.newSingleThreadExecutor { r ->
        Thread(r, "dialer-sfx-loader").apply { isDaemon = true }
    }
    private val player = Executors.newSingleThreadExecutor { r ->
        Thread(r, "dialer-sfx-player").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY
        }
    }

    private val lastAt = AtomicLongArray(UiSoundEvent.entries.size)
    private val soundIds = ConcurrentHashMap<Int, Int>()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()

    @Volatile
    private var pool: SoundPool? = null

    @Volatile
    private var initialized = false

    @Volatile
    private var clickSuppressUntil = 0L

    @Volatile
    private var activeClickStream = 0

    @Volatile
    private var audioManager: AudioManager? = null

    @Volatile
    private var notificationManager: NotificationManager? = null

    /** Preloads UI sound buffers off the main thread. */
    fun init(context: Context) {
        if (IS_ROBOLECTRIC || initialized) return
        val appCtx = context.applicationContext
        synchronized(this) {
            if (initialized) return
            initialized = true
        }
        audioManager = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        notificationManager = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        loader.execute {
            runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val sp = SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(attrs)
                    .build()
                sp.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) loaded += sampleId
                }
                pool = sp

                val allRes = UiSoundEvent.entries.map { it.rawRes }.distinct()
                val primaryRes = listOf(
                    UiSoundEvent.CLICK_TAP.rawRes,
                    UiSoundEvent.TAB_PILL_SWITCH.rawRes
                ).distinct()

                primaryRes.forEach { resId ->
                    soundIds[resId] = sp.load(appCtx, resId, 1)
                }
                val deferredRes = allRes.filterNot { it in primaryRes }
                if (deferredRes.isNotEmpty()) {
                    runCatching { Thread.sleep(SFX_PRELOAD_DELAY_MS) }
                    deferredRes.forEach { resId ->
                        soundIds[resId] = sp.load(appCtx, resId, 1)
                    }
                }
            }
        }
    }

    /** True while an active voice/VoIP call is using the audio path. */
    fun isInActiveCall(context: Context? = null): Boolean {
        val am = audioManager ?: (context?.applicationContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)
        val mode = am?.mode ?: AudioManager.MODE_NORMAL
        return mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
    }

    /** True while the phone is on silent/vibrate, or Do Not Disturb is filtering sounds. */
    private fun phoneIsQuiet(context: Context? = null): Boolean {
        val am = audioManager ?: (context?.applicationContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)
        val nm = notificationManager ?: (context?.applicationContext?.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
        val ringer = am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        val filter = nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
        return ringer != AudioManager.RINGER_MODE_NORMAL ||
            (filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
    }

    private fun prefsOf(context: Context) =
        context.applicationContext.getSharedPreferences("rivo_prefs", Context.MODE_PRIVATE)

    fun isSoundEffectsEnabled(context: Context): Boolean =
        prefsOf(context).getBoolean(PreferenceManager.KEY_UI_SOUND_ENABLED, true)

    fun isRespectSilentAndDnd(context: Context): Boolean =
        prefsOf(context).getBoolean(PreferenceManager.KEY_UI_SOUND_RESPECT_SILENT_DND, true)

    fun getSoundVolume(context: Context): Float =
        prefsOf(context).getFloat(
            PreferenceManager.KEY_UI_SOUND_VOLUME,
            PreferenceManager.DEFAULT_UI_SOUND_VOLUME
        ).coerceIn(0f, 1f)

    fun isEventEnabled(context: Context, event: UiSoundEvent): Boolean {
        val sp = prefsOf(context)
        if (!sp.getBoolean(PreferenceManager.KEY_UI_SOUND_ENABLED, true)) return false
        val key = event.prefKey ?: return true
        return sp.getBoolean(key, true)
    }

    fun shouldSuppressSystemClickSounds(context: Context): Boolean {
        val sp = prefsOf(context)
        return sp.getBoolean(PreferenceManager.KEY_UI_SOUND_ENABLED, true) &&
            sp.getBoolean(PreferenceManager.KEY_UI_SOUND_CLICK_TAP, true)
    }

    /**
     * Plays [event] if enabled and allowed by call safety + silent/DND guards.
     * When [preview] is true (used in Settings), individual toggles and Silent/DND checks are
     * bypassed so the user can sample any sound, while active-call safety remains enforced.
     */
    fun play(
        context: Context,
        event: UiSoundEvent,
        preview: Boolean = false,
        volumeOverride: Float? = null
    ) {
        if (IS_ROBOLECTRIC) return
        if (!initialized) init(context)
        // Active Call Safety Guard: never play UI sounds into an active voice or VoIP call.
        if (isInActiveCall(context)) return

        val vol = (volumeOverride ?: getSoundVolume(context)).coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        if (!preview && !isEventEnabled(context, event)) return
        if (!preview && isRespectSilentAndDnd(context) && phoneIsQuiet(context)) return

        val sp = pool ?: return
        val sid = soundIds[event.rawRes] ?: return
        if (sid !in loaded) return

        val now = SystemClock.elapsedRealtime()
        if (!preview && event == UiSoundEvent.CLICK_TAP && now < clickSuppressUntil) return

        val idx = event.ordinal
        val prev = lastAt.get(idx)
        if (!preview && now - prev < event.minGapMs) return
        if (!lastAt.compareAndSet(idx, prev, now)) return

        // Suppress trailing CLICK_TAP briefly when a higher-priority cue fires.
        if (!preview && event !in setOf(UiSoundEvent.CLICK_TAP, UiSoundEvent.CAROUSEL_SWIPE, UiSoundEvent.VOLUME_TICK)) {
            clickSuppressUntil = now + 150L
        }

        val gain = vol.toDouble().pow(1.4).toFloat().coerceIn(0f, 1f)
        player.execute {
            runCatching {
                if (event == UiSoundEvent.CLICK_TAP || event == UiSoundEvent.TAB_PILL_SWITCH) {
                    if (activeClickStream != 0) sp.stop(activeClickStream)
                    activeClickStream = sp.play(sid, gain, gain, 1, 0, 1f)
                } else {
                    if (event != UiSoundEvent.VOLUME_TICK && activeClickStream != 0) {
                        sp.stop(activeClickStream)
                        activeClickStream = 0
                    }
                    sp.play(sid, gain, gain, 2, 0, 1f)
                }
            }
        }
    }
}
