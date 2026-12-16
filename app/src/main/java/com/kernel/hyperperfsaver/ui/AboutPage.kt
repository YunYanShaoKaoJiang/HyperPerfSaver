package com.kernel.hyperperfsaver.ui

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kernel.hyperperfsaver.MainApplication
import com.kernel.hyperperfsaver.R
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AboutPage(
    shellPadding: PaddingValues,
    onOpenSpecialThanks: () -> Unit = {},
    onRestartOnboarding: () -> Unit = {},
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val wideContent = LocalHyperWideContent.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
    val componentName = remember {
        ComponentName(context, "${MainActivity::class.java.packageName}.LauncherAlias")
    }
    var launcherIconEnabled by remember {
        mutableStateOf(
            runCatching {
                context.packageManager.getComponentEnabledSetting(componentName) !=
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }.getOrDefault(true),
        )
    }
    val xposedVersion = remember { MainApplication.getActiveXposedVersion() }
    val urlProjectPage = stringResource(R.string.url_project_page)
    val urlLicense = stringResource(R.string.url_license)

    fun openUri(uri: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
        } catch (_: Exception) {
            // No activity can handle the link.
        }
    }

    fun updateLauncherIcon(checked: Boolean) {
        val success = try {
            context.packageManager.setComponentEnabledSetting(
                componentName,
                if (checked) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                },
                PackageManager.DONT_KILL_APP,
            )
            true
        } catch (_: Throwable) {
            false
        }
        launcherIconEnabled = if (success) checked else !checked
        if (!success) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.about_launcher_icon_failed),
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        // The launcher icon is now controlled by LauncherAlias; make sure a legacy disabled
        // MainActivity from older versions is re-enabled so the alias target can still launch.
        try {
            val mainActivity = ComponentName(context, MainActivity::class.java)
            if (context.packageManager.getComponentEnabledSetting(mainActivity) ==
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            ) {
                context.packageManager.setComponentEnabledSetting(
                    mainActivity,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        } catch (_: Throwable) {
            // Keep the screen usable even when PackageManager refuses the change.
        }
    }

    HyperPage(
        title = stringResource(R.string.tab_about),
        shellPadding = shellPadding,
        snackbarHostState = snackbarHostState,
        extraTop = 16.dp,
    ) {
        item(key = "header", contentType = "card") {
            AboutHeroCard(versionName = versionName, wideContent = wideContent)
        }

        if (wideContent) {
            item(key = "wideGroups", contentType = "cards") {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        AboutLinksGroup(
                            urlProjectPage = urlProjectPage,
                            onOpenSpecialThanks = onOpenSpecialThanks,
                            openUri = { uri -> openUri(uri) },
                        )
                        AboutAppearanceGroup(
                            launcherIconEnabled = launcherIconEnabled,
                            onCheckedChange = { checked -> updateLauncherIcon(checked) },
                            onRestartOnboarding = onRestartOnboarding,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AboutEnvironmentGroup(xposedVersion = xposedVersion)
                        AboutLicenseGroup(
                            urlLicense = urlLicense,
                            openUri = { uri -> openUri(uri) },
                        )
                    }
                }
            }
        } else {
            item(key = "linksGroup", contentType = "cards") {
                AboutLinksGroup(
                    urlProjectPage = urlProjectPage,
                    onOpenSpecialThanks = onOpenSpecialThanks,
                    openUri = { uri -> openUri(uri) },
                )
            }
            item(key = "appearanceGroup", contentType = "cards") {
                AboutAppearanceGroup(
                    launcherIconEnabled = launcherIconEnabled,
                    onCheckedChange = { checked -> updateLauncherIcon(checked) },
                    onRestartOnboarding = onRestartOnboarding,
                )
            }
            item(key = "environmentGroup", contentType = "cards") {
                AboutEnvironmentGroup(xposedVersion = xposedVersion)
            }
            item(key = "licenseGroup", contentType = "cards") {
                AboutLicenseGroup(
                    urlLicense = urlLicense,
                    openUri = { uri -> openUri(uri) },
                )
            }
        }
    }
}

@Composable
private fun AboutHeroCard(versionName: String, wideContent: Boolean) {
    CardSegment(
        isFirst = true,
        isLast = true,
        outerBottomPadding = 12.dp,
        insidePadding = PaddingValues(horizontal = 16.dp, vertical = 22.dp),
    ) {
        if (wideContent) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_about),
                    contentDescription = null,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(22.dp)),
                )
                Spacer(modifier = Modifier.width(22.dp))
                AboutIntro(
                    versionName = versionName,
                    wideContent = true,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_about),
                    contentDescription = null,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp)),
                )
                Spacer(modifier = Modifier.height(12.dp))
                AboutIntro(
                    versionName = versionName,
                    wideContent = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AboutIntro(versionName: String, wideContent: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (wideContent) Alignment.Start else Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MiuixTheme.textStyles.title2,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.app_version, versionName),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.about_version_summary),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = if (wideContent) TextAlign.Start else TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
        AboutTags()
    }
}

@Composable
private fun AboutTags() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatusPill(
            text = stringResource(R.string.about_tag_xposed),
            containerColor = MiuixTheme.colorScheme.surfaceContainerHigh,
            contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        StatusPill(
            text = stringResource(R.string.about_tag_root),
            containerColor = MiuixTheme.colorScheme.surfaceContainerHigh,
            contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun AboutLinksGroup(
    urlProjectPage: String,
    onOpenSpecialThanks: () -> Unit,
    openUri: (String) -> Unit,
) {
    SmallTitle(text = stringResource(R.string.about_links_title))
    CardSegment(
        isFirst = true,
        isLast = true,
        outerBottomPadding = 12.dp,
    ) {
        ArrowPreference(
            title = stringResource(R.string.about_github),
            summary = urlProjectPage,
            startAction = {
            PreferenceGlyph(AppIcons.link)
            },
            onClick = { openUri(urlProjectPage) },
        )
        ArrowPreference(
            title = stringResource(R.string.about_special_thanks),
            summary = stringResource(R.string.about_special_thanks_summary),
            startAction = {
            PreferenceGlyph(AppIcons.starred)
            },
            onClick = onOpenSpecialThanks,
        )
    }
}

@Composable
private fun AboutAppearanceGroup(
    launcherIconEnabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onRestartOnboarding: () -> Unit,
) {
    SmallTitle(text = stringResource(R.string.about_appearance_title))
    CardSegment(
        isFirst = true,
        isLast = true,
        outerBottomPadding = 12.dp,
    ) {
        SwitchPreference(
            title = stringResource(R.string.about_show_launcher_icon),
            summary = stringResource(R.string.about_show_launcher_icon_summary),
            startAction = {
            PreferenceGlyph(AppIcons.theme)
            },
            checked = launcherIconEnabled,
            onCheckedChange = onCheckedChange,
        )
        ArrowPreference(
            title = stringResource(R.string.about_restart_oobe),
            summary = stringResource(R.string.about_restart_oobe_summary),
            startAction = {
            PreferenceGlyph(AppIcons.refreshMedium)
            },
            onClick = onRestartOnboarding,
        )
    }
}

@Composable
private fun AboutEnvironmentGroup(xposedVersion: Int) {
    val xposedActive = xposedVersion != -1
    SmallTitle(text = stringResource(R.string.about_environment_title))
    CardSegment(
        isFirst = true,
        isLast = true,
        outerBottomPadding = 12.dp,
        insidePadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(
            icon = AppIcons.power,
                size = 40.dp,
                iconSize = 22.dp,
                tint = if (xposedActive) {
                    MiuixTheme.colorScheme.onPrimaryContainer
                } else {
                    MiuixTheme.colorScheme.onErrorContainer
                },
                backgroundColor = if (xposedActive) {
                    MiuixTheme.colorScheme.primaryContainer
                } else {
                    MiuixTheme.colorScheme.errorContainer
                },
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.about_environment_xposed_title),
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (xposedActive) {
                        stringResource(R.string.about_xposed_version, xposedVersion)
                    } else {
                        stringResource(R.string.about_xposed_inactive)
                    },
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = stringResource(
                    if (xposedActive) {
                        R.string.about_xposed_active_short
                    } else {
                        R.string.about_xposed_inactive_short
                    },
                ),
                containerColor = if (xposedActive) {
                    MiuixTheme.colorScheme.primaryContainer
                } else {
                    MiuixTheme.colorScheme.errorContainer
                },
                contentColor = if (xposedActive) {
                    MiuixTheme.colorScheme.onPrimaryContainer
                } else {
                    MiuixTheme.colorScheme.onErrorContainer
                },
            )
        }
    }
}

@Composable
private fun AboutLicenseGroup(urlLicense: String, openUri: (String) -> Unit) {
    SmallTitle(text = stringResource(R.string.about_license_title))
    CardSegment(
        isFirst = true,
        isLast = true,
        outerBottomPadding = 16.dp,
    ) {
        ArrowPreference(
            title = stringResource(R.string.about_license_name),
            summary = stringResource(R.string.about_license_summary),
            startAction = {
            PreferenceGlyph(AppIcons.license)
            },
            onClick = { openUri(urlLicense) },
        )
    }
}
