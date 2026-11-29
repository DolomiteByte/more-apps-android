package com.dolomitebyte.moreapps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MoreAppsCatalogTest {
    @Test fun eachHostSeesOtherPublishedApps() {
        val published = DolomiteApp.entries.filter { it.publishedOnPlay }
        for (host in DolomiteApp.entries) {
            val visible = moreAppsFor(host.packageName)
            assertFalse(visible.contains(host))
            assertEquals(published.filter { it != host }, visible)
        }
    }

    @Test fun tookActionIsNotCatalogued() {
        assertFalse(DolomiteApp.entries.any { it.packageName == "com.dolomitebyte.tookaction" })
    }

    @Test fun debugBuildDoesNotPromoteItself() {
        assertFalse(moreAppsFor("com.dolomitebyte.pubdash.debug").contains(DolomiteApp.PUBDASH))
    }
}
