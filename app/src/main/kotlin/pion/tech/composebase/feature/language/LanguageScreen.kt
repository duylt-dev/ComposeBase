package pion.tech.composebase.feature.language

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import pion.tech.composebase.R
import pion.tech.composebase.core.designsystem.component.AppButton
import pion.tech.composebase.core.designsystem.component.AppTopBar
import pion.tech.composebase.core.designsystem.component.SelectableRow
import pion.tech.composebase.core.designsystem.theme.AppTheme
import pion.tech.composebase.core.designsystem.theme.Spacing
import pion.tech.composebase.domain.model.AppLanguage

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
            )
        },
        bottomBar = {
            Box(modifier = Modifier.navigationBarsPadding().padding(Spacing.medium)) {
                AppButton(
                    onClick = { onIntent(LanguageIntent.ContinueClicked) },
                    enabled = state.canContinue,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.common_continue)) }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .selectableGroup(),
        ) {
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
