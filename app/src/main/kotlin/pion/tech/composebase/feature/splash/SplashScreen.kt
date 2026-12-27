package pion.tech.composebase.feature.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pion.tech.composebase.R
import pion.tech.composebase.core.designsystem.theme.AppTheme
import pion.tech.composebase.core.designsystem.theme.Spacing

/** Uses the colour and logo of the system splash screen, so the change between them is not visible. */
@Composable
internal fun SplashScreen(modifier: Modifier = Modifier) {
    val contentColor = colorResource(R.color.splash_content)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorResource(R.color.splash_background)),
        verticalArrangement = Arrangement.spacedBy(Spacing.large, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(LogoSize),
        )
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = contentColor,
        )
        LinearProgressIndicator(color = contentColor, trackColor = contentColor.copy(alpha = 0.3f))
    }
}

private val LogoSize = 160.dp

@Preview
@Composable
private fun SplashScreenPreview() = AppTheme { SplashScreen() }
