package com.pulse.music.service.test.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.manikandan.domain.data.entities.NotificationEntity
import com.manikandan.domain.manager.DataStoreManager
import com.manikandan.domain.repository.CommonRepository
import com.manikandan.logger.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class TrendingMusicNotificationWorker(
    private val context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params),
    KoinComponent {

    private val dataStoreManager: DataStoreManager by inject()
    private val commonRepository: CommonRepository by inject()

    override suspend fun doWork(): Result =
        withContext(Dispatchers.IO) {
            try {
                Logger.i(TAG, "Starting Pulse AI personalized recommendation notification check...")

                if (!NotificationHandler.canPostNotification(context)) {
                    Logger.w(TAG, "Notification permission is not granted or disabled; skipping")
                    return@withContext Result.success()
                }

                val pushEnabled = dataStoreManager.getString(DataStoreManager.AI_PUSH_NOTIFICATIONS_ENABLED).first()
                if (pushEnabled == DataStoreManager.FALSE) {
                    Logger.i(TAG, "Personalized recommendation push notifications disabled in Settings.")
                    return@withContext Result.success()
                }

                val nowMillis = System.currentTimeMillis()
                val lastCheckStr = dataStoreManager.getString("last_trending_notif_time").first()
                val lastCheck = lastCheckStr?.toLongOrNull() ?: 0L

                // Don't post more frequently than once every 3 hours in background
                if (nowMillis - lastCheck < 3 * 60 * 60 * 1000L) {
                    Logger.i(TAG, "Recommendation notification was posted recently, skipping.")
                    return@withContext Result.success()
                }

                val recommendation = commonRepository.pickPersonalizedNotificationTrack()
                if (recommendation == null) {
                    Logger.i(TAG, "No personalized recommendation available right now.")
                    return@withContext Result.success()
                }

                val track = recommendation.track
                val artistName = track.artists?.joinToString(", ") { it.name }.orEmpty().ifBlank { recommendation.source }
                val artworkUrl =
                    track.thumbnails?.maxByOrNull { it.width.toLong() * it.height.toLong() }?.url
                        ?: track.thumbnails?.lastOrNull()?.url

                NotificationHandler.postTrendingSongNotification(
                    context = context,
                    title = track.title,
                    artist = artistName,
                    videoId = track.videoId,
                    reason = recommendation.reason,
                    thumbnailUrl = artworkUrl,
                )

                commonRepository.insertNotification(
                    NotificationEntity(
                        channelId = track.videoId,
                        thumbnail = artworkUrl,
                        name = track.title,
                        type = NotificationEntity.TYPE_RECOMMENDATION,
                        link = "pulsemusic://watch?v=${track.videoId}",
                        description = "$artistName • ${recommendation.reason}",
                    ),
                )

                dataStoreManager.putString("last_trending_notif_time", nowMillis.toString())
                Logger.i(TAG, "Posted AI listening-history notification for: ${track.title} ($artistName)")

                Result.success()
            } catch (e: Exception) {
                Logger.e(TAG, "Error in TrendingMusicNotificationWorker: ${e.message}", e)
                Result.success()
            }
        }

    companion object {
        const val TAG = "PulseTrendingMusicWorker"
    }
}
