package pion.tech.composebase.feature.postdetail

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState
import pion.tech.composebase.domain.model.Post

data class PostDetailState(
    val isLoading: Boolean = true,
    /** Null after loading means the post is not in the cache any more. */
    val post: Post? = null,
) : UiState

sealed interface PostDetailIntent : UiIntent {
    data object BackClicked : PostDetailIntent
}

sealed interface PostDetailEffect : UiEffect {
    data object NavigateBack : PostDetailEffect
}
