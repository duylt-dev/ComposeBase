package pion.tech.composebase.core.ads

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import pion.tech.composebase.domain.model.AdPlacements
import java.io.File

/** Without `buffer` the library requests no interstitial, and only a debug log line tells. */
class AdmobIdAssetTest {

    @Test
    fun `each preloaded interstitial keeps one ad ready`() {
        val asset = Json.parseToJsonElement(File("src/main/assets/admob_id.txt").readText())
        val adsBySpace =
            asset.jsonObject.getValue("listAds").jsonArray.associate {
                it.jsonObject.getValue("spaceName").jsonPrimitive.content to it.jsonObject
            }

        listOf(AdPlacements.PRELOADED_INTERSTITIAL_SPACE_1, AdPlacements.PRELOADED_INTERSTITIAL_SPACE_2).forEach {
            assertEquals(1, adsBySpace.getValue(it)["buffer"]?.jsonPrimitive?.int)
        }
    }
}
