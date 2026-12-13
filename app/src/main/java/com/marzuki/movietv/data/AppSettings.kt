package com.marzuki.movietv.data

import android.content.Context

class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    var subtitleLanguage: String
        get() = prefs.getString(KEY_SUBTITLE, LANG_ID) ?: LANG_ID
        set(value) = prefs.edit().putString(KEY_SUBTITLE, value).apply()

    /** Hanya tampilkan konten terbaru (2020 s.d. tahun berjalan). Default aktif. */
    var onlyRecent: Boolean
        get() = prefs.getBoolean(KEY_ONLY_RECENT, true)
        set(value) = prefs.edit().putBoolean(KEY_ONLY_RECENT, value).apply()

    /** Perbarui katalog otomatis tiap 5 menit. Default aktif. */
    var autoRefresh: Boolean
        get() = prefs.getBoolean(KEY_AUTO_REFRESH, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_REFRESH, value).apply()

    companion object {
        const val LANG_ID = "id"
        const val LANG_EN = "en"
        const val LANG_OFF = "off"
        const val RECENT_FROM = 2020

        /**
         * Batas atas selalu tahun berjalan (2026 saat ini). Dengan begitu aplikasi
         * tidak pernah menampilkan tahun lampau sebagai "terbaru" (anti-halusinasi).
         */
        val RECENT_TO: Int get() = CognitiveEngine.currentYear()
        private const val KEY_SUBTITLE = "subtitle_language"
        private const val KEY_ONLY_RECENT = "only_recent"
        private const val KEY_AUTO_REFRESH = "auto_refresh"

        fun isRecent(year: String?): Boolean {
            val value = year?.toIntOrNull() ?: return false
            return value in RECENT_FROM..RECENT_TO
        }

        fun label(language: String): String = when (language) {
            LANG_OFF -> "Mati"
            LANG_EN -> "Inggris"
            else -> "Indonesia"
        }

        fun next(language: String): String = when (language) {
            LANG_ID -> LANG_EN
            LANG_EN -> LANG_OFF
            else -> LANG_ID
        }
    }
}
