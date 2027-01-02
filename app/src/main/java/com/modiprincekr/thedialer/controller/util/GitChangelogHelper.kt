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

    /**
     * Returns only commits belonging to the latest release cycle (strictly after the previous
     * version bump/release boundary, excluding noisy merge/compile-fix commits, capped to 6).
     */
    fun getLatestVersionCommits(): List<GitCommitEntry> {
        val commits = getRecentGitCommits()
        if (commits.isEmpty()) return emptyList()
        val result = ArrayList<GitCommitEntry>()
        for ((index, entry) in commits.withIndex()) {
            val msg = entry.message
            if (index > 0 && (msg.contains("Bump versionName", ignoreCase = true) ||
                    msg.startsWith("Release v", ignoreCase = true))
            ) {
                break
            }
            // Never include older 2026 commits from prior releases in the v16.9+ What's New sheet
            if (entry.date.startsWith("2026-")) {
                break
            }
            if (msg.contains("compile error", ignoreCase = true) ||
                msg.startsWith("Merge ", ignoreCase = true)
            ) {
                continue
            }
            result.add(entry)
            if (result.size >= 6) break
        }
        return result
    }

    fun buildInstalledChangelogMarkdown(versionName: String): String {
        val latestCommits = getLatestVersionCommits()
        return buildString {
            appendLine("## What's New in v$versionName")
            appendLine()
            appendLine("### Release Highlights")
            appendLine("- **Liquid & Blur Effects Overhaul:** Simplified Blur Effects & Liquid Glass controls with `Incoming calling UI elements`, `Ongoing calling UI elements`, and refined tactile surface Textures")
            appendLine("- **Text Animation & Cursor Physics:** Added master Text Animation toggle and smooth springy cursor morphing")
            appendLine("- **Offline Contacts Backup & Restore:** Export and restore local contacts in VCF, CSV, and JSON formats")
            appendLine("- **Call Screens & Revo Polish:** Improved iOS light-theme Answer Style contrast, Revo Ongoing Call layout, Hang Up width slider, and live preview")
            appendLine("- **Settings Guidance & Updater:** In-app updater improvements, glowing updated settings paths, and Community Telegram link in About")
            appendLine("- **Reliability Fixes:** Call waiting missed-call handling, Kadi From Contacts fix, Dialpad stability, and smoother PFP preview")
            if (latestCommits.isNotEmpty()) {
                appendLine()
                appendLine("### Recent Changes in This Build")
                latestCommits.forEach { commit ->
                    if (commit.hash.isNotBlank() && commit.date.isNotBlank()) {
                        appendLine("- **${commit.hash}** (${commit.date}) — ${commit.message}")
                    } else {
                        appendLine("- ${commit.message}")
                    }
                }
            }
        }.trim()
    }
}
