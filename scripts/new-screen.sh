#!/usr/bin/env bash
# Creates a screen that already follows the project's rules: MVI files, test, draft title, navigation.
# Usage: scripts/new-screen.sh <ScreenName>       scripts/new-screen.sh PromoList
set -euo pipefail
cd "$(dirname "$0")/.."

fail() {
    echo "new-screen: $1" >&2
    exit 1
}

[[ $# -eq 1 ]] || fail "usage: scripts/new-screen.sh <ScreenName>, for example PromoList"
NAME="$1"
[[ "$NAME" =~ ^([A-Z][a-z0-9]+)+$ ]] || fail "'$NAME' must be words joined together, each with a capital: PromoList."
[[ "$NAME" != *Screen ]] || fail "leave out the word Screen: ${NAME%Screen}."

ROOT="$(sed -nE 's/^ *namespace = "(.*)"/\1/p' app/build.gradle.kts)"
SOURCE="kotlin/${ROOT//.//}"
FEATURE="$(tr '[:upper:]' '[:lower:]' <<<"$NAME")"
KEY="$(perl -pe 's/(?<=[a-z0-9])([A-Z])/_$1/g; $_ = lc' <<<"$NAME")"
TITLE="$(perl -pe 's/(?<=[a-z0-9])([A-Z])/ $1/g' <<<"$NAME")"
MAIN="app/src/main/$SOURCE/feature/$FEATURE"
TEST="app/src/test/$SOURCE/feature/$FEATURE"
NAVIGATION="app/src/main/$SOURCE/navigation"
DRAFT="app/src/main/res/values/strings_draft.xml"

[[ ! -e "$MAIN" ]] || fail "$MAIN already exists."
grep -q "^private fun NavGraphBuilder.mainScreens(" "$NAVIGATION/AppNavHost.kt" ||
    fail "mainScreens() not found in AppNavHost.kt."
grep -q "^</resources>" "$DRAFT" || fail "$DRAFT not found or not closed."
mkdir -p "$MAIN" "$TEST"

cat >"$MAIN/${NAME}Contract.kt" <<EOF
package $ROOT.feature.$FEATURE

import $ROOT.core.mvi.UiEffect
import $ROOT.core.mvi.UiIntent
import $ROOT.core.mvi.UiState

data class ${NAME}State(
    val isLoading: Boolean = false,
) : UiState

sealed interface ${NAME}Intent : UiIntent {
    data object BackClicked : ${NAME}Intent
}

sealed interface ${NAME}Effect : UiEffect {
    data object NavigateBack : ${NAME}Effect
}
EOF

cat >"$MAIN/${NAME}ViewModel.kt" <<EOF
package $ROOT.feature.$FEATURE

import dagger.hilt.android.lifecycle.HiltViewModel
import $ROOT.core.mvi.MviViewModel
import javax.inject.Inject

@HiltViewModel
class ${NAME}ViewModel @Inject constructor() :
    MviViewModel<${NAME}State, ${NAME}Intent, ${NAME}Effect>(${NAME}State()) {

    override fun onIntent(intent: ${NAME}Intent) {
        when (intent) {
            ${NAME}Intent.BackClicked -> sendEffect(${NAME}Effect.NavigateBack)
        }
    }
}
EOF

cat >"$MAIN/${NAME}Route.kt" <<EOF
package $ROOT.feature.$FEATURE

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import $ROOT.core.mvi.CollectEffects

@Composable
fun ${NAME}Route(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ${NAME}ViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ${NAME}Effect.NavigateBack -> onNavigateBack()
        }
    }

    ${NAME}Screen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}
EOF

cat >"$MAIN/${NAME}Screen.kt" <<EOF
package $ROOT.feature.$FEATURE

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import $ROOT.R
import $ROOT.core.designsystem.component.AppTopBar
import $ROOT.core.designsystem.component.LoadingContent
import $ROOT.core.designsystem.theme.AppTheme
import $ROOT.core.designsystem.theme.Spacing

@Composable
internal fun ${NAME}Screen(
    state: ${NAME}State,
    onIntent: (${NAME}Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.${KEY}_title),
                onBackClick = { onIntent(${NAME}Intent.BackClicked) },
            )
        },
    ) { innerPadding ->
        if (state.isLoading) {
            LoadingContent(Modifier.padding(innerPadding))
        } else {
            ${NAME}Content(Modifier.padding(innerPadding))
        }
    }
}

@Composable
private fun ${NAME}Content(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Text(text = stringResource(R.string.${KEY}_title), style = MaterialTheme.typography.bodyLarge)
    }
}

@PreviewLightDark
@Composable
private fun ${NAME}ScreenPreview() = AppTheme {
    ${NAME}Screen(state = ${NAME}State(), onIntent = {})
}
EOF

cat >"$TEST/${NAME}ViewModelTest.kt" <<EOF
package $ROOT.feature.$FEATURE

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import $ROOT.testing.MainDispatcherRule

class ${NAME}ViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @Test
    fun \`back closes the screen\`() = runTest {
        val viewModel = ${NAME}ViewModel()
        viewModel.effects.test {
            viewModel.onIntent(${NAME}Intent.BackClicked)
            assertEquals(${NAME}Effect.NavigateBack, awaitItem())
        }
    }
}
EOF

export NAME KEY TITLE ROOT FEATURE
printf '\n@Serializable\ndata object %sDestination\n' "$NAME" >>"$NAVIGATION/AppDestinations.kt"
perl -0pi -e '
    s/\nimport \Q$ENV{ROOT}\E\.feature\./\nimport $ENV{ROOT}.feature.$ENV{FEATURE}.$ENV{NAME}Route$&/;
    s/(\nprivate fun NavGraphBuilder\.mainScreens\([^\n]*\n)/$1    composable<$ENV{NAME}Destination> { entry ->\n        $ENV{NAME}Route(onNavigateBack = { navController.navigateBackFrom(entry) })\n    }\n/;
' "$NAVIGATION/AppNavHost.kt"
perl -pi -e 's{^</resources>}{    <string name="$ENV{KEY}_title" translatable="false">$ENV{TITLE}</string>\n</resources>}' "$DRAFT"

echo "Sorting imports..."
./gradlew detekt --auto-correct --quiet

echo "Created $MAIN and its test."
echo "Next: open it from another screen with navController.navigateFrom(entry, ${NAME}Destination) in AppNavHost.kt."
