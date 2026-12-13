package com.dolomitebyte.moreapps

import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class GooglePlayLinksTest {
    @Test fun eachHostAppBuildsSingleEncodedReferrer() {
        val hosts = listOf(
            HostCase("com.dolomitebyte.therabuddy", "therabuddy", "com.dolomitebyte.pubdash"),
            HostCase("com.dolomitebyte.everscan", "everscan", "com.dolomitebyte.fileco"),
            HostCase("com.dolomitebyte.fileco", "fileco", "com.dolomitebyte.everscan"),
            HostCase("com.dolomitebyte.pubdash", "pubdash", "com.dolomitebyte.therabuddy"),
        )
        for (host in hosts) {
            val url = googlePlayListingUrl(
                targetPackageName = host.targetPackage,
                hostPackageName = host.packageName,
            )
            val rawReferrer =
                "utm_source=more-apps-${host.slug}&utm_medium=crosspromo&utm_campaign=appmkt-2026q4"
            val encodedReferrer =
                "utm_source%3Dmore-apps-${host.slug}%26utm_medium%3Dcrosspromo%26utm_campaign%3Dappmkt-2026q4"
            assertEquals(
                "https://play.google.com/store/apps/details?id=${host.targetPackage}&referrer=$encodedReferrer",
                url,
            )
            val referrer = url.substringAfter("referrer=")
            assertEquals(encodedReferrer, referrer)
            assertEquals(rawReferrer, decode(referrer))
            assertFalse(referrer.contains("%25"))
            assertEquals(2, url.count { it == '=' })
            assertEquals(1, url.count { it == '&' })
        }
    }

    @Test fun utmSourceOverridesDerivedHostSlug() {
        val url = googlePlayListingUrl(
            targetPackageName = "com.dolomitebyte.pubdash",
            hostPackageName = "com.dolomitebyte.fileco",
            utmSource = "everscan",
            utmMedium = "email",
            utmCampaign = "launch-week",
        )
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.dolomitebyte.pubdash" +
                "&referrer=utm_source%3Dmore-apps-everscan%26utm_medium%3Demail%26utm_campaign%3Dlaunch-week",
            url,
        )
    }

    @Test fun blankUtmOverridesKeepCrossPromoDefaults() {
        val url = googlePlayListingUrl(
            targetPackageName = "com.dolomitebyte.fileco",
            hostPackageName = "com.dolomitebyte.therabuddy",
            utmSource = "  ",
            utmMedium = "",
            utmCampaign = " ",
        )
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.dolomitebyte.fileco" +
                "&referrer=utm_source%3Dmore-apps-therabuddy%26utm_medium%3Dcrosspromo%26utm_campaign%3Dappmkt-2026q4",
            url,
        )
    }

    @Test fun buildSuffixKeepsKnownHostSlug() {
        val url = googlePlayListingUrl(
            targetPackageName = "com.dolomitebyte.fileco",
            hostPackageName = "com.dolomitebyte.pubdash.debug",
        )
        assertEquals(
            "utm_source=more-apps-pubdash&utm_medium=crosspromo&utm_campaign=appmkt-2026q4",
            decode(url.substringAfter("referrer=")),
        )
    }

    @Test fun unknownPackageFallsBackToSanitizedSuffix() {
        val url = googlePlayListingUrl(
            targetPackageName = "com.dolomitebyte.everscan",
            hostPackageName = "com.example.My_Cool_App",
        )
        assertEquals(
            "utm_source=more-apps-my-cool-app&utm_medium=crosspromo&utm_campaign=appmkt-2026q4",
            decode(url.substringAfter("referrer=")),
        )
        val nearMatch = googlePlayListingUrl(
            targetPackageName = "com.dolomitebyte.everscan",
            hostPackageName = "com.dolomitebyte.therabuddyextra",
        )
        assertEquals(
            "utm_source=more-apps-therabuddyextra&utm_medium=crosspromo&utm_campaign=appmkt-2026q4",
            decode(nearMatch.substringAfter("referrer=")),
        )
    }

    @Test fun reservedCharactersInsideUtmValuesAreEncodedOnce() {
        val rawReferrer = "utm_source=more-apps-a-b-c&utm_medium=cross=promo&utm_campaign=100%"
        val url = googlePlayListingUrl(
            targetPackageName = "com.dolomitebyte.fileco",
            hostPackageName = "com.dolomitebyte.therabuddy",
            utmSource = "a b&c",
            utmMedium = "cross=promo",
            utmCampaign = "100%",
        )
        val referrer = url.substringAfter("referrer=")
        assertEquals(rawReferrer, decode(referrer))
        assertFalse(referrer.contains("%253D"))
        assertFalse(referrer.contains("%2526"))
        assertFalse(referrer.contains("%2525"))
        assertEquals(1, url.count { it == '&' })
    }

    private fun decode(value: String): String = URLDecoder.decode(value, StandardCharsets.UTF_8)

    private data class HostCase(
        val packageName: String,
        val slug: String,
        val targetPackage: String,
    )
}
