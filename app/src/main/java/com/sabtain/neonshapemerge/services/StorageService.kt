package com.sabtain.neonshapemerge.services

import android.content.Context
import android.content.SharedPreferences

class StorageService(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("neon_shape_merge_prefs", Context.MODE_PRIVATE)

    fun getString(key: String): String? = prefs.getString(key, null)

    fun getInt(key: String, fallback: Int = 0): Int = prefs.getInt(key, fallback)

    fun getBool(key: String, fallback: Boolean = false): Boolean = prefs.getBoolean(key, fallback)

    fun setString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun setInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }

    fun setBool(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}
