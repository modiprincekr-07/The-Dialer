package com.modiprincekr.thedialer.controller.util

import android.content.Context
import android.content.SharedPreferences
import com.modiprincekr.thedialer.modal.data.Contact
import com.modiprincekr.thedialer.modal.`interface`.IContactsRepository
import com.modiprincekr.thedialer.modal.repository.ContactsRepository
import org.json.JSONArray
import org.json.JSONObject
import org.koin.core.context.GlobalContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import com.coolappstore.everdialer.by.svhp.feature.AppFeatures

object BackupManager {

    data class BackupContents(
        val hasSettings: Boolean = false,
        val hasCallingCards: Boolean = false,
        val hasNotes: Boolean = false,
        val hasContactGroups: Boolean = false,
        val hasRecordings: Boolean = false,
        val hasContacts: Boolean = false,
        val hasCallLogs: Boolean = false,
        val hasSms: Boolean = false,
        val hasLiquidGlass: Boolean = false,
        val hasAlternateNumbers: Boolean = false
    ) {
        val hasAny: Boolean
            get() = hasSettings || hasCallingCards || hasNotes || hasContactGroups || hasRecordings || hasContacts || hasCallLogs || hasSms || hasLiquidGlass || hasAlternateNumbers
    }

    const val PREFS_RIVO = "rivo_prefs"
    const val PREFS_RECORDER = "evercallrecorder_prefs"
    const val PREFS_RECORDER_FAV = "home_favourites"
    const val PREFS_RECORDER_NOTES = "recording_notes"
    const val PREFS_RECORDER_SORT = "sort_config"
    const val PREFS_RECORDER_DURATION = "recording_duration"
    const val PREFS_NS_MASTER = "network_switch_master_switch"
    const val PREFS_NS_AUTO = "network_switch_automation_flags"
    const val PREFS_MISSED_CALL_DURATION = "missed_call_durations"
    const val PREFS_WIDGET = "recent_calls_widget_prefs"
    const val PREFS_DIRECT_CALL_WIDGET = "direct_call_widget_prefs"
    const val PREFS_CONTACT_INFO_WIDGET = "contact_info_widget_prefs"
    const val PREFS_ALTERNATE_NUMBERS = "alternate_numbers_prefs"
    const val PREFS_MULTI_CALL_RECORDS = "multi_call_records_store"
    const val PREFS_UPDATE = "app_update_prefs"
    const val PREFS_SMS_BIN = "sms_bin_prefs"

    val KNOWN_PREFS = listOf(
        PREFS_RIVO,
        PREFS_RECORDER,
        PREFS_RECORDER_FAV,
        PREFS_RECORDER_NOTES,
        PREFS_RECORDER_SORT,
        PREFS_RECORDER_DURATION,
        PREFS_NS_MASTER,
        PREFS_NS_AUTO,
        PREFS_MISSED_CALL_DURATION,
        PREFS_WIDGET,
        PREFS_DIRECT_CALL_WIDGET,
        PREFS_CONTACT_INFO_WIDGET,
        PREFS_ALTERNATE_NUMBERS,
        PREFS_MULTI_CALL_RECORDS,
        PREFS_UPDATE,
        PREFS_SMS_BIN
    )

    fun getBackupDir(context: Context): File {
        val dir = File(context.getExternalFilesDir(null), "Backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getBackgroundsDir(context: Context): File {
        val dir = File(context.filesDir, "backgrounds")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getContactMediaDir(context: Context): File {
        val dir = File(context.filesDir, "contact_media")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getContactGifsDir(context: Context): File {
        val dir = File(context.filesDir, "contact_gifs")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun isCallingCardKey(key: String): Boolean {
        return key.startsWith("contact_") ||
                key.endsWith("_media_bg") ||
                key.endsWith("_gif_bg") ||
                key.startsWith("incoming_") ||
                key.startsWith("ongoing_") ||
                key.startsWith("call_ui_") ||
                key.startsWith("caller_ui_") ||
                key.startsWith("banner_") ||
                key.startsWith("show_incoming_") ||
                key.startsWith("show_ongoing_") ||
                key.startsWith("show_fullscreen_") ||
                key.startsWith("dialpad_bg_") ||
                key.startsWith("dialpad_button_") ||
                key.startsWith("sms_custom_") ||
                key.startsWith("sms_chat_") ||
                key.startsWith("pfp_") ||
                key.endsWith("_pfp_shape") ||
                key.endsWith("_pfp_shape_animate") ||
                key.endsWith("_pfp_shape_size") ||
                key.endsWith("_pfp_shape_bg_size") ||
                key == PreferenceManager.KEY_SHOW_INCOMING_CALL_UI ||
                key == PreferenceManager.KEY_SHOW_CALLER_UI ||
                key == PreferenceManager.KEY_SHOW_FULL_SCREEN_INCOMING_ON_ANY_APPS ||
                key == PreferenceManager.KEY_SHOW_ONGOING_CALL_UI_WHEN_ANSWERED ||
                key == PreferenceManager.KEY_SHOW_ONGOING_CALL_UI_ON_LOCKSCREEN_WHEN_ANSWERED ||
                key == PreferenceManager.KEY_CALL_UI_ORDER
    }

    fun isContactGroupKey(key: String): Boolean {
        return key == PreferenceManager.KEY_CONTACT_GROUPS ||
                key == PreferenceManager.KEY_HIDDEN_CONTACT_GROUPS
    }

    fun isAppLookKey(key: String): Boolean {
        return key == PreferenceManager.KEY_APP_LOOK ||
                key.startsWith(PreferenceManager.KEY_SKIN_PROFILE_PREFIX) ||
                key == PreferenceManager.KEY_OXYGEN_SPECULAR_GLOW ||
                key == PreferenceManager.KEY_APP_BAR_MODE ||
                key == PreferenceManager.KEY_EYEOS_TAB_BAR_SURFACE ||
                key == PreferenceManager.KEY_EYEOS_TAB_BAR_SHAPE ||
                key == PreferenceManager.KEY_EYEOS_LIQUID_GLASS
    }

    private fun sanitizeAppLookValue(key: String, raw: String): String = when (key) {
        PreferenceManager.KEY_APP_LOOK -> when (raw) {
            PreferenceManager.APP_LOOK_FROSTED_EYEOS_GLASS,
            PreferenceManager.APP_LOOK_MATERIAL_EXPRESSIVE,
            PreferenceManager.APP_LOOK_OXYGEN_OS -> raw
            else -> PreferenceManager.APP_LOOK_THE_DIALER
        }
        PreferenceManager.KEY_APP_BAR_MODE ->
            if (raw == PreferenceManager.APP_BAR_MODE_COMPACT) raw else PreferenceManager.APP_BAR_MODE_ONE_HANDED
        PreferenceManager.KEY_EYEOS_TAB_BAR_SURFACE ->
            if (raw == PreferenceManager.EYEOS_TAB_SURFACE_GLASS) raw else PreferenceManager.EYEOS_TAB_SURFACE_NORMAL
        PreferenceManager.KEY_EYEOS_TAB_BAR_SHAPE ->
            if (raw == PreferenceManager.EYEOS_TAB_SHAPE_NORMAL) raw else PreferenceManager.EYEOS_TAB_SHAPE_PILL
        else -> raw
    }

    private fun sanitizeAlphabetScrollbarStyle(raw: String): String =
        if (raw == PreferenceManager.ALPHABET_SCROLLBAR_STYLE_SNAKEY) {
            PreferenceManager.ALPHABET_SCROLLBAR_STYLE_SNAKEY
        } else {
            PreferenceManager.ALPHABET_SCROLLBAR_STYLE_NORMAL
        }

    private fun sanitizeRecentsFavouritesStartupState(raw: String): String = when (raw) {
        PreferenceManager.RECENTS_FAVS_STARTUP_ALWAYS_COLLAPSED,
        PreferenceManager.RECENTS_FAVS_STARTUP_REMEMBER_LAST -> raw
        else -> PreferenceManager.RECENTS_FAVS_STARTUP_ALWAYS_EXPANDED
    }

    fun isLiquidGlassKey(key: String): Boolean {
        return key == PreferenceManager.KEY_LIQUID_GLASS ||
                key == PreferenceManager.KEY_BLUR_EFFECTS ||
                key.startsWith("lg_") ||
                key.startsWith("blur_") ||
                key.startsWith("glass3d_") ||
                key.startsWith("sms_lg_") ||
                key.startsWith("sms_blur_") ||
                key.endsWith("_blur") ||
                key.endsWith("_refraction_h") ||
                key.endsWith("_refraction_a") ||
                key.endsWith("_chromatic") ||
                key.endsWith("_depth") ||
                key.endsWith("_saturation") ||
                key.endsWith("_brightness") ||
                key.endsWith("_blur_radius") ||
                key.endsWith("_blur_sat")
    }

    fun filterLiquidGlassPrefs(prefs: SharedPreferences): Map<String, Any> {
        val result = mutableMapOf<String, Any>()
        prefs.all.forEach { (key, value) ->
            if (value != null && isLiquidGlassKey(key)) {
                result[key] = value
            }
        }
        return result
    }

    fun writeBackup(
        context: Context,
        outputStream: OutputStream,
        backupSettings: Boolean = true,
        backupCallingCards: Boolean = true,
        backupNotes: Boolean = true,
        backupContactGroups: Boolean = false,
        backupRecordings: Boolean = true,
        backupContacts: Boolean = false,
        backupCallLogs: Boolean = false,
        backupSms: Boolean = false,
        backupLiquidGlass: Boolean = true
    ): Boolean {
        return try {
            ZipOutputStream(outputStream).use { zip ->
                val backedUpFiles = mutableSetOf<String>()

                if (backupSettings) {
                    val prefsToBackup = KNOWN_PREFS.toMutableSet()
                    try {
                        val sharedPrefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
                        if (sharedPrefsDir.exists() && sharedPrefsDir.isDirectory) {
                            sharedPrefsDir.listFiles()?.filter { it.extension == "xml" }?.forEach { file ->
                                prefsToBackup.add(file.nameWithoutExtension)
                            }
                        }
                    } catch (_: Exception) {}

                    // 1. Backup SharedPreferences files
                    prefsToBackup.forEach { prefName ->
                        val prefs = context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                        if (prefs.all.isNotEmpty() || prefName == PREFS_RIVO) {
                            val prefsJson = if (prefName == PREFS_RIVO) {
                                prefsToJsonFiltered(prefs) { key ->
                                    val groupOk = backupContactGroups || !isContactGroupKey(key)
                                    val lgOk = backupLiquidGlass || !isLiquidGlassKey(key)
                                    groupOk && lgOk
                                }
                            } else {
                                prefsToJson(prefs)
                            }
                            zip.putNextEntry(ZipEntry("prefs/$prefName.json"))
                            zip.write(prefsJson.toByteArray(Charsets.UTF_8))
                            zip.closeEntry()

                            // Backward compatibility with legacy restores expecting prefs.json at zip root
                            if (prefName == PREFS_RIVO) {
                                zip.putNextEntry(ZipEntry("prefs.json"))
                                zip.write(prefsJson.toByteArray(Charsets.UTF_8))
                                zip.closeEntry()
                            }
                        }
                    }

                    // Also backup standalone liquid_glass.json
                    if (backupLiquidGlass) {
                        val rivoPrefs = context.getSharedPreferences(PREFS_RIVO, Context.MODE_PRIVATE)
                        val lgPrefs = filterLiquidGlassPrefs(rivoPrefs)
                        if (lgPrefs.isNotEmpty()) {
                            val lgJson = mapToJson(lgPrefs)
                            zip.putNextEntry(ZipEntry("prefs/liquid_glass.json"))
                            zip.write(lgJson.toByteArray(Charsets.UTF_8))
                            zip.closeEntry()
                        }
                    }

                    // 2. Backup Network Switch DataStore preferences
                    try {
                        val datastoreDir = File(context.filesDir, "datastore")
                        if (datastoreDir.exists() && datastoreDir.isDirectory) {
                            datastoreDir.listFiles()?.forEach { dsFile ->
                                if (dsFile.isFile) {
                                    zip.putNextEntry(ZipEntry("datastore/${dsFile.name}"))
                                    FileInputStream(dsFile).use { it.copyTo(zip) }
                                    zip.closeEntry()
                                }
                            }
                        }
                    } catch (_: Exception) {}

                    // 3. Backup custom font if set
                    try {
                        val fontFile = File(context.filesDir, "custom_font.ttf")
                        if (fontFile.exists() && fontFile.isFile && fontFile.length() > 0) {
                            zip.putNextEntry(ZipEntry("custom_font.ttf"))
                            FileInputStream(fontFile).use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    } catch (_: Exception) {}
                } else {
                    if (backupLiquidGlass) {
                        val rivoPrefs = context.getSharedPreferences(PREFS_RIVO, Context.MODE_PRIVATE)
                        val lgPrefs = filterLiquidGlassPrefs(rivoPrefs)
                        if (lgPrefs.isNotEmpty()) {
                            val lgJson = mapToJson(lgPrefs)
                            zip.putNextEntry(ZipEntry("prefs/liquid_glass.json"))
                            zip.write(lgJson.toByteArray(Charsets.UTF_8))
                            zip.closeEntry()
                        }
                    }
                    if (backupCallingCards) {
                        val rivoPrefs = context.getSharedPreferences(PREFS_RIVO, Context.MODE_PRIVATE)
                        val callingCardPrefs = filterCallingCardPrefs(rivoPrefs)
                        if (callingCardPrefs.isNotEmpty()) {
                            val prefsJson = mapToJson(callingCardPrefs)
                            zip.putNextEntry(ZipEntry("prefs/$PREFS_RIVO.json"))
                            zip.write(prefsJson.toByteArray(Charsets.UTF_8))
                            zip.closeEntry()
                        }
                    }
                }

                // 4. Backup Calling Cards Media (Backgrounds: images, videos, wallpapers, contact media GIFs & videos)
                if (backupSettings || backupCallingCards) {
                    val bgDir = getBackgroundsDir(context)
                    bgDir.listFiles()?.forEach { bgFile ->
                        if (bgFile.isFile && !backedUpFiles.contains(bgFile.name)) {
                            zip.putNextEntry(ZipEntry("backgrounds/${bgFile.name}"))
                            FileInputStream(bgFile).use { it.copyTo(zip) }
                            zip.closeEntry()
                            backedUpFiles.add(bgFile.name)
                        }
                    }

                    // Backup custom contact background videos (ExoPlayer) & GIFs (Coil)
                    val contactMediaDir = getContactMediaDir(context)
                    contactMediaDir.listFiles()?.forEach { mediaFile ->
                        if (mediaFile.isFile && !backedUpFiles.contains(mediaFile.name)) {
                            zip.putNextEntry(ZipEntry("contact_media/${mediaFile.name}"))
                            FileInputStream(mediaFile).use { it.copyTo(zip) }
                            zip.closeEntry()
                            backedUpFiles.add(mediaFile.name)
                        }
                    }

                    val contactGifsDir = getContactGifsDir(context)
                    contactGifsDir.listFiles()?.forEach { gifFile ->
                        if (gifFile.isFile && !backedUpFiles.contains(gifFile.name)) {
                            zip.putNextEntry(ZipEntry("contact_gifs/${gifFile.name}"))
                            FileInputStream(gifFile).use { it.copyTo(zip) }
                            zip.closeEntry()
                            backedUpFiles.add(gifFile.name)
                        }
                    }

                    // Check any referenced files in SharedPreferences that might reside elsewhere
                    val rivoPrefs = context.getSharedPreferences(PREFS_RIVO, Context.MODE_PRIVATE)
                    rivoPrefs.all.forEach { (key, value) ->
                        val isMediaKey = key.endsWith("_bg_path") ||
                                key.endsWith("_custom_pfp_path") ||
                                key.endsWith("_pfp_path") ||
                                key.endsWith("_media_bg") ||
                                key.endsWith("_gif_bg") ||
                                key == PreferenceManager.KEY_INCOMING_CUSTOM_PFP_PATH ||
                                key == PreferenceManager.KEY_ONGOING_CUSTOM_PFP_PATH
                        if (isMediaKey && value is String && value.isNotBlank()) {
                            val f = File(value)
                            if (f.exists() && f.isFile && !backedUpFiles.contains(f.name)) {
                                val entryPrefix = if (key.endsWith("_media_bg") || key.endsWith("_gif_bg")) "contact_media" else "backgrounds"
                                zip.putNextEntry(ZipEntry("$entryPrefix/${f.name}"))
                                FileInputStream(f).use { it.copyTo(zip) }
                                zip.closeEntry()
                                backedUpFiles.add(f.name)
                            }
                        }
                    }

                    // Backup SMS chat custom wallpaper files referenced in rivo_prefs
                    val smsWallpaperMap = JSONObject()
                    rivoPrefs.all.forEach { (key, value) ->
                        if ((key == "sms_custom_global_wallpaper_uri" || key.startsWith("sms_custom_wallpaper_uri_")) &&
                            value is String && value.isNotBlank()
                        ) {
                            try {
                                val parsed = android.net.Uri.parse(value)
                                val sourceFile = when {
                                    parsed.scheme == "file" && !parsed.path.isNullOrBlank() -> File(parsed.path!!)
                                    parsed.scheme == null -> File(value)
                                    else -> null
                                }
                                val entryName = "${key.replace(Regex("[^a-zA-Z0-9_]"), "_")}.img"
                                val copied = when {
                                    sourceFile != null && sourceFile.exists() && sourceFile.isFile -> {
                                        zip.putNextEntry(ZipEntry("sms_wallpapers/$entryName"))
                                        FileInputStream(sourceFile).use { it.copyTo(zip) }
                                        zip.closeEntry()
                                        true
                                    }
                                    parsed.scheme == "content" -> {
                                        context.contentResolver.openInputStream(parsed)?.use { input ->
                                            zip.putNextEntry(ZipEntry("sms_wallpapers/$entryName"))
                                            input.copyTo(zip)
                                            zip.closeEntry()
                                            true
                                        } ?: false
                                    }
                                    else -> false
                                }
                                if (copied) {
                                    smsWallpaperMap.put(key, entryName)
                                }
                            } catch (_: Exception) {}
                        }
                    }
                    if (smsWallpaperMap.length() > 0) {
                        zip.putNextEntry(ZipEntry("sms_wallpapers/manifest.json"))
                        zip.write(smsWallpaperMap.toString().toByteArray(Charsets.UTF_8))
                        zip.closeEntry()
                    }
                }

                // 4.5. Backup hidden contact photos
                if (backupSettings || backupContacts) {
                    try {
                        context.filesDir.listFiles()?.forEach { file ->
                            if (file.isFile && file.name.startsWith("hidden_contact_") && file.name.endsWith(".jpg")) {
                                zip.putNextEntry(ZipEntry("hidden_contacts/${file.name}"))
                                FileInputStream(file).use { it.copyTo(zip) }
                                zip.closeEntry()
                            }
                        }
                    } catch (_: Exception) {}
                }

                // 5. Backup notes (contact notes & general notes)
                if (backupNotes || backupCallingCards) {
                    val notesDir = NoteManager.getNotesDir(context)
                    notesDir.listFiles()?.filter { it.extension == "txt" }?.forEach { noteFile ->
                        zip.putNextEntry(ZipEntry("notes/${noteFile.name}"))
                        FileInputStream(noteFile).use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }

                // 5.5. Backup contact groups (names, accounts, memberships, hidden state, and display order)
                if (backupContactGroups) {
                    try {
                        val prefs = PreferenceManager(context)
                        val groups = prefs.getContactGroups()
                        val hiddenGroups = prefs.getHiddenContactGroupIds()
                        val displayOrder = prefs.getContactsDisplayOrder().filter { it.startsWith("group_") }

                        if (groups.isNotEmpty() || hiddenGroups.isNotEmpty() || displayOrder.isNotEmpty()) {
                            val rootObj = JSONObject()
                            val groupsArr = JSONArray()
                            for (g in groups) {
                                val obj = JSONObject()
                                obj.put("id", g.id)
                                obj.put("name", g.name)
                                if (g.accountType != null) obj.put("accountType", g.accountType)
                                if (g.accountName != null) obj.put("accountName", g.accountName)
                                if (g.targetLabel != null) obj.put("targetLabel", g.targetLabel)
                                val contactsArr = JSONArray()
                                g.contactIds.forEach { contactsArr.put(it) }
                                obj.put("contactIds", contactsArr)
                                groupsArr.put(obj)
                            }
                            rootObj.put("groups", groupsArr)

                            val hiddenArr = JSONArray()
                            hiddenGroups.forEach { hiddenArr.put(it) }
                            rootObj.put("hiddenGroups", hiddenArr)

                            val orderArr = JSONArray()
                            displayOrder.forEach { orderArr.put(it) }
                            rootObj.put("displayOrder", orderArr)

                            zip.putNextEntry(ZipEntry("contact_groups.json"))
                            zip.write(rootObj.toString().toByteArray(Charsets.UTF_8))
                            zip.closeEntry()
                        }
                    } catch (_: Exception) {}
                }

                // Backup alternate numbers
                try {
                    val altArray = AlternateNumberRepository.exportToJsonArray(context)
                    if (altArray.length() > 0) {
                        zip.putNextEntry(ZipEntry("alternate_numbers.json"))
                        zip.write(altArray.toString().toByteArray(Charsets.UTF_8))
                        zip.closeEntry()
                    }
                } catch (_: Exception) {}

                // 6. Backup call recordings & their metadata (favourites & notes)
                if (backupRecordings) {
                    val backedUpRecordingNames = mutableSetOf<String>()
                    val recordingsMetaArray = JSONArray()

                    val favPrefs = context.getSharedPreferences(PREFS_RECORDER_FAV, Context.MODE_PRIVATE)
                    val notesPrefs = context.getSharedPreferences(PREFS_RECORDER_NOTES, Context.MODE_PRIVATE)

                    // Helper to copy recording and record metadata
                    fun archiveRecording(name: String, openInput: () -> java.io.InputStream, uriString: String?) {
                        if (!backedUpRecordingNames.add(name)) return
                        zip.putNextEntry(ZipEntry("recordings/$name"))
                        openInput().use { it.copyTo(zip) }
                        zip.closeEntry()

                        val isFav = if (uriString != null) favPrefs.getBoolean(uriString, false) else false
                        val note = if (uriString != null) notesPrefs.getString(uriString, "") ?: "" else ""
                        if (isFav || note.isNotBlank()) {
                            val item = JSONObject()
                            item.put("fileName", name)
                            item.put("isFavourite", isFav)
                            item.put("noteText", note)
                            recordingsMetaArray.put(item)
                        }
                    }

                    if (AppFeatures.isCallRecorderAvailable) {
                        // A) App private storage recordings
                        val privateDir = AppFeatures.getPrivateStorageDir(context)
                        val authority = AppFeatures.getPrivateStorageAuthority(context)
                        privateDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                            val uriStr = try {
                                androidx.core.content.FileProvider.getUriForFile(context, authority, file).toString()
                            } catch (_: Exception) { null }
                            archiveRecording(file.name, { FileInputStream(file) }, uriStr)
                        }

                        // B) SAF folder recordings if configured
                        val folderUri = AppFeatures.getRecordingFolderUri(context)
                        if (folderUri != null) {
                            try {
                                val dir = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, folderUri)
                                dir?.listFiles()?.filter { it.isFile && it.name != null }?.forEach { docFile ->
                                    val fileName = docFile.name!!
                                    val uriStr = docFile.uri.toString()
                                    archiveRecording(fileName, { context.contentResolver.openInputStream(docFile.uri) ?: throw java.io.FileNotFoundException() }, uriStr)
                                }
                            } catch (_: Exception) {}
                        }
                    }

                    // Write recordings_meta.json
                    if (recordingsMetaArray.length() > 0) {
                        zip.putNextEntry(ZipEntry("recordings/recordings_meta.json"))
                        zip.write(recordingsMetaArray.toString().toByteArray(Charsets.UTF_8))
                        zip.closeEntry()
                    }
                }

                // 7. Backup contacts (if enabled)
                if (backupContacts) {
                    try {
                        val contactsRepo = GlobalContext.get().getOrNull<IContactsRepository>()
                            ?: ContactsRepository(context.contentResolver, context)
                        val contactsList = contactsRepo.getContacts()
                        if (contactsList.isNotEmpty()) {
                            val jsonArray = JSONArray()
                            contactsList.forEach { c ->
                                val obj = JSONObject()
                                obj.put("name", c.name)
                                obj.put("isFavorite", c.isFavorite)
                                val phoneArr = JSONArray()
                                c.phoneNumbers.forEach { phoneArr.put(it) }
                                obj.put("phoneNumbers", phoneArr)
                                val emailArr = JSONArray()
                                c.emails.forEach { emailArr.put(it) }
                                obj.put("emails", emailArr)
                                val addrArr = JSONArray()
                                c.addresses.forEach { addrArr.put(it) }
                                obj.put("addresses", addrArr)
                                jsonArray.put(obj)
                            }
                            zip.putNextEntry(ZipEntry("contacts/contacts.json"))
                            zip.write(jsonArray.toString().toByteArray(Charsets.UTF_8))
                            zip.closeEntry()
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("BackupManager", "Failed to backup contacts", e)
                    }
                }

                if (backupCallLogs && DefaultDialerManager.isCallLogAccessAllowed(context)) {
                    try {
                        val cursor = context.contentResolver.query(
                            android.provider.CallLog.Calls.CONTENT_URI,
                            arrayOf(
                                android.provider.CallLog.Calls.NUMBER,
                                android.provider.CallLog.Calls.CACHED_NAME,
                                android.provider.CallLog.Calls.TYPE,
                                android.provider.CallLog.Calls.DATE,
                                android.provider.CallLog.Calls.DURATION,
                                android.provider.CallLog.Calls.PHONE_ACCOUNT_ID,
                                android.provider.CallLog.Calls.IS_READ,
                                android.provider.CallLog.Calls.NEW
                            ),
                            null,
                            null,
                            "${android.provider.CallLog.Calls.DATE} DESC"
                        )
                        cursor?.use { c ->
                            val numIdx = c.getColumnIndex(android.provider.CallLog.Calls.NUMBER)
                            val nameIdx = c.getColumnIndex(android.provider.CallLog.Calls.CACHED_NAME)
                            val typeIdx = c.getColumnIndex(android.provider.CallLog.Calls.TYPE)
                            val dateIdx = c.getColumnIndex(android.provider.CallLog.Calls.DATE)
                            val durIdx = c.getColumnIndex(android.provider.CallLog.Calls.DURATION)
                            val accIdx = c.getColumnIndex(android.provider.CallLog.Calls.PHONE_ACCOUNT_ID)
                            val isReadIdx = c.getColumnIndex(android.provider.CallLog.Calls.IS_READ)
                            val newIdx = c.getColumnIndex(android.provider.CallLog.Calls.NEW)

                            val jsonArray = JSONArray()
                            while (c.moveToNext()) {
                                val obj = JSONObject()
                                if (numIdx >= 0) obj.put("number", c.getString(numIdx) ?: "")
                                if (nameIdx >= 0 && !c.isNull(nameIdx)) obj.put("cachedName", c.getString(nameIdx))
                                if (typeIdx >= 0) obj.put("type", c.getInt(typeIdx))
                                if (dateIdx >= 0) obj.put("date", c.getLong(dateIdx))
                                if (durIdx >= 0) obj.put("duration", c.getLong(durIdx))
                                if (accIdx >= 0 && !c.isNull(accIdx)) obj.put("phoneAccountId", c.getString(accIdx))
                                if (isReadIdx >= 0) obj.put("isRead", c.getInt(isReadIdx))
                                if (newIdx >= 0) obj.put("isNew", c.getInt(newIdx))
                                jsonArray.put(obj)
                            }
                            if (jsonArray.length() > 0) {
                                zip.putNextEntry(ZipEntry("call_logs/call_logs.json"))
                                zip.write(jsonArray.toString().toByteArray(Charsets.UTF_8))
                                zip.closeEntry()
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("BackupManager", "Failed to backup call logs", e)
                    }
                }

                if (backupSms && DefaultSmsManager.isSmsAccessAllowed(context)) {
                    try {
                        val cursor = context.contentResolver.query(
                            android.provider.Telephony.Sms.CONTENT_URI,
                            arrayOf(
                                android.provider.Telephony.Sms.ADDRESS,
                                android.provider.Telephony.Sms.BODY,
                                android.provider.Telephony.Sms.DATE,
                                android.provider.Telephony.Sms.TYPE,
                                android.provider.Telephony.Sms.READ,
                                android.provider.Telephony.Sms.STATUS,
                                android.provider.Telephony.Sms.THREAD_ID
                            ),
                            null,
                            null,
                            "${android.provider.Telephony.Sms.DATE} DESC"
                        )
                        cursor?.use { c ->
                            val addrIdx = c.getColumnIndex(android.provider.Telephony.Sms.ADDRESS)
                            val bodyIdx = c.getColumnIndex(android.provider.Telephony.Sms.BODY)
                            val dateIdx = c.getColumnIndex(android.provider.Telephony.Sms.DATE)
                            val typeIdx = c.getColumnIndex(android.provider.Telephony.Sms.TYPE)
                            val readIdx = c.getColumnIndex(android.provider.Telephony.Sms.READ)
                            val statusIdx = c.getColumnIndex(android.provider.Telephony.Sms.STATUS)
                            val threadIdx = c.getColumnIndex(android.provider.Telephony.Sms.THREAD_ID)

                            val jsonArray = JSONArray()
                            while (c.moveToNext()) {
                                val obj = JSONObject()
                                if (addrIdx >= 0 && !c.isNull(addrIdx)) obj.put("address", c.getString(addrIdx))
                                if (bodyIdx >= 0 && !c.isNull(bodyIdx)) obj.put("body", c.getString(bodyIdx))
                                if (dateIdx >= 0) obj.put("date", c.getLong(dateIdx))
                                if (typeIdx >= 0) obj.put("type", c.getInt(typeIdx))
                                if (readIdx >= 0) obj.put("read", c.getInt(readIdx))
                                if (statusIdx >= 0) obj.put("status", c.getInt(statusIdx))
                                if (threadIdx >= 0) obj.put("thread_id", c.getLong(threadIdx))
                                jsonArray.put(obj)
                            }
                            if (jsonArray.length() > 0) {
                                zip.putNextEntry(ZipEntry("sms/sms_messages.json"))
                                zip.write(jsonArray.toString().toByteArray(Charsets.UTF_8))
                                zip.closeEntry()
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("BackupManager", "Failed to backup SMS", e)
                    }
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun createBackup(
        context: Context,
        backupSettings: Boolean = true,
        backupCallingCards: Boolean = true,
        backupNotes: Boolean = true,
        backupContactGroups: Boolean = false,
        backupRecordings: Boolean = true,
        backupContacts: Boolean = false,
        backupCallLogs: Boolean = false,
        backupSms: Boolean = false,
        backupLiquidGlass: Boolean = true
    ): File? {
        return try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val backupFile = File(getBackupDir(context), "EverDialer_Backup_$timestamp.everdialer")
            val ok = FileOutputStream(backupFile).use { outputStream ->
                writeBackup(context, outputStream, backupSettings, backupCallingCards, backupNotes, backupContactGroups, backupRecordings, backupContacts, backupCallLogs, backupSms, backupLiquidGlass)
            }
            if (ok) backupFile else null
        } catch (_: Exception) {
            null
        }
    }

    fun inspectBackup(backupFile: File): BackupContents {
        var hasSettings = false
        var hasCallingCards = false
        var hasNotes = false
        var hasContactGroups = false
        var hasRecordings = false
        var hasContacts = false
        var hasCallLogs = false
        var hasSms = false
        var hasLiquidGlass = false
        var hasAlternateNumbers = false

        try {
            ZipInputStream(FileInputStream(backupFile)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val name = entry.name
                    when {
                        name == "prefs/liquid_glass.json" -> {
                            hasLiquidGlass = true
                        }
                        name.startsWith("prefs/") && name.endsWith(".json") -> {
                            val prefName = name.removePrefix("prefs/").removeSuffix(".json")
                            if (prefName == PREFS_RIVO) {
                                hasSettings = true
                                val jsonStr = zip.readBytes().toString(Charsets.UTF_8)
                                val jsonObj = runCatching {
                                    val r = JSONObject(jsonStr)
                                    if (r.has("data")) r.getJSONObject("data") else r
                                }.getOrNull()
                                jsonObj?.keys()?.forEach { k ->
                                    if (isCallingCardKey(k)) hasCallingCards = true
                                    if (isContactGroupKey(k)) hasContactGroups = true
                                    if (isLiquidGlassKey(k)) hasLiquidGlass = true
                                }
                            } else {
                                hasSettings = true
                            }
                        }
                        name == "prefs.json" -> {
                            hasSettings = true
                            val jsonStr = zip.readBytes().toString(Charsets.UTF_8)
                            val jsonObj = runCatching {
                                val r = JSONObject(jsonStr)
                                if (r.has("data")) r.getJSONObject("data") else r
                            }.getOrNull()
                            jsonObj?.keys()?.forEach { k ->
                                if (isCallingCardKey(k)) hasCallingCards = true
                                if (isContactGroupKey(k)) hasContactGroups = true
                                if (isLiquidGlassKey(k)) hasLiquidGlass = true
                            }
                        }
                        name.startsWith("datastore/") || name == "custom_font.ttf" || name.startsWith("sms_wallpapers/") -> {
                            hasSettings = true
                        }
                        name.startsWith("backgrounds/") ||
                        name.startsWith("contact_media/") ||
                        name.startsWith("contact_gifs/") -> {
                            hasCallingCards = true
                        }
                        name.startsWith("notes/") -> {
                            hasNotes = true
                        }
                        name == "contact_groups.json" -> {
                            hasContactGroups = true
                        }
                        name == "alternate_numbers.json" -> {
                            hasAlternateNumbers = true
                        }
                        name.startsWith("recordings/") && !name.endsWith("/") -> {
                            hasRecordings = true
                        }
                        name.startsWith("contacts/") && !name.endsWith("/") -> {
                            hasContacts = true
                        }
                        name.startsWith("call_logs/") && !name.endsWith("/") -> {
                            hasCallLogs = true
                        }
                        name.startsWith("sms/") && !name.endsWith("/") -> {
                            hasSms = true
                        }
                        name.startsWith("hidden_contacts/") -> {
                            hasSettings = true
                            hasContacts = true
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } catch (_: Exception) {}

        return BackupContents(
            hasSettings = hasSettings,
            hasCallingCards = hasCallingCards,
            hasNotes = hasNotes,
            hasContactGroups = hasContactGroups,
            hasRecordings = hasRecordings,
            hasContacts = hasContacts,
            hasCallLogs = hasCallLogs,
            hasSms = hasSms,
            hasLiquidGlass = hasLiquidGlass,
            hasAlternateNumbers = hasAlternateNumbers
        )
    }

    fun restoreBackup(
        context: Context,
        backupFile: File,
        restoreSettings: Boolean = true,
        restoreCallingCards: Boolean = true,
        restoreNotes: Boolean = true,
        restoreContactGroups: Boolean = true,
        restoreRecordings: Boolean = true,
        restoreContacts: Boolean = true,
        restoreCallLogs: Boolean = true,
        restoreSms: Boolean = true,
        restoreLiquidGlass: Boolean = true
    ): Boolean {
        return try {
            var restoredAny = false
            var restoredRivoFromPrefsDir = false
            var recordingsRestoredCount = 0
            var restoredMetaJson: String? = null
            var restoredSmsWallpaperManifestJson: String? = null

            val privateRecDir = AppFeatures.getPrivateStorageDir(context)

            ZipInputStream(FileInputStream(backupFile)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val name = entry.name
                    when {
                        name == "prefs/liquid_glass.json" -> {
                            val json = zip.readBytes().toString(Charsets.UTF_8)
                            if (restoreLiquidGlass || restoreSettings) {
                                restorePrefs(context, PREFS_RIVO, json, onlyCallingCardKeys = false, restoreContactGroups = false, restoreLiquidGlass = true, onlyLiquidGlassKeys = true)
                                restoredAny = true
                            }
                        }
                        name.startsWith("prefs/") && name.endsWith(".json") -> {
                            val prefName = name.removePrefix("prefs/").removeSuffix(".json")
                            val json = zip.readBytes().toString(Charsets.UTF_8)
                            if (restoreSettings) {
                                restorePrefs(context, prefName, json, onlyCallingCardKeys = false, restoreContactGroups = restoreContactGroups, restoreLiquidGlass = restoreLiquidGlass)
                                if (prefName == PREFS_RIVO) {
                                    restoredRivoFromPrefsDir = true
                                }
                                restoredAny = true
                            } else if (restoreLiquidGlass && prefName == PREFS_RIVO) {
                                restorePrefs(context, prefName, json, onlyCallingCardKeys = false, restoreContactGroups = false, restoreLiquidGlass = true, onlyLiquidGlassKeys = true)
                                restoredRivoFromPrefsDir = true
                                restoredAny = true
                            } else if (restoreCallingCards && prefName == PREFS_RIVO) {
                                restorePrefs(context, prefName, json, onlyCallingCardKeys = true, restoreContactGroups = false, restoreLiquidGlass = false)
                                restoredRivoFromPrefsDir = true
                                restoredAny = true
                            }
                        }
                        name == "prefs.json" -> {
                            val json = zip.readBytes().toString(Charsets.UTF_8)
                            if (!restoredRivoFromPrefsDir) {
                                if (restoreSettings) {
                                    restorePrefs(context, PREFS_RIVO, json, onlyCallingCardKeys = false, restoreContactGroups = restoreContactGroups, restoreLiquidGlass = restoreLiquidGlass)
                                    restoredAny = true
                                } else if (restoreLiquidGlass) {
                                    restorePrefs(context, PREFS_RIVO, json, onlyCallingCardKeys = false, restoreContactGroups = false, restoreLiquidGlass = true, onlyLiquidGlassKeys = true)
                                    restoredAny = true
                                } else if (restoreCallingCards) {
                                    restorePrefs(context, PREFS_RIVO, json, onlyCallingCardKeys = true, restoreContactGroups = false, restoreLiquidGlass = false)
                                    restoredAny = true
                                }
                            }
                        }
                        name.startsWith("datastore/") -> {
                            if (restoreSettings) {
                                val relativePath = name.removePrefix("datastore/")
                                if (relativePath.isNotEmpty()) {
                                    val dsFile = File(File(context.filesDir, "datastore"), relativePath)
                                    dsFile.parentFile?.mkdirs()
                                    FileOutputStream(dsFile).use { zip.copyTo(it) }
                                    restoredAny = true
                                }
                            }
                        }
                        name == "custom_font.ttf" -> {
                            if (restoreSettings) {
                                val fontFile = File(context.filesDir, "custom_font.ttf")
                                FileOutputStream(fontFile).use { zip.copyTo(it) }
                                val rivoPrefs = context.getSharedPreferences(PREFS_RIVO, Context.MODE_PRIVATE)
                                val currentFontPref = rivoPrefs.getString(PreferenceManager.KEY_CUSTOM_FONT_PATH, null)
                                if (currentFontPref == null || currentFontPref.endsWith("custom_font.ttf")) {
                                    rivoPrefs.edit().putString(PreferenceManager.KEY_CUSTOM_FONT_PATH, fontFile.absolutePath).commit()
                                }
                                restoredAny = true
                            }
                        }
                        name.startsWith("backgrounds/") -> {
                            if (restoreCallingCards || restoreSettings) {
                                val fileName = name.removePrefix("backgrounds/")
                                if (fileName.isNotEmpty()) {
                                    val bgDir = getBackgroundsDir(context)
                                    val bgFile = File(bgDir, fileName)
                                    bgFile.parentFile?.mkdirs()
                                    FileOutputStream(bgFile).use { zip.copyTo(it) }
                                    restoredAny = true
                                }
                            }
                        }
                        name == "sms_wallpapers/manifest.json" -> {
                            if (restoreSettings || restoreCallingCards) {
                                try {
                                    restoredSmsWallpaperManifestJson = zip.readBytes().toString(Charsets.UTF_8)
                                    restoredAny = true
                                } catch (_: Exception) {}
                            }
                        }
                        name.startsWith("sms_wallpapers/") -> {
                            if (restoreSettings || restoreCallingCards) {
                                val fileName = name.removePrefix("sms_wallpapers/")
                                if (fileName.isNotEmpty() && !fileName.contains("..")) {
                                    val wallDir = File(context.filesDir, "sms_wallpapers").apply { if (!exists()) mkdirs() }
                                    val outFile = File(wallDir, fileName)
                                    outFile.parentFile?.mkdirs()
                                    FileOutputStream(outFile).use { zip.copyTo(it) }
                                    restoredAny = true
                                }
                            }
                        }
                        name.startsWith("contact_media/") -> {
                            if (restoreCallingCards || restoreSettings) {
                                val fileName = name.removePrefix("contact_media/")
                                if (fileName.isNotEmpty()) {
                                    val mediaDir = getContactMediaDir(context)
                                    val mediaFile = File(mediaDir, fileName)
                                    mediaFile.parentFile?.mkdirs()
                                    FileOutputStream(mediaFile).use { zip.copyTo(it) }
                                    restoredAny = true
                                }
                            }
                        }
                        name.startsWith("contact_gifs/") -> {
                            if (restoreCallingCards || restoreSettings) {
                                val fileName = name.removePrefix("contact_gifs/")
                                if (fileName.isNotEmpty()) {
                                    val mediaDir = getContactMediaDir(context)
                                    val gifsDir = getContactGifsDir(context)
                                    val mediaFile = File(mediaDir, fileName)
                                    val gifFile = File(gifsDir, fileName)
                                    mediaFile.parentFile?.mkdirs()
                                    gifsDir.mkdirs()
                                    FileOutputStream(mediaFile).use { fos ->
                                        zip.copyTo(fos)
                                    }
                                    try { mediaFile.copyTo(gifFile, overwrite = true) } catch (_: Exception) {}
                                    restoredAny = true
                                }
                            }
                        }
                        name.startsWith("hidden_contacts/") -> {
                            if (restoreSettings || restoreContacts) {
                                val fileName = name.removePrefix("hidden_contacts/")
                                if (fileName.isNotEmpty()) {
                                    val photoFile = File(context.filesDir, fileName)
                                    photoFile.parentFile?.mkdirs()
                                    FileOutputStream(photoFile).use { zip.copyTo(it) }
                                    restoredAny = true
                                }
                            }
                        }
                        name.startsWith("notes/") -> {
                            if (restoreNotes || restoreCallingCards) {
                                val fileName = name.removePrefix("notes/")
                                if (fileName.isNotEmpty()) {
                                    val noteFile = File(NoteManager.getNotesDir(context), fileName)
                                    noteFile.parentFile?.mkdirs()
                                    FileOutputStream(noteFile).use { zip.copyTo(it) }
                                    restoredAny = true
                                }
                            }
                        }
                        name == "contact_groups.json" -> {
                            if (restoreContactGroups) {
                                try {
                                    val json = zip.readBytes().toString(Charsets.UTF_8)
                                    val list = mutableListOf<com.modiprincekr.thedialer.modal.data.ContactGroup>()
                                    val restoredHiddenGroups = mutableSetOf<String>()
                                    val restoredOrder = mutableListOf<String>()

                                    fun parseGroupObj(obj: JSONObject): com.modiprincekr.thedialer.modal.data.ContactGroup? {
                                        val id = obj.optString("id", java.util.UUID.randomUUID().toString())
                                        val gName = obj.optString("name", "")
                                        val accountType = if (obj.has("accountType")) obj.optString("accountType").ifBlank { null } else null
                                        val accountName = if (obj.has("accountName")) obj.optString("accountName").ifBlank { null } else null
                                        val targetLabel = if (obj.has("targetLabel")) obj.optString("targetLabel").ifBlank { null } else null
                                        val contactIds = mutableListOf<String>()
                                        val arr = obj.optJSONArray("contactIds")
                                        if (arr != null) {
                                            for (j in 0 until arr.length()) {
                                                contactIds.add(arr.getString(j))
                                            }
                                        }
                                        return if (gName.isNotBlank()) {
                                            com.modiprincekr.thedialer.modal.data.ContactGroup(
                                                id = id,
                                                name = gName,
                                                contactIds = contactIds,
                                                accountType = accountType,
                                                accountName = accountName,
                                                targetLabel = targetLabel
                                            )
                                        } else null
                                    }

                                    val trimmed = json.trim()
                                    if (trimmed.startsWith("[")) {
                                        val jsonArray = JSONArray(trimmed)
                                        for (i in 0 until jsonArray.length()) {
                                            parseGroupObj(jsonArray.getJSONObject(i))?.let { list.add(it) }
                                        }
                                    } else {
                                        val root = JSONObject(trimmed)
                                        val groupsArr = root.optJSONArray("groups")
                                        if (groupsArr != null) {
                                            for (i in 0 until groupsArr.length()) {
                                                parseGroupObj(groupsArr.getJSONObject(i))?.let { list.add(it) }
                                            }
                                        }
                                        val hiddenArr = root.optJSONArray("hiddenGroups")
                                        if (hiddenArr != null) {
                                            for (i in 0 until hiddenArr.length()) {
                                                restoredHiddenGroups.add(hiddenArr.getString(i))
                                            }
                                        }
                                        val orderArr = root.optJSONArray("displayOrder")
                                        if (orderArr != null) {
                                            for (i in 0 until orderArr.length()) {
                                                restoredOrder.add(orderArr.getString(i))
                                            }
                                        }
                                    }

                                    val contactsRepo = GlobalContext.get().getOrNull<IContactsRepository>()
                                        ?: ContactsRepository(context.contentResolver, context)

                                    // Resolve system group IDs on this device so groups aren't wiped as stale/deleted
                                    val resolvedList = mutableListOf<com.modiprincekr.thedialer.modal.data.ContactGroup>()
                                    for (g in list) {
                                        var targetGroup = g
                                        if (!g.accountType.isNullOrBlank() || !g.accountName.isNullOrBlank() || g.id.startsWith("sys_group_")) {
                                            val existingSysId = runCatching {
                                                contactsRepo.findSystemGroupId(g.name, g.accountType, g.accountName)
                                            }.getOrNull()

                                            if (existingSysId != null) {
                                                targetGroup = g.copy(id = "sys_group_$existingSysId")
                                            } else {
                                                val savedSysId = runCatching { contactsRepo.saveSystemContactGroup(g) }.getOrNull()
                                                if (savedSysId != null) {
                                                    targetGroup = g.copy(id = savedSysId)
                                                } else if (g.id.startsWith("sys_group_")) {
                                                    // Fallback to local UUID so it won't be deleted by ContactsViewModel check
                                                    targetGroup = g.copy(id = java.util.UUID.randomUUID().toString())
                                                }
                                            }
                                        }
                                        resolvedList.add(targetGroup)
                                    }

                                    val prefs = PreferenceManager(context)
                                    prefs.saveContactGroups(resolvedList)

                                    // Restore hidden groups state
                                    if (restoredHiddenGroups.isNotEmpty()) {
                                        val currentHidden = prefs.getHiddenContactGroupIds().toMutableSet()
                                        currentHidden.addAll(restoredHiddenGroups)
                                        prefs.setString(PreferenceManager.KEY_HIDDEN_CONTACT_GROUPS, currentHidden.joinToString(","))
                                    }

                                    // Update display order so restored groups show up
                                    val currentOrder = prefs.getContactsDisplayOrder().toMutableList()
                                    if (restoredOrder.isNotEmpty()) {
                                        for (key in restoredOrder) {
                                            if (key !in currentOrder) currentOrder.add(key)
                                        }
                                    }
                                    for (rg in resolvedList) {
                                        val gKey = "group_${rg.id}"
                                        if (gKey !in currentOrder) {
                                            currentOrder.add(gKey)
                                        }
                                    }
                                    prefs.setContactsDisplayOrder(currentOrder)

                                    try {
                                        GlobalContext.get().getOrNull<com.modiprincekr.thedialer.controller.ContactsViewModel>()?.fetchContactGroups()
                                    } catch (_: Throwable) {}

                                    restoredAny = true
                                } catch (_: Exception) {}
                            }
                        }
                        name == "alternate_numbers.json" -> {
                            try {
                                val json = zip.readBytes().toString(Charsets.UTF_8)
                                val arr = JSONArray(json)
                                AlternateNumberRepository.importFromJsonArray(context, arr)
                                restoredAny = true
                            } catch (_: Exception) {}
                        }
                        name == "recordings/recordings_meta.json" -> {
                            if (restoreRecordings) {
                                restoredMetaJson = zip.readBytes().toString(Charsets.UTF_8)
                                restoredAny = true
                            }
                        }
                        name.startsWith("recordings/") -> {
                            if (restoreRecordings) {
                                val fileName = name.removePrefix("recordings/")
                                if (fileName.isNotEmpty() && !fileName.endsWith(".json")) {
                                    val recFile = File(privateRecDir, fileName)
                                    recFile.parentFile?.mkdirs()
                                    FileOutputStream(recFile).use { zip.copyTo(it) }
                                    recordingsRestoredCount++
                                    restoredAny = true
                                }
                            }
                        }
                        name == "contacts/contacts.json" -> {
                            if (restoreContacts) {
                                try {
                                    val jsonStr = zip.readBytes().toString(Charsets.UTF_8)
                                    val jsonArray = JSONArray(jsonStr)
                                    val contactsRepo = GlobalContext.get().getOrNull<IContactsRepository>()
                                        ?: ContactsRepository(context.contentResolver, context)
                                    val existingContacts = contactsRepo.getContacts()
                                    for (i in 0 until jsonArray.length()) {
                                        val obj = jsonArray.getJSONObject(i)
                                        val cName = obj.optString("name", "")
                                        val isFavorite = obj.optBoolean("isFavorite", false)
                                        val phoneNumbers = mutableListOf<String>()
                                        val phoneArr = obj.optJSONArray("phoneNumbers")
                                        if (phoneArr != null) {
                                            for (j in 0 until phoneArr.length()) {
                                                phoneNumbers.add(phoneArr.getString(j))
                                            }
                                        }
                                        val emails = mutableListOf<String>()
                                        val emailArr = obj.optJSONArray("emails")
                                        if (emailArr != null) {
                                            for (j in 0 until emailArr.length()) {
                                                emails.add(emailArr.getString(j))
                                            }
                                        }
                                        val addresses = mutableListOf<String>()
                                        val addrArr = obj.optJSONArray("addresses")
                                        if (addrArr != null) {
                                            for (j in 0 until addrArr.length()) {
                                                addresses.add(addrArr.getString(j))
                                            }
                                        }

                                        val alreadyExists = existingContacts.any { ec ->
                                            ec.name.equals(cName, ignoreCase = true) &&
                                            (phoneNumbers.isEmpty() || ec.phoneNumbers.any { ep -> phoneNumbers.any { numbersLikelyMatch(ep, it) } })
                                        }
                                        if (!alreadyExists && (cName.isNotBlank() || phoneNumbers.isNotEmpty())) {
                                            val contactToSave = Contact(
                                                id = "",
                                                name = cName.ifBlank { phoneNumbers.firstOrNull() ?: "Unknown" },
                                                phoneNumbers = phoneNumbers,
                                                emails = emails,
                                                addresses = addresses,
                                                isFavorite = isFavorite
                                            )
                                            contactsRepo.saveContact(contactToSave)
                                        }
                                    }
                                    restoredAny = true
                                } catch (e: Exception) {
                                    android.util.Log.e("BackupManager", "Failed to restore contacts", e)
                                }
                            }
                        }
                        name == "call_logs/call_logs.json" -> {
                            if (restoreCallLogs && DefaultDialerManager.isCallLogAccessAllowed(context)) {
                                try {
                                    val jsonStr = zip.readBytes().toString(Charsets.UTF_8)
                                    val jsonArray = JSONArray(jsonStr)

                                    val existingKeys = mutableSetOf<String>()
                                    try {
                                        val cursor = context.contentResolver.query(
                                            android.provider.CallLog.Calls.CONTENT_URI,
                                            arrayOf(
                                                android.provider.CallLog.Calls.NUMBER,
                                                android.provider.CallLog.Calls.DATE,
                                                android.provider.CallLog.Calls.TYPE
                                            ),
                                            null,
                                            null,
                                            null
                                        )
                                        cursor?.use { c ->
                                            val numIdx = c.getColumnIndex(android.provider.CallLog.Calls.NUMBER)
                                            val dateIdx = c.getColumnIndex(android.provider.CallLog.Calls.DATE)
                                            val typeIdx = c.getColumnIndex(android.provider.CallLog.Calls.TYPE)
                                            while (c.moveToNext()) {
                                                val num = if (numIdx >= 0) c.getString(numIdx) ?: "" else ""
                                                val date = if (dateIdx >= 0) c.getLong(dateIdx) else 0L
                                                val type = if (typeIdx >= 0) c.getInt(typeIdx) else 0
                                                existingKeys.add("$num|$date|$type")
                                            }
                                        }
                                    } catch (_: Exception) {}

                                    for (i in 0 until jsonArray.length()) {
                                        val obj = jsonArray.getJSONObject(i)
                                        val number = obj.optString("number", "")
                                        val date = obj.optLong("date", 0L)
                                        val type = obj.optInt("type", 1)
                                        val key = "$number|$date|$type"
                                        if (!existingKeys.contains(key)) {
                                            val values = android.content.ContentValues().apply {
                                                put(android.provider.CallLog.Calls.NUMBER, number)
                                                if (obj.has("cachedName")) {
                                                    put(android.provider.CallLog.Calls.CACHED_NAME, obj.getString("cachedName"))
                                                }
                                                put(android.provider.CallLog.Calls.TYPE, type)
                                                put(android.provider.CallLog.Calls.DATE, date)
                                                put(android.provider.CallLog.Calls.DURATION, obj.optLong("duration", 0L))
                                                if (obj.has("phoneAccountId")) {
                                                    put(android.provider.CallLog.Calls.PHONE_ACCOUNT_ID, obj.getString("phoneAccountId"))
                                                }
                                                if (obj.has("isRead")) {
                                                    put(android.provider.CallLog.Calls.IS_READ, obj.getInt("isRead"))
                                                }
                                                if (obj.has("isNew")) {
                                                    put(android.provider.CallLog.Calls.NEW, obj.getInt("isNew"))
                                                }
                                            }
                                            try {
                                                context.contentResolver.insert(android.provider.CallLog.Calls.CONTENT_URI, values)
                                                existingKeys.add(key)
                                            } catch (e: Exception) {
                                                android.util.Log.e("BackupManager", "Failed to insert call log entry", e)
                                            }
                                        }
                                    }
                                    restoredAny = true
                                } catch (e: Exception) {
                                    android.util.Log.e("BackupManager", "Failed to restore call logs", e)
                                }
                            }
                        }
                        name == "sms/sms_messages.json" -> {
                            if (restoreSms && DefaultSmsManager.isSmsAccessAllowed(context)) {
                                try {
                                    val jsonStr = zip.readBytes().toString(Charsets.UTF_8)
                                    val jsonArray = JSONArray(jsonStr)

                                    val existingKeys = mutableSetOf<String>()
                                    try {
                                        val cursor = context.contentResolver.query(
                                            android.provider.Telephony.Sms.CONTENT_URI,
                                            arrayOf(
                                                android.provider.Telephony.Sms.ADDRESS,
                                                android.provider.Telephony.Sms.DATE,
                                                android.provider.Telephony.Sms.BODY
                                            ),
                                            null,
                                            null,
                                            null
                                        )
                                        cursor?.use { c ->
                                            val addrIdx = c.getColumnIndex(android.provider.Telephony.Sms.ADDRESS)
                                            val dateIdx = c.getColumnIndex(android.provider.Telephony.Sms.DATE)
                                            val bodyIdx = c.getColumnIndex(android.provider.Telephony.Sms.BODY)
                                            while (c.moveToNext()) {
                                                val addr = if (addrIdx >= 0) c.getString(addrIdx) ?: "" else ""
                                                val date = if (dateIdx >= 0) c.getLong(dateIdx) else 0L
                                                val body = if (bodyIdx >= 0) c.getString(bodyIdx) ?: "" else ""
                                                existingKeys.add("$addr|$date|$body")
                                            }
                                        }
                                    } catch (_: Exception) {}

                                    for (i in 0 until jsonArray.length()) {
                                        val obj = jsonArray.getJSONObject(i)
                                        val addr = obj.optString("address", "")
                                        val body = obj.optString("body", "")
                                        val date = obj.optLong("date", 0L)
                                        val type = obj.optInt("type", android.provider.Telephony.Sms.MESSAGE_TYPE_INBOX)
                                        val read = obj.optInt("read", 1)
                                        val status = obj.optInt("status", -1)
                                        val key = "$addr|$date|$body"

                                        if (!existingKeys.contains(key)) {
                                            val values = android.content.ContentValues().apply {
                                                put(android.provider.Telephony.Sms.ADDRESS, addr)
                                                put(android.provider.Telephony.Sms.BODY, body)
                                                put(android.provider.Telephony.Sms.DATE, date)
                                                put(android.provider.Telephony.Sms.TYPE, type)
                                                put(android.provider.Telephony.Sms.READ, read)
                                                if (status >= 0) {
                                                    put(android.provider.Telephony.Sms.STATUS, status)
                                                }
                                                if (addr.isNotBlank()) {
                                                    try {
                                                        val threadId = android.provider.Telephony.Threads.getOrCreateThreadId(context, addr)
                                                        if (threadId > 0) {
                                                            put(android.provider.Telephony.Sms.THREAD_ID, threadId)
                                                        }
                                                    } catch (_: Throwable) {}
                                                }
                                            }
                                            try {
                                                val targetUri = if (type == android.provider.Telephony.Sms.MESSAGE_TYPE_SENT) {
                                                    android.provider.Telephony.Sms.Sent.CONTENT_URI
                                                } else {
                                                    android.provider.Telephony.Sms.Inbox.CONTENT_URI
                                                }
                                                context.contentResolver.insert(targetUri, values)
                                                existingKeys.add(key)
                                            } catch (e: Exception) {
                                                android.util.Log.e("BackupManager", "Failed to insert SMS message", e)
                                            }
                                        }
                                    }
                                    restoredAny = true
                                } catch (e: Exception) {
                                    android.util.Log.e("BackupManager", "Failed to restore SMS", e)
                                }
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            // If recordings were restored and recorder storage mode was unset, set it to PRIVATE so they show immediately
            if (recordingsRestoredCount > 0) {
                AppFeatures.ensurePrivateStorageMode(context)
            }

            // Restore recordings metadata (favourites and notes) re-keyed to current URIs
            if (!restoredMetaJson.isNullOrBlank()) {
                try {
                    val metaArray = JSONArray(restoredMetaJson)
                    val favPrefs = context.getSharedPreferences(PREFS_RECORDER_FAV, Context.MODE_PRIVATE)
                    val notesPrefs = context.getSharedPreferences(PREFS_RECORDER_NOTES, Context.MODE_PRIVATE)
                    val favEditor = favPrefs.edit()
                    val notesEditor = notesPrefs.edit()

                    val authority = AppFeatures.getPrivateStorageAuthority(context)

                    for (i in 0 until metaArray.length()) {
                        val item = metaArray.getJSONObject(i)
                        val fileName = item.optString("fileName", "")
                        val isFav = item.optBoolean("isFavourite", false)
                        val note = item.optString("noteText", "")

                        if (fileName.isNotEmpty()) {
                            val localFile = File(privateRecDir, fileName)
                            if (localFile.exists()) {
                                val uri = androidx.core.content.FileProvider.getUriForFile(context, authority, localFile).toString()
                                if (isFav) favEditor.putBoolean(uri, true)
                                if (note.isNotEmpty()) notesEditor.putString(uri, note)
                            }
                        }
                    }
                    favEditor.apply()
                    notesEditor.apply()
                } catch (_: Exception) {}
            }

            // Fix and validate all background paths after restore so they point to current device directories
            if (restoreCallingCards || restoreSettings) {
                fixBackgroundPathsAfterRestore(context)
            }

            // Re-apply SMS chat custom wallpaper URIs after all prefs JSON entries have been restored
            if (!restoredSmsWallpaperManifestJson.isNullOrBlank() && (restoreSettings || restoreCallingCards)) {
                try {
                    val manifestJson = JSONObject(restoredSmsWallpaperManifestJson!!)
                    val wallDir = File(context.filesDir, "sms_wallpapers").apply { if (!exists()) mkdirs() }
                    val rivoPrefs = context.getSharedPreferences(PREFS_RIVO, Context.MODE_PRIVATE)
                    val editor = rivoPrefs.edit()
                    manifestJson.keys().forEach { prefKey ->
                        val entryFile = manifestJson.optString(prefKey, "")
                        if (entryFile.isNotBlank()) {
                            val targetUri = android.net.Uri.fromFile(File(wallDir, entryFile)).toString()
                            editor.putString(prefKey, targetUri)
                        }
                    }
                    editor.commit()
                } catch (_: Exception) {}
            }

            // Sync services and stores after restore
            try {
                com.coolappstore.everdialer.by.svhp.feature.AppFeatures.reloadNetworkSwitchStores(context)
            } catch (_: Throwable) {}

            try {
                com.coolappstore.everdialer.by.svhp.feature.AppFeatures.syncCallRecordingComponentGuard(context)
            } catch (_: Throwable) {}

            try {
                val prefMgr = org.koin.java.KoinJavaComponent.getKoin().getOrNull<PreferenceManager>()
                prefMgr?.notifyChanged()

                if (restoreSettings) {
                    // Re-apply The-Dialer launcher icon and app name preset
                    val selectedIcon = com.modiprincekr.thedialer.view.screen.settings.normalizeAppIconKey(
                        prefMgr?.getString(
                            "selected_app_icon",
                            com.modiprincekr.thedialer.view.screen.settings.DEFAULT_APP_ICON_KEY
                        )
                    )
                    val appNamePreset = prefMgr?.getString(PreferenceManager.KEY_APP_NAME_PRESET, "default") ?: "default"
                    val dialerAlias = com.modiprincekr.thedialer.view.screen.settings.aliasNameFor(selectedIcon, appNamePreset)
                    com.modiprincekr.thedialer.view.screen.settings.applyLauncherAlias(context, dialerAlias)

                    // Re-apply SMS launcher alias
                    val smsIconEnabled = prefMgr?.getBoolean(PreferenceManager.KEY_SMS_LAUNCHER_ICON_ENABLED, false) ?: false
                    val smsAppName = prefMgr?.getString(PreferenceManager.KEY_SMS_LAUNCHER_APP_NAME, "The SMS") ?: "The SMS"
                    val smsIcon = com.modiprincekr.thedialer.view.screen.settings.normalizeSmsAppIconKey(
                        prefMgr?.getString(
                            PreferenceManager.KEY_SMS_SELECTED_APP_ICON,
                            com.modiprincekr.thedialer.view.screen.settings.DEFAULT_SMS_APP_ICON_KEY
                        )
                    )
                    com.modiprincekr.thedialer.view.screen.settings.updateSmsLauncherAliasFull(context, smsIconEnabled, smsAppName, smsIcon)

                    // Re-apply Contacts launcher alias
                    val contactsIconEnabled = prefMgr?.getBoolean(PreferenceManager.KEY_CONTACTS_LAUNCHER_ICON_ENABLED, false) ?: false
                    val contactsAppName = prefMgr?.getString(PreferenceManager.KEY_CONTACTS_LAUNCHER_APP_NAME, "Contacts") ?: "Contacts"
                    val contactsIcon = com.modiprincekr.thedialer.view.screen.settings.normalizeContactsAppIconKey(
                        prefMgr?.getString(
                            PreferenceManager.KEY_CONTACTS_LAUNCHER_SELECTED_APP_ICON,
                            com.modiprincekr.thedialer.view.screen.settings.DEFAULT_CONTACTS_APP_ICON_KEY
                        )
                    )
                    com.modiprincekr.thedialer.view.screen.settings.updateContactsLauncherAlias(context, contactsIconEnabled, contactsAppName, contactsIcon)

                    // Re-schedule Auto Backup if configured
                    try {
                        AutoBackupManager.scheduleAutoBackup(context)
                    } catch (_: Throwable) {}
                }
            } catch (_: Throwable) {}

            if (restoreSettings) {
                try {
                    com.modiprincekr.thedialer.widget.RecentCallsWidgetProvider.refresh(context)
                } catch (_: Throwable) {}
                try {
                    val mgr = android.appwidget.AppWidgetManager.getInstance(context)
                    val directComp = android.content.ComponentName(context, com.modiprincekr.thedialer.widget.DirectCallWidgetProvider::class.java)
                    mgr.getAppWidgetIds(directComp)?.forEach { id ->
                        com.modiprincekr.thedialer.widget.DirectCallWidgetProvider.updateWidget(context, mgr, id)
                    }
                    val contactComp = android.content.ComponentName(context, com.modiprincekr.thedialer.widget.ContactInfoWidgetProvider::class.java)
                    mgr.getAppWidgetIds(contactComp)?.forEach { id ->
                        com.modiprincekr.thedialer.widget.ContactInfoWidgetProvider.updateWidget(context, mgr, id)
                    }
                } catch (_: Throwable) {}
            }

            restoredAny
        } catch (_: Exception) {
            false
        }
    }

    private fun filterCallingCardPrefs(prefs: SharedPreferences): Map<String, Any> {
        val result = mutableMapOf<String, Any>()
        prefs.all.forEach { (key, value) ->
            if (value != null && isCallingCardKey(key)) {
                result[key] = value
            }
        }
        return result
    }

    private fun mapToJson(map: Map<String, Any>): String {
        val json = JSONObject()
        val meta = JSONObject()
        map.forEach { (key, value) ->
            when (value) {
                is Boolean -> {
                    json.put(key, value)
                    meta.put(key, "boolean")
                }
                is Int -> {
                    json.put(key, value)
                    meta.put(key, "int")
                }
                is Long -> {
                    json.put(key, value)
                    meta.put(key, "long")
                }
                is Float -> {
                    json.put(key, value.toDouble())
                    meta.put(key, "float")
                }
                is String -> {
                    json.put(key, value)
                    meta.put(key, "string")
                }
                is Set<*> -> {
                    val arr = JSONArray()
                    value.forEach { item -> if (item != null) arr.put(item.toString()) }
                    json.put(key, arr)
                    meta.put(key, "string_set")
                }
            }
        }
        val wrapper = JSONObject()
        wrapper.put("data", json)
        wrapper.put("meta", meta)
        return wrapper.toString()
    }

    private fun prefsToJsonFiltered(prefs: SharedPreferences, predicate: (String) -> Boolean): String {
        val json = JSONObject()
        val meta = JSONObject()
        prefs.all.forEach { (key, value) ->
            if (predicate(key)) {
                when (value) {
                    is Boolean -> {
                        json.put(key, value)
                        meta.put(key, "boolean")
                    }
                    is Int -> {
                        json.put(key, value)
                        meta.put(key, "int")
                    }
                    is Long -> {
                        json.put(key, value)
                        meta.put(key, "long")
                    }
                    is Float -> {
                        json.put(key, value.toDouble())
                        meta.put(key, "float")
                    }
                    is String -> {
                        json.put(key, value)
                        meta.put(key, "string")
                    }
                    is Set<*> -> {
                        val arr = JSONArray()
                        value.forEach { item -> if (item != null) arr.put(item.toString()) }
                        json.put(key, arr)
                        meta.put(key, "string_set")
                    }
                }
            }
        }
        if (predicate(PreferenceManager.KEY_APP_LOOK) && !json.has(PreferenceManager.KEY_APP_LOOK)) {
            val v = prefs.getString(PreferenceManager.KEY_APP_LOOK, PreferenceManager.APP_LOOK_THE_DIALER)
                ?: PreferenceManager.APP_LOOK_THE_DIALER
            json.put(PreferenceManager.KEY_APP_LOOK, sanitizeAppLookValue(PreferenceManager.KEY_APP_LOOK, v))
            meta.put(PreferenceManager.KEY_APP_LOOK, "string")
        }
        if (predicate(PreferenceManager.KEY_APP_BAR_MODE) && !json.has(PreferenceManager.KEY_APP_BAR_MODE)) {
            val v = prefs.getString(PreferenceManager.KEY_APP_BAR_MODE, PreferenceManager.APP_BAR_MODE_ONE_HANDED)
                ?: PreferenceManager.APP_BAR_MODE_ONE_HANDED
            json.put(PreferenceManager.KEY_APP_BAR_MODE, sanitizeAppLookValue(PreferenceManager.KEY_APP_BAR_MODE, v))
            meta.put(PreferenceManager.KEY_APP_BAR_MODE, "string")
        }
        if (predicate(PreferenceManager.KEY_EYEOS_TAB_BAR_SURFACE) && !json.has(PreferenceManager.KEY_EYEOS_TAB_BAR_SURFACE)) {
            val v = prefs.getString(PreferenceManager.KEY_EYEOS_TAB_BAR_SURFACE, PreferenceManager.EYEOS_TAB_SURFACE_NORMAL)
                ?: PreferenceManager.EYEOS_TAB_SURFACE_NORMAL
            json.put(PreferenceManager.KEY_EYEOS_TAB_BAR_SURFACE, sanitizeAppLookValue(PreferenceManager.KEY_EYEOS_TAB_BAR_SURFACE, v))
            meta.put(PreferenceManager.KEY_EYEOS_TAB_BAR_SURFACE, "string")
        }
        if (predicate(PreferenceManager.KEY_EYEOS_LIQUID_GLASS) && !json.has(PreferenceManager.KEY_EYEOS_LIQUID_GLASS)) {
            val v = prefs.getBoolean(PreferenceManager.KEY_EYEOS_LIQUID_GLASS, false)
            json.put(PreferenceManager.KEY_EYEOS_LIQUID_GLASS, v)
            meta.put(PreferenceManager.KEY_EYEOS_LIQUID_GLASS, "boolean")
        }
        if (predicate(PreferenceManager.KEY_EYEOS_TAB_BAR_SHAPE) && !json.has(PreferenceManager.KEY_EYEOS_TAB_BAR_SHAPE)) {
            val v = prefs.getString(PreferenceManager.KEY_EYEOS_TAB_BAR_SHAPE, PreferenceManager.EYEOS_TAB_SHAPE_PILL)
                ?: PreferenceManager.EYEOS_TAB_SHAPE_PILL
            json.put(PreferenceManager.KEY_EYEOS_TAB_BAR_SHAPE, sanitizeAppLookValue(PreferenceManager.KEY_EYEOS_TAB_BAR_SHAPE, v))
            meta.put(PreferenceManager.KEY_EYEOS_TAB_BAR_SHAPE, "string")
        }
        if (predicate(PreferenceManager.KEY_ALPHABET_SCROLLBAR_ENABLED) && !json.has(PreferenceManager.KEY_ALPHABET_SCROLLBAR_ENABLED)) {
            val v = prefs.getBoolean(PreferenceManager.KEY_ALPHABET_SCROLLBAR_ENABLED, true)
            json.put(PreferenceManager.KEY_ALPHABET_SCROLLBAR_ENABLED, v)
            meta.put(PreferenceManager.KEY_ALPHABET_SCROLLBAR_ENABLED, "boolean")
        }
        if (predicate(PreferenceManager.KEY_ALPHABET_SCROLLBAR_STYLE) && !json.has(PreferenceManager.KEY_ALPHABET_SCROLLBAR_STYLE)) {
            val v = prefs.getString(PreferenceManager.KEY_ALPHABET_SCROLLBAR_STYLE, PreferenceManager.ALPHABET_SCROLLBAR_STYLE_NORMAL)
                ?: PreferenceManager.ALPHABET_SCROLLBAR_STYLE_NORMAL
            json.put(PreferenceManager.KEY_ALPHABET_SCROLLBAR_STYLE, sanitizeAlphabetScrollbarStyle(v))
            meta.put(PreferenceManager.KEY_ALPHABET_SCROLLBAR_STYLE, "string")
        }
        if (predicate(PreferenceManager.KEY_HIDE_RECENTS_FAVOURITES) && !json.has(PreferenceManager.KEY_HIDE_RECENTS_FAVOURITES)) {
            val v = prefs.getBoolean(PreferenceManager.KEY_HIDE_RECENTS_FAVOURITES, false)
            json.put(PreferenceManager.KEY_HIDE_RECENTS_FAVOURITES, v)
            meta.put(PreferenceManager.KEY_HIDE_RECENTS_FAVOURITES, "boolean")
        }
        if (predicate(PreferenceManager.KEY_RECENTS_FAVOURITES_STARTUP_STATE) && !json.has(PreferenceManager.KEY_RECENTS_FAVOURITES_STARTUP_STATE)) {
            val v = prefs.getString(PreferenceManager.KEY_RECENTS_FAVOURITES_STARTUP_STATE, PreferenceManager.RECENTS_FAVS_STARTUP_ALWAYS_EXPANDED)
                ?: PreferenceManager.RECENTS_FAVS_STARTUP_ALWAYS_EXPANDED
            json.put(PreferenceManager.KEY_RECENTS_FAVOURITES_STARTUP_STATE, sanitizeRecentsFavouritesStartupState(v))
            meta.put(PreferenceManager.KEY_RECENTS_FAVOURITES_STARTUP_STATE, "string")
        }
        if (predicate(PreferenceManager.KEY_RECENTS_FAVOURITES_LAST_EXPANDED) && !json.has(PreferenceManager.KEY_RECENTS_FAVOURITES_LAST_EXPANDED)) {
            val v = prefs.getBoolean(PreferenceManager.KEY_RECENTS_FAVOURITES_LAST_EXPANDED, true)
            json.put(PreferenceManager.KEY_RECENTS_FAVOURITES_LAST_EXPANDED, v)
            meta.put(PreferenceManager.KEY_RECENTS_FAVOURITES_LAST_EXPANDED, "boolean")
        }
        if (predicate(PreferenceManager.KEY_RECENTS_FAVOURITES_AUTO_SCROLL) && !json.has(PreferenceManager.KEY_RECENTS_FAVOURITES_AUTO_SCROLL)) {
            val v = prefs.getBoolean(PreferenceManager.KEY_RECENTS_FAVOURITES_AUTO_SCROLL, false)
            json.put(PreferenceManager.KEY_RECENTS_FAVOURITES_AUTO_SCROLL, v)
            meta.put(PreferenceManager.KEY_RECENTS_FAVOURITES_AUTO_SCROLL, "boolean")
        }
        if (predicate(PreferenceManager.KEY_CALL_OVERVIEW_ANIMATION) && !json.has(PreferenceManager.KEY_CALL_OVERVIEW_ANIMATION)) {
            val v = prefs.getBoolean(PreferenceManager.KEY_CALL_OVERVIEW_ANIMATION, false)
            json.put(PreferenceManager.KEY_CALL_OVERVIEW_ANIMATION, v)
            meta.put(PreferenceManager.KEY_CALL_OVERVIEW_ANIMATION, "boolean")
        }
        val wrapper = JSONObject()
        wrapper.put("data", json)
        wrapper.put("meta", meta)
        return wrapper.toString()
    }

    private fun prefsToJson(prefs: SharedPreferences): String {
        val json = JSONObject()
        val meta = JSONObject() // store type hints for unambiguous restore
        prefs.all.forEach { (key, value) ->
            when (value) {
                is Boolean -> {
                    json.put(key, value)
                    meta.put(key, "boolean")
                }
                is Int -> {
                    json.put(key, value)
                    meta.put(key, "int")
                }
                is Long -> {
                    json.put(key, value)
                    meta.put(key, "long")
                }
                is Float -> {
                    json.put(key, value.toDouble())
                    meta.put(key, "float")
                }
                is String -> {
                    json.put(key, value)
                    meta.put(key, "string")
                }
                is Set<*> -> {
                    val arr = JSONArray()
                    value.forEach { item -> if (item != null) arr.put(item.toString()) }
                    json.put(key, arr)
                    meta.put(key, "string_set")
                }
            }
        }
        val wrapper = JSONObject()
        wrapper.put("data", json)
        wrapper.put("meta", meta)
        return wrapper.toString()
    }

    private fun restorePrefs(
        context: Context,
        prefName: String,
        json: String,
        onlyCallingCardKeys: Boolean = false,
        restoreContactGroups: Boolean = true,
        restoreLiquidGlass: Boolean = true,
        onlyLiquidGlassKeys: Boolean = false
    ) {
        try {
            val prefs = context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
            val editor = prefs.edit()

            val raw = JSONObject(json)
            val jsonObj = if (raw.has("data")) raw.getJSONObject("data") else raw
            val meta = if (raw.has("meta")) raw.getJSONObject("meta") else JSONObject()

            val bgDir = getBackgroundsDir(context)

            fun remapString(key: String, strValue: String): String {
                val isMediaKey = key.endsWith("_bg_path") ||
                        key.endsWith("_custom_pfp_path") ||
                        key.endsWith("_pfp_path") ||
                        key == PreferenceManager.KEY_INCOMING_CUSTOM_PFP_PATH ||
                        key == PreferenceManager.KEY_ONGOING_CUSTOM_PFP_PATH
                return if (isMediaKey && strValue.isNotBlank()) {
                    val fileName = File(strValue).name
                    val localFile = File(bgDir, fileName)
                    if (localFile.exists()) localFile.absolutePath else strValue
                } else if (key == PreferenceManager.KEY_CUSTOM_FONT_PATH && strValue.isNotBlank() && strValue.endsWith("custom_font.ttf")) {
                    File(context.filesDir, "custom_font.ttf").absolutePath
                } else if (isAppLookKey(key)) {
                    sanitizeAppLookValue(key, strValue)
                } else if (key == PreferenceManager.KEY_ALPHABET_SCROLLBAR_STYLE) {
                    sanitizeAlphabetScrollbarStyle(strValue)
                } else if (key == PreferenceManager.KEY_RECENTS_FAVOURITES_STARTUP_STATE) {
                    sanitizeRecentsFavouritesStartupState(strValue)
                } else {
                    strValue
                }
            }

            if (prefName == PREFS_RIVO && !onlyCallingCardKeys && !onlyLiquidGlassKeys) {
                val protectedLifecycleKeys = setOf(
                    PreferenceManager.KEY_FIRST_LAUNCH_DONE,
                    PreferenceManager.KEY_DIALER_POPUP_SHOWN,
                    PreferenceManager.KEY_TELEGRAM_SHOWN,
                    PreferenceManager.KEY_APP_OPEN_COUNT,
                    PreferenceManager.KEY_LAST_APP_VERSION,
                    PreferenceManager.KEY_DONATE_POPUP_SHOWN_INSTALL,
                    PreferenceManager.KEY_DOWNLOADED_UPDATE_VERSION
                )
                prefs.all.keys.forEach { existingKey ->
                    if (!jsonObj.has(existingKey) &&
                        existingKey !in protectedLifecycleKeys &&
                        !isContactGroupKey(existingKey) &&
                        (restoreLiquidGlass || !isLiquidGlassKey(existingKey))
                    ) {
                        editor.remove(existingKey)
                    }
                }
            }

            jsonObj.keys().forEach { key ->
                if (onlyCallingCardKeys && !isCallingCardKey(key)) {
                    return@forEach
                }
                if (onlyLiquidGlassKeys && !isLiquidGlassKey(key)) {
                    return@forEach
                }
                if (!restoreLiquidGlass && isLiquidGlassKey(key)) {
                    return@forEach
                }
                if (!restoreContactGroups && isContactGroupKey(key)) {
                    return@forEach
                }
                if (!restoreContactGroups && key == PreferenceManager.KEY_CONTACTS_DISPLAY_ORDER) {
                    val incoming = jsonObj.optString(key, "")
                        .split(",").filter { !it.startsWith("group_") && it.isNotBlank() }
                    val currentGroupKeys = prefs.getString(PreferenceManager.KEY_CONTACTS_DISPLAY_ORDER, "")
                        ?.split(",")?.filter { it.startsWith("group_") && it.isNotBlank() } ?: emptyList()
                    val merged = (incoming + currentGroupKeys).distinct()
                    editor.putString(key, merged.joinToString(","))
                    return@forEach
                }
                val typeHint = meta.optString(key, "")
                when (typeHint) {
                    "boolean" -> {
                        editor.putBoolean(key, jsonObj.getBoolean(key))
                    }
                    "int" -> {
                        editor.putInt(key, jsonObj.getInt(key))
                    }
                    "long" -> {
                        editor.putLong(key, jsonObj.getLong(key))
                    }
                    "float" -> {
                        editor.putFloat(key, jsonObj.getDouble(key).toFloat())
                    }
                    "string" -> {
                        val str = jsonObj.optString(key, "")
                        editor.putString(key, remapString(key, str))
                    }
                    "string_set" -> {
                        val arr = jsonObj.optJSONArray(key)
                        if (arr != null) {
                            val set = mutableSetOf<String>()
                            for (i in 0 until arr.length()) {
                                set.add(arr.getString(i))
                            }
                            editor.putStringSet(key, set)
                        }
                    }
                    else -> {
                        // Fallback for legacy backups without full type hints
                        when (val value = jsonObj.get(key)) {
                            is Boolean -> editor.putBoolean(key, value)
                            is Int -> editor.putInt(key, value)
                            is Long -> {
                                if (value in Int.MIN_VALUE..Int.MAX_VALUE) editor.putInt(key, value.toInt())
                                else editor.putLong(key, value)
                            }
                            is Double -> editor.putFloat(key, value.toFloat())
                            is String -> {
                                editor.putString(key, remapString(key, value))
                            }
                            is JSONArray -> {
                                val set = mutableSetOf<String>()
                                for (i in 0 until value.length()) {
                                    set.add(value.getString(i))
                                }
                                editor.putStringSet(key, set)
                            }
                        }
                    }
                }
            }
            editor.commit()
        } catch (_: Exception) {}
    }

    /**
     * Fixes any background and custom PFP file paths in SharedPreferences after a restore.
     * Ensures all background and PFP paths point to existing files in the current device's backgrounds directory.
     */
    private fun fixBackgroundPathsAfterRestore(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_RIVO, Context.MODE_PRIVATE)
            val editor = prefs.edit()
            val bgDir = getBackgroundsDir(context)
            var modified = false

            val mediaDir = getContactMediaDir(context)
            val gifsDir = getContactGifsDir(context)

            prefs.all.forEach { (key, value) ->
                val isMediaKey = key.endsWith("_bg_path") ||
                        key.endsWith("_custom_pfp_path") ||
                        key.endsWith("_pfp_path") ||
                        key == PreferenceManager.KEY_INCOMING_CUSTOM_PFP_PATH ||
                        key == PreferenceManager.KEY_ONGOING_CUSTOM_PFP_PATH
                val isContactMediaKey = key.endsWith("_media_bg") || key.endsWith("_gif_bg")

                if (isMediaKey && value is String && value.isNotBlank()) {
                    val file = File(value)
                    if (!file.exists()) {
                        val fileName = file.name
                        val localFile = File(bgDir, fileName)
                        val candidateMedia = File(mediaDir, fileName)
                        when {
                            localFile.exists() -> {
                                editor.putString(key, localFile.absolutePath)
                                modified = true
                            }
                            candidateMedia.exists() -> {
                                editor.putString(key, candidateMedia.absolutePath)
                                modified = true
                            }
                        }
                    }
                } else if (isContactMediaKey && value is String && value.isNotBlank()) {
                    val file = File(value)
                    if (!file.exists()) {
                        val fileName = file.name
                        val localMedia = File(mediaDir, fileName)
                        val localGif = File(gifsDir, fileName)
                        val localBg = File(bgDir, fileName)
                        when {
                            localMedia.exists() -> {
                                editor.putString(key, localMedia.absolutePath)
                                modified = true
                            }
                            localGif.exists() -> {
                                editor.putString(key, localGif.absolutePath)
                                modified = true
                            }
                            localBg.exists() -> {
                                editor.putString(key, localBg.absolutePath)
                                modified = true
                            }
                        }
                    }
                }
            }

            // Also check if any background or custom PFP type is configured but its path is empty or pointing to a missing file
            val allKeys = prefs.all.keys.toList()
            allKeys.forEach { key ->
                if (key.endsWith("_bg_type")) {
                    val prefix = key.removeSuffix("_bg_type")
                    val type = prefs.getString(key, "none") ?: "none"
                    if (type == "wallpaper" || type == "picture" || type == "video") {
                        val pathKey = "${prefix}_bg_path"
                        val currentPath = prefs.getString(pathKey, "") ?: ""
                        val file = if (currentPath.isNotBlank()) File(currentPath) else null
                        if (file == null || !file.exists()) {
                            val candidates = listOf(
                                File(bgDir, "custom_bg_${prefix}.png"),
                                File(bgDir, "custom_bg_${prefix}.jpg"),
                                File(bgDir, "custom_bg_${prefix}.mp4"),
                                File(bgDir, "${prefix}_bg.png"),
                                File(bgDir, "${prefix}_bg.jpg"),
                                File(bgDir, "${prefix}_bg.mp4")
                            )
                            val matched = candidates.firstOrNull { it.exists() }
                            if (matched != null) {
                                editor.putString(pathKey, matched.absolutePath)
                                modified = true
                            }
                        }
                    }
                } else if (key.endsWith("_custom_pfp_type")) {
                    val prefix = key.removeSuffix("_custom_pfp_type")
                    val type = prefs.getString(key, "none") ?: "none"
                    if (type == "wallpaper" || type == "picture" || type == "video") {
                        val pathKey = "${prefix}_custom_pfp_path"
                        val currentPath = prefs.getString(pathKey, "") ?: ""
                        val file = if (currentPath.isNotBlank()) File(currentPath) else null
                        if (file == null || !file.exists()) {
                            val candidates = listOf(
                                File(bgDir, "custom_pfp_${prefix}.png"),
                                File(bgDir, "custom_pfp_${prefix}.jpg"),
                                File(bgDir, "custom_pfp_${prefix}.mp4"),
                                File(bgDir, "${prefix}_pfp.png"),
                                File(bgDir, "${prefix}_pfp.jpg"),
                                File(bgDir, "${prefix}_pfp.mp4"),
                                File(bgDir, "${prefix}_custom_pfp.png"),
                                File(bgDir, "${prefix}_custom_pfp.jpg")
                            )
                            val matched = candidates.firstOrNull { it.exists() }
                            if (matched != null) {
                                editor.putString(pathKey, matched.absolutePath)
                                modified = true
                            }
                        }
                    }
                }
            }

            if (modified) {
                editor.apply()
            }
        } catch (_: Exception) {}
    }

    fun listBackups(context: Context): List<File> =
        getBackupDir(context).listFiles()
            ?.filter { it.extension == "everdialer" }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

    enum class ContactsExportFormat(val extension: String, val mimeType: String, val label: String) {
        VCF("vcf", "text/vcard", "VCF (vCard)"),
        CSV("csv", "text/csv", "CSV (Spreadsheet)"),
        JSON("json", "application/json", "JSON (Structured)")
    }

    data class ContactsTransferResult(
        val success: Boolean,
        val count: Int = 0,
        val skipped: Int = 0,
        val errorMessage: String? = null
    )

    fun exportContactsToUri(
        context: Context,
        uri: android.net.Uri,
        format: ContactsExportFormat
    ): ContactsTransferResult {
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_CONTACTS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return ContactsTransferResult(false, errorMessage = "Contacts permission is required to export contacts.")
        }
        return try {
            val contactsRepo = GlobalContext.get().getOrNull<IContactsRepository>()
                ?: ContactsRepository(context.contentResolver, context)
            val contacts = contactsRepo.getContacts()
            val payload = when (format) {
                ContactsExportFormat.VCF -> buildVcfString(contacts)
                ContactsExportFormat.CSV -> buildCsvString(contacts)
                ContactsExportFormat.JSON -> buildContactsJsonString(contacts)
            }
            val written = context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                true
            } ?: false
            if (!written) {
                ContactsTransferResult(false, errorMessage = "Could not open destination file for writing.")
            } else {
                ContactsTransferResult(true, count = contacts.size)
            }
        } catch (e: Exception) {
            android.util.Log.e("BackupManager", "exportContactsToUri failed", e)
            ContactsTransferResult(false, errorMessage = e.message ?: "Failed to export contacts.")
        }
    }

    fun importContactsFromUri(
        context: Context,
        uri: android.net.Uri
    ): ContactsTransferResult {
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.WRITE_CONTACTS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED ||
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_CONTACTS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return ContactsTransferResult(false, errorMessage = "Read & Write Contacts permissions are required to restore contacts.")
        }
        return try {
            val rawText = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: return ContactsTransferResult(false, errorMessage = "Could not read selected file.")
            val trimmed = rawText.trim()
            if (trimmed.isEmpty()) {
                return ContactsTransferResult(false, errorMessage = "Selected file is empty.")
            }
            val lowerUri = uri.toString().lowercase(Locale.ROOT)
            val parsed = when {
                trimmed.contains("BEGIN:VCARD", ignoreCase = true) || lowerUri.endsWith(".vcf") ->
                    parseVcfContacts(trimmed)
                trimmed.startsWith("[") || trimmed.startsWith("{") || lowerUri.endsWith(".json") ->
                    parseJsonContacts(trimmed)
                else -> parseCsvContacts(trimmed)
            }
            if (parsed.isEmpty()) {
                return ContactsTransferResult(false, errorMessage = "No valid contacts found in this file.")
            }
            val contactsRepo = GlobalContext.get().getOrNull<IContactsRepository>()
                ?: ContactsRepository(context.contentResolver, context)
            val existing = contactsRepo.getContacts().toMutableList()
            var imported = 0
            var skipped = 0
            for (c in parsed) {
                val alreadyExists = existing.any { ec ->
                    val nameMatch = c.name.isNotBlank() && ec.name.equals(c.name, ignoreCase = true)
                    val numMatch = c.phoneNumbers.isNotEmpty() && ec.phoneNumbers.any { ep ->
                        c.phoneNumbers.any { np -> numbersLikelyMatch(ep, np) }
                    }
                    (nameMatch && numMatch) || (c.name.isBlank() && numMatch) || (nameMatch && c.phoneNumbers.isEmpty() && ec.phoneNumbers.isEmpty())
                }
                if (alreadyExists) {
                    skipped++
                } else if (c.name.isNotBlank() || c.phoneNumbers.isNotEmpty()) {
                    val saved = try {
                        contactsRepo.saveContact(c)
                        true
                    } catch (_: Exception) {
                        false
                    }
                    if (saved) {
                        imported++
                        existing.add(c)
                    } else {
                        skipped++
                    }
                } else {
                    skipped++
                }
            }
            try {
                GlobalContext.get().getOrNull<com.modiprincekr.thedialer.controller.ContactsViewModel>()?.fetchContacts()
            } catch (_: Throwable) {}
            ContactsTransferResult(true, count = imported, skipped = skipped)
        } catch (e: Exception) {
            android.util.Log.e("BackupManager", "importContactsFromUri failed", e)
            ContactsTransferResult(false, errorMessage = e.message ?: "Failed to restore contacts.")
        }
    }

    private fun buildVcfString(contacts: List<Contact>): String {
        fun esc(s: String): String = s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n")
        val sb = StringBuilder()
        for (c in contacts) {
            val safeName = c.name.ifBlank { c.phoneNumbers.firstOrNull() ?: "Unknown" }
            sb.append("BEGIN:VCARD\r\n")
            sb.append("VERSION:3.0\r\n")
            sb.append("FN:").append(esc(safeName)).append("\r\n")
            val parts = safeName.trim().split(Regex("\\s+"), limit = 2)
            val first = parts.getOrNull(0).orEmpty()
            val last = parts.getOrNull(1).orEmpty()
            sb.append("N:").append(esc(last)).append(";").append(esc(first)).append(";;;\r\n")
            for (phone in c.phoneNumbers.distinct()) {
                if (phone.isNotBlank()) sb.append("TEL;TYPE=CELL:").append(phone.trim()).append("\r\n")
            }
            for (email in c.emails.distinct()) {
                if (email.isNotBlank()) sb.append("EMAIL;TYPE=INTERNET:").append(email.trim()).append("\r\n")
            }
            for (addr in c.addresses.distinct()) {
                if (addr.isNotBlank()) sb.append("ADR;TYPE=HOME:;;").append(esc(addr.trim())).append(";;;;\r\n")
            }
            c.note?.takeIf { it.isNotBlank() }?.let { note ->
                sb.append("NOTE:").append(esc(note)).append("\r\n")
            }
            sb.append("END:VCARD\r\n")
        }
        return sb.toString()
    }

    private fun buildCsvString(contacts: List<Contact>): String {
        fun csvCell(s: String): String = "\"" + s.replace("\"", "\"\"") + "\""
        val sb = StringBuilder()
        sb.append("Name,Phone Numbers,Emails,Addresses,Favorite,Note\r\n")
        for (c in contacts) {
            sb.append(csvCell(c.name)).append(",")
                .append(csvCell(c.phoneNumbers.joinToString("; "))).append(",")
                .append(csvCell(c.emails.joinToString("; "))).append(",")
                .append(csvCell(c.addresses.joinToString("; "))).append(",")
                .append(if (c.isFavorite) "true" else "false").append(",")
                .append(csvCell(c.note ?: ""))
                .append("\r\n")
        }
        return sb.toString()
    }

    private fun buildContactsJsonString(contacts: List<Contact>): String {
        val arr = JSONArray()
        contacts.forEach { c ->
            val obj = JSONObject()
            obj.put("name", c.name)
            obj.put("isFavorite", c.isFavorite)
            obj.put("phoneNumbers", JSONArray().apply { c.phoneNumbers.forEach { put(it) } })
            obj.put("emails", JSONArray().apply { c.emails.forEach { put(it) } })
            obj.put("addresses", JSONArray().apply { c.addresses.forEach { put(it) } })
            if (!c.note.isNullOrBlank()) obj.put("note", c.note)
            arr.put(obj)
        }
        return arr.toString(2)
    }

    private fun parseVcfContacts(raw: String): List<Contact> {
        val unfolded = raw.replace("\r\n ", "").replace("\r\n\t", "").replace("\n ", "").replace("\n\t", "")
        val lines = unfolded.lines()
        val result = mutableListOf<Contact>()
        var inCard = false
        var fn = ""
        var structuredName = ""
        val phones = mutableListOf<String>()
        val emails = mutableListOf<String>()
        val addresses = mutableListOf<String>()
        var note: String? = null

        fun unescapeVcf(v: String): String =
            v.replace("\\n", "\n").replace("\\N", "\n").replace("\\;", ";").replace("\\,", ",").replace("\\\\", "\\").trim()

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.equals("BEGIN:VCARD", ignoreCase = true)) {
                inCard = true
                fn = ""
                structuredName = ""
                phones.clear()
                emails.clear()
                addresses.clear()
                note = null
                continue
            }
            if (line.equals("END:VCARD", ignoreCase = true)) {
                if (inCard) {
                    val resolvedName = fn.ifBlank { structuredName }.ifBlank { phones.firstOrNull() ?: "Unknown" }
                    if (resolvedName.isNotBlank() || phones.isNotEmpty()) {
                        result.add(
                            Contact(
                                id = "",
                                name = resolvedName,
                                phoneNumbers = phones.distinct(),
                                emails = emails.distinct(),
                                addresses = addresses.distinct(),
                                note = note
                            )
                        )
                    }
                }
                inCard = false
                continue
            }
            if (!inCard) continue
            val colonIdx = line.indexOf(':')
            if (colonIdx <= 0) continue
            val propPart = line.substring(0, colonIdx).uppercase(Locale.ROOT)
            val valPart = line.substring(colonIdx + 1)
            val propName = propPart.substringBefore(';')
            when (propName) {
                "FN" -> fn = unescapeVcf(valPart)
                "N" -> {
                    val nParts = valPart.split(';').map { unescapeVcf(it) }.filter { it.isNotBlank() }
                    structuredName = if (nParts.size >= 2) "${nParts[1]} ${nParts[0]}".trim() else nParts.firstOrNull().orEmpty()
                }
                "TEL" -> valPart.trim().takeIf { it.isNotBlank() }?.let { phones.add(it) }
                "EMAIL" -> valPart.trim().takeIf { it.isNotBlank() }?.let { emails.add(unescapeVcf(it)) }
                "ADR" -> {
                    val joined = valPart.split(';').map { unescapeVcf(it) }.filter { it.isNotBlank() }.joinToString(", ")
                    if (joined.isNotBlank()) addresses.add(joined)
                }
                "NOTE" -> valPart.takeIf { it.isNotBlank() }?.let { note = unescapeVcf(it) }
            }
        }
        return result
    }

    private fun parseJsonContacts(raw: String): List<Contact> {
        val arr = if (raw.startsWith("[")) JSONArray(raw) else JSONObject(raw).optJSONArray("contacts") ?: JSONArray()
        val list = mutableListOf<Contact>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val cName = obj.optString("name", "").trim()
            val isFavorite = obj.optBoolean("isFavorite", false)
            val phones = mutableListOf<String>()
            obj.optJSONArray("phoneNumbers")?.let { pArr ->
                for (j in 0 until pArr.length()) pArr.optString(j).trim().takeIf { it.isNotBlank() }?.let { phones.add(it) }
            }
            if (phones.isEmpty()) {
                obj.optString("phone", "").trim().takeIf { it.isNotBlank() }?.let { phones.add(it) }
            }
            val emails = mutableListOf<String>()
            obj.optJSONArray("emails")?.let { eArr ->
                for (j in 0 until eArr.length()) eArr.optString(j).trim().takeIf { it.isNotBlank() }?.let { emails.add(it) }
            }
            val addrs = mutableListOf<String>()
            obj.optJSONArray("addresses")?.let { aArr ->
                for (j in 0 until aArr.length()) aArr.optString(j).trim().takeIf { it.isNotBlank() }?.let { addrs.add(it) }
            }
            val note = obj.optString("note", "").takeIf { it.isNotBlank() }
            if (cName.isNotBlank() || phones.isNotEmpty()) {
                list.add(
                    Contact(
                        id = "",
                        name = cName.ifBlank { phones.firstOrNull() ?: "Unknown" },
                        phoneNumbers = phones.distinct(),
                        emails = emails.distinct(),
                        addresses = addrs.distinct(),
                        isFavorite = isFavorite,
                        note = note
                    )
                )
            }
        }
        return list
    }

    private fun parseCsvContacts(raw: String): List<Contact> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < raw.length && raw[i + 1] == '"') {
                        cell.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    cell.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < raw.length && raw[i + 1] == '\n') i++
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> cell.append(ch)
                }
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString())
            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
        }
        if (rows.isEmpty()) return emptyList()

        val firstRowLower = rows.first().map { it.trim().lowercase(Locale.ROOT) }
        val hasHeader = firstRowLower.any { it.contains("name") || it.contains("phone") || it.contains("number") }
        val dataRows = if (hasHeader) rows.drop(1) else rows
        val nameCol = if (hasHeader) firstRowLower.indexOfFirst { it.contains("name") }.takeIf { it >= 0 } ?: 0 else 0
        val phoneCol = if (hasHeader) firstRowLower.indexOfFirst { it.contains("phone") || it.contains("number") || it.contains("tel") }.takeIf { it >= 0 } ?: 1 else 1
        val emailCol = if (hasHeader) firstRowLower.indexOfFirst { it.contains("email") } else 2
        val addrCol = if (hasHeader) firstRowLower.indexOfFirst { it.contains("address") || it.contains("addr") } else 3
        val favCol = if (hasHeader) firstRowLower.indexOfFirst { it.contains("fav") || it.contains("star") } else 4
        val noteCol = if (hasHeader) firstRowLower.indexOfFirst { it.contains("note") } else 5

        val list = mutableListOf<Contact>()
        for (r in dataRows) {
            val cName = r.getOrNull(nameCol)?.trim().orEmpty()
            val phones = r.getOrNull(phoneCol)?.split(';')
                ?.map { it.trim() }?.filter { it.isNotBlank() }?.distinct().orEmpty()
            val emails = if (emailCol >= 0) r.getOrNull(emailCol)?.split(';')
                ?.map { it.trim() }?.filter { it.isNotBlank() }?.distinct().orEmpty() else emptyList()
            val addrs = if (addrCol >= 0) r.getOrNull(addrCol)?.split(';')
                ?.map { it.trim() }?.filter { it.isNotBlank() }?.distinct().orEmpty() else emptyList()
            val isFav = if (favCol >= 0) r.getOrNull(favCol)?.trim().equals("true", ignoreCase = true) else false
            val note = if (noteCol >= 0) r.getOrNull(noteCol)?.trim()?.takeIf { it.isNotBlank() } else null
            if (cName.isNotBlank() || phones.isNotEmpty()) {
                list.add(
                    Contact(
                        id = "",
                        name = cName.ifBlank { phones.firstOrNull() ?: "Unknown" },
                        phoneNumbers = phones,
                        emails = emails,
                        addresses = addrs,
                        isFavorite = isFav,
                        note = note
                    )
                )
            }
        }
        return list
    }
}
