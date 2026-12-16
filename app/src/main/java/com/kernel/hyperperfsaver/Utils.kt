package com.kernel.hyperperfsaver

import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.provider.Settings
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

object Utils {
    fun getSupportFps(context: Context): List<Int> {
        return (context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager).getDisplay(0)
            .supportedModes?.mapTo(mutableSetOf()) { it.refreshRate.roundToInt() }
            ?.sorted()?.reversed().orEmpty().ifEmpty { listOf(60) }
    }

    fun getMaxFPS(context: Context): Int {
        return getSupportFps(context).firstOrNull() ?: 60
    }

    fun getSystemBrightness(context: Context): Int {
        return Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 0)
    }

    fun isDCIncompatible(): Boolean {
        return try {
            Class.forName("miui.util.FeatureParser").getDeclaredMethod(
                "getBoolean", String::class.java, Boolean::class.java
            ).apply { isAccessible = true }
                .invoke(null, "dc_backlight_fps_incompatible", false) as Boolean
        } catch (e: Throwable) {
            false
        }
    }

    fun isPackageEnabled(context: Context, pkg: String): Boolean {
        val appInfo = try {
            context.packageManager.getApplicationInfo(pkg, 0)
        } catch (ignore: Throwable) {
            null
        }
        return appInfo?.enabled == true
    }

    fun isServiceAvailable(context: Context, pkg: String, className: String): Boolean {
        return try {
            context.packageManager.resolveService(Intent().setClassName(pkg, className), 0) != null
        } catch (ignore: Throwable) {
            false
        }
    }

    /**
     * Best-effort check for a working root shell (`su -c id` returning uid 0). Absolute paths
     * are tried first because app processes do not always inherit a usable PATH.
     */
    fun isRootAvailable(): Boolean {
        val candidates = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/system/sbin/su",
            "/sbin/su",
            "su",
        )
        for (candidate in candidates) {
            try {
                val process = ProcessBuilder(candidate, "-c", "id").redirectErrorStream(true).start()
                // Give the root manager enough time to show its grant prompt to the user.
                if (!process.waitFor(20, TimeUnit.SECONDS)) {
                    process.destroy()
                    continue
                }
                val output = process.inputStream.bufferedReader().use { it.readText() }
                if (process.exitValue() == 0 && output.contains("uid=0")) return true
            } catch (ignore: Throwable) {
                // Candidate missing or blocked (e.g. root access not granted yet).
            }
        }
        return false
    }
}
