package com.kernel.hyperperfsaver.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal val LocalHyperPageTitleAlpha = compositionLocalOf<() -> Float> { { 1f } }

/**
 * True when the page content area (excluding the expanded navigation rail) is wide enough
 * for the two-column / dashboard-style layout used on tablets.
 */
internal val LocalHyperWideContent = compositionLocalOf { false }

/**
 * Start inset that keeps page content clear of the expanded glass navigation rail.
 *
 * Pages consume it inside their own scaffold (instead of shrinking the pager's viewport) so
 * offscreen pages can keep their last layout while the rail morphs.
 */
internal val LocalHyperPageRailInsets = compositionLocalOf<WindowInsets?> { null }

@Composable
fun rememberBlurBackdrop(): LayerBackdrop? {
    return if (!isRuntimeShaderSupported()) {
        null
    } else {
        rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    }
}

@Composable
fun Modifier.pageScrollModifiers(scrollBehavior: ScrollBehavior): Modifier {
    val state = scrollBehavior.state
    val onOffsetChanged: (Float) -> Unit = remember(state) { { state.overscrollOffset = it } }
    return this
        .scrollEndHaptic()
        .overScrollVertical(onOffsetChanged = onOffsetChanged)
        .nestedScroll(scrollBehavior.nestedScrollConnection)
        .fillMaxHeight()
}

@Composable
fun pageContentPadding(
    innerPadding: PaddingValues,
    outerPadding: PaddingValues,
    extraTop: Dp = 0.dp,
    extraBottom: Dp = 0.dp,
): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    val top = maxOf(innerPadding.calculateTopPadding(), outerPadding.calculateTopPadding()) + extraTop
    val bottom = maxOf(innerPadding.calculateBottomPadding(), outerPadding.calculateBottomPadding()) + extraBottom
    val start = maxOf(
        innerPadding.calculateStartPadding(layoutDirection),
        outerPadding.calculateStartPadding(layoutDirection),
    )
    val end = maxOf(
        innerPadding.calculateEndPadding(layoutDirection),
        outerPadding.calculateEndPadding(layoutDirection),
    )
    return PaddingValues(start = start, top = top, end = end, bottom = bottom)
}

/**
 * Shared page scaffold: glass top bar, backdrop-recorded content and an overlay slot kept outside
 * the recorded layer. [shellPadding] carries the bottom bar inset reported by the app shell.
 *
 * [backdrop] records the page content for glass components (top bar, dropdown popups, dialogs and
 * bottom sheets). Pages that use glass overlays create it with [rememberBlurBackdrop] and pass the
 * same instance here, so popups can sample the page behind them.
 *
 * [navigationIcon] is forwarded to the glass top bar; secondary pages use it for a back button.
 *
 * [extraTop] adds space between the collapsing large title and the first list item. Pages whose
 * first item is a card (instead of a search field) use it to give the header room to breathe.
 */
@Composable
fun HyperPage(
    title: String,
    shellPadding: PaddingValues,
    snackbarHostState: SnackbarHostState,
    backdrop: LayerBackdrop? = rememberBlurBackdrop(),
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    overlay: @Composable () -> Unit = {},
    extraTop: Dp = 0.dp,
    content: LazyListScope.() -> Unit,
) {
    // Keep the callbacks/specs stable so MiuixScrollBehavior's internal remember isn't invalidated
    // on every recomposition of the page.
    val canScroll = remember { { true } }
    val snapAnimationSpec = remember { spring<Float>(stiffness = 2500f) }
    val titleAlpha = LocalHyperPageTitleAlpha.current
    val railInsets = LocalHyperPageRailInsets.current
    val scrollBehavior = MiuixScrollBehavior(
        canScroll = canScroll,
        snapAnimationSpec = snapAnimationSpec,
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .then(if (railInsets != null) Modifier.windowInsetsPadding(railInsets) else Modifier),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            GlassTopAppBar(
                title = title,
                scrollBehavior = scrollBehavior,
                backdrop = backdrop,
                expandable = true,
                progressiveBlur = true,
                titleAlpha = titleAlpha,
                navigationIcon = navigationIcon,
                actions = actions,
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
            ) {
                LazyColumn(
                    modifier = Modifier.pageScrollModifiers(scrollBehavior),
                    overscrollEffect = null,
                    contentPadding = pageContentPadding(
                        innerPadding = innerPadding,
                        outerPadding = shellPadding,
                        extraTop = extraTop,
                        extraBottom = 16.dp,
                    ),
                    content = content,
                )
            }
            overlay()
            SnackbarHost(
                state = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = shellPadding.calculateBottomPadding() + 16.dp),
            )
        }
    }
}
