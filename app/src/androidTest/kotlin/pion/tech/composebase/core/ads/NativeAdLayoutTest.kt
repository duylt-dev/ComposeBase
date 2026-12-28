package pion.tech.composebase.core.ads

import android.view.LayoutInflater
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import pion.tech.composebase.R

@RunWith(AndroidJUnit4::class)
class NativeAdLayoutTest {
    @Test
    fun loadingTextFillsTheHeightReservedForTheAd() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val root = LayoutInflater.from(context).inflate(R.layout.native_ad, FrameLayout(context), false)
        val container = root.findViewById<ViewGroup>(R.id.native_ad_container)
        container.layoutParams.height = AD_HEIGHT_PX

        root.measure(
            MeasureSpec.makeMeasureSpec(AD_WIDTH_PX, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
        )

        val loading = container.getChildAt(0) as? TextView
        assertEquals(context.getString(R.string.ads_loading), loading?.text)
        assertEquals(View.VISIBLE, loading?.visibility)
        assertEquals(AD_HEIGHT_PX, loading?.measuredHeight)
        assertEquals(AD_WIDTH_PX, loading?.measuredWidth)
    }

    private companion object {
        const val AD_WIDTH_PX = 1080
        const val AD_HEIGHT_PX = 385
    }
}
