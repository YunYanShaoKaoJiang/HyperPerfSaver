package com.kernel.hyperperfsaver.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupVisuals
import top.yukonga.miuix.kmp.material.GlassBlur
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdge
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.material.GlassReflect
import top.yukonga.miuix.kmp.material.GlassRefract
import top.yukonga.miuix.kmp.material.GlassStyle
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Tuned glass built exclusively from public Miuix parameters ([GlassMaterial], [GlassStyle] and
 * [GlassPopupVisuals]); no component, shader or modifier is re-implemented here.
 *
 * [rememberClearGlassMaterial] uses thinner colour layers and a smaller blur radius than the stock
 * dialog / popup material, so more of the page behind a dialog, bottom sheet or popup stays visible
 * (a clearer, less milky glass). Pass it through the public `material` parameter of
 * [top.yukonga.miuix.kmp.glass.GlassDialog], [top.yukonga.miuix.kmp.glass.GlassBottomSheet] or
 * [rememberClearGlassPopupVisuals].
 */
@Composable
fun rememberClearGlassMaterial(): GlassMaterial {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    return remember(isDark) {
        if (isDark) {
            GlassMaterial(
                blurRadius = 42.dp,
                first = GlassColorLayer(Color(0x14000000), GlassColorBlendMode.PlusDarker),
                second = GlassColorLayer(Color(0x736C6C6C), GlassColorBlendMode.Luminosity),
                third = GlassColorLayer(Color(0x80060606), GlassColorBlendMode.SoftLight),
            )
        } else {
            GlassMaterial(
                blurRadius = 42.dp,
                first = GlassColorLayer(Color(0x05000000), GlassColorBlendMode.PlusDarker),
                second = GlassColorLayer(Color(0x73FFFFFF), GlassColorBlendMode.SoftLight),
                third = GlassColorLayer(Color(0x66FFFFFF), GlassColorBlendMode.HardLight),
            )
        }
    }
}

/**
 * A clearer [GlassStyle] for popup surfaces: wider and thicker rim geometry, stronger reflection
 * and refraction, and slightly less blur so the lensing at the silhouette is easier to notice.
 * [GlassPopupVisuals.style] is a public parameter of [GlassPopupDefaults.visuals].
 */
@Composable
fun rememberClearGlassPopupStyle(): GlassStyle = remember {
    val base = GlassDefaults.Style
    base.copy(
        inner = base.inner.copy(
            tintStrength = 0.85f,
            colorMix = 0.82f,
            alpha = 0.9f,
        ),
        edge = GlassEdge(
            width = 92f,
            pow = 2.8f,
            thickness = 130f,
            reflectOffset = 740f,
        ),
        reflect = GlassReflect(lighten = 1.4f, strength = 1.05f),
        refract = GlassRefract(ior = 3.5f),
        blur = GlassBlur(small = 28f, big = 400f),
    )
}

/**
 * Popup visuals built from [rememberClearGlassMaterial] and [rememberClearGlassPopupStyle]; pass to
 * the public `visuals` parameter of `GlassDropdownPreference` / `GlassPopup`.
 */
@Composable
fun rememberClearGlassPopupVisuals(): GlassPopupVisuals {
    val material = rememberClearGlassMaterial()
    val style = rememberClearGlassPopupStyle()
    // GlassPopupDefaults.visuals is @Composable and already remembers on its parameters.
    return GlassPopupDefaults.visuals(
        style = style,
        material = material,
        containerColor = MiuixTheme.colorScheme.surfaceContainer,
    )
}
