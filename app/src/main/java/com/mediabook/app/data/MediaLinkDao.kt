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

    @Query("SELECT * FROM media_links WHERE type = :type ORDER BY isPinned DESC, createdAt DESC")
    fun observeByType(type: String): Flow<List<MediaLinkEntity>>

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

    @Query("UPDATE media_links SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)
}
