package com.sabtain.neonshapemerge.services

import android.content.Context
import android.content.SharedPreferences

class StorageService(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("neon_shape_merge_prefs", Context.MODE_PRIVATE)

