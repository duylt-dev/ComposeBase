package pion.tech.composebase.feature.postdetail

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.model.Post
import pion.tech.composebase.domain.usecase.ObservePostUseCase
import pion.tech.composebase.testing.FakePostRepository
import pion.tech.composebase.testing.MainDispatcherRule

class PostDetailViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val post = Post(1, "title", "body")

    private fun viewModel(postId: Int) =
        PostDetailViewModel(postId, ObservePostUseCase(FakePostRepository(listOf(post))))

    @Test
    fun `shows the requested post`() {
        assertEquals(PostDetailState(isLoading = false, post = post), viewModel(1).state.value)
    }

    @Test
    fun `a missing post ends loading with no post`() {
        assertEquals(PostDetailState(isLoading = false, post = null), viewModel(2).state.value)
    }

    @Test
    fun `back click navigates back`() = runTest {
        val viewModel = viewModel(1)
        viewModel.effects.test {
            viewModel.onIntent(PostDetailIntent.BackClicked)
            assertEquals(PostDetailEffect.NavigateBack, awaitItem())
        }
    }
}
