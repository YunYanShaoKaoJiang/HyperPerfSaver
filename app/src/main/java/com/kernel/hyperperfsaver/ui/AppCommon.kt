package com.kernel.hyperperfsaver.ui

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kernel.hyperperfsaver.Constants
import com.kernel.hyperperfsaver.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.concurrent.TimeUnit

data class AppEntry(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
) {
    /** Pre-computed once per load so search and sorting don't allocate on every query change. */
    val searchLabel: String = label.lowercase()
    val searchPackageName: String = packageName.lowercase()
}

private const val MAX_SU_COMMAND_OUTPUT = 2000

data class SuCommandResult(
    val exitCode: Int,
    val output: String,
    val error: String? = null,
)

suspend fun loadAppList(context: Context): List<AppEntry>? = withContext(Dispatchers.IO) {
    val packageManager = context.packageManager
    val packages = try {
        packageManager.getInstalledPackages(0)
    } catch (t: Throwable) {
        return@withContext null
    }
    packages.mapNotNull { packageInfo ->
        val appInfo = packageInfo.applicationInfo ?: return@mapNotNull null
        val label = try {
            appInfo.loadLabel(packageManager).toString()
        } catch (t: Throwable) {
            null
        } ?: appInfo.packageName
        AppEntry(
            packageName = appInfo.packageName,
            label = label,
            isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            firstInstallTime = packageInfo.firstInstallTime,
            lastUpdateTime = packageInfo.lastUpdateTime,
        )
    }
}

fun filterAndSortApps(
    apps: List<AppEntry>,
    query: String,
    sortOrder: Int,
    showSavedFirst: Boolean,
    showSystem: Boolean,
    savedFps: Map<String, Int>,
): List<AppEntry> {
    val normalizedQuery = query.trim().lowercase()
    val searched = if (normalizedQuery.isEmpty()) {
        apps
    } else {
        apps.filter { app ->
            app.searchLabel.contains(normalizedQuery) ||
                app.searchPackageName.contains(normalizedQuery)
        }
    }
    val visible = if (showSystem) {
        searched
    } else {
        searched.filter { app -> !app.isSystem || savedFps.containsKey(app.packageName) }
    }
    val comparator: Comparator<AppEntry> = when (sortOrder) {
        Constants.SORT_ORDER_PACKAGE_NAME -> compareBy { it.searchPackageName }
        Constants.SORT_ORDER_INSTALL_TIME -> compareByDescending { it.firstInstallTime }
        Constants.SORT_ORDER_UPDATE_TIME -> compareByDescending { it.lastUpdateTime }
        else -> compareBy { it.searchLabel }
    }
    val sorted = visible.sortedWith(comparator)
    return if (showSavedFirst) {
        sorted.sortedByDescending { savedFps.containsKey(it.packageName) }
    } else {
        sorted
    }
}

suspend fun runSuCommand(command: String): SuCommandResult = withContext(Dispatchers.IO) {
    coroutineScope {
        try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val outputDeferred = async {
                process.inputStream.bufferedReader().use { it.readText() }.trim()
            }
            val finished = process.waitFor(15, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                outputDeferred.cancel()
                SuCommandResult(exitCode = -1, output = "", error = "Command timed out")
            } else {
                val output = try {
                    outputDeferred.await()
                } catch (t: Throwable) {
                    ""
                }
                SuCommandResult(
                    exitCode = process.exitValue(),
                    output = output.take(MAX_SU_COMMAND_OUTPUT),
                )
            }
        } catch (t: Throwable) {
            SuCommandResult(exitCode = -1, output = "", error = t.message ?: t.javaClass.simpleName)
        }
    }
}

private val appIconCache = LruCache<String, ImageBitmap>(96)

@Composable
fun AppIcon(
    packageName: String,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    version: Long = 0L,
) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(32)
    val cacheKey = "$packageName@$sizePx@$version"
    var bitmap by remember(cacheKey) { mutableStateOf(appIconCache.get(cacheKey)) }
    LaunchedEffect(cacheKey) {
        if (bitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                loadAppIconBitmap(context, packageName, sizePx)
            }
            appIconCache.put(cacheKey, loaded)
            bitmap = loaded
        }
    }
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        val current = bitmap
        if (current != null) {
            Image(
                bitmap = current,
                contentDescription = stringResource(R.string.icon_content_desc, label),
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh),
            )
        }
    }
}

private fun loadAppIconBitmap(context: Context, packageName: String, sizePx: Int): ImageBitmap {
    val drawable = runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    if (drawable != null) {
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
    }
    return bitmap.asImageBitmap()
}
