package com.manikandan.data.repository

import com.manikandan.domain.data.model.update.UpdateData
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.repository.UpdateRepository
import com.manikandan.domain.utils.Resource
import com.manikandan.kotlinytmusicscraper.YouTube
import com.manikandan.logger.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlin.time.Clock

internal class UpdateRepositoryImpl(
    private val youTube: YouTube,
    private val dataStoreManager: DataStoreManager,
) : UpdateRepository {
    override fun checkForGithubReleaseUpdate(): Flow<Resource<UpdateData>> =
        flow {
            val rawEndpoint = dataStoreManager.customUpdateEndpoint.first().trim()
            val endpoints = mutableListOf<String>()
            val cacheBuster = Clock.System.now().toEpochMilliseconds()

            // 1. Direct raw GitHub with cache buster (instant freshest source of truth across both repositories)
            endpoints.add("https://raw.githubusercontent.com/muthumanikandanb2005-ux/PulseMusic/main/version.json?t=$cacheBuster")
            endpoints.add("https://raw.githubusercontent.com/muthumanikandanb2005-ux/Pulse-Music/main/version.json?t=$cacheBuster")
            // 2. Fallback GitHub Releases API across both repositories
            endpoints.add("https://api.github.com/repos/muthumanikandanb2005-ux/PulseMusic/releases/latest")
            endpoints.add("https://api.github.com/repos/muthumanikandanb2005-ux/Pulse-Music/releases/latest")
            // 3. Fast CDN endpoints
            endpoints.add("https://cdn.jsdelivr.net/gh/muthumanikandanb2005-ux/PulseMusic@main/version.json")
            endpoints.add("https://cdn.jsdelivr.net/gh/muthumanikandanb2005-ux/Pulse-Music@main/version.json")

            if (rawEndpoint.isNotBlank() &&
                !rawEndpoint.contains("muthumanikandanb2005-ux", ignoreCase = true) &&
                !rawEndpoint.contains("pulsemusic", ignoreCase = true)
            ) {
                val formatted = if (!rawEndpoint.startsWith("http://") && !rawEndpoint.startsWith("https://") && rawEndpoint.contains("/")) {
                    "https://api.github.com/repos/$rawEndpoint/releases/latest"
                } else {
                    rawEndpoint
                }
                endpoints.add(0, formatted)
            }

            var bestUpdate: UpdateData? = null

            for (endpoint in endpoints.distinct()) {
                val res = youTube.checkForGithubReleaseUpdate(endpoint)
                if (res.isSuccess) {
                    val response = res.getOrNull()
                    if (response != null && !response.tagName.isNullOrBlank()) {
                        val updateAssets = response.assets?.mapNotNull { asset ->
                            val url = asset?.browserDownloadUrl ?: return@mapNotNull null
                            val name = asset.name ?: ""
                            val size = asset.size ?: 0L
                            com.manikandan.domain.data.model.update.UpdateAsset(
                                name = name,
                                downloadUrl = url,
                                size = size,
                            )
                        } ?: emptyList()

                        val current = UpdateData(
                            tagName = response.tagName ?: "",
                            releaseTime = response.publishedAt ?: "",
                            body = response.body ?: "",
                            assets = updateAssets,
                            title = response.name,
                            changelog = response.changelog.orEmpty(),
                        )

                        if (bestUpdate == null || isNewerTag(current.tagName, bestUpdate.tagName)) {
                            bestUpdate = current
                        }
                    }
                } else {
                    Logger.w("UpdateRepository", "Endpoint failed: $endpoint - ${res.exceptionOrNull()?.message}")
                }
            }

            if (bestUpdate != null) {
                emit(Resource.Success(bestUpdate))
            } else {
                emit(Resource.Error<UpdateData>("Unable to check for updates. Please try again later."))
            }
        }.flowOn(Dispatchers.IO)

    private fun isNewerTag(target: String, reference: String): Boolean {
        val tParts = target.removePrefix("v").removePrefix("V").split(".").mapNotNull { it.toIntOrNull() }
        val rParts = reference.removePrefix("v").removePrefix("V").split(".").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(tParts.size, rParts.size)
        for (i in 0 until maxLen) {
            val t = tParts.getOrElse(i) { 0 }
            val r = rParts.getOrElse(i) { 0 }
            if (t > r) return true
            if (t < r) return false
        }
        return false
    }

    override fun checkForFdroidUpdate(): Flow<Resource<UpdateData>> =
        flow {
            emit(Resource.Error<UpdateData>("F-Droid updates disabled"))
        }.flowOn(Dispatchers.IO)
}
