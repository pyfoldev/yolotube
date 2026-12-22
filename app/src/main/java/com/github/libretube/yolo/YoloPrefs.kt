package com.github.libretube.yolo

import com.github.libretube.helpers.PreferenceHelper

/** Preference keys and typed accessors for everything the fork adds on top of LibreTube. */
object YoloPrefs {
    const val SEED_COLOR = "yolo_seed_color"
    const val CORNERS = "yolo_corners"
    const val DENSITY = "yolo_density"
    const val CARDS = "yolo_cards"
    const val FLOATING_NAV = "yolo_floating_nav"
    const val NAV_LABELS = "yolo_nav_labels"

    const val INCOGNITO = "yolo_incognito"
    const val APP_LOCK = "yolo_app_lock"
    const val SCREEN_GUARD = "yolo_screen_guard"
    const val CLEAN_LINKS = "yolo_clean_links"
    const val WIPE = "yolo_wipe"

    const val PROXY_MODE = "yolo_proxy_mode"
    const val PROXY_HOST = "yolo_proxy_host"
    const val PROXY_PORT = "yolo_proxy_port"
    const val DOH = "yolo_doh"

    const val HIDE_SHORTS = "yolo_hide_shorts"
    const val KEYWORDS = "yolo_keywords"
    const val BLOCKED_CHANNELS = "yolo_blocked_channels"
    const val CHANNEL_SPEED_ENABLED = "yolo_channel_speed_enabled"
    const val CHANNEL_SPEEDS = "yolo_channel_speeds"

    const val STATS_SAVED_MS = "yolo_stats_saved_ms"
    const val STATS_WATCHED_MS = "yolo_stats_watched_ms"

    const val DEFAULT_SEED = 0xFF7C5CFF.toInt()

    val seedColor get() = PreferenceHelper.getInt(SEED_COLOR, DEFAULT_SEED) or 0xFF000000.toInt()
    val corners get() = PreferenceHelper.getString(CORNERS, "round")
    val density get() = PreferenceHelper.getString(DENSITY, "compact")
    val cards get() = PreferenceHelper.getBoolean(CARDS, true)
    val floatingNav get() = PreferenceHelper.getBoolean(FLOATING_NAV, true)
    val navLabels get() = PreferenceHelper.getBoolean(NAV_LABELS, true)

    var incognito
        get() = PreferenceHelper.getBoolean(INCOGNITO, false)
        set(value) = PreferenceHelper.putBoolean(INCOGNITO, value)
    val appLock get() = PreferenceHelper.getBoolean(APP_LOCK, false)
    val screenGuard get() = PreferenceHelper.getBoolean(SCREEN_GUARD, false)
    val cleanLinks get() = PreferenceHelper.getBoolean(CLEAN_LINKS, true)

    /** Whether the window contents must be hidden from screenshots and the recent apps screen. */
    val secureWindow get() = screenGuard || incognito || appLock
}
