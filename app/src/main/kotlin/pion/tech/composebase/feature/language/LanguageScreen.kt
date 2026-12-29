package pion.tech.composebase.feature.language

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import pion.tech.composebase.R
import pion.tech.composebase.core.ads.NativeAd
import pion.tech.composebase.core.designsystem.component.AppIconButton
import pion.tech.composebase.core.designsystem.component.AppTopBar
import pion.tech.composebase.core.designsystem.component.SelectableRow
import pion.tech.composebase.core.designsystem.theme.AppTheme
import pion.tech.composebase.core.designsystem.theme.Spacing
import pion.tech.composebase.domain.model.AppLanguage
import pion.tech.composebase.domain.model.NativeAdPlacement

@Composable
internal fun LanguageScreen(
    state: LanguageState,
    canGoBack: Boolean,
    onIntent: (LanguageIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.language_title),
                onBackClick = if (canGoBack) ({ onIntent(LanguageIntent.BackClicked) }) else null,
                actions = {
                    AppIconButton(
                        onClick = { onIntent(LanguageIntent.ContinueClicked) },
                        enabled = state.canContinue,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = stringResource(R.string.common_continue),
                        )
                    }
                },
            )
        },
        bottomBar = {
            LanguageAd(state.bottomAd, onIntent, Modifier.navigationBarsPadding())
        },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            LanguageAd(state.topAd, onIntent, Modifier.padding(vertical = Spacing.medium))
            LazyColumn(modifier = Modifier.weight(1f).selectableGroup()) {
                items(
                    items = state.languages,
                    key = AppLanguage::tag,
                    contentType = { "language" },
                ) { language ->
                    LanguageRow(
                        language = language,
                        selected = language.tag == state.selectedTag,
                        onClick = { onIntent(LanguageIntent.LanguageClicked(language.tag)) },
                    )
                }
            }
        }
    }
    LanguageDialogs(state, onIntent)
}

/** Takes no space without an ad. */
@Composable
private fun LanguageAd(
    placement: NativeAdPlacement?,
    onIntent: (LanguageIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (placement == null) return
    NativeAd(
        placement = placement,
        onClick = { onIntent(LanguageIntent.AdClicked) },
        onCloseOrFail = { onIntent(LanguageIntent.AdClosedOrFailed(placement)) },
        modifier = modifier,
    )
}

/** Takes a Boolean instead of the selected tag, so a new choice redraws two rows, not the whole list. */
@Composable
private fun LanguageRow(
    language: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SelectableRow(selected = selected, onClick = onClick, modifier = modifier) {
        Text(text = language.flag, style = MaterialTheme.typography.headlineSmall)
        Column {
            Text(text = language.nativeName, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = language.englishName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun LanguageScreenPreview() = AppTheme {
    LanguageScreen(
        state = LanguageState(
            languages = listOf(
                AppLanguage("en", "🇺🇸", "English", "English"),
                AppLanguage("vi", "🇻🇳", "Tiếng Việt", "Vietnamese"),
            ),
            selectedTag = "vi",
        ),
        canGoBack = true,
        onIntent = {},
    )
}
