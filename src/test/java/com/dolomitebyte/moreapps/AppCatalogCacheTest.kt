package com.dolomitebyte.moreapps

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
class AppCatalogCacheTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun bundledFallbackContainsCurrentFilecoIcon() {
        val fallback = context.assets.open("app_catalog/catalog_fallback.json").bufferedReader().use { it.readText() }
        val fileco = AppCatalog.parse(fallback).apps.first { it.id == "fileco" }
        assertEquals("c98c18327fa4e4b7971cce92b11527b2440105db1cd2dd449c9225ac19283afa", fileco.iconSha256)
        assertEquals("https://dolomitebyte.com/apps/icons/fileco-c98c18327fa4.png", fileco.iconUrl)
        val icon = context.assets.open("app_catalog/icons/fileco-c98c18327fa4.png").use { it.readBytes() }
        assertEquals(fileco.iconSha256, sha256(icon))
    }

    @Test
    fun staleCacheLosesToBundledFallback() {
        AppCatalog.cachedCatalogFile(context).writeText(staleCatalog())
        val snapshot = AppCatalog.snapshot(context)
        val fileco = snapshot.apps.first { it.id == "fileco" }
        assertEquals("c98c18327fa4e4b7971cce92b11527b2440105db1cd2dd449c9225ac19283afa", fileco.iconSha256)
    }

    @Test
    fun newerCachedCatalogWinsOverFallback() {
        AppCatalog.cachedCatalogFile(context).writeText(newerCatalog())
        val snapshot = AppCatalog.snapshot(context)
        assertEquals("2099-01-01T00:00:00Z", snapshot.updatedAt)
        assertEquals("ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff", snapshot.apps.first { it.id == "fileco" }.iconSha256)
    }

    @Test
    fun iconCacheWithWrongHashIsIgnored() {
        val fallback = AppCatalog.parse(
            context.assets.open("app_catalog/catalog_fallback.json").bufferedReader().use { it.readText() },
        )
        val fileco = fallback.apps.first { it.id == "fileco" }
        val cached = AppCatalog.cachedIconFile(context, fileco)
        cached.parentFile?.mkdirs()
        cached.writeBytes(byteArrayOf(1, 2, 3, 4))
        val bitmap = AppCatalog.iconBitmap(context, fileco)
        assertNotNull(bitmap)
        assertTrue(bitmap!!.width > 0)
        val asset = context.assets.open("app_catalog/icons/fileco-c98c18327fa4.png").use { it.readBytes() }
        assertEquals(fileco.iconSha256, sha256(asset))
    }

    @Test
    fun moreAppsAndAccountShareTheSameCacheFile() {
        val shared = File(context.cacheDir, "app_catalog/catalog.json")
        assertEquals(shared.absolutePath, AppCatalog.cachedCatalogFile(context).absolutePath)
    }

    private fun staleCatalog(): String = catalogJson("2020-01-01T00:00:00Z", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa")

    private fun newerCatalog(): String = catalogJson("2099-01-01T00:00:00Z", "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff")

    private fun catalogJson(updatedAt: String, filecoHash: String): String = """
        {
          "schemaVersion": 1,
          "updatedAt": "$updatedAt",
          "apps": [
            {
              "id": "fileco",
              "packageName": "com.dolomitebyte.fileco",
              "name": "Fileco",
              "summary": { "de": "DE", "en": "EN" },
              "iconUrl": "https://dolomitebyte.com/apps/icons/fileco-${filecoHash.take(12)}.png",
              "iconSha256": "$filecoHash",
              "playUrl": "https://play.google.com/store/apps/details?id=com.dolomitebyte.fileco",
              "status": "live",
              "order": 1,
              "includedInPro": true
            }
          ]
        }
    """.trimIndent()

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
