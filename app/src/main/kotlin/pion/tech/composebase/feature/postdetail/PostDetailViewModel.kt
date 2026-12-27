package pion.tech.composebase.feature.postdetail

import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.usecase.ObservePostUseCase

class PostDetailViewModel(
    postId: Int,
    observePost: ObservePostUseCase,
) : MviViewModel<PostDetailState, PostDetailIntent, PostDetailEffect>(PostDetailState()) {

    init {
        launchSafely(onError = { setState { copy(isLoading = false) } }) {
            observePost(postId).collect { setState { copy(isLoading = false, post = it) } }
        }
    }

    override fun onIntent(intent: PostDetailIntent) {
        when (intent) {
            PostDetailIntent.BackClicked -> sendEffect(PostDetailEffect.NavigateBack)
        }
    }
}
