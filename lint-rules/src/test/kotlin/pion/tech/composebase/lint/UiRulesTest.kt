package pion.tech.composebase.lint

import dev.detekt.api.Config
import org.junit.Assert.assertEquals
import org.junit.Test

class UiRulesTest {

    private fun ui(code: String) = messages(NoHardcodedUi(Config.empty), code).size

    private fun components(name: String) =
        messages(DesignSystemComponents(Config.empty), "import androidx.compose.material3.$name").size

    @Test
    fun `text in a composable is reported`() {
        assertEquals(1, ui("@Composable fun A() { Text(\"Buy now\") }"))
        assertEquals(1, ui("@Composable fun A() { val label = \"Buy now\"\nText(label) }"))
        assertEquals(1, ui("@Composable fun A(n: Int) { Text(\"\$n items\") }"))
        assertEquals(1, ui("private const val TITLE = \"Khuyến mãi\""))
        assertEquals(1, ui("@Composable fun A() { AppTextField(label = \"Name\") }"))
    }

    @Test
    fun `resources, symbols, keys and previews are fine`() {
        assertEquals(0, ui("@Composable fun A(n: Int) { Text(stringResource(R.string.a))\nText(\"\$n / 3\") }"))
        assertEquals(0, ui("@Composable fun A() { item(key = \"header\") { }\nModifier.testTag(\"list\") }"))
        assertEquals(0, ui("@Composable fun A() { animateFloatAsState(1f, label = \"alpha\") }"))
        assertEquals(0, ui("@PreviewLightDark @Composable fun A() { Text(\"Xin chào\", color = Color.Red) }"))
        assertEquals(0, ui("private const val KEY = \"post_id\""))
    }

    @Test
    fun `bare colours and sizes are reported`() {
        assertEquals(1, ui("private val Pink = Color(0xFFFF00AA)"))
        assertEquals(1, ui("@Composable fun A() { Text(a, color = Color.Red) }"))
        assertEquals(1, ui("@Composable fun A() { Box(Modifier.padding(top = 13.dp)) }"))
        assertEquals(1, ui("private val TitleSize = 13.sp"))
    }

    @Test
    fun `theme values and named sizes are fine`() {
        assertEquals(0, ui("private val LogoSize = 160.dp"))
        assertEquals(
            0,
            ui("@Composable fun A() { Box(Modifier.padding(Spacing.small).background(Color.Transparent)) }"),
        )
        assertEquals(0, ui("@Composable fun A() { Box(Modifier.padding(0.dp)) }"))
    }

    @Test
    fun `raw material components are reported`() {
        listOf("Button", "TextField", "AlertDialog", "*").forEach { assertEquals(it, 1, components(it)) }
        listOf("Text", "Scaffold", "Icon", "ButtonDefaults").forEach { assertEquals(it, 0, components(it)) }
    }
}
