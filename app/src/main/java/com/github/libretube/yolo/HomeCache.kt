package com.github.libretube.yolo

import android.content.Context
import com.github.libretube.api.JsonHelper
import com.github.libretube.api.obj.StreamItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/** Keeps the last trends on disk, so that the home tab has content right after the app started. */
object HomeCache {
    @Serializable
    private data class Entry(val region: String, val category: String, val streams: List<StreamItem>)

    private fun file(context: Context) = context.cacheDir.resolve("home.json")

    suspend fun load(context: Context, region: String, category: String): List<StreamItem>? =
        withContext(Dispatchers.IO) {
            runCatching {
                JsonHelper.json.decodeFromString<Entry>(file(context).readText())
            }.getOrNull()
                ?.takeIf { it.region == region && it.category == category }
                // the filters could have changed since the trends were saved
                ?.let { FeedFilter.streams(it.streams) }
                ?.takeIf { it.isNotEmpty() }
        }

    suspend fun save(context: Context, region: String, category: String, streams: List<StreamItem>) {
        withContext(Dispatchers.IO) {
            runCatching {
                val entry = Entry(region, category, streams.take(MAX_ITEMS))
                file(context).writeText(JsonHelper.json.encodeToString(entry))
            }
        }
    }

    fun clear(context: Context) {
        file(context).delete()
    }

    private const val MAX_ITEMS = 20
}
