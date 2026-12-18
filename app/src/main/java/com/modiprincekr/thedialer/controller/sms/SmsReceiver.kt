package com.modiprincekr.thedialer.controller.sms

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import android.provider.Telephony
import android.telephony.PhoneNumberUtils
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.modiprincekr.thedialer.MainActivity
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.controller.FloatingSmsService
import com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository
import com.modiprincekr.thedialer.controller.util.FinanceSmsParser
import com.modiprincekr.thedialer.controller.util.GlobalSpamEngine
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.modal.data.FinanceTransaction
import com.modiprincekr.thedialer.util.BrandLogoResolver
import java.text.DecimalFormat
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) {
            return
        }

        val messages = try {
            Telephony.Sms.Intents.getMessagesFromIntent(intent)
        } catch (_: Throwable) {
            return
        }

        if (messages.isNullOrEmpty()) return

        val address = messages[0].displayOriginatingAddress ?: messages[0].originatingAddress ?: "Unknown"
        val timestamp = messages[0].timestampMillis
        val bodyBuilder = StringBuilder()
        for (msg in messages) {
            bodyBuilder.append(msg.displayMessageBody ?: msg.messageBody ?: "")
        }
        val fullBody = bodyBuilder.toString()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Check if this identical message has already been written (deduplication)
                var alreadyExists = false
                try {
                    context.contentResolver.query(
                        Telephony.Sms.Inbox.CONTENT_URI,
                        arrayOf(Telephony.Sms._ID),
                        "${Telephony.Sms.ADDRESS} = ? AND ${Telephony.Sms.BODY} = ? AND ${Telephony.Sms.DATE} >= ? AND ${Telephony.Sms.DATE} <= ?",
                        arrayOf(address, fullBody, (timestamp - 4000L).toString(), (timestamp + 4000L).toString()),
                        null
                    )?.use { cursor ->
                        if (cursor.count > 0) {
                            alreadyExists = true
                        }
                    }
                } catch (_: Throwable) {}

                var threadId = try {
                    Telephony.Threads.getOrCreateThreadId(context, address)
                } catch (_: Throwable) {
                    -1L
                }

                var insertedMessageId = -1L
                if (!alreadyExists) {
                    val values = ContentValues().apply {
                        put(Telephony.Sms.ADDRESS, address)
                        put(Telephony.Sms.BODY, fullBody)
                        put(Telephony.Sms.DATE, timestamp)
                        put(Telephony.Sms.READ, 0)
                        put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                        if (threadId > 0) {
                            put(Telephony.Sms.THREAD_ID, threadId)
                        }
                    }
                    val insertedUri = try {
                        context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
                    } catch (_: Throwable) {
                        null
                    }
                    insertedMessageId = try {
                        insertedUri?.lastPathSegment?.toLongOrNull() ?: -1L
                    } catch (_: Throwable) {
                        -1L
                    }
                }

                // Explicitly notify content resolver so all observers pick it up
                try {
                    context.contentResolver.notifyChange(Telephony.Sms.CONTENT_URI, null)
                    context.contentResolver.notifyChange(Telephony.Sms.Inbox.CONTENT_URI, null)
                    context.contentResolver.notifyChange(Uri.parse("content://mms-sms/conversations"), null)
                    if (threadId > 0) {
                        context.contentResolver.notifyChange(Uri.parse("content://mms-sms/conversations/$threadId"), null)
                    }
                } catch (_: Throwable) {}

                // Broadcast in-process event to instantly update active screens & Finance Passbook
                SmsEventBus.notifyNewSms(if (threadId > 0) threadId else null)
                runCatching {
                    FinanceLedgerRepository.refresh(context)
                }

                try {
                    val syncMgr = org.koin.core.context.GlobalContext.get().getOrNull<com.modiprincekr.thedialer.controller.util.PcBluetoothSyncManager>()
                    syncMgr?.triggerImmediateSync()
                } catch (_: Throwable) {}

                // Resolve contact name and photo for notification
                val prefs = PreferenceManager(context)
                if (threadId > 0 && prefs.isSmsThreadArchived(threadId)) {
                    val keepArchived = prefs.getBoolean(PreferenceManager.KEY_SMS_KEEP_CHATS_ARCHIVED, true)
                    if (!keepArchived) {
                        prefs.setSmsThreadArchived(threadId, false)
                    }
                }
                // Transactional/Service DLT headers (-S, -T, -G) & known bank/UPI headers are never dropped/blocked as spam
                val isWhitelistedTransactional = runCatching {
                    GlobalSpamEngine.isTransactionalSmsWhitelisted(address, fullBody)
                }.getOrDefault(false)
                val isBlocked = !isWhitelistedTransactional &&
                    com.modiprincekr.thedialer.controller.util.BlockedNumbersManager.isBlocked(context, prefs, address)
                val isMuted = prefs.isSmsMuted(address)

                val isInSmsSection = MainActivity.isSmsSectionActive
                val isFloatingChatOpenForThis = FloatingSmsService.isChatOpenFor(address, threadId)

                if (!isBlocked && !isMuted && !isInSmsSection && !isFloatingChatOpenForThis) {
                    val resolvedContact = resolveContact(context, address)
                    showSmsNotification(
                        context = context,
                        sender = address,
                        contactName = resolvedContact.name,
                        photoUri = resolvedContact.photoUri,
                        message = fullBody,
                        threadId = threadId,
                        messageId = insertedMessageId,
                        timestamp = timestamp
                    )
                    if (shouldTriggerFloatingBubble(context, prefs, address, resolvedContact)) {
                        FloatingSmsService.start(
                            context = context,
                            threadId = threadId,
                            address = address,
                            contactName = resolvedContact.name,
                            photoUri = resolvedContact.photoUri
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private data class ResolvedSmsContact(
        val name: String?,
        val photoUri: String?,
        val isContact: Boolean,
        val isFavorite: Boolean
    )

    private fun shouldTriggerFloatingBubble(
        context: Context,
        prefs: PreferenceManager,
        senderAddress: String,
        resolvedContact: ResolvedSmsContact
    ): Boolean {
        if (!prefs.getBoolean(PreferenceManager.KEY_SMS_FLOATING_BUBBLE, false)) return false
        if (!Settings.canDrawOverlays(context)) return false

        val useSpecific = prefs.getBoolean(PreferenceManager.KEY_SMS_FLOATING_USE_SPECIFIC, false)
        if (useSpecific) {
            val rawSpecific = prefs.getString(PreferenceManager.KEY_SMS_FLOATING_SPECIFIC_NUMBERS, "") ?: ""
            val specificNumbers = rawSpecific.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (specificNumbers.isEmpty()) return false
            val normalizedIncoming = senderAddress.filter(Char::isDigit).takeLast(10)
            return specificNumbers.any { saved ->
                val normalizedSaved = saved.filter(Char::isDigit).takeLast(10)
                (normalizedIncoming.isNotEmpty() && normalizedSaved.isNotEmpty() && normalizedIncoming == normalizedSaved) ||
                    PhoneNumberUtils.compare(context, senderAddress, saved)
            }
        }

        val showUnknown = prefs.getBoolean(PreferenceManager.KEY_SMS_FLOATING_SHOW_UNKNOWN, true)
        val showContacts = prefs.getBoolean(PreferenceManager.KEY_SMS_FLOATING_SHOW_CONTACTS, true)
        val showFavourites = prefs.getBoolean(PreferenceManager.KEY_SMS_FLOATING_SHOW_FAVOURITES, true)

        return when {
            !resolvedContact.isContact -> showUnknown
            resolvedContact.isFavorite -> showFavourites || showContacts
            else -> showContacts
        }
    }

    private fun resolveContact(context: Context, phoneNumber: String): ResolvedSmsContact {
        return try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber))
            context.contentResolver.query(
                uri,
                arrayOf(
                    ContactsContract.PhoneLookup.DISPLAY_NAME,
                    ContactsContract.PhoneLookup.PHOTO_URI,
                    ContactsContract.PhoneLookup.STARRED
                ),
                null,
                null,
                null
            )?.use { c ->
                var found = false
                var name: String? = null
                var photo: String? = null
                var isFavorite = false
                while (c.moveToNext()) {
                    found = true
                    if (name.isNullOrBlank()) {
                        name = c.getString(0)?.takeIf { it.isNotBlank() }
                    }
                    if (photo.isNullOrBlank()) {
                        photo = c.getString(1)?.takeIf { it.isNotBlank() }
                    }
                    if (c.getInt(2) == 1) {
                        isFavorite = true
                    }
                }
                ResolvedSmsContact(
                    name = name,
                    photoUri = photo,
                    isContact = found,
                    isFavorite = isFavorite
                )
            } ?: ResolvedSmsContact(null, null, isContact = false, isFavorite = false)
        } catch (_: Throwable) {
            ResolvedSmsContact(null, null, isContact = false, isFavorite = false)
        }
    }

    private fun getCircularBitmap(src: Bitmap): Bitmap {
        val size = Math.min(src.width, src.height)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val left = (size - src.width) / 2f
        val top = (size - src.height) / 2f
        canvas.drawBitmap(src, left, top, paint)
        return output
    }

    private fun createAvatarBitmap(context: Context, displayName: String, autoColor: Boolean): Bitmap {
        val density = context.resources.displayMetrics.density
        val size = (64 * density).toInt().coerceAtLeast(128)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = if (autoColor) {
            val colors = intArrayOf(
                0xFFC62828.toInt(), 0xFFAD1457.toInt(), 0xFF6A1B9A.toInt(), 0xFF4527A0.toInt(),
                0xFF283593.toInt(), 0xFF1565C0.toInt(), 0xFF0277BD.toInt(), 0xFF00838F.toInt(),
                0xFF00695C.toInt(), 0xFF2E7D32.toInt(), 0xFF558B2F.toInt(), 0xFF9E9D24.toInt(),
                0xFFF9A825.toInt(), 0xFFFF8F00.toInt(), 0xFFE65100.toInt(), 0xFFBF360C.toInt()
            )
            val key = displayName.ifBlank { "unknown" }
            colors[Math.abs(key.hashCode()) % colors.size]
        } else {
            0xFF5C5B60.toInt()
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bgPaint)

        val firstChar = displayName.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: ""
        if (firstChar.isNotEmpty()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = size * 0.45f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            val yPos = (size / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
            canvas.drawText(firstChar, size / 2f, yPos, textPaint)
        }
        return bitmap
    }

    private fun showSmsNotification(
        context: Context,
        sender: String,
        contactName: String?,
        photoUri: String?,
        message: String,
        threadId: Long,
        messageId: Long,
        timestamp: Long
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channelId = "ever_sms_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "SMS Messages",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for incoming SMS messages"
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }

        val notifId = if (threadId > 0) threadId.toInt() else sender.hashCode()
        val resolvedBrand = if (contactName.isNullOrBlank() || photoUri.isNullOrBlank()) {
            BrandLogoResolver.resolve(sender, contactName)
        } else null
        val displayName = contactName?.takeIf { it.isNotBlank() } ?: resolvedBrand?.displayName ?: sender

        // 1. Content PendingIntent -> Opens conversation in The Dialer
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("sms_address", sender)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        // 2. Avatar bitmap (contact photo -> verified brand emblem -> "The SMS" chat-bubble icon)
        val theSmsBadgeBitmap = createTheSmsBadgeBitmap(context)
        val avatarBitmap = try {
            if (!photoUri.isNullOrBlank()) {
                val uri = Uri.parse(photoUri)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val raw = BitmapFactory.decodeStream(stream)
                    if (raw != null) getCircularBitmap(raw) else null
                }
            } else null
        } catch (_: Throwable) {
            null
        } ?: if (resolvedBrand != null) {
            BrandLogoResolver.createBrandNotificationBitmap(context, resolvedBrand)
        } else {
            theSmsBadgeBitmap
        }

        // 3. Pending intents for actions: Reply, Mark Read, Delete
        // Mark Read Action
        val markReadIntent = Intent(context, SmsActionReceiver::class.java).apply {
            action = SmsActionReceiver.ACTION_MARK_READ
            putExtra(SmsActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
            putExtra(SmsActionReceiver.EXTRA_THREAD_ID, threadId)
            putExtra(SmsActionReceiver.EXTRA_MESSAGE_ID, messageId)
            putExtra(SmsActionReceiver.EXTRA_ADDRESS, sender)
        }
        val markReadPendingIntent = PendingIntent.getBroadcast(
            context,
            (sender + "_read").hashCode(),
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        // Delete Action
        val deleteIntent = Intent(context, SmsActionReceiver::class.java).apply {
            action = SmsActionReceiver.ACTION_DELETE
            putExtra(SmsActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
            putExtra(SmsActionReceiver.EXTRA_THREAD_ID, threadId)
            putExtra(SmsActionReceiver.EXTRA_MESSAGE_ID, messageId)
            putExtra(SmsActionReceiver.EXTRA_ADDRESS, sender)
        }
        val deletePendingIntent = PendingIntent.getBroadcast(
            context,
            (sender + "_delete").hashCode(),
            deleteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        // Inline Reply Action (RemoteInput)
        val replyRemoteInput = RemoteInput.Builder(SmsActionReceiver.KEY_TEXT_REPLY)
            .setLabel("Reply to $displayName...")
            .build()

        val replyBroadcastIntent = Intent(context, SmsActionReceiver::class.java).apply {
            action = SmsActionReceiver.ACTION_REPLY
            putExtra(SmsActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
            putExtra(SmsActionReceiver.EXTRA_THREAD_ID, threadId)
            putExtra(SmsActionReceiver.EXTRA_MESSAGE_ID, messageId)
            putExtra(SmsActionReceiver.EXTRA_ADDRESS, sender)
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            (sender + "_reply").hashCode(),
            replyBroadcastIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_UPDATE_CURRENT)
        )

        // Action buttons for NotificationCompat
        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notif_reply,
            "Reply",
            replyPendingIntent
        ).addRemoteInput(replyRemoteInput).build()

        val markReadAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notif_mark_read,
            "Mark Read",
            markReadPendingIntent
        ).build()

        val deleteAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notif_delete,
            "Delete",
            deletePendingIntent
        ).build()

        val otpCode = com.modiprincekr.thedialer.ai.SmartSmsAiProcessor.extractOtpCode(message)
        if (!otpCode.isNullOrBlank()) {
            val otpIntent = Intent(context, OtpCopyReceiver::class.java).apply {
                action = OtpCopyReceiver.ACTION_COPY_OTP
                putExtra(OtpCopyReceiver.EXTRA_OTP_CODE, otpCode)
                putExtra(OtpCopyReceiver.EXTRA_NOTIFICATION_ID, notifId)
                putExtra(OtpCopyReceiver.EXTRA_THREAD_ID, threadId)
            }
            val otpPendingIntent = PendingIntent.getBroadcast(
                context,
                (sender + "_otp_" + otpCode).hashCode(),
                otpIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
            )
            val copyAction = NotificationCompat.Action.Builder(
                R.drawable.ic_notif_mark_read,
                "Copy",
                otpPendingIntent
            ).build()

            val styledOtp = SpannableString(otpCode).apply {
                setSpan(RelativeSizeSpan(1.65f), 0, otpCode.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(StyleSpan(Typeface.BOLD), 0, otpCode.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }

            val otpBuilder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_sms_notification)
                .setContentTitle(displayName)
                .setContentText(styledOtp)
                .setStyle(NotificationCompat.BigTextStyle().bigText(styledOtp))
                .setWhen(timestamp)
                .setShowWhen(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setGroup("com.modiprincekr.thedialer.GROUP_SMS")
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setLargeIcon(avatarBitmap)
                .addAction(copyAction)

            nm.notify(notifId, otpBuilder.build())
            postSmsGroupSummary(context, nm, channelId, pendingIntent, theSmsBadgeBitmap)
            return
        }

        val parsedTx = runCatching {
            FinanceSmsParser.parse(message, sender, timestamp, if (messageId > 0L) messageId else null)
        }.getOrNull()

        if (parsedTx != null) {
            val line1 = buildTransactionHeadlineSpan(parsedTx, message)
            val line2 = buildTransactionSubtitle(parsedTx, message, resolvedBrand?.displayName ?: displayName)

            val txBuilder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_sms_notification)
                .setContentTitle(line1)
                .setContentText(line2)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .setBigContentTitle(line1)
                        .bigText(line2)
                )
                .setWhen(timestamp)
                .setShowWhen(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setGroup("com.modiprincekr.thedialer.GROUP_SMS")
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setLargeIcon(avatarBitmap)
                .addAction(markReadAction)

            nm.notify(notifId, txBuilder.build())
            postSmsGroupSummary(context, nm, channelId, pendingIntent, theSmsBadgeBitmap)
            return
        }

        // 5. Native Material You MessagingStyle for standard personal/conversational SMS
        val userPerson = Person.Builder()
            .setName("Me")
            .build()

        val senderPersonBuilder = Person.Builder()
            .setName(displayName)
            .setKey(sender)
        if (avatarBitmap != null) {
            senderPersonBuilder.setIcon(IconCompat.createWithBitmap(avatarBitmap))
        }
        val senderPerson = senderPersonBuilder.build()

        val messagingStyle = NotificationCompat.MessagingStyle(userPerson)
            .setConversationTitle(null)
            .addMessage(
                NotificationCompat.MessagingStyle.Message(
                    message,
                    timestamp,
                    senderPerson
                )
            )

        val notificationBuilder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_sms_notification)
            .setStyle(messagingStyle)
            .setContentTitle(displayName)
            .setContentText(message)
            .setWhen(timestamp)
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setGroup("com.modiprincekr.thedialer.GROUP_SMS")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        notificationBuilder
            .addAction(replyAction)
            .addAction(markReadAction)
            .addAction(deleteAction)

        notificationBuilder.setLargeIcon(avatarBitmap)

        nm.notify(notifId, notificationBuilder.build())
        postSmsGroupSummary(context, nm, channelId, pendingIntent, theSmsBadgeBitmap)
    }

    private fun postSmsGroupSummary(
        context: Context,
        nm: NotificationManager,
        channelId: String,
        contentIntent: PendingIntent,
        theSmsBadgeBitmap: Bitmap
    ) {
        val summary = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_sms_notification)
            .setLargeIcon(theSmsBadgeBitmap)
            .setContentTitle("Messages")
            .setSubText("The SMS")
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setGroup("com.modiprincekr.thedialer.GROUP_SMS")
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(44001, summary) }
    }

    private fun createTheSmsBadgeBitmap(context: Context): Bitmap {
        val size = 128
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rect = android.graphics.RectF(4f, 4f, size - 4f, size - 4f)
        val radius = size * 0.28f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1976D2.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        val icon = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_sms_notification)
        if (icon != null) {
            val inset = (size * 0.24f).toInt()
            icon.mutate().setTint(android.graphics.Color.WHITE)
            icon.setBounds(inset, inset, size - inset, size - inset)
            icon.draw(canvas)
        }
        return bitmap
    }

    private fun buildTransactionHeadlineSpan(
        tx: FinanceTransaction,
        rawMessage: String
    ): SpannableString {
        val symbol = when (tx.currency.uppercase(Locale.ROOT)) {
            "INR" -> "₹"
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            else -> "${tx.currency} "
        }
        val formattedAmt = if (tx.amount % 1.0 == 0.0) {
            DecimalFormat("#,##0").format(tx.amount.toLong())
        } else {
            DecimalFormat("#,##0.##").format(tx.amount)
        }
        val sign = if (tx.isDebit) "-" else "+"
        val amountPart = "$sign $symbol$formattedAmt"
        val merchantPart = extractCleanTransactionMerchant(rawMessage, tx)
        val combined = if (merchantPart.isNotBlank()) "$amountPart  $merchantPart" else amountPart

        val amountColor = if (tx.isDebit) {
            android.graphics.Color.parseColor("#D32F2F")
        } else {
            android.graphics.Color.parseColor("#2E7D32")
        }

        return SpannableString(combined).apply {
            setSpan(ForegroundColorSpan(amountColor), 0, amountPart.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, combined.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(RelativeSizeSpan(1.18f), 0, amountPart.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun extractCleanTransactionMerchant(rawMessage: String, tx: FinanceTransaction): String {
        val directPattern = Regex(
            """\b(?:to|from|at|paid\s+to|by)\s+(?:vpa\s+)?([A-Za-z0-9._@\-& ]{2,34})""",
            RegexOption.IGNORE_CASE
        ).find(rawMessage)?.groupValues?.getOrNull(1)
        val candidate = (directPattern ?: tx.merchantOrNote)
            .split(Regex("""\b(?:on|ref|utr|avl|bal|not\s+you|if\s+not|via|info)\b|[\r\n,;.]""", RegexOption.IGNORE_CASE))
            .firstOrNull()
            ?.trim()
            .orEmpty()
        val cleaned = candidate
            .removePrefix("VPA ")
            .removePrefix("vpa ")
            .trim()
        val lower = cleaned.lowercase(Locale.ROOT)
        if (cleaned.isBlank() ||
            lower.startsWith("a/c") ||
            lower.startsWith("acct") ||
            lower.startsWith("your ") ||
            lower.contains("hdfc bank a/c") ||
            lower.contains("sbi a/c")
        ) {
            return if (tx.isDebit) "Payment" else "Credited"
        }
        return cleaned.take(28)
    }

    private fun buildTransactionSubtitle(
        tx: FinanceTransaction,
        rawMessage: String,
        fallbackBankName: String
    ): String {
        val maskedAcctMatch = Regex(
            """\b(?:a/c|acct|account|card)\s*(?:no\.?)?\s*(?:ending\s*)?(?:with|in)?\s*(?:x{1,}|[*]{1,})*([0-9]{3,4})\b""",
            RegexOption.IGNORE_CASE
        ).find(rawMessage)?.groupValues?.getOrNull(1)

        val accountLabelClean = tx.accountLabel
            .replace("•", "XX")
            .trim()
        val bankDisplay = accountLabelClean.takeIf {
            it.isNotBlank() && !it.equals("Bank A/c", ignoreCase = true)
        } ?: if (!maskedAcctMatch.isNullOrBlank()) {
            "$fallbackBankName XX$maskedAcctMatch"
        } else {
            fallbackBankName
        }
        val prefix = if (tx.isDebit) "From" else "In"
        return "$prefix $bankDisplay"
    }
}
