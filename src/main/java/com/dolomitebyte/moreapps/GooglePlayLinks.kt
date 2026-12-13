package com.dolomitebyte.moreapps

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlin.jvm.JvmOverloads

internal const val DEFAULT_UTM_MEDIUM = "crosspromo"
internal const val DEFAULT_UTM_CAMPAIGN = "appmkt-2026q4"

private val KNOWN_HOST_SLUGS = listOf(
    "com.dolomitebyte.therabuddy" to "therabuddy",
    "com.dolomitebyte.everscan" to "everscan",
    "com.dolomitebyte.fileco" to "fileco",
    "com.dolomitebyte.pubdash" to "pubdash",
).sortedByDescending { (packageName, _) -> packageName.length }

/**
 * Opens a listing only after an explicit tap. Never requests an install.
 *
 * The HTTPS link includes a Play install referrer, URL-encoded once:
 * `utm_source=more-apps-<host>&utm_medium=crosspromo&utm_campaign=appmkt-2026q4`.
 * `<host>` is [utmSource] when that value is set, otherwise the slug of
 * [Context.getPackageName]. The Play Store app is tried first, then any other
 * handler for the same URL. Added parameters default so existing
 * `openGooglePlayListing(context, app)` calls stay source and binary compatible.
 *
 * @param utmSource host slug such as `therabuddy`. Null or blank derives it from the running app.
 * @param utmMedium defaults to `crosspromo`.
 * @param utmCampaign defaults to `appmkt-2026q4`.
 */
@JvmOverloads
fun openGooglePlayListing(
    context: Context,
    app: DolomiteApp,
    utmSource: String? = null,
    utmMedium: String = DEFAULT_UTM_MEDIUM,
    utmCampaign: String = DEFAULT_UTM_CAMPAIGN,
): Boolean {
    if (!app.publishedOnPlay) return false
    val httpsUri = Uri.parse(
        googlePlayListingUrl(
            targetPackageName = app.packageName,
            hostPackageName = context.packageName,
            utmSource = utmSource,
            utmMedium = utmMedium,
            utmCampaign = utmCampaign,
        ),
    )
    val storeIntent = Intent(Intent.ACTION_VIEW, httpsUri)
        .setPackage("com.android.vending")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(storeIntent) }.isSuccess) return true
    val browserIntent = Intent(Intent.ACTION_VIEW, httpsUri)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching { context.startActivity(browserIntent) }.isSuccess
}

/**
 * HTTPS Google Play listing for [targetPackageName] with a single-encoded cross-promo referrer.
 *
 * `referrer` is percent-encoded once, so `=` becomes `%3D` and `&` becomes `%26`.
 * Play decodes that value back into `utm_source`, `utm_medium`, and `utm_campaign`.
 */
@JvmOverloads
fun googlePlayListingUrl(
    targetPackageName: String,
    hostPackageName: String,
    utmSource: String? = null,
    utmMedium: String = DEFAULT_UTM_MEDIUM,
    utmCampaign: String = DEFAULT_UTM_CAMPAIGN,
): String {
    val referrer = "utm_source=more-apps-${resolveHostApp(hostPackageName, utmSource)}" +
        "&utm_medium=${utmOrDefault(utmMedium, DEFAULT_UTM_MEDIUM)}" +
        "&utm_campaign=${utmOrDefault(utmCampaign, DEFAULT_UTM_CAMPAIGN)}"
    return "https://play.google.com/store/apps/details?id=$targetPackageName&referrer=${encodeReferrer(referrer)}"
}

/**
 * Short host token for a cross-promo `utm_source`.
 *
 * Known DolomiteByte ids map to `therabuddy`, `everscan`, `fileco`, or `pubdash`.
 * A build suffix on those ids, such as `.debug`, keeps the same slug. Any other
 * package uses its sanitized suffix.
 */
internal fun hostAppSlug(packageName: String): String {
    val normalized = packageName.trim().lowercase()
    for ((id, slug) in KNOWN_HOST_SLUGS) {
        if (normalized == id || normalized.startsWith("$id.")) return slug
    }
    return sanitizeSlug(normalized.substringAfterLast('.'))
}

internal fun resolveHostApp(hostPackageName: String, utmSource: String?): String {
    val explicit = utmSource?.trim()?.takeIf { it.isNotEmpty() }
    return if (explicit != null) sanitizeSlug(explicit) else hostAppSlug(hostPackageName)
}

/** Letters and digits, with other characters collapsed to single hyphens. */
internal fun sanitizeSlug(raw: String): String {
    val slug = StringBuilder(raw.length)
    var hyphenPending = false
    for (ch in raw.trim().lowercase()) {
        if (ch in 'a'..'z' || ch in '0'..'9') {
            if (hyphenPending && slug.isNotEmpty()) slug.append('-')
            hyphenPending = false
            slug.append(ch)
        } else {
            hyphenPending = true
        }
    }
    return slug.toString().ifEmpty { "app" }
}

private fun utmOrDefault(value: String, default: String): String = value.trim().ifEmpty { default }

/**
 * Percent-encode [value] once using RFC 3986 unreserved characters.
 * The input is the raw referrer, not an already encoded string.
 */
internal fun encodeReferrer(value: String): String {
    val bytes = value.toByteArray(Charsets.UTF_8)
    return buildString(bytes.size * 3) {
        for (byte in bytes) {
            val b = byte.toInt() and 0xFF
            val ch = b.toChar()
            if (ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' ||
                ch == '-' || ch == '_' || ch == '.' || ch == '~'
            ) {
                append(ch)
            } else {
                append('%')
                append(HEX[b ushr 4])
                append(HEX[b and 0x0F])
            }
        }
    }
}

private const val HEX = "0123456789ABCDEF"
