package com.knoux.ai.ui.v2

import android.content.Context

/**
 * Local, on-device UI preferences.
 *
 * Everything here stays inside the app's private sandbox; nothing is uploaded
 * and no analytics, attribution or crash SDK reads it. These flags persist the
 * choices the Settings screen offers, so a toggle is a real, remembered
 * preference rather than a label that silently resets on the next launch.
 *
 * A preference being stored does not by itself claim a system-level effect. The
 * Settings screen says which rows are still preference-only.
 */
class KnouxSettingsStore(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun bool(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)

    fun setBool(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    companion object {
        const val PREFS = "knoux_settings_v1"
        const val NOTIFICATIONS = "notifications"
        const val WEEKLY_REPORT = "weekly_report"
        const val HAPTICS = "haptics"
        const val LOCAL_ANALYTICS = "local_analytics"
        const val APP_LOCK = "app_lock"
    }
}
