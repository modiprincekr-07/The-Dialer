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
            appendLine("- **The Dialer v15.1 Onboarding & Setup:** New 7-page full-screen aesthetic onboarding & setup flow with fluid gradient motion")
            appendLine("- **Tactile Setup Controls:** Blockit-inspired Pull-the-Lever ratchet & Slide-to-Start spring pill with haptic detents")
            appendLine("- **Streamlined Permissions & Roles:** Dedicated runtime permissions, optional Default SMS role, Call Recording & Shizuku setup, and Android 14+ Restricted Settings guide")
            appendLine("- **Contacts & View Contact Polish:** Niagara-inspired Snakey alphabet scrubber, unified App Icon & Name section, and compact View Contact layout")
            appendLine("- **Expressive Personalization & Glass:** 7 Icon Shapes + sizing, 32-shape PFP Gallery, Liquid Glass & Blur effects, and Hardware Button shortcuts")
        }.trim()
    }
}
