package pion.tech.composebase.performance

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.model.AppLanguage

/** Backs the advice in `docs/huong-dan-hieu-nang.md` with numbers: how many rows one tap redraws. */
class ListRecompositionTest {
    @get:Rule
    val compose = createComposeRule()

    private val redrawn = mutableListOf<String>()
    private val languages = List(ROWS) { AppLanguage(tag = "$it", flag = "", nativeName = "Row $it", englishName = "") }

    @Test
    fun rowsThatTakeABoolean_redrawOnlyTheTwoThatChanged() {
        compose.setContent {
            LanguageList { language, selectedTag, onClick ->
                BooleanRow(language, selected = language.tag == selectedTag, onClick = onClick)
            }
        }
        assertEquals(setOf("0", "3"), rowsRedrawnByTappingRow3())
    }

    @Test
    fun rowsThatTakeTheSelectedTag_redrawAll() {
        compose.setContent {
            LanguageList { language, selectedTag, onClick -> TagRow(language, selectedTag, onClick) }
        }
        assertEquals(ROWS, rowsRedrawnByTappingRow3().size)
    }

    private fun rowsRedrawnByTappingRow3(): Set<String> {
        compose.waitForIdle()
        redrawn.clear()
        compose.onNodeWithText("Row 3").performClick()
        compose.waitForIdle()
        return redrawn.toSet()
    }

    @Composable
    private fun LanguageList(row: @Composable (AppLanguage, String, () -> Unit) -> Unit) {
        var selectedTag by remember { mutableStateOf("0") }
        LazyColumn {
            items(languages, key = AppLanguage::tag) { language ->
                row(language, selectedTag) { selectedTag = language.tag }
            }
        }
    }

    @Composable
    private fun BooleanRow(language: AppLanguage, selected: Boolean, onClick: () -> Unit) {
        SideEffect { redrawn += language.tag }
        Text("${language.nativeName}${if (selected) " " else ""}", Modifier.clickable(onClick = onClick))
    }

    @Composable
    private fun TagRow(language: AppLanguage, selectedTag: String, onClick: () -> Unit) {
        SideEffect { redrawn += language.tag }
        val mark = if (language.tag == selectedTag) " " else ""
        Text("${language.nativeName}$mark", Modifier.clickable(onClick = onClick))
    }

    private companion object {
        const val ROWS = 8
    }
}
