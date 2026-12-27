package pion.tech.composebase.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** When each cached data set was last fetched from the API. */
@Entity(tableName = "cache_metadata")
internal data class CacheMetadataEntity(
    @PrimaryKey val key: String,
    val fetchedAtMillis: Long,
)
