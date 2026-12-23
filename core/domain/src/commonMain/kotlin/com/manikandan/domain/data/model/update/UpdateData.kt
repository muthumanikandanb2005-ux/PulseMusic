package com.manikandan.domain.data.model.update

data class UpdateAsset(
    val name: String,
    val downloadUrl: String,
    val size: Long = 0L,
)

data class UpdateData(
    val tagName: String,
    val releaseTime: String?,
    val body: String,
    val assets: List<UpdateAsset> = emptyList(),
    val title: String? = null,
    val changelog: List<String> = emptyList(),
) {
    fun cleanVersion(): String = tagName.trim().removePrefix("v").removePrefix("V")

    fun displayTitle(): String {
        val raw = title?.trim().orEmpty()
        return if (raw.isNotBlank()) raw else "Pulse Music v${cleanVersion()}"
    }

    fun releaseUrl(): String =
        "https://github.com/muthumanikandanb2005-ux/PulseMusic/releases/tag/$tagName"

    fun summaryLines(maxLines: Int = 5): List<String> {
        if (maxLines <= 0) return emptyList()
        val structured = changelog.map { sanitizeLine(it) }.filter { it.isNotBlank() }
        if (structured.isNotEmpty()) {
            return structured.take(maxLines)
        }
        return extractHighlightsFromBody(body, maxLines)
    }

    fun formatNotificationSummary(maxLines: Int = 4): String {
        val lines = summaryLines(maxLines)
        if (lines.isNotEmpty()) {
            return lines.joinToString("\n") { "• $it" }
        }
        val cleanBody =
            body
                .lineSequence()
                .map { sanitizeLine(it) }
                .filter { it.isNotBlank() && !isBoilerplateLine(it) }
                .take(maxLines)
                .toList()
        return if (cleanBody.isNotEmpty()) {
            cleanBody.joinToString("\n") { "• $it" }
        } else {
            "• Improved playback stability, Material 3 Expressive UI, and canvas video switching."
        }
    }

    fun getWindowsSetupAsset(): UpdateAsset? =
        assets.firstOrNull {
            it.name.endsWith(".exe", ignoreCase = true) ||
                it.name.endsWith(".msi", ignoreCase = true) ||
                (it.name.contains("windows", ignoreCase = true) && it.name.endsWith(".zip", ignoreCase = true))
        }

    fun getMacDmgAsset(preferredArch: String? = null): UpdateAsset? {
        val dmgAssets = assets.filter { it.name.endsWith(".dmg", ignoreCase = true) }
        if (dmgAssets.isEmpty()) return null
        val isArm =
            preferredArch?.contains("aarch64", ignoreCase = true) == true ||
                preferredArch?.contains("arm64", ignoreCase = true) == true
        val tokens = if (isArm) listOf("arm64", "aarch64") else listOf("x86_64", "x64", "intel", "amd64")
        return dmgAssets.firstOrNull { asset -> tokens.any { asset.name.contains(it, ignoreCase = true) } }
            ?: dmgAssets
                .firstOrNull {
                    !it.name.contains("arm64", ignoreCase = true) && !it.name.contains("aarch64", ignoreCase = true)
                }.takeIf { !isArm }
            ?: dmgAssets.firstOrNull()
    }

    fun getAndroidApkAsset(preferredAbi: String? = null): UpdateAsset? {
        val apkAssets = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (apkAssets.isEmpty()) return null

        if (!preferredAbi.isNullOrBlank()) {
            val matched = apkAssets.firstOrNull { it.name.contains(preferredAbi, ignoreCase = true) }
            if (matched != null) return matched
        }

        // Prioritize native 64-bit ARM architecture (smaller APK vs Universal)
        return apkAssets.firstOrNull { it.name.contains("arm64-v8a", ignoreCase = true) }
            ?: apkAssets.firstOrNull { it.name.contains("armeabi-v7a", ignoreCase = true) }
            ?: apkAssets.firstOrNull { it.name.contains("x86_64", ignoreCase = true) }
            ?: apkAssets.firstOrNull { it.name.contains("universal", ignoreCase = true) }
            ?: apkAssets.firstOrNull()
    }

    companion object {
        private val MARKDOWN_LINK_REGEX = Regex("""\[([^\]]+)]\([^)]+\)""")
        private val MULTI_SPACE_REGEX = Regex("""\s+""")

        private fun sanitizeLine(raw: String): String =
            raw
                .trim()
                .removePrefix("- ")
                .removePrefix("* ")
                .removePrefix("• ")
                .replace(MARKDOWN_LINK_REGEX, "$1")
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
                .replace(MULTI_SPACE_REGEX, " ")
                .trim()

        private fun isBoilerplateLine(line: String): Boolean {
            val lower = line.lowercase()
            return line == "---" ||
                lower.startsWith("official multi-platform release") ||
                lower.startsWith("sha256")
        }

        private fun extractHighlightsFromBody(body: String, maxLines: Int): List<String> {
            if (body.isBlank()) return emptyList()
            val bullets =
                body
                    .lineSequence()
                    .map { it.trim() }
                    .filter { it.startsWith("- ") || it.startsWith("* ") || it.startsWith("• ") }
                    .map { sanitizeLine(it) }
                    .filter { it.isNotBlank() && !isBoilerplateLine(it) }
                    .toList()
            if (bullets.isNotEmpty()) {
                return bullets.take(maxLines)
            }
            return body
                .lineSequence()
                .map { sanitizeLine(it.trim().trimStart('#').trim()) }
                .filter { it.isNotBlank() && !isBoilerplateLine(it) }
                .take(maxLines)
                .toList()
        }
    }
}
