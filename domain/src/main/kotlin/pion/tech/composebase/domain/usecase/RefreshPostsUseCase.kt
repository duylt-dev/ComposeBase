package pion.tech.composebase.domain.usecase

import javax.inject.Inject
import pion.tech.composebase.domain.repository.PostRepository

class RefreshPostsUseCase @Inject constructor(private val repository: PostRepository) {
    suspend operator fun invoke(force: Boolean) = repository.refreshPosts(force)
}
