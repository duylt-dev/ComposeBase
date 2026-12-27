package pion.tech.composebase.feature.onboarding

import dagger.hilt.android.lifecycle.HiltViewModel
import pion.tech.composebase.core.mvi.MviViewModel
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor() :
    MviViewModel<OnboardingState, OnboardingIntent, OnboardingEffect>(OnboardingState()) {

    override fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.PageShown -> setState { copy(currentPage = intent.page) }
            OnboardingIntent.NextClicked -> goNext()
            OnboardingIntent.BackClicked -> goBack()
        }
    }

    private fun goNext() = sendEffect(
        if (currentState.isLastPage) {
            OnboardingEffect.NavigateNext
        } else {
            OnboardingEffect.ScrollToPage(currentState.currentPage + 1)
        },
    )

    private fun goBack() {
        val page = currentState.currentPage
        if (page > 0) sendEffect(OnboardingEffect.ScrollToPage(page - 1))
    }
}
