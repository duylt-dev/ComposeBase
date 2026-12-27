package pion.tech.composebase.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import pion.tech.composebase.data.local.dao.PostDao
import pion.tech.composebase.data.local.entity.PostEntity
import pion.tech.composebase.data.remote.NetworkConfig
import pion.tech.composebase.data.remote.api.PostApiService
import pion.tech.composebase.data.remote.createJson
import pion.tech.composebase.data.remote.createOkHttpClient
import pion.tech.composebase.data.remote.createRetrofit
import pion.tech.composebase.domain.model.AppError
import pion.tech.composebase.domain.model.AppException
import pion.tech.composebase.domain.model.Post

/** Runs the real Retrofit stack against a local server; only the DAO is replaced. */
class PostRepositoryImplTest {

    private val server = MockWebServer()
    private val dao = InMemoryPostDao(PostEntity(id = 99, title = "old", body = "cached"))
    private lateinit var repository: PostRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val config = NetworkConfig(server.url("/").toString(), isLoggingEnabled = false)
        val retrofit = createRetrofit(config, createOkHttpClient(config), createJson())
        repository = PostRepositoryImpl(retrofit.create(PostApiService::class.java), dao)
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `refresh replaces the cache and ignores unknown fields`() = runTest {
        server.enqueue(
            MockResponse(body = """[{"userId":7,"id":1,"title":"Hello","body":"World"}]"""),
        )

        repository.refreshPosts()

        assertEquals("/posts", server.takeRequest().url.encodedPath)
        assertEquals(listOf(Post(1, "Hello", "World")), repository.observePosts().first())
        assertEquals(null, repository.observePost(99).first())
    }

    @Test
    fun `http failure becomes a server error and keeps the cache`() = runTest {
        server.enqueue(MockResponse(code = 503))

        assertEquals(AppError.Server(503), refreshError())
        assertEquals(listOf(Post(99, "old", "cached")), repository.observePosts().first())
    }

    @Test
    fun `connection failure becomes a network error`() = runTest {
        server.close()

        assertEquals(AppError.Network, refreshError())
    }

    @Test
    fun `malformed body becomes an unknown error`() = runTest {
        server.enqueue(MockResponse(body = """{"unexpected":true}"""))

        assertEquals(AppError.Unknown, refreshError())
    }

    private suspend fun refreshError(): AppError? {
        try {
            repository.refreshPosts()
        } catch (exception: AppException) {
            return exception.error
        }
        fail("refreshPosts() should have thrown")
        return null
    }
}

private class InMemoryPostDao(vararg initial: PostEntity) : PostDao {
    private val rows = MutableStateFlow(initial.toList())

    override fun observeAll(): Flow<List<PostEntity>> = rows
    override fun observeById(id: Int): Flow<PostEntity?> = rows.map { all -> all.find { it.id == id } }
    override suspend fun insertAll(posts: List<PostEntity>) {
        rows.value += posts
    }
    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
}
