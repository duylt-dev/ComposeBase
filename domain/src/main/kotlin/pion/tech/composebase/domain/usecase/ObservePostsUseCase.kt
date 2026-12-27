package pion.tech.composebase.domain.usecase

import kotlinx.coroutines.flow.Flow
import pion.tech.composebase.domain.model.Post
import pion.tech.composebase.domain.repository.PostRepository
import javax.inject.Inject

class ObservePostsUseCase @Inject constructor(private val repository: PostRepository) {
    operator fun invoke(): Flow<List<Post>> = repository.observePosts()
}
