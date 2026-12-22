package com.github.libretube.yolo

import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.github.libretube.R
import com.github.libretube.ui.base.BaseActivity
import com.github.libretube.ui.base.BasePreferenceFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class YoloPrivacySettings : BasePreferenceFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.yolo_privacy_settings, rootKey)

        listOf(YoloPrefs.INCOGNITO, YoloPrefs.SCREEN_GUARD).forEach {
            findPreference<SwitchPreferenceCompat>(it)?.setOnPreferenceChangeListener { _, _ ->
                updateSecureFlagSoon()
                true
            }
        }

        findPreference<SwitchPreferenceCompat>(YoloPrefs.APP_LOCK)
            ?.setOnPreferenceChangeListener { _, isEnabled ->
                if (isEnabled == true && !AppLock.isAvailable(requireContext())) {
                    toast(getString(R.string.yolo_app_lock_unavailable))
                    return@setOnPreferenceChangeListener false
                }
                // don't lock the settings right after the lock has been turned on
                AppLock.unlock()
                updateSecureFlagSoon()
                true
            }

        findPreference<ListPreference>(YoloPrefs.PROXY_MODE)
            ?.setOnPreferenceChangeListener { _, mode ->
                updateNetworkPreferences(mode as String)
                Net.onSettingsChanged()
                true
            }
        updateNetworkPreferences(findPreference<ListPreference>(YoloPrefs.PROXY_MODE)!!.value)

        findPreference<EditTextPreference>(YoloPrefs.PROXY_HOST)
            ?.setOnPreferenceChangeListener { _, host ->
                validate((host as String).isNotBlank())
            }
        findPreference<EditTextPreference>(YoloPrefs.PROXY_PORT)
            ?.setOnPreferenceChangeListener { _, port ->
                validate((port as String).trim().toIntOrNull() in 1..65535)
            }
        findPreference<ListPreference>(YoloPrefs.DOH)?.setOnPreferenceChangeListener { _, _ ->
            Net.onSettingsChanged()
            true
        }

        findPreference<Preference>(YoloPrefs.WIPE)?.setOnPreferenceClickListener {
            showWipeDialog()
            true
        }
    }

    private fun validate(isValid: Boolean): Boolean {
        if (isValid) Net.onSettingsChanged() else toast(getString(R.string.invalid_input))
        return isValid
    }

    private fun updateNetworkPreferences(mode: String) {
        val isManual = mode == "socks" || mode == "http"
        findPreference<Preference>(YoloPrefs.PROXY_HOST)?.isVisible = isManual
        findPreference<Preference>(YoloPrefs.PROXY_PORT)?.isVisible = isManual

        // the names are resolved by the proxy
        findPreference<ListPreference>(YoloPrefs.DOH)?.apply {
            isEnabled = mode == "off"
            summaryProvider = if (mode == "off") {
                ListPreference.SimpleSummaryProvider.getInstance()
            } else {
                Preference.SummaryProvider<ListPreference> { getString(R.string.yolo_doh_unused) }
            }
        }
    }

    private fun showWipeDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.yolo_wipe)
            .setMessage(R.string.yolo_wipe_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.yolo_wipe) { _, _ ->
                val context = requireContext().applicationContext
                lifecycleScope.launch {
                    val error = Traces.wipe(context)
                    toast(
                        if (error == null) context.getString(R.string.yolo_wipe_done)
                        else context.getString(R.string.yolo_wipe_failed, error)
                    )
                }
            }
            .show()
    }

    private fun updateSecureFlagSoon() {
        view?.post { (activity as? BaseActivity)?.updateSecureFlag() }
    }

    private fun toast(message: String) {
        Toast.makeText(context ?: return, message, Toast.LENGTH_LONG).show()
    }
}
