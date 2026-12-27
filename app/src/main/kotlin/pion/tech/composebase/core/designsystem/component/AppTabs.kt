package pion.tech.composebase.core.designsystem.component

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Tabs inside one screen. For a bottom bar that switches screens, see `switchTab` in NavigationActions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTabs(
    titles: List<String>,
    selectedIndex: Int,
    onTabClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    PrimaryTabRow(selectedTabIndex = selectedIndex, modifier = modifier) {
        titles.forEachIndexed { index, title ->
            Tab(
                selected = index == selectedIndex,
                onClick = { onTabClick(index) },
                text = { Text(title) },
            )
        }
    }
}
