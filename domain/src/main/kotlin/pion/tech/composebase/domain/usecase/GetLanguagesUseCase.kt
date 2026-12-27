package pion.tech.composebase.domain.usecase

import pion.tech.composebase.domain.model.AppLanguage
import pion.tech.composebase.domain.repository.LanguageRepository
import javax.inject.Inject

class GetLanguagesUseCase @Inject constructor(private val repository: LanguageRepository) {
    operator fun invoke(): List<AppLanguage> = repository.getLanguages()
}
