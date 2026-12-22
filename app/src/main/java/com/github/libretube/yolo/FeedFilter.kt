package com.github.libretube.yolo

import android.view.View
import androidx.core.view.allViews
import androidx.recyclerview.widget.RecyclerView
import com.github.libretube.api.JsonHelper
import com.github.libretube.api.obj.ContentItem
import com.github.libretube.api.obj.StreamItem
import com.github.libretube.extensions.toID
import com.github.libretube.helpers.PreferenceHelper
import com.github.libretube.ui.adapters.VideoCardsAdapter

/** Immutable snapshot of the user's filters, free of Android dependencies. */
class FilterRules(
    keywords: List<String>,
    private val channelIds: Set<String>,
    private val hideShorts: Boolean
) {
    private val keywords = keywords.map { it.trim().lowercase() }.filter { it.isNotEmpty() }

    val isEmpty get() = keywords.isEmpty() && channelIds.isEmpty() && !hideShorts

    fun allows(title: String?, channelId: String?, isShort: Boolean): Boolean {
        val lowercaseTitle = title.orEmpty().lowercase()
        if (hideShorts && (isShort || "#shorts" in lowercaseTitle)) return false
        if (channelId != null && channelId in channelIds) return false
        return keywords.none { it in lowercaseTitle }
    }
}

/** Hides unwanted videos everywhere in the app: home, trends, search, feed and related videos. */
object FeedFilter {
    fun rules() = FilterRules(
        keywords = PreferenceHelper.getString(YoloPrefs.KEYWORDS, "").split(',', '\n'),
        channelIds = blockedChannels.keys,
        hideShorts = PreferenceHelper.getBoolean(YoloPrefs.HIDE_SHORTS, false)
    )

    /** Map of channel id to channel name */
    var blockedChannels: Map<String, String>
        get() = runCatching {
            JsonHelper.json.decodeFromString<Map<String, String>>(
                PreferenceHelper.getString(YoloPrefs.BLOCKED_CHANNELS, "{}")
            )
        }.getOrDefault(emptyMap())
        private set(value) = PreferenceHelper.putString(
            YoloPrefs.BLOCKED_CHANNELS,
            JsonHelper.json.encodeToString(value)
        )

    fun block(channelId: String, name: String) {
        blockedChannels += channelId to name
    }

    fun unblock(channelIds: Collection<String>) {
        blockedChannels -= channelIds.toSet()
    }

    fun streams(items: List<StreamItem>): List<StreamItem> {
        val rules = rules()
        if (rules.isEmpty) return items
        return items.filter { rules.allows(it.title, it.uploaderUrl?.toID(), it.isShort) }
    }

    /** Remove videos that have just been hidden from the lists that are currently on screen. */
    fun refreshVisibleLists(root: View) = root.allViews
        .filterIsInstance<RecyclerView>()
        .mapNotNull { it.adapter as? VideoCardsAdapter }
        .forEach { it.submitList(streams(it.currentList.filterNotNull())) }

    fun content(items: List<ContentItem>): List<ContentItem> {
        val rules = rules()
        if (rules.isEmpty) return items
        return items.filter {
            val channel = if (it.type == StreamItem.TYPE_CHANNEL) it.url else it.uploaderUrl
            rules.allows(it.title ?: it.name, channel?.toID(), it.isShort == true)
        }
    }
}
