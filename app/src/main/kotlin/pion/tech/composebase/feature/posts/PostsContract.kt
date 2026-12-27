package pion.tech.composebase.feature.posts

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState
import pion.tech.composebase.domain.model.AppError
import pion.tech.composebase.domain.model.Post

data class PostsState(
    /** Null until the cache is read for the first time. */
    val posts: List<Post>? = null,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
) : UiState {
    val hasPosts: Boolean get() = !posts.isNullOrEmpty()

    /** Nothing to show yet: a full-screen loader instead of the pull-to-refresh one. */
    val isInitialLoading: Boolean get() = !hasPosts && (posts == null || isRefreshing)
}

sealed interface PostsIntent : UiIntent {
    data object RefreshRequested : PostsIntent
    data class PostClicked(val postId: Int) : PostsIntent
    data object SettingsClicked : PostsIntent
}

sealed interface PostsEffect : UiEffect {
    data class NavigateToDetail(val postId: Int) : PostsEffect
    data object NavigateToSettings : PostsEffect
    data class ShowError(val error: AppError) : PostsEffect
}
