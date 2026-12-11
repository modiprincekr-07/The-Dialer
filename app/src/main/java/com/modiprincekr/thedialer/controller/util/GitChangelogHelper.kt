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
            appendLine("- **OxygenOS Skin Preset:** AMOLED pure black dark mode & clean off-white light mode with signature emerald green (`#19C952`), cobalt blue (`#4C8DF6`), and coral red (`#FF5A5F`) accents")
            appendLine("- **Top-Lit Specular Frosted Glass:** Floating frosted glass pills, 3-tab bottom dock, overflow menus, In-Call controls, and wide pill-key frosted Dialpad")
            appendLine("- **Calm Monochrome Settings:** Grouped `#18181A` cards with 1dp hairline dividers & search glass pill")
            appendLine("- **Clutter-Free Preset Defaults:** Clean 3-tab dock (`Calls`, `Contacts`, `SMS`) and simplified Recents chips with every option kept unlocked")
            appendLine("- **Previous v15.6 Highlights:** Blockit-inspired rectangular onboarding lever, hardware mechanical haptics & SMS/Contacts drawer toggles")
        }.trim()
    }
}
