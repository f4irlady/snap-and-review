package com.zhengxu.snapreview.data.prefs

import android.content.Context
import android.content.SharedPreferences

/** Non-sensitive settings, plain SharedPreferences (EE5415 L06). */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("snapreview_settings", Context.MODE_PRIVATE)

    var baseUrl: String
        get() = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
        set(value) = prefs.edit().putString(KEY_BASE_URL, normalize(value)).apply()

    var model: String
        get() = prefs.getString(KEY_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(value) = prefs.edit().putString(KEY_MODEL, value.trim().ifBlank { DEFAULT_MODEL }).apply()

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFY, value).apply()

    var showArchived: Boolean
        get() = prefs.getBoolean(KEY_SHOW_ARCHIVED, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_ARCHIVED, value).apply()

    private fun normalize(url: String): String {
        var value = url.trim().ifBlank { DEFAULT_BASE_URL }
        if (!value.startsWith("http")) value = "https://$value"
        if (!value.endsWith("/")) value = "$value/"
        return value
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.deepseek.com/v1/"
        const val DEFAULT_MODEL = "deepseek-chat"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_MODEL = "model"
        private const val KEY_NOTIFY = "notifications_enabled"
        private const val KEY_SHOW_ARCHIVED = "show_archived"
    }
}
