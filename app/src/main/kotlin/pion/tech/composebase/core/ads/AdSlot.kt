package pion.tech.composebase.core.ads

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import pion.tech.composebase.domain.model.NativeAdPlacement

/**
 * Changes from one ad to the next without a gap: the new ad loads under the one on the screen, which leaves when
 * the new one is shown. A new ad that fails leaves the old one in place, and an old one that is closed leaves the
 * new one loading.
 *
 * @param onCloseOrFail called when no ad is left to show.
 * @param ad draws one placement, and reports when it is shown and when it is closed or failed.
 */
@Composable
internal fun AdSlot(
    placement: NativeAdPlacement,
    onCloseOrFail: () -> Unit,
    modifier: Modifier = Modifier,
    ad: @Composable (NativeAdPlacement, onShow: () -> Unit, onCloseOrFail: () -> Unit) -> Unit,
) {
    var shownPlacement by remember { mutableStateOf<NativeAdPlacement?>(null) }
    var lostPlacement by remember { mutableStateOf<NativeAdPlacement?>(null) }
    Box(modifier, propagateMinConstraints = true) {
        setOfNotNull(placement, shownPlacement).forEach { drawn ->
            key(drawn) {
                ad(
                    drawn,
                    { shownPlacement = drawn },
                    {
                        if (drawn == shownPlacement) shownPlacement = null
                        if (drawn == placement) lostPlacement = drawn
                        if (shownPlacement == null && lostPlacement == placement) onCloseOrFail()
                    },
                )
            }
        }
    }
}
