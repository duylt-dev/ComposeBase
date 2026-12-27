package pion.tech.composebase.lint

import dev.detekt.api.Config
import org.junit.Assert.assertEquals
import org.junit.Test

class MviRulesTest {

    private fun contract(code: String, fileName: String = "AContract.kt") =
        messages(MviContract(Config.empty), code, fileName).size

    private fun viewModel(code: String) =
        messages(MviViewModelShape(Config.empty), code, "AViewModel.kt").size

    @Test
    fun `a correct contract passes`() {
        val code = """
            data class AState(val a: List<Int> = emptyList()) : UiState { val b: Int get() = a.size }
            sealed interface AIntent : UiIntent { data object Clicked : AIntent }
            sealed interface AEffect : UiEffect
        """
        assertEquals(0, contract(code))
        assertEquals(3, contract(code, "Other.kt"))
    }

    @Test
    fun `mutable or stored state is reported`() {
        assertEquals(1, contract("data class AState(var a: Int = 0) : UiState"))
        assertEquals(1, contract("data class AState(val a: MutableList<Int>) : UiState"))
        assertEquals(1, contract("data class AState(val a: Int = 0) : UiState { val b = a + 1 }"))
        assertEquals(1, contract("class AState(val a: Int = 0) : UiState"))
    }

    @Test
    fun `an open intent is reported`() {
        assertEquals(1, contract("interface AIntent : UiIntent"))
        assertEquals(1, contract("sealed class AEffect : UiEffect"))
    }

    @Test
    fun `a correct view model passes`() {
        val code = """
            class AViewModel(private val load: Load) : MviViewModel<S, I, E>(S()) {
                override fun onIntent(intent: I) = refresh()
                private fun refresh() = Unit
                interface Factory { fun create(): AViewModel }
            }
        """
        assertEquals(0, viewModel(code))
    }

    @Test
    fun `leaks out of a view model are reported`() {
        assertEquals(1, viewModel("class AViewModel : ViewModel()"))
        assertEquals(1, viewModel("class AViewModel : MviViewModel<S, I, E>(S()) { fun save() = Unit }"))
        assertEquals(1, viewModel("class AViewModel(val load: Load) : MviViewModel<S, I, E>(S())"))
        assertEquals(1, viewModel("import android.content.Context\nclass AViewModel : MviViewModel<S, I, E>(S())"))
        assertEquals(
            1,
            viewModel("class AViewModel : MviViewModel<S, I, E>(S()) { private val a = MutableStateFlow(0) }"),
        )
    }

    @Test
    fun `a screen with a view model is reported`() {
        val code = "import androidx.hilt.HiltViewModel\nfun AScreen(viewModel: AViewModel) = Unit"
        assertEquals(2, messages(MviScreenPurity(Config.empty), code, "AScreen.kt").size)
        assertEquals(0, messages(MviScreenPurity(Config.empty), code, "ARoute.kt").size)
    }
}
