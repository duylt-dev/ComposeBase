package pion.tech.composebase.lint

import com.intellij.psi.PsiElement
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtImportDirective

internal val KtImportDirective.path: String get() = importedFqName?.asString().orEmpty()

/** Without the `.kt` extension. */
internal val KtFile.baseName: String get() = name.substringAfterLast('/').substringBeforeLast('.')

/** Compares simple names: the rules run without type resolution, which keeps them fast. */
internal fun KtClassOrObject.hasSuperType(name: String): Boolean =
    superTypeListEntries.any { it.typeAsUserType?.referencedName == name }

internal fun Rule.reportAt(element: PsiElement, message: String) =
    report(Finding(Entity.from(element), message))

/** Reports every import that starts with one of [forbidden], each with its own reason. */
internal fun Rule.reportImports(file: KtFile, forbidden: Map<String, String>) {
    file.importDirectives.forEach { import ->
        forbidden.entries
            .firstOrNull { (prefix, _) -> import.path.startsWith(prefix) }
            ?.let { (_, reason) -> reportAt(import, "`${import.path}`: $reason") }
    }
}
