package com.kernel.hyperperfsaver.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kernel.hyperperfsaver.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * An editorial note from the developer, opened from the bottom of [SpecialThanksPage].
 */
@Composable
fun DeveloperNotesPage(
    shellPadding: PaddingValues,
    onBack: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val backdrop = rememberBlurBackdrop()

    HyperPage(
        title = stringResource(R.string.developer_notes_title),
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
        item(key = "developerNotes", contentType = "card") {
            Column(modifier = Modifier.fillMaxWidth()) {
                CardSegment(
                    isFirst = true,
                    isLast = true,
                    outerBottomPadding = 12.dp,
                    insidePadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        IconTile(
                            icon = AppIcons.profile,
                            size = 46.dp,
                            iconSize = 24.dp,
                            cornerRadius = 16.dp,
                            tint = MiuixTheme.colorScheme.onPrimaryContainer,
                            backgroundColor = MiuixTheme.colorScheme.primaryContainer,
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.developer_notes_p1),
                                style = MiuixTheme.textStyles.title3,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.developer_notes_p2),
                                style = MiuixTheme.textStyles.body1,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MiuixTheme.colorScheme.dividerLine),
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        IconTile(
                            icon = AppIcons.frameRateLimit,
                            size = 46.dp,
                            iconSize = 24.dp,
                            cornerRadius = 16.dp,
                            tint = MiuixTheme.colorScheme.onPrimaryContainer,
                            backgroundColor = MiuixTheme.colorScheme.primaryContainer,
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.developer_notes_p3),
                                style = MiuixTheme.textStyles.title3,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.developer_notes_p3_body),
                                style = MiuixTheme.textStyles.body1,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                CardSegment(
                    isFirst = true,
                    isLast = true,
                    outerBottomPadding = 16.dp,
                    insidePadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                    color = MiuixTheme.colorScheme.primaryContainer,
                    contentColor = MiuixTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        text = stringResource(R.string.developer_notes_p4),
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}
