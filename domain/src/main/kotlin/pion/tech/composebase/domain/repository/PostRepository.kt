package pion.tech.composebase.domain.repository

import kotlinx.coroutines.flow.Flow
import pion.tech.composebase.domain.model.Post

interface PostRepository {
    /** Cached posts. Emits again after every successful [refreshPosts]. */
    fun observePosts(): Flow<List<Post>>

    /** One cached post, or null when it is not in the cache. */
    fun observePost(id: Int): Flow<Post?>

    /** Fetches from the API and replaces the cache. Throws `AppException` on failure. */
    suspend fun refreshPosts()
}
