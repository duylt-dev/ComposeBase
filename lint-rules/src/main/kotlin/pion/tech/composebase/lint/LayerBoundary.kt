package pion.tech.composebase.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.config
import org.jetbrains.kotlin.psi.KtFile

/**
 * Clean Architecture: which package may import which.
 *
 * `rootPackage` comes from the config. A file outside it is reported, so the rule cannot go
 * silent when a new app renames the package and forgets the config.
 */
class LayerBoundary(config: Config) : Rule(config, "Dependencies point inwards, towards :domain.") {

    private val rootPackage: String by config("")

    override fun visitKtFile(file: KtFile) {
        val packageName = file.packageFqName.asString()
        if (packageName != rootPackage && !packageName.startsWith("$rootPackage.")) {
            val message = "Package `$packageName` is outside `$rootPackage` (rootPackage in detekt.yml)."
            report(Finding(Entity.atPackageOrFirstDecl(file), message))
            return
        }
        val from = packageName.removePrefix(rootPackage).removePrefix(".").split('.')
        file.importDirectives
            .filter { it.path.startsWith("$rootPackage.") }
            .forEach { import ->
                val to = import.path.removePrefix("$rootPackage.").split('.')
                violation(from, to)?.let { reportAt(import, it) }
            }
    }

    private fun violation(from: List<String>, to: List<String>): String? {
        val source = from.first()
        val target = to.first()
        val allowed = ALLOWED_TARGETS[source] ?: return null
        return when {
            target !in LAYERS -> null
            target !in allowed -> "`$source` must not depend on `$target`. Allowed: ${allowed.joinToString()}."
            source == FEATURE && target == FEATURE && from.getOrNull(1) != to.getOrNull(1) ->
                "Feature `${from.getOrNull(1)}` must not depend on feature `${to.getOrNull(1)}`. " +
                    "Navigate through AppNavHost, share through core/ or :domain."
            else -> null
        }
    }

    private companion object {
        const val FEATURE = "feature"

        val ALLOWED_TARGETS = mapOf(
            "domain" to setOf("domain"),
            "data" to setOf("data", "domain"),
            "mock" to setOf("mock", "domain"),
            "core" to setOf("core", "domain"),
            FEATURE to setOf(FEATURE, "core", "domain"),
            "navigation" to setOf("navigation", FEATURE, "core", "domain"),
            "app" to setOf("app", "navigation", "core", "domain"),
            "di" to setOf("di", "app", "data", "core", "domain"),
        )

        /** Anything else directly under the root package is generated: `R`, `BuildConfig`. */
        val LAYERS = ALLOWED_TARGETS.keys
    }
}
