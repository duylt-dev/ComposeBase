package pion.tech.composebase.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import pion.tech.composebase.data.local.entity.PostEntity

@Dao
internal interface PostDao {
    @Query("SELECT * FROM posts ORDER BY id")
    fun observeAll(): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE id = :id")
    fun observeById(id: Int): Flow<PostEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(posts: List<PostEntity>)

    @Query("DELETE FROM posts")
    suspend fun deleteAll()

    /** One transaction, so observers never see the table empty in between. */
    @Transaction
    suspend fun replaceAll(posts: List<PostEntity>) {
        deleteAll()
        insertAll(posts)
    }
}
