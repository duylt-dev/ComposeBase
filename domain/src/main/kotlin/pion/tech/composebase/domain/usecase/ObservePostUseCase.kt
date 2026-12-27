package pion.tech.composebase.domain.usecase

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import pion.tech.composebase.domain.model.Post
import pion.tech.composebase.domain.repository.PostRepository

class ObservePostUseCase @Inject constructor(private val repository: PostRepository) {
    operator fun invoke(id: Int): Flow<Post?> = repository.observePost(id)
}
