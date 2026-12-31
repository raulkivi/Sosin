package io.github.raulkivi.sosin.history

import android.content.SharedPreferences
import androidx.core.content.edit

/** Keeps one text under [key] in the app's private preferences file. */
class SharedPreferencesTextStorage(
    private val preferences: SharedPreferences,
    private val key: String,
) : TextStorage {
    override fun read(): String? = preferences.getString(key, null)

    override fun write(text: String) = preferences.edit { putString(key, text) }
}
