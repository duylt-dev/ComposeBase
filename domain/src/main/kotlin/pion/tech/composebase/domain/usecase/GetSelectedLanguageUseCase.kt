package pion.tech.composebase.domain.usecase

import pion.tech.composebase.domain.repository.LanguageRepository
import javax.inject.Inject

class GetSelectedLanguageUseCase @Inject constructor(private val repository: LanguageRepository) {
    operator fun invoke(): String? = repository.getSelectedTag()
}
