package com.leafspan.app.data

import android.content.Context

/** Remembers whether scans use Online AI or the offline model. */
object ScanMode {
    private const val FILE = "scan_mode"
    private const val KEY = "online"

    /** True = online, false = offline, null = not chosen yet. */
    fun get(context: Context): Boolean? {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (prefs.contains(KEY)) return prefs.getBoolean(KEY, false)
        // Keep the choice of anyone who already tapped "Use Online AI".
        return if (ConsentPrefs.hasConsented(context)) true else null
    }

    fun set(context: Context, online: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY, online).apply()
    }
}