package com.kernel.hyperperfsaver

import android.content.Context
import android.content.SharedPreferences
import com.kernel.hyperperfsaver.ConfigProvider.Companion.APP_LIST_URI
import com.kernel.hyperperfsaver.ConfigProvider.Companion.DC_COMPAT_CONFIG_URI
import com.kernel.hyperperfsaver.ConfigProvider.Companion.JOYOSE_CONFIG_URI
import com.kernel.hyperperfsaver.ConfigProvider.Companion.JOYOSE_PROFILE_URI
import com.kernel.hyperperfsaver.Constants.PREF_KEY_DC_BRIGHTNESS
import com.kernel.hyperperfsaver.Constants.PREF_KEY_DC_FPS_LIMIT
import com.kernel.hyperperfsaver.Constants.PREF_KEY_JOYOSE_PROFILE_CONTENT
import com.kernel.hyperperfsaver.Constants.PREF_KEY_JOYOSE_PROFILE_RULE
import com.kernel.hyperperfsaver.Constants.PREF_KEY_JOYOSE_DISABLE_CLOUD_CONTROL
import com.kernel.hyperperfsaver.Constants.SETTINGS_SP_KEY
import com.kernel.hyperperfsaver.Constants.PREF_KEY_SAVED_APP_LIST
import org.json.JSONObject

object Configuration {
    private lateinit var sharedPreferences: SharedPreferences
    private val savedApps = mutableMapOf<String, Int>()
    private const val SEPARATOR = '|'
    private val supportedFPSBackend = arrayListOf<Int>()
    val supportedFPS: List<Int>
        get() = supportedFPSBackend
    var joyoseProfileRule: String = JoyoseProfileRule.BLOCK_ALL.value
        private set
    var joyoseDisableCloudControl: Boolean = false
        private set
    var dcFpsLimit = 0
        private set
    var dcBrightness = 0
        private set

    fun init() {
        val context = MainApplication.application
        supportedFPSBackend.addAll(Utils.getSupportFps(context))
        sharedPreferences =
            context.getSharedPreferences(SETTINGS_SP_KEY, Context.MODE_PRIVATE)
        joyoseProfileRule = sharedPreferences.getString(PREF_KEY_JOYOSE_PROFILE_RULE, null)
            ?.takeIf { r -> JoyoseProfileRule.values().indexOfFirst { it.value == r } >= 0 }
            ?: JoyoseProfileRule.BLOCK_ALL.value
        joyoseDisableCloudControl =
            sharedPreferences.getBoolean(PREF_KEY_JOYOSE_DISABLE_CLOUD_CONTROL, false)
        dcFpsLimit = sharedPreferences.getInt(PREF_KEY_DC_FPS_LIMIT, 0)
            .takeIf { supportedFPS.contains(it) } ?: 0
        dcBrightness = sharedPreferences.getInt(PREF_KEY_DC_BRIGHTNESS, 0)
        try {
            sharedPreferences.getStringSet(PREF_KEY_SAVED_APP_LIST, null)
        } catch (ignore: Exception) {
            null
        }?.forEach { pkg ->
            val pkgAndFps = pkg.split(SEPARATOR)
            val fps = pkgAndFps.getOrNull(1)?.toIntOrNull() ?: supportedFPS.getOrNull(0)
            fps?.let { savedApps[pkgAndFps[0]] = it }
        }
        ConfigProvider.notifyChange(context)
    }

    private fun savePkgFpsMap() {
        val saveSet = savedApps.map { "${it.key}$SEPARATOR${it.value}" }.toSet()
        sharedPreferences.edit().putStringSet(PREF_KEY_SAVED_APP_LIST, saveSet).apply()
    }

    fun fpsIndex(packageName: String): Int {
        return getPkgFps(packageName)?.let { supportedFPS.indexOf(it) }?.takeIf { it >= 0 } ?: -1
    }

    fun getPkgFps(packageName: String): Int? {
        return savedApps[packageName]
    }

    fun setPkgFps(packageName: String, fps: Int?) {
        var changed = false
        val oldFps = savedApps[packageName]
        if (fps != null && (oldFps == null || oldFps != fps)) {
            savedApps[packageName] = fps
            changed = true
        } else if (fps == null && oldFps != null) {
            savedApps.remove(packageName)
            changed = true
        }
        if (changed) {
            savePkgFpsMap()
            ConfigProvider.notifyChange(MainApplication.application, APP_LIST_URI)
        }
    }
    fun isPkgHasFps(packageName: String): Boolean {
        return savedApps.contains(packageName)
    }

    fun getPkgFpsMap(): Map<String, Int> {
        return savedApps.toMap()
    }

    fun setJoyoseProfileRule(rule: JoyoseProfileRule) {
        if (rule.value != joyoseProfileRule) {
            joyoseProfileRule = rule.value
            sharedPreferences.edit().putString(PREF_KEY_JOYOSE_PROFILE_RULE, joyoseProfileRule).apply()
            ConfigProvider.notifyChange(MainApplication.application, JOYOSE_CONFIG_URI)
        }
    }

    fun setJoyoseDisableCloudControl(enabled: Boolean) {
        if (joyoseDisableCloudControl != enabled) {
            joyoseDisableCloudControl = enabled
            sharedPreferences.edit()
                .putBoolean(PREF_KEY_JOYOSE_DISABLE_CLOUD_CONTROL, enabled)
                .apply()
            ConfigProvider.notifyChange(MainApplication.application, JOYOSE_CONFIG_URI)
        }
    }

    fun setDCFpsLimit(fps: Int?) {
        if (dcFpsLimit != fps) {
            dcFpsLimit = fps ?: 0
            sharedPreferences.edit().putInt(PREF_KEY_DC_FPS_LIMIT, dcFpsLimit).apply()
            ConfigProvider.notifyChange(MainApplication.application, DC_COMPAT_CONFIG_URI)
        }
    }

    fun setDCBrightness(brightness: Int) {
        if (dcBrightness != brightness) {
            dcBrightness = brightness
            sharedPreferences.edit().putInt(PREF_KEY_DC_BRIGHTNESS, dcBrightness).apply()
            ConfigProvider.notifyChange(MainApplication.application, DC_COMPAT_CONFIG_URI)
        }
    }

    fun updateJoyoseProfile(profile: String?) {
        if (profile.isNullOrEmpty()) return
        try {
            val profileJson = JSONObject(profile)
            val oldProfileJson = getJoyoseProfile().takeIf { it.isNotEmpty() }
                ?.let { runCatching { JSONObject(it) }.getOrNull() }
            oldProfileJson?.keys()?.forEach { key ->
                val newVer = profileJson.optJSONObject(key)?.optString("version")?.toLongOrNull() ?: 0L
                val oldVer = oldProfileJson.optJSONObject(key)?.optString("version")?.toLongOrNull() ?: 0L
                if (!profileJson.has(key) || oldVer > newVer) {
                    profileJson.putOpt(key, oldProfileJson.optJSONObject(key))
                }
            }
            sharedPreferences.edit()
                .putString(PREF_KEY_JOYOSE_PROFILE_CONTENT, profileJson.toString()).apply()
        } catch (t: Throwable) {
            return
        }
        ConfigProvider.notifyChange(MainApplication.application, JOYOSE_PROFILE_URI)
    }

    fun resetJoyoseProfile() {
        sharedPreferences.edit().putString(PREF_KEY_JOYOSE_PROFILE_CONTENT, "").apply()
        ConfigProvider.notifyChange(MainApplication.application, JOYOSE_PROFILE_URI)
    }

    fun getJoyoseProfile(): String {
        return sharedPreferences.getString(PREF_KEY_JOYOSE_PROFILE_CONTENT, null) ?: ""
    }

}
