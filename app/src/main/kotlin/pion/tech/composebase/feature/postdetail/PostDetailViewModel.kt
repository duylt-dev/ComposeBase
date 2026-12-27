package pion.tech.composebase.feature.postdetail

import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.usecase.ObservePostUseCase

@HiltViewModel(assistedFactory = PostDetailViewModel.Factory::class)
class PostDetailViewModel @AssistedInject constructor(
    @Assisted postId: Int,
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

    @AssistedFactory
    interface Factory {
        fun create(postId: Int): PostDetailViewModel
    }
}
