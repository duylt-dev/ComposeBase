package pion.tech.composebase.feature.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import pion.tech.composebase.R
import pion.tech.composebase.core.designsystem.component.singleClickable
import pion.tech.composebase.core.designsystem.theme.Spacing

@Composable
internal fun SettingsMenu(onIntent: (SettingsIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        SettingsRow(
            icon = R.drawable.ic_premium,
            label = stringResource(R.string.iap_title),
            onClick = { onIntent(SettingsIntent.PremiumClicked) },
        )
        SettingsRow(
            icon = R.drawable.ic_language,
            label = stringResource(R.string.settings_language),
            onClick = { onIntent(SettingsIntent.LanguageClicked) },
        )
        SettingsRow(
            icon = R.drawable.ic_developer,
            label = stringResource(R.string.settings_developer),
            onClick = { onIntent(SettingsIntent.DeveloperClicked) },
        )
        SettingsRow(
            icon = R.drawable.ic_advertisement,
            label = stringResource(R.string.settings_advertisement),
            onClick = { onIntent(SettingsIntent.AdvertisementClicked) },
        )
        SettingsRow(
            icon = R.drawable.ic_privacy,
            label = stringResource(R.string.settings_privacy_policy),
            onClick = { onIntent(SettingsIntent.PrivacyPolicyClicked) },
        )
    }
}

@Composable
private fun SettingsRow(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .singleClickable(role = Role.Button, onClick = onClick)
            .padding(Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(painter = painterResource(R.drawable.ic_chevron_right), contentDescription = null)
    }
}

@Composable
internal fun SettingsInfoDialog(dialog: SettingsDialog, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val (title, body) = when (dialog) {
        SettingsDialog.DEVELOPER -> R.string.settings_developer to R.string.settings_developer_info
        SettingsDialog.ADVERTISEMENT -> R.string.settings_advertisement to R.string.settings_advertisement_info
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(body)) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close)) } },
    )
}
