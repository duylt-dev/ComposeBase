package pion.tech.composebase.lint

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtFile

/** Screens use the App* components: they carry the brand look and ignore double taps. */
class DesignSystemComponents(config: Config) : Rule(config, "Screens use App* components, not raw Material ones.") {

    override fun visitKtFile(file: KtFile) {
        file.importDirectives.forEach { import ->
            val name = import.path.substringAfterLast('.')
            val replacement = REPLACEMENTS[name]
            when {
                !import.path.startsWith(MATERIAL_PACKAGE) -> Unit
                import.isAllUnder -> reportAt(import, "Import Material components one by one.")
                replacement != null -> reportAt(
                    import,
                    "`$name`: use $replacement. None fits? A developer adds one to core/designsystem/component.",
                )
            }
        }
    }

    private companion object {
        const val MATERIAL_PACKAGE = "androidx.compose.material3"
        val REPLACEMENTS = mapOf(
            "Button" to "AppButton",
            "FilledTonalButton" to "AppButton",
            "ElevatedButton" to "AppButton",
            "OutlinedButton" to "AppOutlinedButton",
            "TextButton" to "AppTextButton",
            "IconButton" to "AppIconButton",
            "Card" to "AppCard",
            "TopAppBar" to "AppTopBar",
            "CenterAlignedTopAppBar" to "AppTopBar",
            "TextField" to "AppTextField",
            "OutlinedTextField" to "AppTextField",
            "AlertDialog" to "AppDialog",
            "BasicAlertDialog" to "AppDialog",
            "ModalBottomSheet" to "AppBottomSheet",
            "TabRow" to "AppTabs",
            "PrimaryTabRow" to "AppTabs",
            "SecondaryTabRow" to "AppTabs",
            "ScrollableTabRow" to "AppTabs",
        )
    }
}
