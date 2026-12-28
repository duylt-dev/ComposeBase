package pion.tech.composebase.core.ads

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.model.NativeAdPlacement

class AdSlotTest {
    @get:Rule val compose = createComposeRule()

    private val first = NativeAdPlacement("first", listOf("first_native"))
    private val replacement = NativeAdPlacement("replacement", listOf("replacement_native"))

    private var placement by mutableStateOf(first)
    private val onShow = mutableMapOf<NativeAdPlacement, () -> Unit>()
    private val onFail = mutableMapOf<NativeAdPlacement, () -> Unit>()
    private var closedOrFailedCount = 0

    @Before
    fun showSlot() = compose.setContent {
        AdSlot(placement = placement, onCloseOrFail = { closedOrFailedCount++ }) { ad, onAdShow, onAdCloseOrFail ->
            onShow[ad] = onAdShow
            onFail[ad] = onAdCloseOrFail
            Text(ad.configName)
        }
    }

    @Test
    fun adStaysUntilItsReplacementIsShown() {
        compose.runOnIdle { onShow.getValue(first)() }
        compose.runOnIdle { placement = replacement }
        compose.onNodeWithText("first").assertIsDisplayed()

        compose.runOnIdle { onShow.getValue(replacement)() }
        compose.onNodeWithText("first").assertDoesNotExist()
        compose.onNodeWithText("replacement").assertIsDisplayed()
    }

    @Test
    fun adStaysWhenItsReplacementFails() {
        compose.runOnIdle { onShow.getValue(first)() }
        compose.runOnIdle { placement = replacement }
        compose.runOnIdle { onFail.getValue(replacement)() }

        compose.onNodeWithText("first").assertIsDisplayed()
        assertEquals(0, closedOrFailedCount)
    }

    @Test
    fun closingTheOldAdLeavesTheReplacementLoading() {
        compose.runOnIdle { onShow.getValue(first)() }
        compose.runOnIdle { placement = replacement }
        compose.runOnIdle { onFail.getValue(first)() }

        compose.onNodeWithText("first").assertDoesNotExist()
        compose.onNodeWithText("replacement").assertIsDisplayed()
        assertEquals(0, closedOrFailedCount)
    }

    @Test
    fun closingTheOldAdIsReportedWhenItsReplacementHasFailed() {
        compose.runOnIdle { onShow.getValue(first)() }
        compose.runOnIdle { placement = replacement }
        compose.runOnIdle { onFail.getValue(replacement)() }
        compose.runOnIdle { onFail.getValue(first)() }

        compose.runOnIdle { assertEquals(1, closedOrFailedCount) }
    }

    @Test
    fun adThatNeverShowedIsDroppedAtOnce() {
        compose.runOnIdle { placement = replacement }

        compose.onNodeWithText("first").assertDoesNotExist()
        compose.onNodeWithText("replacement").assertIsDisplayed()
    }

    @Test
    fun failureIsReportedWhenNoAdIsLeft() {
        compose.runOnIdle { onFail.getValue(first)() }

        compose.runOnIdle { assertEquals(1, closedOrFailedCount) }
    }
}
