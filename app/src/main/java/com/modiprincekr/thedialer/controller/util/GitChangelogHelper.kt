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
            appendLine("- **Liquid Metaball Punch-Hole Merge:** Tap any contact profile picture in View Contact to shrink & flow through a tangential cubic-Bezier liquid silhouette into the front camera cutout (tap cutout or pull down to emerge)")
            appendLine("- **Interactive Contact QR Studio:** 30 gradient theme swatches with color-matched QR modules (Dots, Soft Squares, Diamond Matrix), vCard/Phone toggle, and high-res PNG Share & Save to Pictures/The-Dialer")
            appendLine("- **Orbital Emoji Particle Physics:** 28 multi-ring breathing emojis with curl/parallax drag kinematics, curated presets, and full category picker")
            appendLine("- **Integrated CameraX QR Scanner:** Live viewfinder scanner with flashlight & gallery QR decoding and one-tap Save Contact or Call")
            appendLine("- **Previous v15.9 Highlights:** Unified One-Handed Hero Headers across all skins, OxygenOS & cross-skin color fixes, and WhatsApp VoIP recording trigger fix")
        }.trim()
    }
}
