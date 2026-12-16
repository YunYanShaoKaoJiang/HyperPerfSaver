package com.kernel.hyperperfsaver.ui

import android.content.Context
import android.content.SharedPreferences
import com.kernel.hyperperfsaver.Constants

/** Local UI-only preferences (sort order and list visibility toggles). */
object UiPreferences {
    private const val PREFS_NAME = "ui_preferences"
    private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    private const val KEY_SHOW_CUSTOMIZED_ONLY = "show_customized_only"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSortOrder(context: Context): Int =
        prefs(context).getInt(Constants.PREF_KEY_SORT_ORDER, Constants.SORT_ORDER_LABEL)

    fun setSortOrder(context: Context, order: Int) {
        prefs(context).edit().putInt(Constants.PREF_KEY_SORT_ORDER, order).apply()
    }

    fun getShowSavedFirst(context: Context): Boolean =
        prefs(context).getBoolean(Constants.PREF_KEY_SHOW_PERF_SAVED_FIRST, true)

    fun setShowSavedFirst(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(Constants.PREF_KEY_SHOW_PERF_SAVED_FIRST, enabled).apply()
    }

    fun getShowSystem(context: Context): Boolean =
        prefs(context).getBoolean(Constants.PREF_KEY_SHOW_SYSTEM, false)

    fun setShowSystem(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(Constants.PREF_KEY_SHOW_SYSTEM, enabled).apply()
    }

    fun getShowCustomizedOnly(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_CUSTOMIZED_ONLY, false)

    fun setShowCustomizedOnly(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_CUSTOMIZED_ONLY, enabled).apply()
    }

    fun isOnboardingCompleted(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ONBOARDING_COMPLETED, false)

    fun setOnboardingCompleted(context: Context, completed: Boolean) {
        prefs(context).edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    }
}
