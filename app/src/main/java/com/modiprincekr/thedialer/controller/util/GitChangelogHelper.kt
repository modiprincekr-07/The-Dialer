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
            appendLine("- **Unified One-Handed Hero Headers:** True One-Handed Mode across `The-Dialer`, `EyeOS UI`, `Material Expressive`, and `OxygenOS` with smooth 240dp->60dp `NestedScrollConnection` collapse and 44sp hero titles")
            appendLine("- **OxygenOS & Cross-Skin UI Fixes:** Fixed solid green nav tab obscuring icon/label, frosted Light/Dark button & Dialpad pill contrast, multi-tab pill ellipsis protection, SMS double header spacing, and Appearance header scroll collapse")
            appendLine("- **Dialpad & VoIP Recorder Fixes:** Resolved \"Unknown\" names in Dialpad recents from saved contacts and prevented WhatsApp text/media notifications from false-triggering call recording")
            appendLine("- **Previous v15.8 Highlights:** Isolated per-skin preset profiles with per-skin reset on App Look screen")
        }.trim()
    }
}
