package pion.tech.composebase.lint

import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiWhiteSpace
import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.config
import org.jetbrains.kotlin.psi.KtFile

/** Limits the lines of code in a file. Comments and blank lines are free. */
class MaxFileCodeLines(config: Config) : Rule(config, "A file must stay small enough to have one job.") {

    private val maxLines: Int by config(DEFAULT_MAX_LINES)

    override fun visitKtFile(file: KtFile) {
        val count = codeLines(file).size
        if (count > maxLines) {
            report(
                Finding(
                    Entity.atPackageOrFirstDecl(file),
                    "${file.baseName} has $count lines of code, the limit is $maxLines. Split it by responsibility.",
                ),
            )
        }
    }

    private fun codeLines(file: KtFile): Set<Int> {
        val lineStarts = file.text.indices.filter { it == 0 || file.text[it - 1] == '\n' }
        val lines = mutableSetOf<Int>()
        fun collect(element: PsiElement) {
            if (element is PsiComment || element is PsiWhiteSpace) return
            if (element.firstChild == null && element.textLength > 0) {
                val range = element.textRange
                lines += lineOf(lineStarts, range.startOffset)..lineOf(lineStarts, range.endOffset - 1)
            }
            generateSequence(element.firstChild) { it.nextSibling }.forEach(::collect)
        }
        collect(file)
        return lines
    }

    private fun lineOf(lineStarts: List<Int>, offset: Int): Int {
        val index = lineStarts.binarySearch(offset)
        return if (index >= 0) index else -index - 2
    }

    private companion object {
        const val DEFAULT_MAX_LINES = 200
    }
}
