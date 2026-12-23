package com.manikandan.domain.repository

import com.manikandan.domain.data.entities.NotificationEntity
import com.manikandan.domain.data.model.ai.RecommendedTrack
import com.manikandan.domain.data.model.cookie.CookieItem
import com.manikandan.domain.data.type.RecentlyType
import com.manikandan.domain.manager.DataStoreManager
import kotlinx.coroutines.flow.Flow

interface CommonRepository {
    fun init(cookiePath: String, dataStoreManager: DataStoreManager)

    // Database
    fun closeDatabase()

    fun getDatabasePath(): String?

    suspend fun databaseDaoCheckpoint()

    // Recently data
    fun getAllRecentData(): Flow<List<RecentlyType>>

    // Notifications
    suspend fun insertNotification(notificationEntity: NotificationEntity)

    suspend fun getAllNotifications(): Flow<List<NotificationEntity>?>

    suspend fun isNotificationExists(link: String): Boolean

    suspend fun deleteNotification(id: Long)

    suspend fun getAiRecommendedTracks(
        forceRefresh: Boolean = false,
        limit: Int = 12,
        vibeHint: String? = null,
    ): List<RecommendedTrack> = emptyList()

    suspend fun pickPersonalizedNotificationTrack(): RecommendedTrack? = null

    suspend fun writeTextToFile(text: String, filePath: String): Boolean

    suspend fun getCookiesFromInternalDatabase(url: String, packageName: String): CookieItem
}