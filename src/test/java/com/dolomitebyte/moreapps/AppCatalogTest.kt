package com.dolomitebyte.moreapps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppCatalogTest {
    private val json = """
        {
          "schemaVersion": 1,
          "updatedAt": "2027-01-01T00:20:00Z",
          "apps": [
            {
              "id": "pubdash",
              "packageName": "com.dolomitebyte.pubdash",
              "name": "Pubdash",
              "summary": { "de": "DE", "en": "EN" },
              "iconUrl": "https://dolomitebyte.com/apps/icons/pubdash-aaaaaaaaaaaa.png",
              "iconSha256": "aaaaaaaaaaaa",
              "playUrl": "https://play.google.com/store/apps/details?id=com.dolomitebyte.pubdash",
              "status": "live",
              "order": 1,
              "includedInPro": true
            },
            {
              "id": "tookaction",
              "packageName": "com.dolomitebyte.tookaction",
              "name": "TookAction",
              "summary": { "de": "DE", "en": "EN" },
              "iconUrl": "https://dolomitebyte.com/apps/icons/tookaction-bbbbbbbbbbbb.png",
              "iconSha256": "bbbbbbbbbbbb",
              "status": "alpha",
              "order": 2,
              "includedInPro": false
            },
            {
              "id": "hidden",
              "packageName": "com.dolomitebyte.hidden",
              "name": "Hidden",
              "summary": { "de": "DE", "en": "EN" },
              "iconUrl": "https://dolomitebyte.com/apps/icons/hidden-cccccccccccc.png",
              "iconSha256": "cccccccccccc",
              "status": "hidden",
              "order": 3,
              "includedInPro": false
            }
          ]
        }
    """.trimIndent()

    @Test
    fun parserKeepsAlphaAndDropsNothingUntilVisibilityFilter() {
        val snapshot = AppCatalog.parse(json)
        assertEquals(3, snapshot.apps.size)
        assertEquals("tookaction", snapshot.apps[1].id)
        assertFalse(snapshot.apps[1].publishedOnPlay)
    }

    @Test
    fun visibleAppsHideHostAndHiddenStatus() {
        val snapshot = AppCatalog.parse(json)
        val visible = AppCatalog.visibleApps(snapshot, "com.dolomitebyte.pubdash")
        assertEquals(listOf("tookaction"), visible.map { it.id })
        assertTrue(visible.none { it.status == "hidden" })
    }
}
