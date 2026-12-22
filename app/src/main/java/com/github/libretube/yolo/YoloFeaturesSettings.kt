package com.github.libretube.yolo

import android.os.Bundle
import android.widget.Toast
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import com.github.libretube.R
import com.github.libretube.ui.base.BasePreferenceFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class YoloFeaturesSettings : BasePreferenceFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.yolo_features_settings, rootKey)

        findPreference<EditTextPreference>(YoloPrefs.KEYWORDS)?.summaryProvider =
            Preference.SummaryProvider<EditTextPreference> {
                it.text?.ifBlank { null } ?: getString(R.string.yolo_keywords_empty)
            }

        updateBlockedChannelsSummary()
        findPreference<Preference>(YoloPrefs.BLOCKED_CHANNELS)?.setOnPreferenceClickListener {
            showBlockedChannels()
            true
        }

        findPreference<Preference>("yolo_channel_speeds_reset")?.setOnPreferenceClickListener {
            ChannelSpeed.clear()
            Toast.makeText(requireContext(), R.string.yolo_done, Toast.LENGTH_SHORT).show()
            true
        }
    }

    private fun updateBlockedChannelsSummary() {
        findPreference<Preference>(YoloPrefs.BLOCKED_CHANNELS)?.summary =
            FeedFilter.blockedChannels.values.joinToString()
                .ifEmpty { getString(R.string.yolo_blocked_channels_none) }
    }

    private fun showBlockedChannels() {
        val channels = FeedFilter.blockedChannels.toList()
        if (channels.isEmpty()) return

        val selected = BooleanArray(channels.size)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.yolo_blocked_channels)
            .setMultiChoiceItems(
                channels.map { (id, name) -> name.ifEmpty { id } }.toTypedArray(),
                selected
            ) { _, index, isChecked -> selected[index] = isChecked }
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.yolo_blocked_channels_unhide) { _, _ ->
                FeedFilter.unblock(channels.filterIndexed { i, _ -> selected[i] }.map { it.first })
                updateBlockedChannelsSummary()
            }
            .show()
    }
}
