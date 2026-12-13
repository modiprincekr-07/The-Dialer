package com.modiprincekr.thedialer.controller.util

import com.modiprincekr.thedialer.BuildConfig

data class GitCommitEntry(
    val hash: String,
    val date: String,
    val message: String
)

/**
 * Parses the compile-time `BuildConfig.GIT_CHANGELOG` string injected by Gradle
 * (`%h|%ad|%s` delimited lines) into structured commit entries and Markdown notes.
 */
object GitChangelogHelper {

    fun getRecentGitCommits(): List<GitCommitEntry> {
        val raw = runCatching { BuildConfig.GIT_CHANGELOG }.getOrDefault("")
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split("|", limit = 3)
                when {
                    parts.size == 3 -> GitCommitEntry(
                        hash = parts[0].trim(),
                        date = parts[1].trim(),
                        message = parts[2].trim()
                    )
                    line.isNotBlank() -> GitCommitEntry(hash = "", date = "", message = line)
                    else -> null
                }
            }
            .toList()
    }

    fun buildInstalledChangelogMarkdown(versionName: String): String {
        val commits = getRecentGitCommits()
        return buildString {
            appendLine("## The Dialer v$versionName")
            appendLine()
            if (commits.isNotEmpty()) {
                appendLine("### Recent Builds & Commit History")
                commits.forEach { commit ->
                    if (commit.hash.isNotBlank() && commit.date.isNotBlank()) {
                        appendLine("- **${commit.hash}** (${commit.date}) — ${commit.message}")
                    } else {
                        appendLine("- ${commit.message}")
                    }
                }
                appendLine()
            }
            appendLine("### Highlights in v$versionName")
            appendLine("- **Ghost Mode (Shizuku):** Native Shizuku & Root integration making incoming calls appear Unavailable / Out of Reach per SIM slot while keeping mobile data online and restoring original modem/IMS snapshots cleanly")
            appendLine("- **Recents & Settings Integration:** Quick Ghost Mode toggle button directly in the Recents action bar next to Search, plus full Ghost Mode suite in Settings -> Calls & System (7 OEM presets, Schedules, Auto-off timer, Statistics, Diagnostics, Command Log, and Quick Settings Tile)")
            appendLine("- **Previous v16.2 Highlights:** Unified One-Handed Mode across all tabs & skins, Settings/Compact Pill overlap fixes, 100% Liquid Glass & Blur controls, and unlocked customization + per-skin reset")
            appendLine("- **Previous v16.1 Highlights:** 330+ searchable QR Studio emojis with endless 360° swipe and Magnetic Sand-Clock PFP Punch-Hole Merge + latched pull-down expansion")
            appendLine("- **Previous v15.9 Highlights:** Unified One-Handed Hero Headers across all skins, OxygenOS & cross-skin color fixes, and WhatsApp VoIP recording trigger fix")
        }.trim()
    }
}
