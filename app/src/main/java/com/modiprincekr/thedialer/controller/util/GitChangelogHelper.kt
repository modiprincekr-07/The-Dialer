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
            appendLine("- **Rectangular Pull-Lever & Hardware Haptics:** Larger 76dp × 256dp architectural lever & crisp hardware-feedback VibrationAttributes waveform haptics")
            appendLine("- **Directional Swipe Lock:** Left-to-right back swipe only; forward progress strictly via the tactile lever & slide-to-start pill")
            appendLine("- **Dramatic Page 2 & Neural Page 3 Visuals:** Fresh 3-card slide/zoom entrance on Page 2 & curvy neural-network orbital connections on Page 3")
            appendLine("- **Page 4 & Page 6 Polish:** Uniform aligned permission grid plus SMS & Contacts app drawer icon toggles")
            appendLine("- **Previous v15.5 Highlights:** ANR-free Recents Favourites ticker & Material 3 Expressive Call Overview carousel")
        }.trim()
    }
}
