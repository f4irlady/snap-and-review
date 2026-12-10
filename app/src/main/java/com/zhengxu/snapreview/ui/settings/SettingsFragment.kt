package com.zhengxu.snapreview.ui.settings

import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import com.zhengxu.snapreview.R
import com.zhengxu.snapreview.SnapReviewApp
import com.zhengxu.snapreview.data.prefs.SettingsRepository

class SettingsFragment : PreferenceFragmentCompat() {

    private val container by lazy { (requireActivity().application as SnapReviewApp).container }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences, rootKey)
        val settings = container.settings

        findPreference<EditTextPreference>("base_url")?.apply {
            text = settings.baseUrl
            summary = settings.baseUrl
            setOnPreferenceChangeListener { pref, newValue ->
                settings.baseUrl = newValue.toString()
                (pref as EditTextPreference).summary = settings.baseUrl
                true
            }
        }

        findPreference<EditTextPreference>("model")?.apply {
            text = settings.model
            summary = settings.model
            setOnPreferenceChangeListener { pref, newValue ->
                settings.model = newValue.toString()
                (pref as EditTextPreference).summary = settings.model
                true
            }
        }

        findPreference<SwitchPreferenceCompat>("notifications_enabled")?.apply {
            isChecked = settings.notificationsEnabled
            setOnPreferenceChangeListener { _, newValue ->
                settings.notificationsEnabled = newValue as Boolean
                true
            }
        }

        findPreference<Preference>("api_key")?.apply {
            summary = keySummary()
            setOnPreferenceClickListener {
                showKeyDialog()
                true
            }
        }
    }

    private fun keySummary(): String {
        val key = container.secretStore.getApiKey()
        return if (key.isBlank()) {
            getString(R.string.settings_api_key_summary)
        } else {
            getString(R.string.settings_api_key_set, key.takeLast(4))
        }
    }

    private fun showKeyDialog() {
        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            setText(container.secretStore.getApiKey())
            setSingleLine()
            setPadding(48, 32, 48, 16)
        }
        val wrapper = FrameLayout(requireContext()).apply { addView(input) }

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.settings_api_key)
            .setView(wrapper)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.confirm) { _, _ ->
                container.secretStore.setApiKey(input.text?.toString().orEmpty())
                findPreference<Preference>("api_key")?.summary = keySummary()
            }
            .show()
    }
}
