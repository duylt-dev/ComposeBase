package pion.tech.composebase.data.repository

import com.pion.libads.model.AdUnitDisplayConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pion.tech.composebase.domain.model.SplashAdFormat

class SplashAdFormatMappingTest {
    private fun config(type: String, isOn: Boolean = true) =
        AdUnitDisplayConfig(configName = "splash", isOn = isOn, type = type)

    @Test
    fun `the config picks the format`() {
        assertEquals(SplashAdFormat.APP_OPEN, config("open_app").toSplashAdFormat())
        assertEquals(SplashAdFormat.INTERSTITIAL, config("interstitial").toSplashAdFormat())
    }

    @Test
    fun `no ad when the config is missing, off or of another type`() {
        assertNull(null.toSplashAdFormat())
        assertNull(config("open_app", isOn = false).toSplashAdFormat())
        listOf("", "native", "OPEN-APP").forEach { assertNull(config(it).toSplashAdFormat()) }
    }
}
