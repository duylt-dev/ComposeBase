package pion.tech.composebase.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import pion.tech.composebase.data.local.entity.CacheMetadataEntity

@Dao
internal interface CacheMetadataDao {
    @Query("SELECT fetchedAtMillis FROM cache_metadata WHERE `key` = :key")
    suspend fun fetchedAt(key: String): Long?

    @Upsert
    suspend fun upsert(metadata: CacheMetadataEntity)
}
