package com.kernel.hyperperfsaver.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kernel.hyperperfsaver.Configuration
import com.kernel.hyperperfsaver.Constants
import com.kernel.hyperperfsaver.R
import com.kernel.hyperperfsaver.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassPopupVisuals
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val SEARCH_DEBOUNCE_MS = 120L
internal const val GET_INSTALLED_APPS_PERMISSION = "com.android.permission.GET_INSTALLED_APPS"
private const val MIUI_PERMISSION_CONTROLLER = "com.lbe.security.miui"

internal fun supportsMiuiAppListPermission(context: Context): Boolean = try {
    context.packageManager.getPermissionInfo(GET_INSTALLED_APPS_PERMISSION, 0)
        .packageName == MIUI_PERMISSION_CONTROLLER
} catch (_: PackageManager.NameNotFoundException) {
    false
}

internal fun hasAppListPermission(context: Context): Boolean =
    context.checkSelfPermission(GET_INSTALLED_APPS_PERMISSION) == PackageManager.PERMISSION_GRANTED

internal fun appSettingsIntent(context: Context): Intent = Intent(
    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    Uri.fromParts("package", context.packageName, null),
)

@Composable
fun AppsPage(shellPadding: PaddingValues, isSelected: Boolean = true) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val backdrop = rememberBlurBackdrop()
    val glassPopupVisuals = rememberClearGlassPopupVisuals()
    val wideContent = LocalHyperWideContent.current
    val miuiAppListPermission = remember { supportsMiuiAppListPermission(context) }
    var appListPermissionGranted by remember { mutableStateOf(hasAppListPermission(context)) }

    var query by rememberSaveable { mutableStateOf("") }
    var sortOrder by remember { mutableIntStateOf(UiPreferences.getSortOrder(context)) }
    var showSavedFirst by remember { mutableStateOf(UiPreferences.getShowSavedFirst(context)) }
    var showSystem by remember { mutableStateOf(UiPreferences.getShowSystem(context)) }
    var showCustomizedOnly by remember { mutableStateOf(UiPreferences.getShowCustomizedOnly(context)) }
    var showOptions by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    var allApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }
    var powerKeeperWarningShown by remember { mutableStateOf(false) }
    var filteredApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    val appRows = remember(filteredApps) { filteredApps.chunked(2) }
    val reloadMutex = remember { Mutex() }

    val supportedFps = remember { Utils.getSupportFps(context) }
    val dcCompatible = remember { Utils.isDCIncompatible() }
    val savedFps = remember(revision) { Configuration.getPkgFpsMap().toMap() }
    val defaultFps = remember(revision) { Configuration.getPkgFps(Constants.FAKE_PKG_DEFAULT_FPS) }
    val customAppCount = remember(savedFps) {
        savedFps.keys.count {
            it != Constants.FAKE_PKG_DEFAULT_FPS && it != Constants.FAKE_PKG_DC_COMPAT
        }
    }
    val dcFpsLimit = remember(revision) { Configuration.dcFpsLimit }
    val dcBrightness = remember(revision) { Configuration.dcBrightness }

    val hzItems = remember(supportedFps, context) {
        supportedFps.map { context.getString(R.string.fps_value_hz, it) }
    }
    val appFpsItems = remember(hzItems, context) {
        listOf(context.getString(R.string.fps_default)) + hzItems
    }
    val globalFpsItems = remember(hzItems, context) {
        listOf(context.getString(R.string.fps_system)) + hzItems
    }
    val dcFpsOptions = remember(supportedFps) { supportedFps.filter { it >= 60 } }
    val dcFpsItems = remember(dcFpsOptions, context) {
        listOf(context.getString(R.string.fps_no_limit)) +
            dcFpsOptions.map { context.getString(R.string.fps_value_hz, it) }
    }
    val sortItems = remember(context) {
        listOf(
            context.getString(R.string.sort_label),
            context.getString(R.string.sort_package_name),
            context.getString(R.string.sort_install_time),
            context.getString(R.string.sort_update_time),
        )
    }

    val globalIndex = defaultFps
        ?.let { fps -> supportedFps.indexOf(fps) }
        ?.takeIf { it >= 0 }
        ?.plus(1)
        ?: 0
    val dcIndex = if (dcFpsLimit == 0) {
        0
    } else {
        dcFpsOptions.indexOf(dcFpsLimit).takeIf { it >= 0 }?.plus(1) ?: 0
    }

    suspend fun reloadApps() {
        reloadMutex.withLock {
            loading = true
            try {
                val loaded = loadAppList(context)
                loadFailed = loaded == null
                allApps = loaded ?: emptyList()
            } finally {
                loading = false
            }
        }
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        val granted = hasAppListPermission(context)
        appListPermissionGranted = granted
        if (granted) scope.launch { reloadApps() }
    }
    LaunchedEffect(Unit) {
        reloadApps()
    }

    LaunchedEffect(isSelected) {
        if (isSelected && !powerKeeperWarningShown &&
            !Utils.isPackageEnabled(context, Constants.POWER_KEEPER_PKG)
        ) {
            powerKeeperWarningShown = true
            snackbarHostState.showSnackbar(
                context.getString(R.string.warning_powerkeeper_disabled),
            )
        }
    }

    LaunchedEffect(revision, supportedFps) {
        val map = Configuration.getPkgFpsMap()
        var changed = false
        map.forEach { (key, fps) ->
            if (!supportedFps.contains(fps)) {
                Configuration.setPkgFps(key, null)
                changed = true
            }
        }
        if (changed) revision++
    }

    LaunchedEffect(allApps, query, sortOrder, showSavedFirst, showSystem, showCustomizedOnly, savedFps) {
        if (allApps.isEmpty()) {
            filteredApps = emptyList()
            return@LaunchedEffect
        }
        if (query.isNotEmpty()) delay(SEARCH_DEBOUNCE_MS)
        val sorted = withContext(Dispatchers.Default) {
            filterAndSortApps(
                apps = allApps,
                query = query,
                sortOrder = sortOrder,
                showSavedFirst = showSavedFirst,
                showSystem = showSystem,
                savedFps = savedFps,
            )
        }
        filteredApps = if (showCustomizedOnly) {
            sorted.filter { savedFps.containsKey(it.packageName) }
        } else {
            sorted
        }
    }

    HyperPage(
        title = stringResource(R.string.tab_refresh_rate),
        shellPadding = shellPadding,
        snackbarHostState = snackbarHostState,
        backdrop = backdrop,
        actions = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassIconButton(onClick = { showOptions = true }) {
                    Icon(
                        imageVector = AppIcons.tune,
                        contentDescription = stringResource(R.string.apps_options_title),
                        modifier = Modifier.size(28.dp),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                }
                GlassIconButton(onClick = {
                    appListPermissionGranted = hasAppListPermission(context)
                    scope.launch { reloadApps() }
                }) {
                    Icon(
                        imageVector = AppIcons.refresh,
                        contentDescription = stringResource(R.string.apps_refresh),
                        modifier = Modifier.size(28.dp),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        overlay = {
            OptionsBottomSheet(
                show = showOptions,
                backdrop = backdrop,
                sortOrder = sortOrder,
                sortItems = sortItems,
                showSavedFirst = showSavedFirst,
                showSystem = showSystem,
                showCustomizedOnly = showCustomizedOnly,
                onSortOrderChange = { order ->
                    sortOrder = order
                    UiPreferences.setSortOrder(context, order)
                },
                onShowSavedFirstChange = { checked ->
                    showSavedFirst = checked
                    UiPreferences.setShowSavedFirst(context, checked)
                },
                onShowSystemChange = { checked ->
                    showSystem = checked
                    UiPreferences.setShowSystem(context, checked)
                },
                onShowCustomizedOnlyChange = { checked ->
                    showCustomizedOnly = checked
                    UiPreferences.setShowCustomizedOnly(context, checked)
                },
                onDismissRequest = { showOptions = false },
            )
        },
    ) {
        item(key = "search", contentType = "search") {
            SearchBar(
                inputField = {
                    InputField(
                        query = query,
                        onQueryChange = { query = it },
                        onSearch = { focusManager.clearFocus() },
                        expanded = false,
                        onExpandedChange = {},
                        label = stringResource(R.string.search_apps),
                    )
                },
                onExpandedChange = {},
                expanded = false,
                modifier = Modifier
                    .then(if (wideContent) Modifier.widthIn(max = 520.dp) else Modifier)
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                content = {},
            )
        }

        item(key = "overviewCard", contentType = "card") {
            CardSegment(
                isFirst = true,
                isLast = true,
                outerBottomPadding = 12.dp,
                insidePadding = PaddingValues(16.dp),
            ) {
                val defaultFpsText = if (defaultFps == null) {
                    stringResource(R.string.fps_system)
                } else {
                    stringResource(R.string.fps_value_hz, defaultFps)
                }
                val maxFpsText = if (supportedFps.isEmpty()) {
                    "--"
                } else {
                    stringResource(R.string.fps_value_hz, supportedFps.first())
                }
                if (wideContent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppsOverviewHeader(
                            customAppCount = customAppCount,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        StatTile(
                            label = stringResource(R.string.apps_overview_default_label),
                            value = defaultFpsText,
                            modifier = Modifier.width(148.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        StatTile(
                            label = stringResource(R.string.apps_overview_max_label),
                            value = maxFpsText,
                            modifier = Modifier.width(148.dp),
                        )
                    }
                } else {
                    AppsOverviewHeader(customAppCount = customAppCount)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatTile(
                            label = stringResource(R.string.apps_overview_default_label),
                            value = defaultFpsText,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = stringResource(R.string.apps_overview_max_label),
                            value = maxFpsText,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        if (miuiAppListPermission && !appListPermissionGranted) {
            item(key = "permissionCard", contentType = "card") {
                CardSegment(
                    isFirst = true,
                    isLast = true,
                    outerBottomPadding = 12.dp,
                ) {
                    ArrowPreference(
                        title = stringResource(R.string.apps_permission_title),
                        summary = stringResource(R.string.apps_permission_summary),
                        startAction = {
                            PreferenceGlyph(
                                icon = AppIcons.permission,
                                tint = MiuixTheme.colorScheme.primary,
                            )
                        },
                        onClick = { settingsLauncher.launch(appSettingsIntent(context)) },
                    )
                }
            }
        }

        item(key = "globalTitle", contentType = "title") {
            SmallTitle(text = stringResource(R.string.apps_group_global))
        }
        item(key = "globalCard", contentType = "card") {
            CardSegment(
                isFirst = true,
                isLast = true,
                outerBottomPadding = 12.dp,
            ) {
                GlassDropdownPreference(
                    backdrop = backdrop,
                    visuals = glassPopupVisuals,
                    title = stringResource(R.string.apps_default_fps_title),
                    summary = stringResource(R.string.apps_default_fps_summary),
                    startAction = {
                        PreferenceGlyph(
                            icon = AppIcons.refreshMedium,
                            tint = if (defaultFps != null) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            },
                        )
                    },
                    items = globalFpsItems,
                    selectedIndex = globalIndex,
                    onSelectedIndexChange = { index ->
                        val fps = if (index == 0) null else supportedFps.getOrNull(index - 1)
                        Configuration.setPkgFps(Constants.FAKE_PKG_DEFAULT_FPS, fps)
                        revision++
                    },
                )
            }
        }

        if (dcCompatible) {
            item(key = "dcTitle", contentType = "title") {
                SmallTitle(text = stringResource(R.string.dc_compat_title))
            }
            item(key = "dcCard", contentType = "card") {
                CardSegment(
                    isFirst = true,
                    isLast = true,
                    outerBottomPadding = 12.dp,
                ) {
                    GlassDropdownPreference(
                        backdrop = backdrop,
                        visuals = glassPopupVisuals,
                        title = stringResource(R.string.dc_compat_fps_limit_title),
                        summary = stringResource(R.string.dc_compat_fps_limit_summary),
                        startAction = {
                            PreferenceGlyph(
                                icon = AppIcons.frameRateLimit,
                                tint = if (dcFpsLimit != 0) {
                                    MiuixTheme.colorScheme.primary
                                } else {
                                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                                },
                            )
                        },
                        items = dcFpsItems,
                        selectedIndex = dcIndex,
                        onSelectedIndexChange = { index ->
                            val fps = if (index == 0) null else dcFpsOptions.getOrNull(index - 1)
                            Configuration.setDCFpsLimit(fps)
                            revision++
                        },
                    )
                    ArrowPreference(
                        title = stringResource(R.string.dc_compat_brightness_title),
                        summary = stringResource(
                            R.string.dc_compat_brightness_summary,
                            dcBrightness,
                        ),
                        startAction = {
                            PreferenceGlyph(
                                icon = AppIcons.brightness,
                                tint = if (dcBrightness != 0) {
                                    MiuixTheme.colorScheme.primary
                                } else {
                                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                                },
                            )
                        },
                        onClick = {
                            Configuration.setDCBrightness(Utils.getSystemBrightness(context))
                            revision++
                        },
                    )
                }
            }
        }

        item(key = "appsTitle", contentType = "title") {
            SmallTitle(
                text = stringResource(R.string.apps_group_apps_count, filteredApps.size),
            )
        }
        if (wideContent) {
            items(
                items = appRows,
                key = { row -> row.joinToString("|") { it.packageName } },
                contentType = { "app_row" },
            ) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .animateItem(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    row.forEach { app ->
                        val onFpsChanged: (Int?) -> Unit = remember(app.packageName) {
                            { fps ->
                                Configuration.setPkgFps(app.packageName, fps)
                                revision++
                            }
                        }
                        AppCard(
                            app = app,
                            backdrop = backdrop,
                            visuals = glassPopupVisuals,
                            supportedFps = supportedFps,
                            appFpsItems = appFpsItems,
                            currentFps = savedFps[app.packageName],
                            modifier = Modifier.weight(1f),
                            outerHorizontalPadding = 0.dp,
                            outerBottomPadding = 12.dp,
                            onFpsChanged = onFpsChanged,
                        )
                    }
                    if (row.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(
                items = filteredApps,
                key = { it.packageName },
                contentType = { "app" },
            ) { app ->
                val onFpsChanged: (Int?) -> Unit = remember(app.packageName) {
                    { fps ->
                        Configuration.setPkgFps(app.packageName, fps)
                        revision++
                    }
                }
                AppCard(
                    app = app,
                    backdrop = backdrop,
                    visuals = glassPopupVisuals,
                    supportedFps = supportedFps,
                    appFpsItems = appFpsItems,
                    currentFps = savedFps[app.packageName],
                    modifier = Modifier.animateItem(),
                    onFpsChanged = onFpsChanged,
                )
            }
        }
        if (filteredApps.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(
                            when {
                                loading -> R.string.apps_loading
                                loadFailed -> R.string.apps_load_failed
                                showCustomizedOnly && query.isEmpty() -> R.string.apps_empty_customized
                                else -> R.string.apps_empty
                            },
                        ),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onBackgroundVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppsOverviewHeader(customAppCount: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(
            icon = AppIcons.refreshMedium,
            size = 48.dp,
            iconSize = 26.dp,
            cornerRadius = 16.dp,
            tint = MiuixTheme.colorScheme.onPrimaryContainer,
            backgroundColor = MiuixTheme.colorScheme.primaryContainer,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.apps_overview_title),
                style = MiuixTheme.textStyles.title3,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.apps_overview_summary, customAppCount),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun AppCard(
    app: AppEntry,
    backdrop: LayerBackdrop?,
    visuals: GlassPopupVisuals,
    supportedFps: List<Int>,
    appFpsItems: List<String>,
    currentFps: Int?,
    modifier: Modifier = Modifier,
    outerHorizontalPadding: Dp = 12.dp,
    outerBottomPadding: Dp = 6.dp,
    onFpsChanged: (Int?) -> Unit,
) {
    val selectedIndex = currentFps
        ?.let { fps -> supportedFps.indexOf(fps) }
        ?.takeIf { it >= 0 }
        ?.plus(1)
        ?: 0
    CardSegment(
        isFirst = true,
        isLast = true,
        modifier = modifier,
        outerHorizontalPadding = outerHorizontalPadding,
        outerBottomPadding = outerBottomPadding,
    ) {
        GlassDropdownPreference(
            backdrop = backdrop,
            visuals = visuals,
            title = app.label,
            summary = app.packageName,
            startAction = {
                AppIcon(
                    packageName = app.packageName,
                    label = app.label,
                    version = app.lastUpdateTime,
                )
            },
            items = appFpsItems,
            selectedIndex = selectedIndex,
            onSelectedIndexChange = { index ->
                onFpsChanged(if (index == 0) null else supportedFps.getOrNull(index - 1))
            },
        )
    }
}

@Composable
private fun OptionsBottomSheet(
    show: Boolean,
    backdrop: LayerBackdrop?,
    sortOrder: Int,
    sortItems: List<String>,
    showSavedFirst: Boolean,
    showSystem: Boolean,
    showCustomizedOnly: Boolean,
    onSortOrderChange: (Int) -> Unit,
    onShowSavedFirstChange: (Boolean) -> Unit,
    onShowSystemChange: (Boolean) -> Unit,
    onShowCustomizedOnlyChange: (Boolean) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val material = rememberClearGlassMaterial()
    val visuals = rememberClearGlassPopupVisuals()
    GlassBottomSheet(
        show = show,
        backdrop = backdrop,
        material = material,
        title = stringResource(R.string.apps_options_title),
        onDismissRequest = onDismissRequest,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
                .padding(bottom = 12.dp),
        ) {
            GlassDropdownPreference(
                backdrop = backdrop,
                visuals = visuals,
                title = stringResource(R.string.apps_options_sort_title),
                items = sortItems,
                selectedIndex = sortOrder,
                onSelectedIndexChange = onSortOrderChange,
            )
            SwitchPreference(
                title = stringResource(R.string.apps_show_saved_first),
                summary = stringResource(R.string.apps_show_saved_first_summary),
                checked = showSavedFirst,
                onCheckedChange = onShowSavedFirstChange,
            )
            SwitchPreference(
                title = stringResource(R.string.apps_show_system),
                summary = stringResource(R.string.apps_show_system_summary),
                checked = showSystem,
                onCheckedChange = onShowSystemChange,
            )
            SwitchPreference(
                title = stringResource(R.string.apps_show_customized_only),
                summary = stringResource(R.string.apps_show_customized_only_summary),
                checked = showCustomizedOnly,
                onCheckedChange = onShowCustomizedOnlyChange,
            )
        }
    }
}
