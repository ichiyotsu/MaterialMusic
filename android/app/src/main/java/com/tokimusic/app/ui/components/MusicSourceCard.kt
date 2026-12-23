package com.tokimusic.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.ui.theme.LocalTokiSheetGlass
import com.tokimusic.app.ui.theme.tokiSheetButtonGlass

/** One consistent settings card for each built-in or imported music source. */
@Composable
internal fun MusicSourceCard(
    title: String,
    enabled: Boolean,
    canToggle: Boolean,
    onToggle: (Boolean) -> Unit,
    icon: (@Composable () -> Unit)? = null,
    beta: Boolean = false,
    statusNote: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalTokiSheetGlass.current
    val shape = MaterialTheme.shapes.extraLarge
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            .then(if (glass != null) {
                Modifier.tokiSheetButtonGlass(glass.hazeState, glass.veilColor, shape)
            } else Modifier),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (glass != null) androidx.compose.ui.graphics.Color.Transparent
                else MaterialTheme.colorScheme.surfaceContainer,
            contentColor = glass?.contentColor ?: MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icon?.invoke()
                Column(Modifier.weight(1f)) {
                    if (beta) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TokiText(title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium)
                            BetaBadge()
                        }
                    } else {
                        TokiText(title, style = MaterialTheme.typography.titleMedium)
                    }
                    val status = stringResource(if (enabled) R.string.settings_source_enabled else R.string.settings_source_disabled)
                    TokiText(
                        if (statusNote == null) status else "$status · $statusNote",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                TokiSwitch(
                    checked = enabled,
                    enabled = canToggle,
                    onCheckedChange = onToggle,
                    modifier = Modifier.semantics { contentDescription = title },
                )
            }
            content()
        }
    }
}

/** Decorative leading icon; the button text is the accessible label. */
@Composable
internal fun SourceActionIcon(image: ImageVector) {
    Icon(image, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
}
