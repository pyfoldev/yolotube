package com.github.libretube.yolo

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Removes tracking parameters and redirect wrappers from links. */
object LinkCleaner {
    private val trackingParams = setOf(
        "fbclid", "gclid", "dclid", "gbraid", "wbraid", "msclkid", "yclid", "ysclid", "igshid",
        "igsh", "mc_cid", "mc_eid", "ref_src", "ref_url", "twclid", "ttclid", "_openstat", "vero_id"
    )
    private val youtubeParams = setOf("si", "pp", "feature", "ab_channel", "attr_tag", "embeds_referring_euri")
    private const val MAX_REDIRECTS = 3

    private fun HttpUrl.isHost(domain: String) = host == domain || host.endsWith(".$domain")
    private val HttpUrl.isYouTube
        get() = isHost("youtube.com") || isHost("youtu.be") || isHost("youtube-nocookie.com")

    private fun HttpUrl.redirectTarget(): HttpUrl? = when {
        isHost("youtube.com") && encodedPath == "/redirect" -> queryParameter("q")
        isHost("google.com") && encodedPath == "/url" -> queryParameter("q") ?: queryParameter("url")
        else -> null
    }?.toHttpUrlOrNull()

    fun clean(link: String): String {
        val original = link.trim().toHttpUrlOrNull() ?: return link

        var url: HttpUrl = original
        repeat(MAX_REDIRECTS) { url = url.redirectTarget() ?: url }

        val unwanted = url.queryParameterNames.filter {
            val name = it.lowercase()
            name.startsWith("utm_") || name in trackingParams || (url.isYouTube && name in youtubeParams)
        }
        // don't touch links that are already clean, normalizing them could change their meaning
        if (unwanted.isEmpty()) return if (url == original) link else url.toString()

        return url.newBuilder()
            .apply { unwanted.forEach(::removeAllQueryParameters) }
            .build()
            .toString()
    }

    fun cleanIfEnabled(link: String) = if (YoloPrefs.cleanLinks) clean(link) else link
}
