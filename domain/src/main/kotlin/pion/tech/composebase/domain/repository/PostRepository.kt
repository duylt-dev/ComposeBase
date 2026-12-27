package pion.tech.composebase.domain.repository

import kotlinx.coroutines.flow.Flow
import pion.tech.composebase.domain.model.Post

interface PostRepository {
    /** Cached posts. Emits again whenever [refreshPosts] replaces them. */
    fun observePosts(): Flow<List<Post>>

    /** One cached post, or null when it is not in the cache. */
    fun observePost(id: Int): Flow<Post?>

    /**
     * Fetches from the API and replaces the cache. Does nothing while the cache is fresh, unless
     * [force] is true. Throws `AppException` on failure and keeps the cache.
     */
    suspend fun refreshPosts(force: Boolean)
}
