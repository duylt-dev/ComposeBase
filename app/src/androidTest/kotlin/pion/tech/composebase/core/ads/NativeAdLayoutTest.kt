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
import com.pion.libads.R as LibAdsR

@RunWith(AndroidJUnit4::class)
class NativeAdLayoutTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val root: ViewGroup =
        LayoutInflater.from(context).inflate(R.layout.native_ad, FrameLayout(context), false) as ViewGroup
    private val container: ViewGroup = root.findViewById(R.id.native_ad_container)

    /** The library's own height for the collapsed ad. It grows with the width of the device. */
    private val collapsedAdHeight = context.resources.run {
        getDimensionPixelSize(getIdentifier("_140dp", "dimen", context.packageName))
    }

    private fun measureRoot() = root.measure(
        MeasureSpec.makeMeasureSpec(AD_WIDTH_PX, MeasureSpec.EXACTLY),
        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
    )

    @Test
    fun loadingTextFillsTheHeightReservedForTheAd() {
        container.layoutParams.height = AD_HEIGHT_PX
        measureRoot()

        val loading = container.getChildAt(0) as? TextView
        assertEquals(context.getString(R.string.ads_loading), loading?.text)
        assertEquals(View.VISIBLE, loading?.visibility)
        assertEquals(AD_HEIGHT_PX, loading?.measuredHeight)
        assertEquals(AD_WIDTH_PX, loading?.measuredWidth)
    }

    @Test
    fun loadingViewIsAsHighAsTheCollapsedAd() {
        container.reserveTemplateHeight(LibAdsR.layout.layout_medium_icon_left_cta_right_collapsible)
        measureRoot()

        assertEquals(collapsedAdHeight, container.measuredHeight)
        assertEquals(collapsedAdHeight, container.getChildAt(0).measuredHeight)
    }

    @Test
    fun expandedAdIsNotClippedToTheReservedHeight() {
        container.reserveTemplateHeight(LibAdsR.layout.layout_medium_icon_left_cta_right_collapsible)
        root.addView(View(context), ViewGroup.LayoutParams(AD_WIDTH_PX, EXPANDED_AD_HEIGHT_PX))
        measureRoot()

        assertEquals(EXPANDED_AD_HEIGHT_PX, root.measuredHeight)
    }

    @Test
    fun withoutATemplateTheContainerStaysAsItIs() {
        container.reserveTemplateHeight(null)

        assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, container.layoutParams.height)
    }

    @Test
    fun fullScreenAdFillsThePage() {
        container.reserveTemplateHeight(LibAdsR.layout.layout_nativefull_media_icon_cta)
        root.measure(
            MeasureSpec.makeMeasureSpec(AD_WIDTH_PX, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(PAGE_HEIGHT_PX, MeasureSpec.EXACTLY),
        )

        assertEquals(PAGE_HEIGHT_PX, container.measuredHeight)
    }

    private companion object {
        const val AD_WIDTH_PX = 1080
        const val AD_HEIGHT_PX = 385
        const val EXPANDED_AD_HEIGHT_PX = 2000
        const val PAGE_HEIGHT_PX = 1900
    }
}
