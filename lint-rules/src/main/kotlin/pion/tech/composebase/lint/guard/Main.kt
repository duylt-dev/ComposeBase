package pion.tech.composebase.lint.guard

import java.io.File
import kotlin.system.exitProcess

/** Run by the Gradle tasks `checkGuardrails` and `checkStoreReady`: project folder, then `gate` or `store`. */
fun main(arguments: Array<String>) {
    val (root, mode) = arguments
    val project = ProjectFiles(File(root))
    val problems = if (mode == "store") StoreReadiness(project).problems() else Guardrails(project).problems()
    if (problems.isEmpty()) return
    System.err.println("${problems.size} problem(s). See docs/huong-dan-lint.md.")
    problems.forEach { System.err.println("  - $it") }
    exitProcess(1)
}
