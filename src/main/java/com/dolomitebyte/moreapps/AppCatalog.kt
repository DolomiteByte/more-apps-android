package com.dolomitebyte.moreapps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class CatalogApp(
    val id: String,
    val packageName: String,
    val name: String,
    val summaryDe: String,
    val summaryEn: String,
    val iconUrl: String,
    val iconSha256: String,
    val playUrl: String?,
    val status: String,
    val order: Int,
    val includedInPro: Boolean,
) {
    fun summary(locale: Locale = Locale.getDefault()): String =
        if (locale.language.startsWith("de")) summaryDe else summaryEn

    val publishedOnPlay: Boolean get() = !playUrl.isNullOrBlank()
}

data class AppCatalogSnapshot(
    val schemaVersion: Int,
    val updatedAt: String,
    val apps: List<CatalogApp>,
)

object AppCatalog {
    const val CATALOG_URL = "https://dolomitebyte.com/apps/catalog.json"
    private const val FALLBACK_ASSET = "app_catalog/catalog_fallback.json"

    fun parse(json: String): AppCatalogSnapshot {
        val root = JSONObject(json)
        require(root.getInt("schemaVersion") == 1) { "unsupported catalog schema" }
        val appsJson = root.getJSONArray("apps")
        val apps = buildList {
            for (index in 0 until appsJson.length()) {
                val item = appsJson.getJSONObject(index)
                val summary = item.getJSONObject("summary")
                add(
                    CatalogApp(
                        id = item.getString("id"),
                        packageName = item.getString("packageName"),
                        name = item.getString("name"),
                        summaryDe = summary.getString("de"),
                        summaryEn = summary.getString("en"),
                        iconUrl = item.getString("iconUrl"),
                        iconSha256 = item.getString("iconSha256"),
                        playUrl = item.optString("playUrl").takeIf { it.isNotBlank() },
                        status = item.getString("status"),
                        order = item.getInt("order"),
                        includedInPro = item.optBoolean("includedInPro"),
                    ),
                )
            }
        }
        require(apps.isNotEmpty()) { "catalog has no apps" }
        return AppCatalogSnapshot(root.getInt("schemaVersion"), root.getString("updatedAt"), apps.sortedBy { it.order })
    }

    fun visibleApps(snapshot: AppCatalogSnapshot, hostPackageName: String): List<CatalogApp> =
        snapshot.apps.filter { app ->
            app.status != "hidden" &&
                hostPackageName != app.packageName &&
                !hostPackageName.startsWith("${app.packageName}.")
        }

    fun snapshot(context: Context): AppCatalogSnapshot {
        val fallback = parse(fallbackJson(context))
        val cached = cacheFile(context)
        if (!cached.isFile) return fallback
        val parsed = runCatching { parse(cached.readText()) }.getOrNull() ?: return fallback
        // A cache written before the bundled fallback must not hide the current icons.
        return if (parsed.updatedAt >= fallback.updatedAt) parsed else fallback
    }

    fun refresh(context: Context): AppCatalogSnapshot {
        val current = snapshot(context)
        return runCatching {
            val connection = (URL(CATALOG_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                etagFile(context).takeIf { it.isFile }?.readText()?.takeIf { it.isNotBlank() }?.let {
                    setRequestProperty("If-None-Match", it)
                }
            }
            try {
                when (val code = connection.responseCode) {
                    HttpURLConnection.HTTP_NOT_MODIFIED -> {
                        current.apps.forEach { app -> runCatching { ensureIcon(context, app) } }
                        current
                    }
                    in 200..299 -> {
                        val body = connection.inputStream.bufferedReader().use { it.readText() }
                        val parsed = parse(body)
                        cacheFile(context).writeText(body)
                        connection.getHeaderField("ETag")?.let { etagFile(context).writeText(it) }
                        parsed.apps.forEach { app -> runCatching { ensureIcon(context, app) } }
                        parsed
                    }
                    else -> current
                }
            } finally {
                connection.disconnect()
            }
        }.getOrDefault(current)
    }

    fun iconBitmap(context: Context, app: CatalogApp): Bitmap? {
        val cached = iconFile(context, app)
        if (cached.isFile && sha256(cached.readBytes()) == app.iconSha256) {
            BitmapFactory.decodeFile(cached.absolutePath)?.let { return it }
        }
        val asset = "app_catalog/icons/${app.id}-${app.iconSha256.take(12)}.png"
        return runCatching {
            context.assets.open(asset).use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }

    internal fun ensureIcon(context: Context, app: CatalogApp) {
        val target = iconFile(context, app)
        if (target.isFile && sha256(target.readBytes()) == app.iconSha256) return
        val connection = (URL(app.iconUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
        }
        try {
            if (connection.responseCode !in 200..299) return
            val bytes = connection.inputStream.use { it.readBytes() }
            if (sha256(bytes) != app.iconSha256) return
            target.parentFile?.mkdirs()
            target.writeBytes(bytes)
        } finally {
            connection.disconnect()
        }
    }

    internal fun cachedCatalogFile(context: Context): File = cacheFile(context)

    internal fun cachedIconFile(context: Context, app: CatalogApp): File = iconFile(context, app)

    private fun fallbackJson(context: Context): String =
        context.assets.open(FALLBACK_ASSET).bufferedReader().use { it.readText() }

    private fun cacheDir(context: Context): File = File(context.cacheDir, "app_catalog").apply { mkdirs() }
    private fun cacheFile(context: Context): File = File(cacheDir(context), "catalog.json")
    private fun etagFile(context: Context): File = File(cacheDir(context), "catalog.etag")
    private fun iconFile(context: Context, app: CatalogApp): File =
        File(cacheDir(context), "icons/${app.id}-${app.iconSha256.take(12)}.png")

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
