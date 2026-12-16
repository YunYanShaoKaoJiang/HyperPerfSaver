package com.kernel.hyperperfsaver.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * A rounded, tinted icon tile used as a small visual anchor inside cards.
 */
@Composable
internal fun IconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    tint: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    backgroundColor: Color = MiuixTheme.colorScheme.surfaceContainerHigh,
    cornerRadius: Dp = 12.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .squircleSurface(backgroundColor, cornerRadius),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = tint,
        )
    }
}

/**
 * A compact status label, e.g. "Active" or "HyperOS 4".
 */
@Composable
internal fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MiuixTheme.colorScheme.primaryContainer,
    contentColor: Color = MiuixTheme.colorScheme.onPrimaryContainer,
) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote2,
        color = contentColor,
        maxLines = 1,
        modifier = modifier
            .squircleSurface(containerColor, 9.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

/**
 * A small key/value tile used in the Joyose status card.
 */
@Composable
internal fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MiuixTheme.colorScheme.onSurface,
    containerColor: Color = MiuixTheme.colorScheme.surfaceContainerHigh,
) {
    Column(
        modifier = modifier
            .squircleSurface(containerColor, 14.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MiuixTheme.textStyles.body1,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A plain monochrome glyph for the startAction slot of Miuix preference rows.
 */
@Composable
internal fun PreferenceGlyph(
    icon: ImageVector,
    tint: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = tint,
    )
}
