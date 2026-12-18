package com.mediabook.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaLinkDao {

    @Query("SELECT * FROM media_links ORDER BY isPinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<MediaLinkEntity>>

    @Query("SELECT * FROM media_links WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): MediaLinkEntity?

    @Query("SELECT * FROM media_links ORDER BY isPinned DESC, createdAt DESC")
    suspend fun getAllOnce(): List<MediaLinkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MediaLinkEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<MediaLinkEntity>)

    @Update
    suspend fun update(item: MediaLinkEntity)

    @Delete
    suspend fun delete(item: MediaLinkEntity)

    @Query("DELETE FROM media_links WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM media_links")
    suspend fun deleteAll()

    @Query("UPDATE media_links SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE media_links SET isPinned = :pinned WHERE id IN (:ids)")
    suspend fun setPinnedBulk(ids: List<Long>, pinned: Boolean)

    @Query("UPDATE media_links SET isVault = :vault WHERE id IN (:ids)")
    suspend fun setVaultBulk(ids: List<Long>, vault: Boolean)

    @Query("UPDATE media_links SET lastPositionMs = :pos, durationMs = :dur, lastPlayedAt = :playedAt WHERE id = :id")
    suspend fun updateProgress(id: Long, pos: Long, dur: Long, playedAt: Long)
}
