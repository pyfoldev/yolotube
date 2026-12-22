package com.github.libretube.yolo

import com.github.libretube.api.JsonHelper
import com.github.libretube.extensions.toID
import com.github.libretube.helpers.PreferenceHelper

/** Remembers the playback speed separately for each channel. */
object ChannelSpeed {
    val isEnabled get() = PreferenceHelper.getBoolean(YoloPrefs.CHANNEL_SPEED_ENABLED, true)

    private var speeds: Map<String, Float>
        get() = runCatching {
            JsonHelper.json.decodeFromString<Map<String, Float>>(
                PreferenceHelper.getString(YoloPrefs.CHANNEL_SPEEDS, "{}")
            )
        }.getOrDefault(emptyMap())
        set(value) = PreferenceHelper.putString(
            YoloPrefs.CHANNEL_SPEEDS,
            JsonHelper.json.encodeToString(value)
        )

    fun get(channelUrl: String?): Float? = channelUrl?.takeIf { isEnabled }?.let { speeds[it.toID()] }

    /** @return whether the speed was stored, i.e. whether it must not become the global default */
    fun set(channelUrl: String?, speed: Float): Boolean {
        if (!isEnabled || channelUrl.isNullOrEmpty()) return false
        // the list of channels says a lot about what has been watched
        if (!YoloPrefs.incognito) speeds += channelUrl.toID() to speed
        return true
    }

    fun clear() = PreferenceHelper.remove(YoloPrefs.CHANNEL_SPEEDS)
}
