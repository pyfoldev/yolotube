package com.github.libretube.yolo

import com.github.libretube.helpers.PreferenceHelper

/** Watch statistics that never leave the device. */
object YoloStats {
    val savedMs get() = PreferenceHelper.getLong(YoloPrefs.STATS_SAVED_MS, 0)
    val watchedMs get() = PreferenceHelper.getLong(YoloPrefs.STATS_WATCHED_MS, 0)

    fun addSaved(ms: Long) = add(YoloPrefs.STATS_SAVED_MS, ms)
    fun addWatched(ms: Long) = add(YoloPrefs.STATS_WATCHED_MS, ms)

    private fun add(key: String, ms: Long) {
        if (ms <= 0 || YoloPrefs.incognito) return
        PreferenceHelper.putLong(key, PreferenceHelper.getLong(key, 0) + ms)
    }

    fun clear() {
        PreferenceHelper.remove(YoloPrefs.STATS_SAVED_MS)
        PreferenceHelper.remove(YoloPrefs.STATS_WATCHED_MS)
    }
}
