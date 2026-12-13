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
            appendLine("- **Scroll-Collapsing Settings Search Bar:** Smoothly shrinks `Search settings` into a pinned top-right Search icon button aligned with Back across all Settings screens, expanding back smoothly on tap or scroll to top")
            appendLine("- **Rebranded About Screen:** Featured Prince Kumar Modi (`@modiprincekr`) with GitHub, Telegram, and Portfolio links, pointed Source Code to `modiprincekr-07/The-Dialer`, added clean GNU GPL v3 attribution, and removed legacy ecosystem links")
            appendLine("- **Native UPI Support Sheet & Remote `donate.json` Sync:** Added a Material 3 UPI Support bottom sheet with dynamic ZXing QR code, quick amount chips, 1-tap UPI ID copy, direct UPI app chooser, and one-tap Buy Me a Coffee & GitHub browser links")
            appendLine("- **Previous v16.6 Highlights:** 7-category grouped Settings redesign, `SMS Appearance`, `Call Sensors & Gestures`, crisp 2–4 word titles, and section Reset buttons")
            appendLine("- **Previous v16.5 Highlights:** Unified collapsible settings accordions across every screen (`RivoCollapsibleCard` & `RivoCollapsibleSwitchItem`) and SMS chat keyboard/status-bar clipping fix")
            appendLine("- **Previous v16.4 Highlights:** Ghost Mode crash fix + Recents long-press, Main-Tab title Press & Hold -> Settings, and single-line marquee subtitles")
            appendLine("- **Previous v16.3 Highlights:** Native Ghost Mode (Shizuku) engine, Recents Ghost quick toggle button, and full Ghost Mode Settings suite")
            appendLine("- **Previous v16.2 Highlights:** Unified One-Handed Mode across all tabs & skins, Settings/Compact Pill overlap fixes, 100% Liquid Glass & Blur controls, and unlocked customization + per-skin reset")
            appendLine("- **Previous v16.1 Highlights:** 330+ searchable QR Studio emojis with endless 360° swipe and Magnetic Sand-Clock PFP Punch-Hole Merge + latched pull-down expansion")
            appendLine("- **Previous v15.9 Highlights:** Unified One-Handed Hero Headers across all skins, OxygenOS & cross-skin color fixes, and WhatsApp VoIP recording trigger fix")
        }.trim()
    }
}
