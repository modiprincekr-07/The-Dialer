package com.modiprincekr.thedialer.ghost.system

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager

object WorkProfile {

    fun exists(context: Context): Boolean = workProfiles(context).isNotEmpty()

    fun isPaused(context: Context): Boolean {
        val userManager = context.getSystemService(UserManager::class.java) ?: return false
        return try {
            workProfiles(context).any { userManager.isQuietModeEnabled(it) }
        } catch (_: SecurityException) {
            false
        }
    }

    private fun workProfiles(context: Context): List<UserHandle> {
        val userManager = context.getSystemService(UserManager::class.java) ?: return emptyList()
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        return userManager.userProfiles.filter { it != Process.myUserHandle() && isWorkProfile(launcherApps, it) }
    }

    private fun isWorkProfile(launcherApps: LauncherApps?, user: UserHandle): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return true
        return launcherApps?.getLauncherUserInfo(user)?.userType == UserManager.USER_TYPE_PROFILE_MANAGED
    }
}
