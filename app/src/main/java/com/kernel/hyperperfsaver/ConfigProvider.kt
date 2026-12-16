package com.kernel.hyperperfsaver

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.database.ContentObserver
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Binder
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.util.Log
import com.kernel.hyperperfsaver.Constants.CONFIG_PROVIDER_AUTHORITY
import com.kernel.hyperperfsaver.Constants.JOYOSE_PKG
import com.kernel.hyperperfsaver.Constants.POWER_KEEPER_PKG
import org.json.JSONObject


class ConfigProvider : ContentProvider() {
    companion object {
        private const val URI_CODE_APP_LIST = 1
        private const val URI_CODE_JOYOSE_CONFIG = 2
        private const val URI_CODE_DC_COMPAT_CONFIG = 3
        private const val URI_CODE_JOYOSE_PROFILE = 4

        private const val COLUMN_PROFILE_RULE = "profile_rule"
        private const val COLUMN_DISABLE_CLOUD_CONTROL = "disable_cloud_control"
        private const val COLUMN_PROFILE_CONTENT = "profile_content"
        private const val COLUMN_PKG = "package_name"
        private const val COLUMN_PKG_FPS = "package_fps"
        const val COLUMN_DC_FPS_LIMIT = "dc_fps_limit"
        const val COLUMN_DC_BRIGHTNESS = "dc_brightness"
        private val ALL_URI: Uri = Uri.parse("content://${CONFIG_PROVIDER_AUTHORITY}")
        val APP_LIST_URI: Uri = Uri.parse("content://${CONFIG_PROVIDER_AUTHORITY}/app_list")
        val JOYOSE_CONFIG_URI: Uri = Uri.parse("content://${CONFIG_PROVIDER_AUTHORITY}/joyose_config")
        val JOYOSE_PROFILE_URI: Uri = Uri.parse("content://${CONFIG_PROVIDER_AUTHORITY}/joyose_profile")
        val DC_COMPAT_CONFIG_URI: Uri = Uri.parse("content://${CONFIG_PROVIDER_AUTHORITY}/dc_compat_config")
        private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(CONFIG_PROVIDER_AUTHORITY, "app_list", URI_CODE_APP_LIST)
            addURI(CONFIG_PROVIDER_AUTHORITY, "joyose_config", URI_CODE_JOYOSE_CONFIG)
            addURI(CONFIG_PROVIDER_AUTHORITY, "dc_compat_config", URI_CODE_DC_COMPAT_CONFIG)
            addURI(CONFIG_PROVIDER_AUTHORITY, "joyose_profile", URI_CODE_JOYOSE_PROFILE)
        }

        fun notifyChange(context: Context, uri: Uri = ALL_URI) {
            context.contentResolver.notifyChange(uri, null)
        }

        fun observeChange(context: Context, uri: Uri, callback: () -> Unit): ContentObserver {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    callback()
                }
            }
            context.contentResolver.registerContentObserver(uri, false, observer)
            return observer
        }

        private fun isTrustedCaller(context: Context?): Boolean {
            val uid = Binder.getCallingUid()
            if (uid == Process.myUid()) return true
            return try {
                val pm = context?.packageManager ?: return false
                pm.getPackagesForUid(uid)?.any { it == JOYOSE_PKG || it == POWER_KEEPER_PKG } == true
            } catch (t: Throwable) {
                false
            }
        }

        fun getSavedAppConfig(context: Context): Map<String, Int>? {
            val cursor = context.contentResolver.query(APP_LIST_URI, null, null, null)
            cursor?.use {
                if (!cursor.moveToFirst()) return@use
                val appFpsMap = mutableMapOf<String, Int>()
                do {
                    val pkgIndex = cursor.getColumnIndex(COLUMN_PKG).takeIf { it >= 0 } ?: continue
                    val pkgFpsIndex =
                        cursor.getColumnIndex(COLUMN_PKG_FPS).takeIf { it >= 0 } ?: continue
                    appFpsMap[cursor.getString(pkgIndex)] = cursor.getInt(pkgFpsIndex)
                } while (cursor.moveToNext())
                return appFpsMap
            }
            return null
        }

        fun getJoyoseConfig(context: Context): JoyoseConfig? {
            val cursor = context.contentResolver.query(JOYOSE_CONFIG_URI, null, null, null)
            var config: JoyoseConfig? = null
            cursor?.use {
                if (!cursor.moveToFirst()) return@use
                val ruleIndex = cursor.getColumnIndex(COLUMN_PROFILE_RULE)
                val disableIndex = cursor.getColumnIndex(COLUMN_DISABLE_CLOUD_CONTROL)
                if (ruleIndex >= 0) {
                    val name = cursor.getString(ruleIndex)
                    val rule = JoyoseProfileRule.values().find { it.value == name }
                        ?: JoyoseProfileRule.BLOCK_ALL
                    val disable = disableIndex < 0 || cursor.getInt(disableIndex) != 0
                    config = JoyoseConfig(rule, disable)
                }
            }
            return config
        }

        fun getDCCompatConfig(context: Context): Map<String, Int>? {
            val cursor = context.contentResolver.query(DC_COMPAT_CONFIG_URI, null, null, null)
            cursor?.use {
                if (!cursor.moveToFirst()) return@use
                val fpsLimitIndex = cursor.getColumnIndex(COLUMN_DC_FPS_LIMIT)
                val brightnessIndex = cursor.getColumnIndex(COLUMN_DC_BRIGHTNESS)
                if (fpsLimitIndex >= 0 && brightnessIndex >= 0) {
                    val fpsLimit = cursor.getInt(fpsLimitIndex)
                    val brightness = cursor.getInt(brightnessIndex)
                    return mapOf(
                        Pair(COLUMN_DC_FPS_LIMIT, fpsLimit),
                        Pair(COLUMN_DC_BRIGHTNESS, brightness)
                    )
                }
            }
            return null
        }

        fun updateJoyoseProfile(context: Context, profile: JSONObject?) {
            val values =  ContentValues(1).apply {
                put(COLUMN_PROFILE_CONTENT, profile?.toString())
            }
            context.contentResolver.update(JOYOSE_PROFILE_URI, values, null, null)
        }
    }

    override fun onCreate(): Boolean {
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        if (!isTrustedCaller(context)) return null
        when (uriMatcher.match(uri)) {
            URI_CODE_APP_LIST -> {
                val apps = Configuration.getPkgFpsMap()
                return MatrixCursor(arrayOf(COLUMN_PKG, COLUMN_PKG_FPS)).apply {
                    apps.forEach { newRow().add(it.key).add(it.value) }
                }
            }
            URI_CODE_JOYOSE_CONFIG -> {
                return MatrixCursor(
                    arrayOf(COLUMN_PROFILE_RULE, COLUMN_DISABLE_CLOUD_CONTROL),
                ).apply {
                    newRow()
                        .add(Configuration.joyoseProfileRule)
                        .add(if (Configuration.joyoseDisableCloudControl) 1 else 0)
                }
            }
            URI_CODE_DC_COMPAT_CONFIG -> {
                return MatrixCursor(arrayOf(COLUMN_DC_FPS_LIMIT, COLUMN_DC_BRIGHTNESS)).apply {
                    newRow()
                        .add(Configuration.dcFpsLimit)
                        .add(Configuration.dcBrightness)
                }
            }
        }
        return null
    }

    override fun getType(uri: Uri): String? {
        return null
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        return null
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        return 0
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        if (!isTrustedCaller(context)) return 0
        when (uriMatcher.match(uri)) {
            URI_CODE_JOYOSE_PROFILE -> {
                return try {
                    Configuration.updateJoyoseProfile(values?.getAsString(COLUMN_PROFILE_CONTENT))
                    1
                } catch (t: Throwable) {
                    Log.e(Constants.LOG_TAG, "update joyose profile failed", t)
                    0
                }
            }
        }
        return 0
    }
}

data class JoyoseConfig(
    val rule: JoyoseProfileRule,
    val disableCloudControl: Boolean,
)
