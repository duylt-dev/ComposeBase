package pion.tech.composebase.domain.usecase

import pion.tech.composebase.domain.repository.PostRepository

class RefreshPostsUseCase(private val repository: PostRepository) {
    suspend operator fun invoke() = repository.refreshPosts()
}
