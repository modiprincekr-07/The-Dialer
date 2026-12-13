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
            appendLine("- **7-Category Grouped Settings Redesign:** Reorganized all Settings into 7 calm, unified category cards (Calling & SIM, Call Screens & Floating UI, Privacy/Stealth & Spam, Messages/Contacts & Notes, Appearance & Navigation, Sounds/Haptics & Alerts, Connected Tools/Backup & App) with a \"7 categories • 246 features\" summary and zero features removed")
            appendLine("- **SMS Appearance & Crisp Titles:** Renamed SMS's appearance screen to \"SMS Appearance\" to separate it cleanly from main \"Appearance\", converted \"Interesting Settings !\" into \"Call Sensors & Gestures\", and shortened long sentence titles to crisp 2-4 word labels with full marquee explanations")
            appendLine("- **Section Reset Buttons:** Added top-right Reset to Defaults buttons with confirmation dialogs in Call Logs, Incoming Call UI, and Ongoing Call UI")
            appendLine("- **Previous v16.5 Highlights:** Unified collapsible settings accordions across every screen (`RivoCollapsibleCard` & `RivoCollapsibleSwitchItem`) and SMS chat keyboard/status-bar clipping fix")
            appendLine("- **Previous v16.4 Highlights:** Ghost Mode crash fix + Recents long-press, Main-Tab title Press & Hold -> Settings, and single-line marquee subtitles")
            appendLine("- **Previous v16.3 Highlights:** Native Ghost Mode (Shizuku) engine, Recents Ghost quick toggle button, and full Ghost Mode Settings suite")
            appendLine("- **Previous v16.2 Highlights:** Unified One-Handed Mode across all tabs & skins, Settings/Compact Pill overlap fixes, 100% Liquid Glass & Blur controls, and unlocked customization + per-skin reset")
            appendLine("- **Previous v16.1 Highlights:** 330+ searchable QR Studio emojis with endless 360° swipe and Magnetic Sand-Clock PFP Punch-Hole Merge + latched pull-down expansion")
            appendLine("- **Previous v15.9 Highlights:** Unified One-Handed Hero Headers across all skins, OxygenOS & cross-skin color fixes, and WhatsApp VoIP recording trigger fix")
        }.trim()
    }
}
