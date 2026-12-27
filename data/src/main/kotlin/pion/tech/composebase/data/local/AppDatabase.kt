package pion.tech.composebase.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import pion.tech.composebase.data.local.dao.PostDao
import pion.tech.composebase.data.local.entity.PostEntity

/** Changing an entity means raising [version] and adding a migration in the same commit. */
@Database(entities = [PostEntity::class], version = 1)
internal abstract class AppDatabase : RoomDatabase() {
    abstract fun postDao(): PostDao

    companion object {
        const val NAME = "app.db"
    }
}
