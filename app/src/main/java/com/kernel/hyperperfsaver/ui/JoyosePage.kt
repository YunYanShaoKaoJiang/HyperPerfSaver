package com.kernel.hyperperfsaver.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.kernel.hyperperfsaver.Configuration
import com.kernel.hyperperfsaver.ConfigProvider
import com.kernel.hyperperfsaver.Constants
import com.kernel.hyperperfsaver.JoyoseProfileRule
import com.kernel.hyperperfsaver.R
import com.kernel.hyperperfsaver.Utils
import kotlinx.coroutines.launch
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val PROFILE_COLLAPSED_LINES = 14

private data class RuleOption(
    val rule: JoyoseProfileRule,
    val titleRes: Int,
    val summaryRes: Int,
    val shortRes: Int,
)

private data class JoyoseRootAction(
    val titleRes: Int,
    val icon: ImageVector,
    val iconTint: Color,
    val onClick: () -> Unit,
)

@Composable
fun JoyosePage(shellPadding: PaddingValues, isSelected: Boolean = true) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val backdrop = rememberBlurBackdrop()
    val clearMaterial = rememberClearGlassMaterial()
    val wideContent = LocalHyperWideContent.current
    var revision by remember { mutableIntStateOf(0) }
    var rootRunning by rememberSaveable { mutableStateOf(false) }
    var joyoseWarningShown by remember { mutableStateOf(false) }
    var showCopyConfirm by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var profileExpanded by rememberSaveable { mutableStateOf(false) }

    // A restored "running" flag has no corresponding coroutine anymore after recreation.
    LaunchedEffect(Unit) { rootRunning = false }

    val ruleValue = remember(revision) { Configuration.joyoseProfileRule }
    val disableCloudControl = remember(revision) { Configuration.joyoseDisableCloudControl }
    val rawProfile = remember(revision) { Configuration.getJoyoseProfile() }
    val profileText = remember(rawProfile) {
        if (rawProfile.isBlank()) {
            ""
        } else {
            runCatching { JSONObject(rawProfile).toString(2) }.getOrElse { rawProfile }
        }
    }
    val profileLines = remember(profileText) {
        if (profileText.isEmpty()) emptyList() else profileText.lines()
    }
    val profileCollapsible = profileLines.size > PROFILE_COLLAPSED_LINES + 2
    val displayedProfile = remember(profileText, profileExpanded, profileCollapsible) {
        if (profileCollapsible && !profileExpanded) {
            profileLines.take(PROFILE_COLLAPSED_LINES).joinToString("\n") + "\n…"
        } else {
            profileText
        }
    }
    val serviceAvailable = remember {
        Utils.isServiceAvailable(
            context,
            Constants.JOYOSE_PKG,
            Constants.JOYOSE_PKG + Constants.JOYOSE_SERVICE,
        )
    }
    val ruleOptions = remember {
        listOf(
            RuleOption(
                rule = JoyoseProfileRule.BLOCK_ALL,
                titleRes = R.string.joyose_rule_block_all,
                summaryRes = R.string.joyose_rule_block_all_summary,
                shortRes = R.string.joyose_rule_short_block_all,
            ),
            RuleOption(
                rule = JoyoseProfileRule.RM_APP_LIST,
                titleRes = R.string.joyose_rule_remove_app_list,
                summaryRes = R.string.joyose_rule_remove_app_list_summary,
                shortRes = R.string.joyose_rule_short_remove_app_list,
            ),
            RuleOption(
                rule = JoyoseProfileRule.RM_APP_DFPS,
                titleRes = R.string.joyose_rule_remove_app_dynamic_fps,
                summaryRes = R.string.joyose_rule_remove_app_dynamic_fps_summary,
                shortRes = R.string.joyose_rule_short_remove_app_dynamic_fps,
            ),
            RuleOption(
                rule = JoyoseProfileRule.MOD_APP_DFPS,
                titleRes = R.string.joyose_rule_modify_app_dynamic_fps,
                summaryRes = R.string.joyose_rule_modify_app_dynamic_fps_summary,
                shortRes = R.string.joyose_rule_short_modify_app_dynamic_fps,
            ),
            RuleOption(
                rule = JoyoseProfileRule.KEEP_ALL,
                titleRes = R.string.joyose_rule_keep_all,
                summaryRes = R.string.joyose_rule_keep_all_summary,
                shortRes = R.string.joyose_rule_short_keep_all,
            ),
        )
    }
    val currentRuleShort = ruleOptions
        .firstOrNull { it.rule.value == ruleValue }
        ?.shortRes
        ?: R.string.joyose_rule_short_block_all

    suspend fun executeSuCommand(command: String, clearProfileOnSuccess: Boolean) {
        val result = runSuCommand(command)
        val fallback = context.getString(R.string.joyose_root_no_output)
        val output = result.output.ifEmpty { result.error?.takeIf { it.isNotEmpty() } ?: fallback }
        if (result.exitCode == 0 && clearProfileOnSuccess) {
            Configuration.resetJoyoseProfile()
            revision++
        }
        snackbarHostState.showSnackbar(
            context.getString(R.string.joyose_root_result, result.exitCode, output),
        )
    }

    fun runClearData() {
        if (rootRunning) return
        scope.launch {
            rootRunning = true
            try {
                executeSuCommand(Constants.CLEAR_JOYOSE_CMD, clearProfileOnSuccess = true)
            } finally {
                rootRunning = false
            }
        }
    }

    fun runCommand(command: String) {
        if (rootRunning) return
        scope.launch {
            rootRunning = true
            try {
                executeSuCommand(command, clearProfileOnSuccess = false)
            } finally {
                rootRunning = false
            }
        }
    }

    val rootActions = buildList {
        add(
            JoyoseRootAction(
                titleRes = R.string.joyose_cmd_clear_data,
                icon = AppIcons.delete,
                iconTint = MiuixTheme.colorScheme.error,
                onClick = { showClearConfirm = true },
            ),
        )
        if (serviceAvailable) {
            add(
                JoyoseRootAction(
                    titleRes = R.string.joyose_cmd_start_service,
                    icon = AppIcons.play,
                    iconTint = MiuixTheme.colorScheme.primary,
                    onClick = { runCommand(Constants.START_JOYOSE_SERVICE_CMD) },
                ),
            )
            add(
                JoyoseRootAction(
                    titleRes = R.string.joyose_cmd_stop_service,
                    icon = AppIcons.pause,
                    iconTint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    onClick = { runCommand(Constants.STOP_JOYOSE_SERVICE_CMD) },
                ),
            )
        }
    }
    val ruleRows = remember(ruleOptions) { ruleOptions.chunked(2) }
    val rootRows = rootActions.chunked(2)

    DisposableEffect(context) {
        val observer = ConfigProvider.observeChange(context, ConfigProvider.JOYOSE_PROFILE_URI) {
            revision++
        }
        onDispose {
            context.contentResolver.unregisterContentObserver(observer)
        }
    }

    LaunchedEffect(isSelected) {
        if (isSelected && !joyoseWarningShown &&
            !Utils.isPackageEnabled(context, Constants.JOYOSE_PKG)
        ) {
            joyoseWarningShown = true
            snackbarHostState.showSnackbar(
                context.getString(R.string.warning_joyose_disabled),
            )
        }
    }

    HyperPage(
        title = stringResource(R.string.tab_joyose),
        shellPadding = shellPadding,
        snackbarHostState = snackbarHostState,
        backdrop = backdrop,
        extraTop = 16.dp,
        overlay = {
            GlassDialog(
                show = showCopyConfirm,
                backdrop = backdrop,
                material = clearMaterial,
                title = stringResource(R.string.joyose_copy_confirm_title),
                summary = stringResource(R.string.joyose_copy_confirm_message),
                onDismissRequest = { showCopyConfirm = false },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlassDialogButton(
                        onClick = { showCopyConfirm = false },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_cancel),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                    GlassDialogButton(
                        onClick = {
                            showCopyConfirm = false
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                                as? ClipboardManager
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText("joyose_profile", profileText),
                            )
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.joyose_copied),
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_confirm),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
            }
            GlassDialog(
                show = showClearConfirm,
                backdrop = backdrop,
                material = clearMaterial,
                title = stringResource(R.string.joyose_root_clear_confirm_title),
                summary = stringResource(R.string.joyose_root_clear_confirm_message),
                onDismissRequest = { showClearConfirm = false },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlassDialogButton(
                        onClick = { showClearConfirm = false },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_cancel),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                    GlassDialogButton(
                        onClick = {
                            showClearConfirm = false
                            runClearData()
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Destructive,
                    ) {
                        Text(
                            text = stringResource(R.string.joyose_root_clear_confirm_action),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
            }
        },
    ) {
        item(key = "overviewCard", contentType = "card") {
            val ruleShortText = stringResource(currentRuleShort)
            val cloudText = stringResource(
                if (disableCloudControl) {
                    R.string.joyose_overview_cloud_disabled
                } else {
                    R.string.joyose_overview_cloud_enabled
                },
            )
            val cloudValueColor = if (disableCloudControl) {
                MiuixTheme.colorScheme.primary
            } else {
                MiuixTheme.colorScheme.onSurface
            }
            CardSegment(
                isFirst = true,
                isLast = true,
                outerBottomPadding = 12.dp,
                insidePadding = PaddingValues(16.dp),
            ) {
                if (wideContent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        JoyoseOverviewHeader(
                            disableCloudControl = disableCloudControl,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        StatTile(
                            label = stringResource(R.string.joyose_overview_rule_label),
                            value = ruleShortText,
                            modifier = Modifier.width(148.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        StatTile(
                            label = stringResource(R.string.joyose_overview_cloud_label),
                            value = cloudText,
                            valueColor = cloudValueColor,
                            modifier = Modifier.width(148.dp),
                        )
                    }
                } else {
                    JoyoseOverviewHeader(disableCloudControl = disableCloudControl)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatTile(
                            label = stringResource(R.string.joyose_overview_rule_label),
                            value = ruleShortText,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = stringResource(R.string.joyose_overview_cloud_label),
                            value = cloudText,
                            valueColor = cloudValueColor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item(key = "cloudControlTitle", contentType = "title") {
            SmallTitle(text = stringResource(R.string.joyose_cloud_control_title))
        }
        item(key = "cloudControlCard", contentType = "card") {
            CardSegment(
                isFirst = true,
                isLast = true,
                outerBottomPadding = 12.dp,
            ) {
                SwitchPreference(
                    title = stringResource(R.string.joyose_cloud_control_disable),
                    summary = stringResource(R.string.joyose_cloud_control_disable_summary),
                    startAction = {
                        PreferenceGlyph(
                            icon = AppIcons.cloudControl,
                            tint = if (disableCloudControl) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            },
                        )
                    },
                    checked = disableCloudControl,
                    onCheckedChange = {
                        Configuration.setJoyoseDisableCloudControl(it)
                        revision++
                    },
                )
            }
        }

        item(key = "ruleTitle", contentType = "title") {
            SmallTitle(text = stringResource(R.string.joyose_rule_title))
        }
        if (wideContent) {
            items(
                items = ruleRows,
                key = { row -> row.joinToString("|") { it.rule.value } },
                contentType = { "rule_row" },
            ) { rowOptions ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowOptions.forEach { option ->
                        CardSegment(
                            isFirst = true,
                            isLast = true,
                            modifier = Modifier.weight(1f),
                            outerHorizontalPadding = 0.dp,
                            outerBottomPadding = 12.dp,
                        ) {
                            RadioButtonPreference(
                                title = stringResource(option.titleRes),
                                summary = stringResource(option.summaryRes),
                                selected = ruleValue == option.rule.value,
                                onClick = {
                                    Configuration.setJoyoseProfileRule(option.rule)
                                    revision++
                                },
                            )
                        }
                    }
                    if (rowOptions.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            item(key = "ruleSummary", contentType = "text") {
                Text(
                    text = stringResource(R.string.joyose_rule_summary),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 28.dp, end = 28.dp, top = 2.dp, bottom = 12.dp),
                )
            }
        } else {
            item(key = "ruleCard", contentType = "card") {
                CardSegment(
                    isFirst = true,
                    isLast = true,
                    outerBottomPadding = 12.dp,
                ) {
                    ruleOptions.forEach { option ->
                        RadioButtonPreference(
                            title = stringResource(option.titleRes),
                            summary = stringResource(option.summaryRes),
                            selected = ruleValue == option.rule.value,
                            onClick = {
                                Configuration.setJoyoseProfileRule(option.rule)
                                revision++
                            },
                        )
                    }
                    Text(
                        text = stringResource(R.string.joyose_rule_summary),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 12.dp),
                    )
                }
            }
        }

        item(key = "rootTitle", contentType = "title") {
            SmallTitle(text = stringResource(R.string.joyose_root_title))
        }
        if (wideContent) {
            items(
                items = rootRows,
                key = { row -> row.joinToString("|") { it.titleRes.toString() } },
                contentType = { "root_action_row" },
            ) { rowActions ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowActions.forEach { action ->
                        CardSegment(
                            isFirst = true,
                            isLast = true,
                            modifier = Modifier.weight(1f),
                            outerHorizontalPadding = 0.dp,
                            outerBottomPadding = 12.dp,
                        ) {
                            RootActionPreference(
                                title = stringResource(action.titleRes),
                                icon = action.icon,
                                iconTint = action.iconTint,
                                enabled = !rootRunning,
                                onClick = action.onClick,
                            )
                        }
                    }
                    if (rowActions.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            item(key = "rootCard", contentType = "card") {
                CardSegment(
                    isFirst = true,
                    isLast = true,
                    outerBottomPadding = 12.dp,
                ) {
                    rootActions.forEach { action ->
                        RootActionPreference(
                            title = stringResource(action.titleRes),
                            icon = action.icon,
                            iconTint = action.iconTint,
                            enabled = !rootRunning,
                            onClick = action.onClick,
                        )
                    }
                }
            }
        }

        item(key = "profileTitle", contentType = "title") {
            SmallTitle(text = stringResource(R.string.joyose_profile_title))
        }
        item(key = "profileCard", contentType = "card") {
            CardSegment(
                isFirst = true,
                isLast = true,
                outerBottomPadding = 16.dp,
            ) {
                if (profileText.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconTile(
                            icon = AppIcons.profile,
                            size = 40.dp,
                            iconSize = 22.dp,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.joyose_profile_empty_title),
                                style = MiuixTheme.textStyles.body1,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.joyose_profile_empty_summary),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 12.dp, top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconTile(
                            icon = AppIcons.profileCaptured,
                            size = 36.dp,
                            iconSize = 20.dp,
                            tint = MiuixTheme.colorScheme.onPrimaryContainer,
                            backgroundColor = MiuixTheme.colorScheme.primaryContainer,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.joyose_profile_captured),
                                style = MiuixTheme.textStyles.body1,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.joyose_profile_meta, profileLines.size),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        IconButton(
                            onClick = { showCopyConfirm = true },
                            modifier = Modifier.padding(start = 8.dp),
                            backgroundColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                            cornerRadius = 12.dp,
                            minWidth = 36.dp,
                            minHeight = 36.dp,
                        ) {
                            Icon(
                                imageVector = AppIcons.copy,
                                contentDescription = stringResource(R.string.joyose_profile_copy),
                                modifier = Modifier.size(18.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = displayedProfile,
                            style = MiuixTheme.textStyles.body2,
                            fontFamily = FontFamily.Monospace,
                            color = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (profileCollapsible) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Button(
                                onClick = { profileExpanded = !profileExpanded },
                                colors = ButtonDefaults.buttonColors(
                                    color = Color.Transparent,
                                    contentColor = MiuixTheme.colorScheme.primary,
                                ),
                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                minWidth = 0.dp,
                                minHeight = 36.dp,
                                cornerRadius = 10.dp,
                            ) {
                                Text(
                                    text = if (profileExpanded) {
                                        stringResource(R.string.joyose_profile_collapse)
                                    } else {
                                        stringResource(R.string.joyose_profile_expand, profileLines.size)
                                    },
                                    style = MiuixTheme.textStyles.button,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = AppIcons.expand,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .graphicsLayer {
                                            rotationZ = if (profileExpanded) 180f else 0f
                                        },
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun JoyoseOverviewHeader(disableCloudControl: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(
            icon = AppIcons.power,
            size = 48.dp,
            iconSize = 26.dp,
            cornerRadius = 16.dp,
            tint = if (disableCloudControl) {
                MiuixTheme.colorScheme.onPrimaryContainer
            } else {
                MiuixTheme.colorScheme.onSurfaceVariantSummary
            },
            backgroundColor = if (disableCloudControl) {
                MiuixTheme.colorScheme.primaryContainer
            } else {
                MiuixTheme.colorScheme.surfaceContainerHigh
            },
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    if (disableCloudControl) {
                        R.string.joyose_overview_status_disabled
                    } else {
                        R.string.joyose_overview_status_enabled
                    },
                ),
                style = MiuixTheme.textStyles.title3,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(
                    if (disableCloudControl) {
                        R.string.joyose_overview_summary_disabled
                    } else {
                        R.string.joyose_overview_summary_enabled
                    },
                ),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun RootActionPreference(
    title: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
) {
    ArrowPreference(
        title = title,
        modifier = modifier,
        startAction = { PreferenceGlyph(icon = icon, tint = iconTint) },
        enabled = enabled,
        onClick = onClick,
    )
}
