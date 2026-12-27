package pion.tech.composebase.lint

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtFile

/** `items` of a lazy list or grid must pass `key`. Without it an insert recomposes every row below. */
class LazyItemsNeedKey(config: Config) : Rule(config, "Items of a lazy list need a stable key.") {

    override fun visitKtFile(file: KtFile) {
        if (file.importDirectives.any { it.path.startsWith(LAZY_PACKAGE) }) super.visitKtFile(file)
    }

    override fun visitCallExpression(expression: KtCallExpression) {
        val callee = expression.calleeExpression?.text
        val arguments = expression.valueArguments
        val hasKey = arguments.any { it.getArgumentName()?.asName?.asString() == "key" }
        if (callee in ITEM_CALLS && arguments.isNotEmpty() && !hasKey) {
            reportAt(expression, "Pass `key = { it.id }` to `$callee`: a unique, stable id, never the index.")
        }
        super.visitCallExpression(expression)
    }

    private companion object {
        const val LAZY_PACKAGE = "androidx.compose.foundation.lazy."
        val ITEM_CALLS = setOf("items", "itemsIndexed")
    }
}
