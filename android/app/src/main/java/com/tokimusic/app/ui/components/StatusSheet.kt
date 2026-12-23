package com.tokimusic.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.model.Playlist
import com.tokimusic.app.ui.AppViewModel
import dev.chrisbanes.haze.HazeState

/** Read-only status and detail panels use the same sheet as the app's other actions. */
@Composable
internal fun TokiStatusSheet(
    icon: ImageVector,
    title: String,
    onDismiss: () -> Unit,
    hazeState: HazeState? = null,
    subtitle: String? = null,
    closeLabel: String = stringResource(R.string.settings_close),
    content: @Composable ColumnScope.() -> Unit,
) {
    TokiSheetContainer(onDismiss = onDismiss, hazeState = hazeState) {
        Column(
            Modifier.fillMaxWidth().semantics { paneTitle = title },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    icon, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Column(Modifier.weight(1f)) {
                    TokiText(title, style = MaterialTheme.typography.titleLarge)
                    if (subtitle != null) {
                        TokiText(
                            subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            content()
            FilledTonalButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End).padding(top = 4.dp),
            ) { TokiText(closeLabel) }
        }
    }
}

/** Observe the actual download job, whether the sheet was opened before or after completion. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun PlaylistDownloadStatusSheet(
    vm: AppViewModel,
    playlist: Playlist,
    trackCount: Int,
    onDismiss: () -> Unit,
) {
    val downloads by vm.downloadProgress.collectAsState()
    val results by vm.downloadResults.collectAsState()
    val entries by vm.downloadedPlaylists.collectAsState()
    val key = vm.downloadProgressKey(playlist)
    val progress = downloads[key]
    val result = results[key]
    // Also observe the local entry table: a completed job and the offline entry can
    // be published independently, and a user may reopen the sheet without a job result.
    val downloadedCount = entries.firstOrNull { it.source == playlist.source.name && it.playlistId == playlist.id }?.trackUris?.size ?: 0
    val downloading = progress != null
    val done = progress?.done ?: result?.done ?: 0
    val total = progress?.total ?: result?.total ?: trackCount
    val failed = progress?.failed ?: result?.failed ?: 0
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            androidx.compose.material3.Text(stringResource(R.string.detail_download_status), style = MaterialTheme.typography.headlineSmall)
            androidx.compose.material3.Text(playlist.name, style = MaterialTheme.typography.bodyLarge)
        if (downloading) {
            val progressModifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            if (total > 0) {
                LinearProgressIndicator(
                    progress = { (done.toFloat() / total).coerceIn(0f, 1f) },
                    modifier = progressModifier,
                )
            } else {
                LinearProgressIndicator(modifier = progressModifier)
            }
        }
        androidx.compose.material3.Text(
            when {
                downloading -> stringResource(R.string.playlist_downloading, done, total)
                failed > 0 -> stringResource(R.string.detail_download_partial, done, total, failed)
                done > 0 -> stringResource(R.string.detail_download_complete, done)
                else -> stringResource(R.string.playlist_downloaded, downloadedCount)
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        if (downloading && failed > 0) {
            androidx.compose.material3.Text(
                stringResource(R.string.detail_download_failed_count, failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
            FilledTonalButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { androidx.compose.material3.Text(stringResource(R.string.settings_close)) }
        }
    }
}
