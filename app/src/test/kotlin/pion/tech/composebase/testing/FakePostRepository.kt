package pion.tech.composebase.testing

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import pion.tech.composebase.domain.model.Post
import pion.tech.composebase.domain.repository.PostRepository

class FakePostRepository(cached: List<Post> = emptyList()) : PostRepository {
    val cache = MutableStateFlow(cached)
    var refreshCount = 0
        private set

    /** What the next refresh returns. Leave it incomplete to keep the refresh in flight. */
    var response = CompletableDeferred(cached)

    override fun observePosts(): Flow<List<Post>> = cache
    override fun observePost(id: Int): Flow<Post?> = cache.map { posts -> posts.find { it.id == id } }
    override suspend fun refreshPosts() {
        refreshCount++
        cache.value = response.await()
    }

    fun failWith(throwable: Throwable) {
        response = CompletableDeferred<List<Post>>().apply { completeExceptionally(throwable) }
    }
}
