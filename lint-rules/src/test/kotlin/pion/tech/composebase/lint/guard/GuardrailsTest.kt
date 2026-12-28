package pion.tech.composebase.lint.guard

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GuardrailsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun write(path: String, text: String) =
        File(folder.root, path).apply { parentFile.mkdirs() }.writeText(text)

    @Before fun addFirebase() = write("app/google-services.json", "{}")

    private fun gate() = Guardrails(ProjectFiles(folder.root)).problems().size

    private fun store() = StoreReadiness(ProjectFiles(folder.root)).problems().size

    @Test
    fun `switching a check off needs the allowlist`() {
        write("app/src/main/A.kt", "@file:Suppress(\"all\")")
        write("app/src/main/B.kt", "import kotlin.Suppress as Fine")
        write("app/src/main/res/values/c.xml", "<string tools:ignore=\"MissingTranslation\" />")
        assertEquals(3, gate())
        write("config/suppress-allowlist.txt", "# why\napp/src/main/A.kt")
        assertEquals(2, gate())
    }

    @Test
    fun `a view model needs a test that runs`() {
        write("app/src/main/kotlin/feature/a/AViewModel.kt", "class AViewModel")
        assertEquals(1, gate())
        write("app/src/test/kotlin/feature/a/AViewModelTest.kt", "class AViewModelTest")
        assertEquals(1, gate())
        write("app/src/test/kotlin/feature/a/AViewModelTest.kt", "@Test fun a() = Unit")
        assertEquals(0, gate())
        write("app/src/test/kotlin/feature/a/AViewModelTest.kt", "@Ignore @Test fun a() = Unit")
        assertEquals(1, gate())
    }

    @Test
    fun `keys and passwords are reported`() {
        write(
            "app/src/main/A.kt",
            """
            const val API_KEY = "my-internal-backend-key-123456"
            const val authToken: String = "abcdefghijkl1234"
            buildConfigField("String", "API_KEY", "\"abcdefghijkl1234\"")
            val map = "AIza${"a".repeat(35)}"
            """.trimIndent(),
        )
        write("gradle.properties", "backendSecret=abcdefghijkl1234")
        write("app/src/main/res/values/a.xml", "<string name=\"api_key\">abcdefghijkl1234</string>")
        assertEquals(6, gate())
    }

    @Test
    fun `texts about passwords are not secrets`() {
        write("app/src/main/res/values/a.xml", "<string name=\"password_hint\">Enter your password</string>")
        write("app/src/main/A.kt", "val token = stringResource(R.string.token)\nval passwordError = \"wrong password\"")
        write("local.properties", "apiKey=abcdefghijkl1234")
        assertEquals(0, gate())
    }

    @Test
    fun `a new permission needs the allowlist`() {
        val internet = "<uses-permission\n    android:name=\"android.permission.INTERNET\" />"
        write("config/permission-allowlist.txt", "android.permission.INTERNET")
        write("app/src/main/AndroidManifest.xml", internet)
        assertEquals(0, gate())
        write("app/src/main/AndroidManifest.xml", internet + internet.replace("INTERNET", "READ_CONTACTS"))
        assertEquals(1, gate())
    }

    @Test
    fun `a destructive migration is reported`() {
        write("data/src/main/A.kt", "builder.fallbackToDestructiveMigration(true)")
        assertEquals(1, gate())
    }

    @Test
    fun `mocks, drafts and sample addresses block the store build only`() {
        write(
            "mock/src/main/MockModule.kt",
            "@Binds\nfun bindA(impl: MockA): ARepository\n@Binds\nfun bindB(impl: B): B",
        )
        write("app/src/main/res/values/strings_draft.xml", "<string name=\"a\" translatable=\"false\">A</string>")
        write("app/src/main/AppLinks.kt", "const val TERMS = \"https://example.com/terms\"")
        assertEquals(4, store())
        assertEquals(0, gate())
    }

    @Test
    fun `test ad IDs block the store build only`() {
        write("app/build.gradle.kts", "val admobAppId = \"ca-app-pub-3940256099942544~3347511713\"")
        write("app/src/main/assets/admob_id.txt", "\"id\": \"ca-app-pub-3940256099942544/9257395921\"")
        assertEquals(2, store())
        assertEquals(0, gate())
    }

    @Test
    fun `a store build without Firebase would have no ads`() {
        File(folder.root, "app/google-services.json").delete()
        assertEquals(1, store())
        assertEquals(0, gate())
    }
}
