package com.github.libretube.yolo

import android.os.SystemClock
import android.util.LruCache
import com.github.libretube.api.MediaServiceRepository
import com.github.libretube.api.NewPipeMediaServiceRepository
import com.github.libretube.api.TrendingCategory
import com.github.libretube.api.obj.SearchResult
import com.github.libretube.api.obj.StreamItem
import com.github.libretube.api.obj.Streams

/**
 * Adds [FeedFilter] and a short-lived in-memory cache for video details to a repository, so that
 * reopening a video or switching between audio and video starts without another round trip.
 */
class YoloMediaRepository(
    private val delegate: MediaServiceRepository
) : MediaServiceRepository by delegate {
    private class CachedStreams(val streams: Streams, val createdAt: Long)

    private val cache = LruCache<String, CachedStreams>(CACHE_SIZE)

    /** Must be called if the stream urls turned out to be unplayable. */
    fun invalidate(videoId: String) {
        cache.remove(videoId)
    }

    fun clear() = cache.evictAll()

    override suspend fun getStreams(videoId: String): Streams {
        val cached = cache.get(videoId)
            ?.takeIf { SystemClock.elapsedRealtime() - it.createdAt < CACHE_TTL_MS }?.streams
        val streams = cached ?: delegate.getStreams(videoId).also {
            // the available formats of livestreams change constantly
            if (!it.isLive) cache.put(videoId, CachedStreams(it, SystemClock.elapsedRealtime()))
        }

        // always hand out copies, callers modify the title and the thumbnail
        return streams.copy(relatedStreams = FeedFilter.streams(streams.relatedStreams))
    }

    override suspend fun getTrending(region: String, category: TrendingCategory): List<StreamItem> =
        FeedFilter.streams(delegate.getTrending(region, category))

    override suspend fun getSearchResults(searchQuery: String, filter: String): SearchResult =
        delegate.getSearchResults(searchQuery, filter).filtered()

    override suspend fun getSearchResultsNextPage(
        searchQuery: String,
        filter: String,
        nextPage: String
    ): SearchResult = delegate.getSearchResultsNextPage(searchQuery, filter, nextPage).filtered()

    private fun SearchResult.filtered() = copy(items = FeedFilter.content(items))

    companion object {
        /** Shared, so that the proof of origin generator doesn't start from scratch every time */
        val instance by lazy { YoloMediaRepository(NewPipeMediaServiceRepository()) }

        private const val CACHE_SIZE = 16
        private const val CACHE_TTL_MS = 10 * 60 * 1000L
    }
}
