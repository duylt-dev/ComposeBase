package pion.tech.composebase.domain.usecase

import pion.tech.composebase.domain.repository.LanguageRepository
import javax.inject.Inject

class SetLanguageUseCase @Inject constructor(private val repository: LanguageRepository) {
    suspend operator fun invoke(tag: String) = repository.setLanguage(tag)
}
