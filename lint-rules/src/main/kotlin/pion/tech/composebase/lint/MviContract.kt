package pion.tech.composebase.lint

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtProperty

/** The shape of `XContract.kt`: an immutable State, a sealed Intent and a sealed Effect. */
class MviContract(config: Config) : Rule(config, "State is immutable; Intent and Effect are sealed.") {

    override fun visitKtFile(file: KtFile) {
        file.declarations.filterIsInstance<KtClassOrObject>().forEach { check(file, it) }
    }

    private fun check(file: KtFile, declaration: KtClassOrObject) {
        val role = ROLES.firstOrNull(declaration::hasSuperType) ?: return
        val name = declaration.name.orEmpty()
        if (!file.baseName.endsWith("Contract")) {
            reportAt(declaration, "`$name` implements $role and belongs in a *Contract.kt file.")
        }
        if (role == STATE) {
            checkState(declaration)
        } else if ((declaration as? KtClass)?.let { it.isInterface() && it.isSealed() } != true) {
            reportAt(declaration, "`$name` must be a sealed interface, so that `when` stays exhaustive.")
        }
    }

    private fun checkState(state: KtClassOrObject) {
        if ((state as? KtClass)?.isData() != true) {
            reportAt(state, "`${state.name}` must be a data class: Compose compares states with equals().")
        }
        state.primaryConstructorParameters.forEach(::checkParameter)
        state.declarations.filterIsInstance<KtProperty>()
            .filter { it.isVar || it.hasInitializer() || it.hasDelegate() }
            .forEach { reportAt(it, "`${it.name}` must be a constructor val, or derived with get().") }
    }

    private fun checkParameter(parameter: KtParameter) {
        if (parameter.isMutable) reportAt(parameter, "`${parameter.name}` must be a val.")
        val type = parameter.typeReference?.text.orEmpty()
        if (MUTABLE_TYPE.containsMatchIn(type)) {
            reportAt(parameter, "`${parameter.name}: $type` can change in place, and the screen would not redraw.")
        }
    }

    private companion object {
        const val STATE = "UiState"
        val ROLES = listOf(STATE, "UiIntent", "UiEffect")
        val MUTABLE_TYPE = Regex("""\b(Mutable\w+|ArrayList|HashMap|HashSet|LinkedHashMap|Array)\b""")
    }
}
