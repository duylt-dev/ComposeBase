package pion.tech.composebase.lint

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.psiUtil.getParentOfType

/**
 * Text, colours and sizes of a screen come from resources and the theme.
 *
 * Previews are free. A size with a name (`private val LogoSize = 160.dp`) is allowed, a bare one is not.
 */
class NoHardcodedUi(config: Config) : Rule(config, "Screens take text from strings.xml and looks from the theme.") {

    override fun visitStringTemplateExpression(expression: KtStringTemplateExpression) {
        val text = expression.entries.filterIsInstance<KtLiteralStringTemplateEntry>().joinToString("") { it.text }
        val isUserText = text.any { it.isLetter() && it.code > ASCII_END } ||
            (text.any(Char::isLetter) && expression.isInComposable() && !expression.isTechnical())
        if (isUserText && !expression.isInPreview()) {
            reportAt(expression, "\"$text\": move it to strings.xml and use stringResource(R.string...).")
        }
        super.visitStringTemplateExpression(expression)
    }

    override fun visitCallExpression(expression: KtCallExpression) {
        val isColor = expression.calleeExpression?.text == "Color" && expression.valueArguments.isNotEmpty()
        if (isColor && !expression.isInPreview()) reportAt(expression, COLOR_MESSAGE)
        super.visitCallExpression(expression)
    }

    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        val receiver = expression.receiverExpression
        val selector = expression.selectorExpression?.text
        val isBareSize = receiver is KtConstantExpression && receiver.text != "0" && expression.isUnnamedSize(selector)
        when {
            expression.isInPreview() -> Unit
            receiver.text == "Color" && selector?.firstOrNull()?.isUpperCase() == true && selector !in NEUTRAL_COLORS ->
                reportAt(expression, COLOR_MESSAGE)
            isBareSize -> reportAt(
                expression,
                "`${expression.text}`: use Spacing or MaterialTheme.typography, or give the size a name.",
            )
        }
        super.visitDotQualifiedExpression(expression)
    }

    private fun KtDotQualifiedExpression.isUnnamedSize(selector: String?) =
        selector == "sp" || (selector == "dp" && getParentOfType<KtNamedFunction>(true) != null)

    private fun KtStringTemplateExpression.isInComposable() =
        getParentOfType<KtNamedFunction>(true)?.hasAnnotation("Composable") == true

    /** Keys and tags the user never sees. */
    private fun KtStringTemplateExpression.isTechnical(): Boolean {
        val argument = getParentOfType<KtValueArgument>(true) ?: return false
        val callee = argument.getParentOfType<KtCallExpression>(true)?.calleeExpression?.text.orEmpty()
        val name = argument.getArgumentName()?.asName?.asString()
        return name in TECHNICAL_ARGUMENTS || callee in TECHNICAL_CALLS ||
            (name == "label" && ANIMATION_CALLS.any { callee.contains(it, ignoreCase = true) })
    }

    private fun KtElement.isInPreview(): Boolean {
        val functions = generateSequence(getParentOfType<KtNamedFunction>(true)) { it.getParentOfType(true) }
        return functions
            .flatMap { it.annotationEntries }
            .any { it.shortName?.asString()?.startsWith("Preview") == true }
    }

    private fun KtNamedFunction.hasAnnotation(name: String) =
        annotationEntries.any { it.shortName?.asString() == name }

    private companion object {
        const val ASCII_END = 127
        const val COLOR_MESSAGE = "Use MaterialTheme.colorScheme. Brand colours: core/designsystem/theme."
        val NEUTRAL_COLORS = setOf("Transparent", "Unspecified")
        val TECHNICAL_ARGUMENTS = setOf("key", "contentType")
        val TECHNICAL_CALLS = setOf("testTag", "key", "error", "check", "require")
        val ANIMATION_CALLS = setOf("animate", "transition", "crossfade")
    }
}
