package pion.tech.composebase.feature.onboarding

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import pion.tech.composebase.core.designsystem.theme.AppTheme

/** Only the pager: every page lays out its own bars, because the paywall has its own. */
@Composable
internal fun OnboardingScreen(
    state: OnboardingState,
    pagerState: PagerState,
    onIntent: (OnboardingIntent) -> Unit,
    premiumPage: @Composable (isVisible: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pages = state.pages
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.background) {
        HorizontalPager(state = pagerState, key = { pages[it] }) { index ->
            val page = pages[index]
            val isVisible = page == state.currentPage
            when (page.type) {
                OnboardingPageType.CONTENT -> ContentPage(page, state, isVisible, onIntent)
                OnboardingPageType.FULL_SCREEN_AD -> FullScreenAdPage(page, state, isVisible, onIntent)
                OnboardingPageType.PREMIUM -> premiumPage(isVisible)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun OnboardingScreenPreview() = AppTheme {
    val state = OnboardingState()
    OnboardingScreen(
        state = state,
        pagerState = rememberPagerState { state.pages.size },
        onIntent = {},
        premiumPage = {},
    )
}
