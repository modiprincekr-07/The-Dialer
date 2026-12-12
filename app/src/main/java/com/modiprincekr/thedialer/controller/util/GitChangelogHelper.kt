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
            appendLine("- **Unified One-Handed Mode:** Extra-large top-shifted hero headers with thumb-reachable action icons positioned cleanly underneath across every tab and all 4 skins")
            appendLine("- **Clean Layout & Compact Pill Fix:** Eliminated header/card overlap across Settings & sub-screens and refined Compact Mode's stadium top heading pill")
            appendLine("- **100% Liquid Glass & Blur Control:** Toggles in Liquid & Blur Effects now cleanly switch between liquid glass/blur and crisp solid theme surfaces across all skins")
            appendLine("- **Unlocked Skin Customization + Per-Skin Reset:** Full color, icon shape, 360° shape rotation, and font customization in OxygenOS and every skin, plus a one-tap Reset icon beside each skin")
            appendLine("- **Previous v16.1 Highlights:** 330+ searchable QR Studio emojis with endless 360° swipe and Magnetic Sand-Clock PFP Punch-Hole Merge + latched pull-down expansion")
            appendLine("- **Previous v15.9 Highlights:** Unified One-Handed Hero Headers across all skins, OxygenOS & cross-skin color fixes, and WhatsApp VoIP recording trigger fix")
        }.trim()
    }
}
