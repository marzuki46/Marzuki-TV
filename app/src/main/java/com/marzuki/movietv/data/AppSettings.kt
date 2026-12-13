package com.marzuki.movietv.data

import android.content.Context

class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    var subtitleLanguage: String
        get() = prefs.getString(KEY_SUBTITLE, LANG_ID) ?: LANG_ID
        set(value) = prefs.edit().putString(KEY_SUBTITLE, value).apply()

    companion object {
        const val LANG_ID = "id"
        const val LANG_EN = "en"
        const val LANG_OFF = "off"
        private const val KEY_SUBTITLE = "subtitle_language"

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
