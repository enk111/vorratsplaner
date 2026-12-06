package com.example.enkkaufsliste.data

import android.content.Context

class Settings(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("einkaufsliste", Context.MODE_PRIVATE)

    /** Verbundene Liste aus Version 1.1, wird beim ersten Start einmal übernommen. */
    var legacyListId: String?
        get() = prefs.getString("listId", null)
        set(value) {
            prefs.edit().putString("listId", value).apply()
        }

    var legacyImported: Boolean
        get() = prefs.getBoolean("legacyImported", false)
        set(value) {
            prefs.edit().putBoolean("legacyImported", value).apply()
        }

    /** Die Liste, die gerade angezeigt wird. */
    var currentListId: String?
        get() = prefs.getString("currentListId", null)
        set(value) {
            prefs.edit().putString("currentListId", value).apply()
        }

    /** Die Liste, die zuletzt mit Alexa verbunden wurde. */
    var alexaListId: String?
        get() = prefs.getString("alexaListId", null)
        set(value) {
            prefs.edit().putString("alexaListId", value).apply()
        }
}