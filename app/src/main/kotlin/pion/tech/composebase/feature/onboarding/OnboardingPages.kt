package pion.tech.composebase.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pion.tech.composebase.R
import pion.tech.composebase.core.ads.NativeAd
import pion.tech.composebase.core.designsystem.component.AppButton
import pion.tech.composebase.core.designsystem.component.AppIconButton
import pion.tech.composebase.core.designsystem.theme.Spacing

/** Text and picture, then dots and Next, then the ad at the very bottom. */
@Composable
internal fun ContentPage(
    page: OnboardingPage,
    state: OnboardingState,
    isVisible: Boolean,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().systemBarsPadding()) {
        OnboardingPageContent(page = page, modifier = Modifier.weight(1f))
        ContentPageBar(page, onIntent)
        OnboardingAd(page, state, isVisible, onIntent)
    }
}

/** Only the ad and a way out of it, at the bottom. */
@Composable
internal fun FullScreenAdPage(
    page: OnboardingPage,
    state: OnboardingState,
    isVisible: Boolean,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().systemBarsPadding()) {
        OnboardingAd(page, state, isVisible, onIntent, Modifier.weight(1f))
        FullScreenAdBar(onIntent)
    }
}

/** Takes no space without an ad. */
@Composable
private fun OnboardingAd(
    page: OnboardingPage,
    state: OnboardingState,
    isVisible: Boolean,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val placement = state.adOn(page) ?: return
    NativeAd(
        placement = placement,
        onClick = { onIntent(OnboardingIntent.AdClicked(page)) },
        onCloseOrFail = { onIntent(OnboardingIntent.AdClosedOrFailed(placement)) },
        modifier = modifier,
        canShow = isVisible,
    )
}

@Composable
private fun ContentPageBar(page: OnboardingPage, onIntent: (OnboardingIntent) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(Spacing.large),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PageIndicator(pageCount = ContentPages.size, currentPage = ContentPages.indexOf(page))
        AppButton(onClick = { onIntent(OnboardingIntent.NextClicked) }) {
            Text(stringResource(if (page == ContentPages.last()) R.string.onboarding_start else R.string.common_next))
        }
    }
}

@Composable
private fun FullScreenAdBar(onIntent: (OnboardingIntent) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(Spacing.small),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconButton(onClick = { onIntent(OnboardingIntent.BackClicked) }) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = stringResource(R.string.common_back),
                modifier = Modifier.rotate(BACK_ROTATION),
            )
        }
        Text(text = stringResource(R.string.onboarding_swipe), style = MaterialTheme.typography.bodyMedium)
        AppIconButton(onClick = { onIntent(OnboardingIntent.NextClicked) }) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = stringResource(R.string.common_next),
            )
        }
    }
}

@Composable
private fun PageIndicator(pageCount: Int, currentPage: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        repeat(pageCount) { index ->
            val color = with(MaterialTheme.colorScheme) { if (index == currentPage) primary else surfaceVariant }
            Box(
                modifier = Modifier.size(DotSize).clip(CircleShape).background(color),
            )
        }
    }
}

private val ContentPages = OnboardingPage.entries.filter { it.type == OnboardingPageType.CONTENT }
private val DotSize = 10.dp
private const val BACK_ROTATION = 180f
