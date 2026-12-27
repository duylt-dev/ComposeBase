package pion.tech.composebase.lint

import dev.detekt.api.Rule
import dev.detekt.test.lint
import dev.detekt.test.utils.compileContentForTest

/** The messages [rule] reports for [code] in a file called [fileName]. */
internal fun messages(rule: Rule, code: String, fileName: String = "Test.kt"): List<String> =
    rule.lint(compileContentForTest(code.trimIndent(), fileName)).map { it.message }
