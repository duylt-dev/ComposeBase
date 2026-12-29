package pion.tech.composebase.feature.onboarding

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pion.tech.composebase.R
import pion.tech.composebase.core.designsystem.theme.Spacing

@Composable
internal fun OnboardingPageContent(page: OnboardingPage, modifier: Modifier = Modifier) {
    val content = page.content
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.large),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(content.image),
            contentDescription = null,
            modifier = Modifier.size(PictureSize),
        )
        Text(
            text = stringResource(content.title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(content.body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private val PictureSize = 200.dp

private class PageContent(
    @get:DrawableRes val image: Int,
    @get:StringRes val title: Int,
    @get:StringRes val body: Int,
)

private val OnboardingPage.content: PageContent
    get() = when (this) {
        OnboardingPage.WELCOME -> PageContent(
            image = R.drawable.img_onboarding_welcome,
            title = R.string.onboarding_welcome_title,
            body = R.string.onboarding_welcome_body,
        )
        OnboardingPage.OFFLINE -> PageContent(
            image = R.drawable.img_onboarding_offline,
            title = R.string.onboarding_offline_title,
            body = R.string.onboarding_offline_body,
        )
        OnboardingPage.PERSONAL -> PageContent(
            image = R.drawable.img_onboarding_personal,
            title = R.string.onboarding_personal_title,
            body = R.string.onboarding_personal_body,
        )
        OnboardingPage.FULL_SCREEN_AD_1,
        OnboardingPage.FULL_SCREEN_AD_2,
        OnboardingPage.PREMIUM,
        -> error("$this has no text or picture")
    }
