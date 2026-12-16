package com.kernel.hyperperfsaver.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kernel.hyperperfsaver.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Secondary page reached from the About tab: acknowledges the original project and will host
 * further credits in the future.
 */
@Composable
fun SpecialThanksPage(
    shellPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenDeveloperNotes: () -> Unit,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val backdrop = rememberBlurBackdrop()
    val urlOriginalProject = stringResource(R.string.url_original_project)
    val urlMiuix = stringResource(R.string.url_miuix)

    fun openUri(uri: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
        } catch (_: Exception) {
            // No activity can handle the link.
        }
    }

    HyperPage(
        title = stringResource(R.string.about_special_thanks),
        shellPadding = shellPadding,
        snackbarHostState = snackbarHostState,
        backdrop = backdrop,
        navigationIcon = {
            GlassIconButton(onClick = onBack) {
                Icon(
                    imageVector = AppIcons.back,
                    contentDescription = stringResource(R.string.navigate_back),
                    modifier = Modifier.size(28.dp),
                    tint = MiuixTheme.colorScheme.onSurface,
                )
            }
        },
    ) {
        item(key = "thanksProjectsTitle", contentType = "title") {
            SmallTitle(text = stringResource(R.string.thanks_projects_title))
        }
        item(key = "thanksProjectsCard", contentType = "card") {
            CardSegment(
                isFirst = true,
                isLast = true,
                outerBottomPadding = 16.dp,
            ) {
                ArrowPreference(
                    title = stringResource(R.string.thanks_original_project),
                    summary = urlOriginalProject,
                    startAction = { PreferenceGlyph(AppIcons.link) },
                    onClick = { openUri(urlOriginalProject) },
                )
            }
        }

        item(key = "thanksMiuixTitle", contentType = "title") {
            SmallTitle(text = stringResource(R.string.thanks_miuix_title))
        }
        item(key = "thanksMiuixCard", contentType = "card") {
            CardSegment(
                isFirst = true,
                isLast = true,
                outerBottomPadding = 16.dp,
            ) {
                ArrowPreference(
                    title = stringResource(R.string.thanks_miuix_library),
                    summary = urlMiuix,
                    startAction = { PreferenceGlyph(AppIcons.link) },
                    onClick = { openUri(urlMiuix) },
                )
            }
        }
        item(key = "developerNotes", contentType = "card") {
            CardSegment(
                isFirst = true,
                isLast = true,
                outerTopPadding = 16.dp,
                outerBottomPadding = 16.dp,
            ) {
                ArrowPreference(
                    title = stringResource(R.string.developer_notes_title),
                    startAction = { PreferenceGlyph(AppIcons.profile) },
                    onClick = onOpenDeveloperNotes,
                )
            }
        }
    }
}
