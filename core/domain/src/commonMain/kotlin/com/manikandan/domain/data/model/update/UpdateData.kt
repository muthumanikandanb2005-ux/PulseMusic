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
) {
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
            ?: dmgAssets.firstOrNull { !it.name.contains("arm64", ignoreCase = true) && !it.name.contains("aarch64", ignoreCase = true) }
                .takeIf { !isArm }
            ?: dmgAssets.firstOrNull()
    }

    fun getAndroidApkAsset(preferredAbi: String? = null): UpdateAsset? {
        val apkAssets = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (apkAssets.isEmpty()) return null

        if (!preferredAbi.isNullOrBlank()) {
            val matched = apkAssets.firstOrNull { it.name.contains(preferredAbi, ignoreCase = true) }
            if (matched != null) return matched
        }

        // Prioritize native 64-bit ARM architecture (33MB vs 61MB Universal)
        return apkAssets.firstOrNull { it.name.contains("arm64-v8a", ignoreCase = true) }
            ?: apkAssets.firstOrNull { it.name.contains("armeabi-v7a", ignoreCase = true) }
            ?: apkAssets.firstOrNull { it.name.contains("x86_64", ignoreCase = true) }
            ?: apkAssets.firstOrNull { it.name.contains("universal", ignoreCase = true) }
            ?: apkAssets.firstOrNull()
    }
}
