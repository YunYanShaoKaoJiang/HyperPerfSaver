package com.kernel.hyperperfsaver.ui

import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.state.ToggleableState
import com.kernel.hyperperfsaver.Configuration
import com.kernel.hyperperfsaver.Constants
import com.kernel.hyperperfsaver.MainApplication
import com.kernel.hyperperfsaver.R
import com.kernel.hyperperfsaver.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

private const val CAMERA_PACKAGE = "com.android.camera"

// HyperOS OOBE palette: the guide always uses the light activation look, independent of the
// in-app theme, matching the first-boot setup screens.
private val OobeBackgroundBase = Color(0xFFEFF6FF)
private val OobeBackgroundTop = Color(0xFFE3EEFF)
private val OobeBackgroundBrush = Brush.verticalGradient(
    listOf(OobeBackgroundTop, Color(0xFFEFF6FF), Color(0xFFF8FBFF)),
)
private val OobeTitleColor = Color(0xFF000000)
private val OobeSummaryColor = Color(0x66000000)
private val OobeBackTint = Color(0xE6000000)
private val OobeBlueBrush = Brush.linearGradient(listOf(Color(0xFF8DBCFF), Color(0xFF3D7BF5)))
private val OobePageTransitionSpec = tween<Float>(360, easing = FastOutSlowInEasing)
private val OobePageExitSpec = tween<Float>(260, easing = FastOutSlowInEasing)

/** Top area reserved by the floating back bar when a step shows it. */
private val LocalOobeTopBarClearance = compositionLocalOf { 0.dp }
private val OobeWelcomeTopClearance = 32.dp
private val OobeStepTopClearance = 56.dp

private data class RecommendedApp(
    val packageName: String,
    val label: String,
    val installed: Boolean,
)

/**
 * First-launch guide styled after the HyperOS OOBE flow: a fixed light activation background,
 * typed centered headers, cards, a pinned primary action at the bottom, and a glass back button
 * at the top start. Completion is persisted by [UiPreferences.setOnboardingCompleted].
 */
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    MiuixTheme(controller = remember { ThemeController(ColorSchemeMode.Light) }) {
        OnboardingContent(onFinished)
    }
}

@Composable
private fun OnboardingContent(onFinished: () -> Unit) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backdrop = rememberLayerBackdrop(backgroundColor = OobeBackgroundBase)
    var step by rememberSaveable { mutableIntStateOf(0) }

    val miuiAppListPermission = remember { supportsMiuiAppListPermission(context) }
    var appListGranted by remember {
        mutableStateOf(!miuiAppListPermission || hasAppListPermission(context))
    }
    var refreshKey by remember { mutableIntStateOf(0) }
    var rootAvailable by remember { mutableStateOf(false) }
    var rootChecked by remember { mutableStateOf(false) }
    var xposedVersion by remember { mutableIntStateOf(MainApplication.getActiveXposedVersion()) }
    var packagesReady by remember {
        mutableStateOf(
            Utils.isPackageEnabled(context, Constants.JOYOSE_PKG) &&
                Utils.isPackageEnabled(context, Constants.POWER_KEEPER_PKG),
        )
    }
    val recommendedPackageNames = remember {
        context.resources.getStringArray(R.array.recommended_app_packages)
    }
    val recommendedDisplayNames = remember {
        context.resources.getStringArray(R.array.recommended_app_names)
    }
    var recommendedApps by remember { mutableStateOf<List<RecommendedApp>>(emptyList()) }
    val supports120 = remember { 120 in Configuration.supportedFPS }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        appListGranted = !miuiAppListPermission || hasAppListPermission(context)
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        appListGranted = !miuiAppListPermission || hasAppListPermission(context)
        if (!appListGranted) {
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = context.getString(R.string.apps_permission_denied),
                    actionLabel = context.getString(R.string.open_settings),
                )
                if (result == SnackbarResult.ActionPerformed) {
                    settingsLauncher.launch(appSettingsIntent(context))
                }
            }
        }
    }
    val requestAppListPermission: () -> Unit = {
        if (miuiAppListPermission) {
            permissionLauncher.launch(GET_INSTALLED_APPS_PERMISSION)
        } else {
            settingsLauncher.launch(appSettingsIntent(context))
        }
    }

    LaunchedEffect(step, refreshKey) {
        if (step != 1) return@LaunchedEffect
        xposedVersion = MainApplication.getActiveXposedVersion()
        packagesReady = Utils.isPackageEnabled(context, Constants.JOYOSE_PKG) &&
            Utils.isPackageEnabled(context, Constants.POWER_KEEPER_PKG)
        appListGranted = !miuiAppListPermission || hasAppListPermission(context)
        rootChecked = false
        rootAvailable = withContext(Dispatchers.IO) { Utils.isRootAvailable() }
        rootChecked = true
    }

    LaunchedEffect(step) {
        if (step != 2) return@LaunchedEffect
        recommendedApps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            recommendedPackageNames.mapIndexed { index, packageName ->
                val displayName = recommendedDisplayNames.getOrElse(index) { packageName }
                val appInfo = runCatching {
                    pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
                }.getOrNull()
                val label = appInfo
                    ?.let { runCatching { it.loadLabel(pm).toString().trim() }.getOrNull() }
                    ?.takeIf { it.isNotEmpty() }
                    ?: displayName
                RecommendedApp(packageName, label, appInfo != null)
            }
        }
    }

    BackHandler(enabled = step > 0) { step -= 1 }

    Box(modifier = Modifier.fillMaxSize().background(OobeBackgroundBase)) {
        // Everything that the glass back button may sample is recorded in this layer.
        Box(modifier = Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            Box(modifier = Modifier.fillMaxSize().background(OobeBackgroundBrush)) {
                AnimatedContent(
                    targetState = step,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        (
                            fadeIn(tween(360, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.92f, animationSpec = OobePageTransitionSpec)
                            ) togetherWith (
                            fadeOut(tween(260, easing = FastOutSlowInEasing)) +
                                scaleOut(targetScale = 0.94f, animationSpec = OobePageExitSpec)
                            )
                    },
                    label = "onboardingPage",
                ) { currentStep ->
                    // Steps after the welcome page reserve the height of the floating back bar
                    // so scrolled content never slides underneath it.
                    CompositionLocalProvider(
                        LocalOobeTopBarClearance provides
                            if (currentStep > 0) OobeStepTopClearance else OobeWelcomeTopClearance,
                    ) {
                        when (currentStep) {
                            0 -> WelcomeStep(
                                onSkip = onFinished,
                                onNext = { step = 1 },
                            )
                            1 -> PermissionsStep(
                                xposedVersion = xposedVersion,
                                appListGranted = appListGranted,
                                onRequestAppListPermission = requestAppListPermission,
                                rootAvailable = rootAvailable,
                                rootChecked = rootChecked,
                                packagesReady = packagesReady,
                                onNext = { step = 2 },
                            )
                            2 -> RecommendedStep(
                                apps = recommendedApps,
                                supports120 = supports120,
                                onNext = { step = 3 },
                            )
                            else -> FinishStep(onStart = onFinished)
                        }
                    }
                }
            }
        }

        if (step > 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                GlassIconButton(
                    onClick = { if (step > 0) step -= 1 },
                    backdrop = backdrop,
                ) {
                    Icon(
                        imageVector = AppIcons.back,
                        contentDescription = stringResource(R.string.onboarding_back),
                        modifier = Modifier.size(28.dp),
                        tint = OobeBackTint,
                    )
                }
                if (step == 1) {
                    GlassIconButton(
                        onClick = { refreshKey++ },
                        modifier = Modifier.align(Alignment.CenterEnd),
                        backdrop = backdrop,
                    ) {
                        Icon(
                            imageVector = AppIcons.refresh,
                            contentDescription = stringResource(R.string.onboarding_recheck),
                            modifier = Modifier.size(28.dp),
                            tint = OobeBackTint,
                        )
                    }
                }
            }
        }

        SnackbarHost(
            state = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp)
                .padding(bottom = 150.dp),
        )
    }
}

/**
 * Full-page frame for one OOBE step: scrollable content inset from the safe drawing bounds,
 * with a pinned primary area at the bottom that stays visible regardless of scroll position.
 */
@Composable
private fun OobePageFrame(
    bottomBar: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val topClearance = LocalOobeTopBarClearance.current
    val density = LocalDensity.current
    val topInsetPx = WindowInsets.safeDrawing.getTop(density)
    val clearancePx = with(density) { topClearance.roundToPx() }
    val topFadeHeightPx = topInsetPx + clearancePx
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Apply the window insets before the scroll container so scrolled content
                // is clipped below the status bar and above the navigation bar.
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Scrolls with the content: at rest the page starts below the top fade, and
            // scrolled content moves into the fade under the status bar and glass button.
            Spacer(Modifier.height(topClearance))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = oobeHorizontalPadding(16.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
            // Clearance for the pinned action bar + its bottom inset.
            Spacer(Modifier.height(196.dp))
        }
        if (topFadeHeightPx > 0) {
            val topFadeHeight = with(density) { topFadeHeightPx.toDp() }
            val topFadeStop = (topInsetPx.toFloat() / topFadeHeightPx).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(topFadeHeight)
                    .background(
                        Brush.verticalGradient(
                            topFadeStop to OobeBackgroundTop,
                            1f to Color.Transparent,
                        ),
                    ),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(196.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            OobeBackgroundBase.copy(alpha = 0.92f),
                            OobeBackgroundBase,
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = oobeHorizontalPadding(28.dp))
                .padding(bottom = 38.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                bottomBar()
            }
        }
    }
}

@Composable
private fun oobeHorizontalPadding(base: Dp): Dp {
    val widthPx = LocalWindowInfo.current.containerSize.width
    val density = LocalDensity.current
    val widthDp = with(density) { widthPx.toDp().value }
    return if (widthDp < 600f) {
        base
    } else {
        base + (((widthDp - 600f) / 600f).coerceIn(0f, 1f) * 216f).dp
    }
}

@Composable
private fun OobeTitleBlock(title: String, description: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth(),
            color = OobeTitleColor,
            fontSize = 32.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 42.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = description,
            modifier = Modifier.fillMaxWidth(),
            color = OobeSummaryColor,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OobeStandardHeader(
    title: String,
    description: String,
    illustrationHeight: Dp = 70.dp,
    illustration: @Composable () -> Unit,
) {
    Spacer(Modifier.height(62.dp))
    Box(
        modifier = Modifier.fillMaxWidth().height(illustrationHeight),
        contentAlignment = Alignment.Center,
    ) {
        illustration()
    }
    Spacer(Modifier.height(10.dp))
    OobeTitleBlock(title = title, description = description)
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun OobeBlueGlyph(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(70.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(OobeBlueBrush),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(34.dp),
            tint = Color.White,
        )
    }
}

@Composable
private fun OobeAppHero(appSize: Dp, haloSize: Dp) {
    Box(modifier = Modifier.size(haloSize), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x552F6DF6), Color(0x002F6DF6)),
                    ),
                    shape = CircleShape,
                ),
        )
        Image(
            painter = painterResource(R.drawable.ic_launcher_about),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier
                .size(appSize)
                .clip(RoundedCornerShape(appSize * 0.25f)),
        )
    }
}

@Composable
private fun OobePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        cornerRadius = 25.dp,
        minHeight = 50.dp,
        colors = ButtonDefaults.buttonColorsPrimary(),
        insideMargin = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
    ) {
        Text(text = text, style = MiuixTheme.textStyles.button)
    }
}

@Composable
private fun WelcomeStep(onSkip: () -> Unit, onNext: () -> Unit) {
    OobePageFrame(
        bottomBar = {
            TextButton(
                text = stringResource(R.string.onboarding_skip),
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 44.dp,
                colors = ButtonDefaults.textButtonColors(
                    color = Color.Transparent,
                    textColor = MiuixTheme.colorScheme.primary,
                ),
            )
            Spacer(Modifier.height(4.dp))
            OobePrimaryButton(
                text = stringResource(R.string.onboarding_next),
                onClick = onNext,
            )
        },
    ) {
        OobeAppHero(appSize = 96.dp, haloSize = 200.dp)
        Spacer(Modifier.height(6.dp))
        OobeTitleBlock(
            title = stringResource(R.string.onboarding_welcome_title),
            description = stringResource(R.string.onboarding_welcome_subtitle),
        )
        Spacer(Modifier.height(10.dp))
        CardSegment(
            isFirst = true,
            isLast = true,
            outerBottomPadding = 12.dp,
        ) {
            FeatureRow(
                icon = AppIcons.refreshMedium,
                title = stringResource(R.string.onboarding_feature_refresh_title),
                summary = stringResource(R.string.onboarding_feature_refresh_summary),
            )
            RowDivider()
            FeatureRow(
                icon = AppIcons.tuneMedium,
                title = stringResource(R.string.onboarding_feature_joyose_title),
                summary = stringResource(R.string.onboarding_feature_joyose_summary),
            )
            RowDivider()
            FeatureRow(
                icon = AppIcons.theme,
                title = stringResource(R.string.onboarding_feature_miuix_title),
                summary = stringResource(R.string.onboarding_feature_miuix_summary),
            )
        }
    }
}

@Composable
private fun PermissionsStep(
    xposedVersion: Int,
    appListGranted: Boolean,
    onRequestAppListPermission: () -> Unit,
    rootAvailable: Boolean,
    rootChecked: Boolean,
    packagesReady: Boolean,
    onNext: () -> Unit,
) {
    val rootReady = rootChecked && rootAvailable
    OobePageFrame(
        bottomBar = {
            OobePrimaryButton(
                text = stringResource(R.string.onboarding_next),
                onClick = onNext,
            )
        },
    ) {
        OobeStandardHeader(
            title = stringResource(R.string.onboarding_permissions_title),
            description = stringResource(R.string.onboarding_permissions_intro),
        ) {
            OobeBlueGlyph(AppIcons.permission)
        }
        CardSegment(
            isFirst = true,
            isLast = true,
            outerBottomPadding = 4.dp,
        ) {
            CheckRow(
                ready = xposedVersion != -1,
                title = stringResource(R.string.onboarding_item_xposed_title),
                status = if (xposedVersion != -1) {
                    stringResource(R.string.onboarding_item_xposed_ready, xposedVersion)
                } else {
                    stringResource(R.string.onboarding_item_xposed_missing)
                },
                summary = stringResource(R.string.onboarding_item_xposed_summary),
            )
            RowDivider()
            CheckRow(
                ready = appListGranted,
                title = stringResource(R.string.onboarding_item_app_list_title),
                status = if (appListGranted) {
                    stringResource(R.string.onboarding_item_app_list_ready)
                } else {
                    stringResource(R.string.onboarding_item_app_list_missing)
                },
                summary = stringResource(R.string.onboarding_item_app_list_summary),
                action = if (!appListGranted) {
                    {
                        TextButton(
                            text = stringResource(R.string.onboarding_grant),
                            onClick = onRequestAppListPermission,
                        )
                    }
                } else {
                    null
                },
            )
            RowDivider()
            CheckRow(
                ready = rootReady,
                title = stringResource(R.string.onboarding_item_root_title),
                status = when {
                    !rootChecked -> stringResource(R.string.onboarding_item_root_checking)
                    rootReady -> stringResource(R.string.onboarding_item_root_ready)
                    else -> stringResource(R.string.onboarding_item_root_missing)
                },
                summary = stringResource(R.string.onboarding_item_root_summary),
            )
            RowDivider()
            CheckRow(
                ready = packagesReady,
                title = stringResource(R.string.onboarding_item_packages_title),
                status = if (packagesReady) {
                    stringResource(R.string.onboarding_item_packages_ready)
                } else {
                    stringResource(R.string.onboarding_item_packages_missing)
                },
                summary = stringResource(R.string.onboarding_item_packages_summary),
            )
        }
    }
}

@Composable
private fun RecommendedStep(
    apps: List<RecommendedApp>,
    supports120: Boolean,
    onNext: () -> Unit,
) {
    val context = LocalContext.current
    var disableCloudControl by remember { mutableStateOf(false) }
    var showSavedFirst by remember { mutableStateOf(true) }
    var showSystem by remember { mutableStateOf(false) }
    var selectedPackages by remember(apps, supports120) {
        mutableStateOf(
            if (!supports120) {
                emptySet()
            } else {
                apps.filter { it.installed && it.packageName != CAMERA_PACKAGE }
                    .map { it.packageName }
                    .toSet()
            },
        )
    }
    OobePageFrame(
        bottomBar = {
            OobePrimaryButton(
                text = stringResource(R.string.onboarding_recommended_apply),
                onClick = {
                    Configuration.setJoyoseDisableCloudControl(disableCloudControl)
                    UiPreferences.setShowSavedFirst(context, showSavedFirst)
                    UiPreferences.setShowSystem(context, showSystem)
                    if (supports120) {
                        apps.forEach { app ->
                            if (app.installed && app.packageName in selectedPackages) {
                                Configuration.setPkgFps(app.packageName, 120)
                            }
                        }
                    }
                    onNext()
                },
            )
        },
    ) {
        OobeStandardHeader(
            title = stringResource(R.string.onboarding_recommended_title),
            description = stringResource(R.string.onboarding_recommended_intro),
        ) {
            OobeBlueGlyph(AppIcons.tuneMedium)
        }
        CardSegment(
            isFirst = true,
            isLast = true,
            outerBottomPadding = 12.dp,
        ) {
            SwitchPreference(
                title = stringResource(R.string.joyose_cloud_control_disable),
                summary = stringResource(R.string.joyose_cloud_control_disable_summary),
                checked = disableCloudControl,
                onCheckedChange = { disableCloudControl = it },
            )
            RowDivider()
            SwitchPreference(
                title = stringResource(R.string.apps_show_saved_first),
                summary = stringResource(R.string.apps_show_saved_first_summary),
                checked = showSavedFirst,
                onCheckedChange = { showSavedFirst = it },
            )
            RowDivider()
            SwitchPreference(
                title = stringResource(R.string.apps_show_system),
                summary = stringResource(R.string.apps_show_system_summary),
                checked = showSystem,
                onCheckedChange = { showSystem = it },
            )
        }
        SmallTitle(
            text = stringResource(R.string.onboarding_recommended_fps_title),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.onboarding_recommended_fps_summary),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .padding(bottom = 8.dp),
        )
        if (!supports120) {
            Text(
                text = stringResource(R.string.onboarding_recommended_fps_unsupported),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .padding(bottom = 8.dp),
            )
        }
        CardSegment(
            isFirst = true,
            isLast = true,
            outerBottomPadding = 12.dp,
        ) {
            if (apps.isEmpty()) {
                Text(
                    text = stringResource(R.string.apps_loading),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            } else {
                apps.forEachIndexed { index, app ->
                    if (index > 0) RowDivider()
                    RecommendedAppRow(
                        app = app,
                        supports120 = supports120,
                        checked = app.packageName in selectedPackages,
                        onCheckedChange = {
                            selectedPackages = if (app.packageName in selectedPackages) {
                                selectedPackages - app.packageName
                            } else {
                                selectedPackages + app.packageName
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendedAppRow(
    app: RecommendedApp,
    supports120: Boolean,
    checked: Boolean,
    onCheckedChange: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (app.installed) {
            AppIcon(packageName = app.packageName, label = app.label, size = 40.dp)
        } else {
            IconTile(
                icon = AppIcons.rocket,
                contentDescription = null,
                size = 40.dp,
                iconSize = 20.dp,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                backgroundColor = MiuixTheme.colorScheme.surfaceContainerHigh,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MiuixTheme.textStyles.body1,
                color = if (app.installed) {
                    MiuixTheme.colorScheme.onSurface
                } else {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = app.packageName,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (app.installed) {
            Checkbox(
                state = if (checked) ToggleableState.On else ToggleableState.Off,
                onClick = onCheckedChange,
                enabled = supports120,
            )
        } else {
            StatusPill(
                text = stringResource(R.string.onboarding_recommended_not_installed),
                containerColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun FinishStep(onStart: () -> Unit) {
    OobePageFrame(
        bottomBar = {
            OobePrimaryButton(
                text = stringResource(R.string.onboarding_start),
                onClick = onStart,
            )
        },
    ) {
        OobeStandardHeader(
            title = stringResource(R.string.onboarding_finish_title),
            description = stringResource(R.string.onboarding_finish_summary),
            illustrationHeight = 150.dp,
        ) {
            OobeAppHero(appSize = 76.dp, haloSize = 150.dp)
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, summary: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = summary,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun CheckRow(
    ready: Boolean,
    title: String,
    status: String,
    summary: String,
    action: (@Composable () -> Unit)? = null,
) {
    val accent = MiuixTheme.colorScheme.primary
    val muted = MiuixTheme.colorScheme.onSurfaceVariantSummary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (ready) accent else muted.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (ready) AppIcons.checkReady else AppIcons.checkPending,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = if (ready) MiuixTheme.colorScheme.onPrimary else muted,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = status,
                    style = MiuixTheme.textStyles.footnote1,
                    color = if (ready) accent else muted,
                )
            }
            Text(
                text = summary,
                style = MiuixTheme.textStyles.body2,
                color = muted,
                modifier = Modifier.padding(top = 2.dp),
            )
            if (action != null) {
                Spacer(Modifier.height(2.dp))
                action()
            }
        }
    }
}

@Composable
private fun RowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(MiuixTheme.colorScheme.dividerLine),
    )
}
