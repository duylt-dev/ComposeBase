package pion.tech.composebase.lint

import dev.detekt.api.Config
import dev.detekt.test.TestConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class FileRulesTest {

    @Test
    fun `line and block comments are reported, documentation is not`() {
        val code = """
            /** Fine. */
            class A {
                // one
                val url = "https://piontech.co"
                /* two */
                fun b() = Unit // three
            }
        """
        assertEquals(3, messages(DocumentationCommentOnly(Config.empty), code).size)
    }

    @Test
    fun `comments and blank lines do not count towards the limit`() {
        val code = """
            /**
             * Two lines
             * of documentation.
             */
            class A {

                val a = 1
            }
        """
        assertEquals(0, messages(MaxFileCodeLines(TestConfig("maxLines" to 3)), code).size)
        assertEquals(1, messages(MaxFileCodeLines(TestConfig("maxLines" to 2)), code).size)
    }

    @Test
    fun `a raw string counts every line it spans`() {
        val quotes = "\"\"\""
        val code = "val a = $quotes\n1\n2\n$quotes"
        assertEquals(0, messages(MaxFileCodeLines(TestConfig("maxLines" to 4)), code).size)
        assertEquals(1, messages(MaxFileCodeLines(TestConfig("maxLines" to 3)), code).size)
    }

    @Test
    fun `lazy items without a key are reported`() {
        val code = """
            import androidx.compose.foundation.lazy.items
            fun a() {
                items(posts) { }
                items(items = posts, key = { it.id }) { }
            }
        """
        assertEquals(1, messages(LazyItemsNeedKey(Config.empty), code).size)
    }
}
