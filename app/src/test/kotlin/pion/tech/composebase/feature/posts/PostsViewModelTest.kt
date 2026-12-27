package pion.tech.composebase.feature.posts

import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.model.AppError
import pion.tech.composebase.domain.model.AppException
import pion.tech.composebase.domain.model.Post
import pion.tech.composebase.domain.repository.PostRepository
import pion.tech.composebase.domain.usecase.ObservePostsUseCase
import pion.tech.composebase.domain.usecase.RefreshPostsUseCase
import pion.tech.composebase.testing.FakePostRepository
import pion.tech.composebase.testing.MainDispatcherRule

class PostsViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val post = Post(1, "title", "body")

    private fun viewModel(repository: PostRepository) =
        PostsViewModel(ObservePostsUseCase(repository), RefreshPostsUseCase(repository))

    @Test
    fun `first load shows the loader, then the fetched posts`() = runTest {
        val repository = FakePostRepository().apply { response = CompletableDeferred() }
        val viewModel = viewModel(repository)
        assertTrue(viewModel.state.value.isInitialLoading)

        repository.response.complete(listOf(post))

        assertEquals(PostsState(posts = listOf(post)), viewModel.state.value)
        assertFalse(viewModel.state.value.isInitialLoading)
    }

    @Test
    fun `failure without cache is kept in the state and a retry clears it`() = runTest {
        val repository = FakePostRepository().apply { failWith(AppException(AppError.Network)) }
        val viewModel = viewModel(repository)

        viewModel.effects.test {
            assertEquals(PostsState(posts = emptyList(), error = AppError.Network), viewModel.state.value)

            repository.response = CompletableDeferred(listOf(post))
            viewModel.onIntent(PostsIntent.RefreshRequested)

            assertEquals(PostsState(posts = listOf(post)), viewModel.state.value)
            expectNoEvents()
        }
    }

    @Test
    fun `failure with cache keeps the posts and shows the error once`() = runTest {
        val repository = FakePostRepository(listOf(post)).apply { failWith(AppException(AppError.Server(500))) }
        val viewModel = viewModel(repository)

        viewModel.effects.test {
            assertEquals(PostsEffect.ShowError(AppError.Server(500)), awaitItem())
            expectNoEvents()
        }
        assertEquals(listOf(post), viewModel.state.value.posts)
        assertFalse(viewModel.state.value.isRefreshing)
    }

    @Test
    fun `failure is still shown when the cache is slower than the API`() = runTest {
        val cacheRead = CompletableDeferred<Unit>()
        val fake = FakePostRepository(listOf(post)).apply { failWith(AppException(AppError.Network)) }
        val repository = object : PostRepository by fake {
            override fun observePosts() = flow {
                cacheRead.await()
                emitAll(fake.cache)
            }
        }
        val viewModel = viewModel(repository)

        viewModel.effects.test {
            cacheRead.complete(Unit)
            assertEquals(PostsEffect.ShowError(AppError.Network), awaitItem())
        }
        assertEquals(listOf(post), viewModel.state.value.posts)
    }

    @Test
    fun `a refresh in flight is not started twice`() = runTest {
        val repository = FakePostRepository().apply { response = CompletableDeferred() }
        val viewModel = viewModel(repository)

        viewModel.onIntent(PostsIntent.RefreshRequested)

        assertEquals(1, repository.refreshCount)
    }

    @Test
    fun `opening the screen respects the cache, pulling to refresh does not`() = runTest {
        val repository = FakePostRepository(listOf(post))
        val viewModel = viewModel(repository)
        assertEquals(false, repository.lastForce)

        viewModel.onIntent(PostsIntent.RefreshRequested)

        assertEquals(true, repository.lastForce)
    }

    @Test
    fun `clicks navigate`() = runTest {
        val viewModel = viewModel(FakePostRepository(listOf(post)))

        viewModel.effects.test {
            viewModel.onIntent(PostsIntent.PostClicked(1))
            assertEquals(PostsEffect.NavigateToDetail(1), awaitItem())
            viewModel.onIntent(PostsIntent.SettingsClicked)
            assertEquals(PostsEffect.NavigateToSettings, awaitItem())
        }
    }
}
