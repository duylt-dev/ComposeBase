package pion.tech.composebase.lint

import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.kdoc.psi.api.KDoc

/** Only documentation comments are allowed; line and plain block comments are not. */
class DocumentationCommentOnly(config: Config) :
    Rule(config, "Comments must be documentation comments.") {

    override fun visitElement(element: PsiElement) {
        if (element is KDoc) return
        if (element is PsiComment) {
            reportAt(element, "Write this as a documentation comment (/** ... */) on the declaration, or delete it.")
        }
        super.visitElement(element)
    }
}
