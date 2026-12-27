package pion.tech.composebase.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import pion.tech.composebase.R
import pion.tech.composebase.core.designsystem.component.AppButton
import pion.tech.composebase.core.designsystem.theme.AppTheme
import pion.tech.composebase.core.designsystem.theme.Spacing

@Composable
internal fun OnboardingScreen(
    state: OnboardingState,
    pagerState: PagerState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        bottomBar = { OnboardingBottomBar(state, onIntent) },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            key = { state.pages[it] },
            contentPadding = innerPadding,
        ) { index ->
            OnboardingPageContent(page = state.pages[index])
        }
    }
}

@Composable
private fun OnboardingBottomBar(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(Spacing.large),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PageIndicator(pageCount = state.pages.size, currentPage = state.currentPage)
        AppButton(onClick = { onIntent(OnboardingIntent.NextClicked) }) {
            Text(stringResource(if (state.isLastPage) R.string.onboarding_start else R.string.common_next))
        }
    }
}

@Composable
private fun PageIndicator(pageCount: Int, currentPage: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        repeat(pageCount) { index ->
            val color = with(MaterialTheme.colorScheme) { if (index == currentPage) primary else surfaceVariant }
            Box(
                modifier = Modifier
                    .size(DotSize)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

private val DotSize = 10.dp

@PreviewLightDark
@Composable
private fun OnboardingScreenPreview() = AppTheme {
    val state = OnboardingState()
    OnboardingScreen(state = state, pagerState = rememberPagerState { state.pages.size }, onIntent = {})
}
