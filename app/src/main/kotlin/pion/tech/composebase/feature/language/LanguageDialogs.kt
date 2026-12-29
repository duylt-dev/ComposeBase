package pion.tech.composebase.feature.language

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import pion.tech.composebase.R
import pion.tech.composebase.core.ads.NativeAd
import pion.tech.composebase.core.designsystem.component.AppBlockingDialog
import pion.tech.composebase.core.designsystem.component.AppButton
import pion.tech.composebase.core.designsystem.component.AppIconButton
import pion.tech.composebase.core.designsystem.theme.AppTheme
import pion.tech.composebase.core.designsystem.theme.Spacing
import pion.tech.composebase.domain.model.AppLanguage
import pion.tech.composebase.domain.model.LanguageDialog

@Composable
internal fun LanguageDialogs(state: LanguageState, onIntent: (LanguageIntent) -> Unit) {
    when (state.visibleDialog) {
        LanguageDialog.Confirm -> ConfirmLanguageDialog(state, onIntent)
        is LanguageDialog.Change -> ChangeLanguageDialog()
        null -> Unit
    }
}

/** The buttons are measured before the ad, and the texts scroll: a tall ad never pushes a button away. */
@Composable
private fun ConfirmLanguageDialog(state: LanguageState, onIntent: (LanguageIntent) -> Unit) = AppBlockingDialog {
    AppIconButton(
        onClick = { onIntent(LanguageIntent.DialogDismissed) },
        modifier = Modifier.align(Alignment.End),
    ) {
        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.common_close))
    }
    Column(
        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.language_confirm_title),
            modifier = Modifier.padding(horizontal = Spacing.medium),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
        )
        Text(state.selectedLanguage?.flag.orEmpty(), style = MaterialTheme.typography.displayMedium)
        Text(state.selectedLanguage?.nativeName.orEmpty(), style = MaterialTheme.typography.titleMedium)
    }
    AppButton(
        onClick = { onIntent(LanguageIntent.DialogConfirmed) },
        modifier = Modifier.padding(Spacing.medium).fillMaxWidth(),
    ) {
        Text(stringResource(R.string.language_confirm_button))
    }
    state.confirmAd?.let { ad ->
        NativeAd(placement = ad, onClick = {}, onCloseOrFail = { onIntent(LanguageIntent.AdClosedOrFailed(ad)) })
    }
}

/** Closes by itself: the ViewModel saves the language when the time is over. */
@Composable
private fun ChangeLanguageDialog() = AppBlockingDialog {
    Column(
        modifier = Modifier.padding(Spacing.large),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Text(stringResource(R.string.language_applying), style = MaterialTheme.typography.titleMedium)
    }
}

@PreviewLightDark
@Composable
private fun ConfirmLanguageDialogPreview() = AppTheme {
    ConfirmLanguageDialog(
        state =
        LanguageState(
            languages = listOf(AppLanguage("vi", "🇻🇳", "Tiếng Việt", "Vietnamese")),
            selectedTag = "vi",
        ),
        onIntent = {},
    )
}

@PreviewLightDark @Composable
private fun ChangeLanguageDialogPreview() = AppTheme { ChangeLanguageDialog() }
