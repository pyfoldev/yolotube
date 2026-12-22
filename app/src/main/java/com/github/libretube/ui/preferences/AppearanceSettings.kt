package com.github.libretube.ui.preferences

import android.os.Bundle
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.github.libretube.R
import com.github.libretube.constants.PreferenceKeys
import com.github.libretube.helpers.PreferenceHelper
import com.github.libretube.ui.adapters.IconsSheetAdapter
import com.github.libretube.ui.base.BasePreferenceFragment
import com.github.libretube.ui.dialogs.NavBarOptionsDialog
import com.github.libretube.ui.dialogs.RequireRestartDialog
import com.github.libretube.ui.sheets.IconsBottomSheet
import com.github.libretube.ui.views.ColorPreference
import com.github.libretube.yolo.YoloPrefs
import com.github.libretube.yolo.YoloTheme
import com.google.android.material.color.DynamicColors

class AppearanceSettings : BasePreferenceFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.appearance_settings, rootKey)

        val themeToggle = findPreference<ListPreference>(PreferenceKeys.THEME_MODE)
        themeToggle?.setOnPreferenceChangeListener { _, _ ->
            RequireRestartDialog().show(childFragmentManager, RequireRestartDialog::class.java.name)
            true
        }

        val pureTheme = findPreference<SwitchPreferenceCompat>(PreferenceKeys.PURE_THEME)
        applyInstantly(pureTheme!!)

        val accentColor = findPreference<ListPreference>(PreferenceKeys.ACCENT_COLOR)
        updateAccentColorValues(accentColor!!)
        applyInstantly(accentColor)

        val seedColor = findPreference<ColorPreference>(YoloPrefs.SEED_COLOR)
        seedColor?.isVisible = DynamicColors.isDynamicColorAvailable()
        seedColor?.setOnPreferenceChangeListener { _, _ ->
            accentColor.value = YoloTheme.ACCENT_CUSTOM
            recreateSoon()
            true
        }

        listOf(
            YoloPrefs.CORNERS, YoloPrefs.DENSITY, YoloPrefs.CARDS,
            YoloPrefs.FLOATING_NAV, YoloPrefs.NAV_LABELS
        ).forEach { applyInstantly(findPreference(it)!!) }

        val changeIcon = findPreference<Preference>(PreferenceKeys.APP_ICON)
        val iconPref = PreferenceHelper.getString(
            PreferenceKeys.APP_ICON,
            IconsSheetAdapter.Companion.AppIcon.Default.activityAlias
        )
        IconsSheetAdapter.availableIcons.firstOrNull { it.activityAlias == iconPref }?.let {
            changeIcon?.summary = getString(it.nameResource)
        }
        changeIcon?.setOnPreferenceClickListener {
            IconsBottomSheet().show(childFragmentManager)
            true
        }

        val navBarOptions = findPreference<Preference>(PreferenceKeys.NAVBAR_ITEMS)
        navBarOptions?.setOnPreferenceClickListener {
            NavBarOptionsDialog().show(childFragmentManager, null)
            true
        }
    }

    private fun applyInstantly(preference: Preference) {
        preference.setOnPreferenceChangeListener { _, _ ->
            recreateSoon()
            true
        }
    }

    /** Recreate the activity as soon as the new value has been stored. */
    private fun recreateSoon() {
        view?.post { activity?.recreate() }
    }

    /**
     * Remove material you from accent color option if not available
     */
    private fun updateAccentColorValues(pref: ListPreference) {
        if (!DynamicColors.isDynamicColorAvailable()) {
            val unsupported = listOf("my", YoloTheme.ACCENT_CUSTOM)
            val (entries, values) = pref.entries.zip(pref.entryValues)
                .filter { (_, value) -> value !in unsupported }
                .unzip()
            pref.entries = entries.toTypedArray()
            pref.entryValues = values.toTypedArray()
        }
    }
}
