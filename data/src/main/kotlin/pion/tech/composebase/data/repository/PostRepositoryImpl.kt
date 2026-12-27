package pion.tech.composebase.data.repository

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pion.tech.composebase.data.cache.CacheRefresher
import pion.tech.composebase.data.local.dao.PostDao
import pion.tech.composebase.data.mapper.toDomain
import pion.tech.composebase.data.mapper.toEntity
import pion.tech.composebase.data.remote.api.PostApiService
import pion.tech.composebase.domain.model.Post
import pion.tech.composebase.domain.repository.PostRepository

/** The database is the single source of truth; the API only fills it. */
internal class PostRepositoryImpl @Inject constructor(
    private val api: PostApiService,
    private val dao: PostDao,
    private val cache: CacheRefresher,
) : PostRepository {

    override fun observePosts(): Flow<List<Post>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observePost(id: Int): Flow<Post?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun refreshPosts(force: Boolean) = cache.refresh(
        key = CACHE_KEY,
        force = force,
        fetch = { api.getPosts() },
        save = { posts -> dao.replaceAll(posts.map { it.toEntity() }) },
    )

    private companion object {
        const val CACHE_KEY = "posts"
    }
}
