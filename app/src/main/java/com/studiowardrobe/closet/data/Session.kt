package com.studiowardrobe.closet.data

import android.content.Context

class Session(context: Context) {

    private val preferences = context.getSharedPreferences(
        "wearly_session",
        Context.MODE_PRIVATE
    )

    val userId: Long
        get() = preferences.getLong("user_id", -1L)


    fun login(id: Long) {
        preferences.edit()
            .putLong("user_id", id)
            .apply()
    }


    fun logout() {
        preferences.edit()
            .remove("user_id")
            .apply()
    }
}