package pion.tech.composebase.lint

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtParameter

/** `XScreen.kt` draws state and reports intents. Everything else belongs to `XRoute.kt`. */
class MviScreenPurity(config: Config) : Rule(config, "A Screen takes state and onIntent only.") {

    override fun visitKtFile(file: KtFile) {
        if (!file.baseName.endsWith("Screen")) return
        reportImports(file, FORBIDDEN_IMPORTS)
        super.visitKtFile(file)
    }

    override fun visitParameter(parameter: KtParameter) {
        if (parameter.typeReference?.text?.endsWith("ViewModel") == true) {
            reportAt(parameter, "`${parameter.name}`: pass state and onIntent, or the screen has no preview.")
        }
        super.visitParameter(parameter)
    }

    private companion object {
        const val IN_ROUTE = "this belongs in the Route."
        val FORBIDDEN_IMPORTS = mapOf(
            "androidx.hilt." to IN_ROUTE,
            "androidx.navigation." to IN_ROUTE,
            "androidx.lifecycle." to IN_ROUTE,
        )
    }
}
