package pion.tech.composebase.lint

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtModifierListOwner
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtProperty

/** A ViewModel extends MviViewModel, exposes only `onIntent` and holds one state. */
class MviViewModelShape(config: Config) : Rule(config, "One state, one entry point, no UI types.") {

    override fun visitKtFile(file: KtFile) {
        if (file.baseName == BASE_CLASS) return
        if (!file.baseName.endsWith("ViewModel")) {
            file.declarations.filterIsInstance<KtClass>().filter { it.isViewModel() }.forEach {
                reportAt(it, "`${it.name}` is a ViewModel: name the class and its file `XViewModel`.")
            }
            return
        }
        reportImports(file, FORBIDDEN_IMPORTS)
        super.visitKtFile(file)
    }

    override fun visitClass(klass: KtClass) {
        if (klass.name?.endsWith("ViewModel") == true) checkViewModel(klass)
        super.visitClass(klass)
    }

    override fun visitCallExpression(expression: KtCallExpression) {
        val callee = expression.calleeExpression?.text
        if (callee in STREAM_FACTORIES) {
            reportAt(expression, "`$callee`: keep everything in the one UiState and use setState or sendEffect.")
        }
        super.visitCallExpression(expression)
    }

    private fun checkViewModel(klass: KtClass) {
        if (!klass.hasSuperType(BASE_CLASS)) {
            reportAt(klass, "`${klass.name}` must extend $BASE_CLASS.")
        }
        klass.primaryConstructorParameters
            .filter { it.hasValOrVar() && it.isExposed() }
            .forEach { reportAt(it, "`${it.name}` must be private.") }
        klass.declarations.forEach { member ->
            val isLeak = (member is KtNamedFunction || member is KtProperty) && member.isExposed()
            if (isLeak && member.name != "onIntent") {
                reportAt(member, "`${member.name}` must be private: the screen uses only state, effects and onIntent.")
            }
        }
    }

    private fun KtClass.isViewModel() = VIEW_MODEL_TYPES.any(::hasSuperType)

    private fun KtModifierListOwner.isExposed() =
        !hasModifier(KtTokens.PRIVATE_KEYWORD) && !hasModifier(KtTokens.PROTECTED_KEYWORD)

    private companion object {
        const val BASE_CLASS = "MviViewModel"
        val VIEW_MODEL_TYPES = setOf(BASE_CLASS, "ViewModel", "AndroidViewModel")
        val STREAM_FACTORIES = setOf("MutableStateFlow", "MutableSharedFlow", "Channel", "mutableStateOf")
        const val NO_UI = "a ViewModel must run in a plain JVM test."
        val FORBIDDEN_IMPORTS = mapOf(
            "androidx.compose." to NO_UI,
            "androidx.navigation." to "send an Effect instead.",
            "android." to NO_UI,
        )
    }
}
