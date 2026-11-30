package com.modiprincekr.thedialer.controller

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import com.modiprincekr.thedialer.controller.util.PreferenceManager

class WhatsAppCallAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg != "com.whatsapp" && pkg != "com.whatsapp.w4b") return

        val prefs = PreferenceManager(this)
        if (!prefs.isWhatsAppCallBubbleEnabled()) return

        val className = event.className?.toString() ?: ""
        val isVoipActivity = className.contains("Voip", ignoreCase = true) ||
                className.contains("Call", ignoreCase = true)

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val rootNode = rootInActiveWindow
            val callerName = extractCallerName(rootNode) ?: "WhatsApp Call"
            if (isVoipActivity || isCallInProgress(rootNode)) {
                showBubble(callerName)
            }
        }
    }

    private fun showBubble(callerName: String) {
        try {
            val intent = Intent(WhatsAppCallBubbleService.ACTION_SHOW_WHATSAPP_BUBBLE).apply {
                setClass(this@WhatsAppCallAccessibilityService, WhatsAppCallBubbleService::class.java)
                putExtra(WhatsAppCallBubbleService.EXTRA_CALLER_NAME, callerName)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (_: Exception) {}
    }

    private fun isCallInProgress(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        val text = node.text?.toString()?.lowercase() ?: ""
        if (text.contains("end call") || text.contains("mute") || text.contains("speaker") ||
            text.contains("ongoing call") || text.contains("calling") || text.contains("ringing")
        ) {
            return true
        }
        for (i in 0 until node.childCount) {
            if (isCallInProgress(node.getChild(i))) return true
        }
        return false
    }

    private fun extractCallerName(node: AccessibilityNodeInfo?): String? {
        if (node == null) return null
        val viewId = node.viewIdResourceName?.lowercase() ?: ""
        if (viewId.contains("contact_name") || viewId.contains("call_name") || viewId.contains("caller")) {
            val t = node.text?.toString()?.trim()
            if (!t.isNullOrBlank()) return t
        }
        for (i in 0 until node.childCount) {
            val childRes = extractCallerName(node.getChild(i))
            if (childRes != null) return childRes
        }
        return null
    }

    override fun onInterrupt() {}

    companion object {
        fun isAccessibilityServiceEnabled(context: Context): Boolean {
            val expectedComponentName = ComponentName(context, WhatsAppCallAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            if (!enabledServices.isNullOrBlank()) {
                val colonSplitter = TextUtils.SimpleStringSplitter(':')
                colonSplitter.setString(enabledServices)
                while (colonSplitter.hasNext()) {
                    val componentNameString = colonSplitter.next()
                    val enabledComponent = ComponentName.unflattenFromString(componentNameString)
                    if (enabledComponent != null && enabledComponent == expectedComponentName) {
                        return true
                    }
                }
            }
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            val list = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            if (list != null) {
                for (info in list) {
                    val sInfo = info.resolveInfo?.serviceInfo
                    if (sInfo != null && sInfo.packageName == context.packageName &&
                        sInfo.name == WhatsAppCallAccessibilityService::class.java.name
                    ) {
                        return true
                    }
                }
            }
            return false
        }

        fun openAccessibilitySettings(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {}
        }
    }
}
