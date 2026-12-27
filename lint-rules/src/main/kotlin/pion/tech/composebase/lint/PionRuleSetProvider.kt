package pion.tech.composebase.lint

import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider

/** The project's own rules. They are switched on under `pion` in `config/detekt/detekt.yml`. */
class PionRuleSetProvider : RuleSetProvider {
    override val ruleSetId = RuleSetId("pion")

    override fun instance() = RuleSet(
        ruleSetId,
        listOf(
            ::DocumentationCommentOnly,
            ::MaxFileCodeLines,
            ::LayerBoundary,
            ::MviContract,
            ::MviViewModelShape,
            ::MviScreenPurity,
            ::LazyItemsNeedKey,
            ::NoHardcodedUi,
            ::DesignSystemComponents,
        ),
    )
}
