package pion.tech.composebase.feature.posts

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.model.toAppError
import pion.tech.composebase.domain.usecase.ObservePostsUseCase
import pion.tech.composebase.domain.usecase.RefreshPostsUseCase

@HiltViewModel
class PostsViewModel @Inject constructor(
    observePosts: ObservePostsUseCase,
    private val refreshPosts: RefreshPostsUseCase,
) : MviViewModel<PostsState, PostsIntent, PostsEffect>(PostsState()) {

    init {
        launchSafely(
            onError = { setState { copy(posts = posts.orEmpty(), error = it.toAppError()) } },
        ) {
            observePosts().collect { setState { copy(posts = it) } }
        }
        refresh(force = false)
    }

    override fun onIntent(intent: PostsIntent) {
        when (intent) {
            PostsIntent.RefreshRequested -> refresh(force = true)
            is PostsIntent.PostClicked -> sendEffect(PostsEffect.NavigateToDetail(intent.postId))
            PostsIntent.SettingsClicked -> sendEffect(PostsEffect.NavigateToSettings)
        }
    }

    /** Without [force] the API is only called when the cache has expired. */
    private fun refresh(force: Boolean) {
        if (currentState.isRefreshing) return
        setState { copy(isRefreshing = true, error = null) }
        launchSafely(
            onError = { throwable ->
                val error = throwable.toAppError()
                setState { copy(isRefreshing = false, error = error) }
                // With cached posts on screen the error is a snackbar, not a full-screen message.
                if (currentState.hasPosts) sendEffect(PostsEffect.ShowError(error))
            },
        ) {
            // Offline the API fails before the cache is read, and onError has to know if there is one.
            state.first { it.posts != null }
            refreshPosts(force)
            setState { copy(isRefreshing = false) }
        }
    }
}
