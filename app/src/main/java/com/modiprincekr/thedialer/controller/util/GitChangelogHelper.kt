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
            appendLine("- **Ghost Mode Crash Fix & Gesture Polish:** Fixed `GhostViewModel` initialization crash when opening Ghost Mode and wired Press & Hold on the Recents Ghost button directly to Ghost Mode settings")
            appendLine("- **Main-Tab Title Press & Hold:** Press & hold main tab titles (`Recents`, `Contacts`, `Messages`, `Favourites`, `Call Recorder`) to jump directly to their respective Settings pages")
            appendLine("- **Single-Line Marquee Descriptions:** Replaced `...` truncated single-line descriptions in Settings with smooth horizontal right-to-left marquee scrolling without expanding card height")
            appendLine("- **Previous v16.3 Highlights:** Native Ghost Mode (Shizuku) engine, Recents Ghost quick toggle button, and full Ghost Mode Settings suite")
            appendLine("- **Previous v16.2 Highlights:** Unified One-Handed Mode across all tabs & skins, Settings/Compact Pill overlap fixes, 100% Liquid Glass & Blur controls, and unlocked customization + per-skin reset")
            appendLine("- **Previous v16.1 Highlights:** 330+ searchable QR Studio emojis with endless 360° swipe and Magnetic Sand-Clock PFP Punch-Hole Merge + latched pull-down expansion")
            appendLine("- **Previous v15.9 Highlights:** Unified One-Handed Hero Headers across all skins, OxygenOS & cross-skin color fixes, and WhatsApp VoIP recording trigger fix")
        }.trim()
    }
}
