package com.tokimusic.app.lx

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tokimusic.app.R
import com.tokimusic.app.ui.components.MusicSourceCard
import com.tokimusic.app.ui.components.SourceActionIcon
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LxSourceSettingsRow(store: LxSourceStore) {
    val installed by store.installed.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<LxScript?>(null) }
    var busy by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(store) { store.initialize() }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            status = null
            try {
                pending = readLxScript(context, uri)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                status = R.string.lx_bad_file
            } finally {
                busy = false
            }
        }
    }

    val source = installed
    MusicSourceCard(
        title = stringResource(R.string.lx_title),
        beta = true,
        statusNote = stringResource(R.string.lx_supported_providers_note),
        enabled = source?.enabled == true,
        canToggle = source != null && !busy,
        onToggle = { active ->
            busy = true
            scope.launch {
                try { status = if (store.setEnabled(active)) null else R.string.lx_save_failed }
                finally { busy = false }
            }
        },
    ) {
        if (source != null) {
            Text(source.script.name, style = MaterialTheme.typography.bodyMedium)
            val capabilities = source.sources.keys.joinToString(" / ") {
                if (it == "wy") "NetEase" else "QQMusic"
            }
            Text(capabilities, style = MaterialTheme.typography.bodySmall)
        } else {
            Text(stringResource(R.string.settings_source_no_import), style = MaterialTheme.typography.bodyMedium)
        }
        if (busy) Text(stringResource(R.string.lx_checking), style = MaterialTheme.typography.bodySmall)
        status?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(enabled = !busy, onClick = { open.launch(arrayOf("*/*")) }) {
                SourceActionIcon(if (source == null) Icons.Rounded.FileUpload else Icons.Rounded.SwapHoriz)
                Text(stringResource(if (source == null) R.string.lx_import else R.string.lx_replace))
            }
            if (source != null) TextButton(enabled = !busy, onClick = { deleting = true }) {
                SourceActionIcon(Icons.Rounded.DeleteOutline)
                Text(stringResource(R.string.lx_delete))
            }
        }
    }

    pending?.let { script ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.lx_trust_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(listOfNotNull(script.name, script.metadata["version"], script.metadata["author"]).joinToString(" · "))
                    Text(stringResource(R.string.lx_trust_body))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    busy = true
                    scope.launch {
                        try {
                            status = when (store.install(script)) {
                                LxInstallResult.Installed -> R.string.lx_installed
                                LxInstallResult.UnsupportedDevice -> R.string.lx_unsupported_device
                                LxInstallResult.UnsupportedScript -> R.string.lx_unsupported_script
                                LxInstallResult.SaveFailed -> R.string.lx_save_failed
                            }
                        } finally { busy = false }
                    }
                }) { Text(stringResource(R.string.lx_trust_confirm)) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(android.R.string.cancel)) } },
        )
    }
    if (deleting) AlertDialog(
        onDismissRequest = { deleting = false },
        title = { Text(stringResource(R.string.lx_delete_title)) },
        text = { Text(stringResource(R.string.lx_delete_body)) },
        confirmButton = {
            TextButton(onClick = {
                deleting = false
                busy = true
                scope.launch {
                    try { status = if (store.remove()) null else R.string.lx_save_failed }
                    finally { busy = false }
                }
            }) { Text(stringResource(R.string.lx_delete)) }
        },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text(stringResource(android.R.string.cancel)) } },
    )
}
