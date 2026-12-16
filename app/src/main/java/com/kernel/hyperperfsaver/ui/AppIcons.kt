package com.kernel.hyperperfsaver.ui

import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ArrowDown
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.CloudFill
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.DisplayBrightness
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Notes
import top.yukonga.miuix.kmp.icon.symbol.NotesFill
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.PlaybackSpeed
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.PrivacySecurity
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Rocket
import top.yukonga.miuix.kmp.icon.symbol.Starred
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector

/**
 * Cached Miuix variable symbols used by HyperPerfSaver.
 *
 * Follows the Miuix icon hierarchy used by KernelSU Manager:
 * navigation/chrome glyphs keep the default Regular weight, content and preference glyphs use
 * Medium so they stay legible at 24.dp, and confirmation/selection marks use Max.
 */
internal object AppIcons {
    // Navigation and chrome (Regular).
    val refresh: ImageVector = MiuixIcons.Symbol.Refresh.toImageVector()
    val tune: ImageVector = MiuixIcons.Symbol.Tune.toImageVector()
    val info: ImageVector = MiuixIcons.Symbol.Info.toImageVector()
    val back: ImageVector = MiuixIcons.Symbol.ChevronBackward.toImageVector()

    // Content and preference glyphs (Medium).
    val refreshMedium: ImageVector = medium(MiuixIcons.Symbol.Refresh)
    val tuneMedium: ImageVector = medium(MiuixIcons.Symbol.Tune)
    val link: ImageVector = medium(MiuixIcons.Symbol.Link)
    val starred: ImageVector = medium(MiuixIcons.Symbol.Starred)
    val theme: ImageVector = medium(MiuixIcons.Symbol.Theme)
    val power: ImageVector = medium(MiuixIcons.Symbol.Power)
    val license: ImageVector = medium(MiuixIcons.Symbol.File)
    val permission: ImageVector = medium(MiuixIcons.Symbol.PrivacySecurity)
    val frameRateLimit: ImageVector = medium(MiuixIcons.Symbol.PlaybackSpeed)
    val brightness: ImageVector = medium(MiuixIcons.Symbol.DisplayBrightness)
    val cloudControl: ImageVector = medium(MiuixIcons.Symbol.CloudFill)
    val profile: ImageVector = medium(MiuixIcons.Symbol.Notes)
    val profileCaptured: ImageVector = medium(MiuixIcons.Symbol.NotesFill)
    val expand: ImageVector = medium(MiuixIcons.Symbol.ArrowDown)
    val copy: ImageVector = medium(MiuixIcons.Symbol.Copy)
    val delete: ImageVector = medium(MiuixIcons.Symbol.Delete)
    val play: ImageVector = medium(MiuixIcons.Symbol.Play)
    val pause: ImageVector = medium(MiuixIcons.Symbol.Pause)
    val rocket: ImageVector = medium(MiuixIcons.Symbol.Rocket)

    // Selection and completion marks.
    val checkReady: ImageVector = weighted(MiuixIcons.Symbol.Ok, SymbolWeights.Max)
    val checkPending: ImageVector = weighted(MiuixIcons.Symbol.Info, SymbolWeights.Demibold)

    private fun medium(symbol: top.yukonga.miuix.kmp.symbol.VariableSymbol): ImageVector =
        weighted(symbol, SymbolWeights.Medium)

    private fun weighted(
        symbol: top.yukonga.miuix.kmp.symbol.VariableSymbol,
        weight: Float,
    ): ImageVector = symbol.toImageVector(weight = weight)
}
