package com.kernel.hyperperfsaver.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kernel.hyperperfsaver.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private const val PAGE_COUNT = 3

/**
 * Static horizontal insets for a rail-mode page: half a rail on each side, so the page is
 * narrower than the window by exactly one rail width and centred. The shell translates the page
 * by half a rail when the rail expands (draw phase only), which keeps the page layout stable for
 * the whole morph instead of relaying it out on every frame.
 */
private class RailPageInsets(private val start: Dp, private val end: Dp) : WindowInsets {
    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int =
        with(density) { (if (layoutDirection == LayoutDirection.Ltr) start else end).roundToPx() }

    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int =
        with(density) { (if (layoutDirection == LayoutDirection.Ltr) end else start).roundToPx() }

    override fun getTop(density: Density): Int = 0

    override fun getBottom(density: Density): Int = 0
}

@Composable
fun HyperPerfSaverApp() {
    MiuixTheme(controller = remember { ThemeController(ColorSchemeMode.System) }) {
        val context = LocalContext.current
        var onboardingDone by rememberSaveable {
            mutableStateOf(UiPreferences.isOnboardingCompleted(context))
        }
        AnimatedContent(
            targetState = onboardingDone,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                fadeIn(tween(320, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(220, easing = FastOutLinearInEasing))
            },
            label = "onboardingGate",
        ) { completed ->
            if (completed) {
                HyperPerfSaverShell(
                    onRestartOnboarding = {
                        UiPreferences.setOnboardingCompleted(context, false)
                        onboardingDone = false
                    },
                )
            } else {
                OnboardingScreen(
                    onFinished = {
                        UiPreferences.setOnboardingCompleted(context, true)
                        onboardingDone = true
                    },
                )
            }
        }
    }
}

@Composable
private fun HyperPerfSaverShell(onRestartOnboarding: () -> Unit = {}) {
    val shellBackdrop = rememberBlurBackdrop()
    val pagerState = rememberPagerState(initialPage = 0) { PAGE_COUNT }
    val railState = rememberGlassNavigationRailState()
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val safeInsets = WindowInsets.systemBars
        .union(WindowInsets.captionBar)
        .union(WindowInsets.displayCutout)
    val availableWidth = windowInfo.containerSize.width -
        safeInsets.getLeft(density, layoutDirection) -
        safeInsets.getRight(density, layoutDirection)
    val useNavigationRail = availableWidth >= with(density) { 840.dp.roundToPx() }
    val railWidth = GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth
    val railWidthPx = with(density) { railWidth.roundToPx() }
    val halfRailWidthPx = railWidthPx / 2
    val safeLeft = safeInsets.getLeft(density, layoutDirection)
    val safeRight = safeInsets.getRight(density, layoutDirection)
    val pageRailInsets = remember(useNavigationRail, safeLeft, safeRight, halfRailWidthPx, density) {
        if (!useNavigationRail) {
            null
        } else {
            RailPageInsets(
                start = with(density) { (safeLeft + halfRailWidthPx).toDp() },
                end = with(density) { (safeRight + halfRailWidthPx).toDp() },
            )
        }
    }
    val pageContentWidthPx = windowInfo.containerSize.width - safeLeft - safeRight -
        (if (useNavigationRail) railWidthPx else 0)
    val wideContent = useNavigationRail &&
        pageContentWidthPx >= with(density) { 720.dp.roundToPx() }
    var selectedPage by rememberSaveable { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    var navJob by remember { mutableStateOf<Job?>(null) }
    var navToken by remember { mutableIntStateOf(0) }
    var isNavigating by remember { mutableStateOf(false) }
    var specialThanks by rememberSaveable { mutableStateOf(false) }
    var developerNotes by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = specialThanks) {
        if (developerNotes) {
            developerNotes = false
        } else {
            specialThanks = false
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { current ->
            if (!isNavigating) selectedPage = current
        }
    }

    fun selectPage(page: Int) {
        val settled = pagerState.currentPage == page &&
                pagerState.currentPageOffsetFraction == 0f
        if (page == selectedPage && settled) return
        navJob?.cancel()
        val token = ++navToken
        selectedPage = page
        isNavigating = true
        navJob = scope.launch {
            try {
                pagerState.springAnimateToPage(page)
            } finally {
                if (token == navToken) {
                    isNavigating = false
                    selectedPage = pagerState.currentPage
                }
            }
        }
    }

    val tabRefresh = stringResource(R.string.tab_refresh_rate)
    val tabJoyose = stringResource(R.string.tab_joyose)
    val tabAbout = stringResource(R.string.tab_about)
    val navigationItems = remember(tabRefresh, tabJoyose, tabAbout) {
        listOf(
            GlassNavigationItem(
            icon = AppIcons.refresh,
                label = tabRefresh,
            ),
            GlassNavigationItem(
            icon = AppIcons.tune,
                label = tabJoyose,
            ),
            GlassNavigationItem(
            icon = AppIcons.info,
                label = tabAbout,
            ),
        )
    }
    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = PagerNavigationSpringSpec,
    )
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val navBarAlpha by animateFloatAsState(
        targetValue = if (specialThanks) 0f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "navigationBarAlpha",
    )
    val navBarTranslation by animateDpAsState(
        targetValue = if (specialThanks) 72.dp else 0.dp,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "navigationBarTranslation",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MiuixTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                if (!useNavigationRail) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 36.dp, vertical = 4.dp)
                            .graphicsLayer {
                                alpha = navBarAlpha
                                translationY = navBarTranslation.toPx()
                            }
                            .then(if (specialThanks) Modifier.clearAndSetSemantics {} else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlassNavigationBar(
                            items = navigationItems,
                            selectedIndex = selectedPage,
                            onSelect = { page -> if (!specialThanks) selectPage(page) },
                            backdrop = shellBackdrop,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        ) { innerPadding ->
            val pagePadding = if (useNavigationRail) {
                PaddingValues(bottom = navBarBottom)
            } else {
                innerPadding
            }
            val pageTitleAlpha: () -> Float = remember(railState, useNavigationRail) {
                { if (useNavigationRail) railState.progress else 1f }
            }
            CompositionLocalProvider(
                LocalHyperPageTitleAlpha provides pageTitleAlpha,
                LocalHyperWideContent provides wideContent,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (shellBackdrop != null) Modifier.layerBackdrop(shellBackdrop) else Modifier),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        flingBehavior = flingBehavior,
                        beyondViewportPageCount = 2,
                        overscrollEffect = null,
                    ) { page ->
                        CompositionLocalProvider(LocalHyperPageRailInsets provides pageRailInsets) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (pageRailInsets != null) {
                                            translationX = halfRailWidthPx * railState.progress
                                        }
                                    },
                            ) {
                                val selected = pagerState.currentPage == page
                                when (page) {
                                    0 -> AppsPage(shellPadding = pagePadding, isSelected = selected)
                                    1 -> JoyosePage(shellPadding = pagePadding, isSelected = selected)
                                    else -> AboutPage(
                                        shellPadding = pagePadding,
                                        onOpenSpecialThanks = {
                                            developerNotes = false
                                            specialThanks = true
                                        },
                                        onRestartOnboarding = onRestartOnboarding,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (useNavigationRail) {
            GlassNavigationRail(
                items = navigationItems,
                selectedIndex = selectedPage,
                onSelect = { page -> if (!specialThanks) selectPage(page) },
                backdrop = shellBackdrop,
                modifier = Modifier
                    .windowInsetsPadding(safeInsets)
                    .then(if (specialThanks) Modifier.clearAndSetSemantics {} else Modifier),
                state = railState,
                style = rememberClearGlassPopupStyle(),
                material = rememberClearGlassMaterial().copy(blurRadius = 12.dp),
                defaultWindowInsetsPadding = false,
                expandContentDescription = stringResource(R.string.nav_rail_expand),
                collapseContentDescription = stringResource(R.string.nav_rail_collapse),
            )
        }
        AnimatedVisibility(
            visible = specialThanks,
            enter = slideInHorizontally(
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                initialOffsetX = { it },
            ) + fadeIn(animationSpec = tween(durationMillis = 220)),
            exit = slideOutHorizontally(
                animationSpec = tween(durationMillis = 280, easing = FastOutLinearInEasing),
                targetOffsetX = { it },
            ) + fadeOut(animationSpec = tween(durationMillis = 180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.surface)
                    .pointerInput(Unit) { detectTapGestures { } },
            ) {
                AnimatedContent(
                    targetState = developerNotes,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        (
                            fadeIn(tween(durationMillis = 240)) +
                                slideInHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 280,
                                        easing = FastOutSlowInEasing,
                                    ),
                                    initialOffsetX = { it / 6 },
                                )
                            ) togetherWith (
                            fadeOut(tween(durationMillis = 180)) +
                                slideOutHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 220,
                                        easing = FastOutLinearInEasing,
                                    ),
                                    targetOffsetX = { -it / 8 },
                                )
                            )
                    },
                    label = "developerNotesPage",
                ) { notesOpen ->
                    if (notesOpen) {
                        DeveloperNotesPage(
                            shellPadding = PaddingValues(bottom = navBarBottom),
                            onBack = { developerNotes = false },
                        )
                    } else {
                        SpecialThanksPage(
                            shellPadding = PaddingValues(bottom = navBarBottom),
                            onBack = {
                                developerNotes = false
                                specialThanks = false
                            },
                            onOpenDeveloperNotes = { developerNotes = true },
                        )
                    }
                }
            }
        }
    }
}
