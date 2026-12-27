package pion.tech.composebase.domain.usecase

import pion.tech.composebase.domain.repository.PostRepository
import javax.inject.Inject

class RefreshPostsUseCase @Inject constructor(private val repository: PostRepository) {
    suspend operator fun invoke(force: Boolean) = repository.refreshPosts(force)
}
