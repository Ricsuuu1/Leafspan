package com.leafspan.app.data

import android.content.Context

object ConsentPrefs {
    private const val PREFS = "leafspan_consent"
    private const val KEY_ONLINE_CONSENT = "online_consent"

    fun hasConsented(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ONLINE_CONSENT, false)
    }

    fun setConsented(context: Context, consented: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ONLINE_CONSENT, consented).apply()
    }
}
