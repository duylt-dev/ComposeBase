package pion.tech.composebase.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import pion.tech.composebase.data.local.dao.CacheMetadataDao
import pion.tech.composebase.data.local.dao.PostDao
import pion.tech.composebase.data.local.entity.CacheMetadataEntity
import pion.tech.composebase.data.local.entity.PostEntity

/** Changing an entity means raising [version] and adding a migration in the same commit. */
@Database(
    entities = [PostEntity::class, CacheMetadataEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
internal abstract class AppDatabase : RoomDatabase() {
    abstract fun postDao(): PostDao
    abstract fun cacheMetadataDao(): CacheMetadataDao

    companion object {
        const val NAME = "app.db"
    }
}
