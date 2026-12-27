package pion.tech.composebase.domain.usecase

import kotlinx.coroutines.flow.Flow
import pion.tech.composebase.domain.model.Post
import pion.tech.composebase.domain.repository.PostRepository

class ObservePostUseCase(private val repository: PostRepository) {
    operator fun invoke(id: Int): Flow<Post?> = repository.observePost(id)
}
