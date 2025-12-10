package uz.ibrohim.atrofimda.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

object Preferences {
    private lateinit var preferences: SharedPreferences

    fun init(context: Context) {
        preferences = context.getSharedPreferences("nonkabob_caches", Context.MODE_PRIVATE)
    }

    fun setPreference(preferences: SharedPreferences) {
        Preferences.preferences = preferences
    }

    var screen: String
        get() = preferences.getString(Preferences::screen.name, "")!!
        set(value) {
            preferences.edit { putString(Preferences::screen.name, value) }
        }

    var token: String
        get() = preferences.getString(Preferences::token.name, "")!!
        set(value) {
            preferences.edit { putString(Preferences::token.name, value) }
        }
}