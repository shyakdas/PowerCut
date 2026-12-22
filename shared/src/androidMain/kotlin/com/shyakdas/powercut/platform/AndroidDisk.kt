package com.shyakdas.powercut.platform

import android.content.Context
import com.shyakdas.powercut.core.KeyValue

class AndroidDisk(context: Context) : KeyValue {
    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)
    override fun read(key: String): String? = prefs.getString(key, null)
    override fun write(key: String, value: String) = prefs.edit().putString(key, value).apply()
}
