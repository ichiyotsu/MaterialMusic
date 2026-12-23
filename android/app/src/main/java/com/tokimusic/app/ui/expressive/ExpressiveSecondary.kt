@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.tokimusic.app.ui.expressive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.model.Playlist
import com.tokimusic.app.ui.components.SongActionsContext
import com.tokimusic.app.ui.components.formatDuration

@Composable
internal fun ExpressiveOnboarding(
    neteaseEnabled: Boolean, qqEnabled: Boolean, lightMode: Boolean,
    onSourceChange: (Boolean, Boolean) -> Unit, onLightModeChange: (Boolean) -> Unit,
    onFinish: () -> Unit,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var netease by rememberSaveable { mutableStateOf(neteaseEnabled) }
    var qq by rememberSaveable { mutableStateOf(qqEnabled) }
    val title = listOf(R.string.onboarding_welcome, R.string.onboarding_sources, R.string.onboarding_appearance, R.string.onboarding_done)[step]
    val description = listOf(R.string.onboarding_welcome_desc, R.string.onboarding_sources_desc, R.string.onboarding_appearance_desc, R.string.onboarding_done_desc)[step]
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (step > 0) IconButton(onClick = { step-- }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.onboarding_previous)) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onFinish) { Text(stringResource(R.string.onboarding_skip)) }
            }
            Column(Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(when(step) { 1 -> Icons.Rounded.LibraryMusic; 2 -> Icons.Rounded.Palette; 3 -> Icons.Rounded.Check; else -> Icons.Rounded.MusicNote },
                        null, Modifier.padding(24.dp).size(48.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Text(stringResource(title), style = MaterialTheme.typography.displaySmallEmphasized, modifier = Modifier.semantics { heading() })
                Text(stringResource(description), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (step == 1) {
                    ListItem(headlineContent = { Text("NeteaseMusic") }, trailingContent = { Switch(netease, { netease = it; onSourceChange(it, qq) }) })
                    ListItem(headlineContent = { Text("QQMusic") }, trailingContent = { Switch(qq, { qq = it; onSourceChange(netease, it) }) })
                }
                if (step == 2) ListItem(headlineContent = { Text(stringResource(R.string.onboarding_light_mode)) }, trailingContent = { Switch(lightMode, onLightModeChange) })
            }
            LinearProgressIndicator(progress = { (step + 1) / 4f }, modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth())
            Button(onClick = { if (step == 3) onFinish() else step++ }, modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(top = 16.dp).heightIn(min = 56.dp)) {
                Text(stringResource(if (step == 3) R.string.onboarding_start else R.string.onboarding_next))
            }
        }
    }
}

private enum class SheetPage { Actions, Add, About }

@Composable
internal fun ExpressiveSongActions(
    context: SongActionsContext, liked: Boolean, myPlaylists: List<Playlist>,
    onDismiss: () -> Unit, onToggleLike: () -> Unit, onAddToPlaylist: (Playlist) -> Unit,
    onRemoveFromPlaylist: () -> Unit, onDownload: (() -> Unit)? = null, onOpenAlbum: (() -> Unit)? = null,
) {
    val song = context.song
    var step by remember(song.id, context.startWithAdd) { mutableStateOf(if (context.startWithAdd) SheetPage.Add else SheetPage.Actions) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                ListItem(headlineContent = { Text(song.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { Text(song.artistText) }, leadingContent = { Artwork(song.picUrl, Modifier.size(64.dp)) })
            }
            when (step) {
                SheetPage.Actions -> {
                    item {
                        ListItem(headlineContent = { Text(stringResource(if (liked) R.string.sheet_favorited else R.string.sheet_favorite)) },
                            leadingContent = { Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null) }, modifier = Modifier.clickable(onClick = onToggleLike))
                    }
                    item { ListItem(headlineContent = { Text(stringResource(R.string.sheet_add)) }, leadingContent = { Icon(Icons.Rounded.PlaylistAdd, null) }, modifier = Modifier.clickable { step = SheetPage.Add }) }
                    item { ListItem(headlineContent = { Text(stringResource(R.string.sheet_about)) }, leadingContent = { Icon(Icons.Rounded.Info, null) }, modifier = Modifier.clickable { step = SheetPage.About }) }
                    if (onDownload != null) item { ListItem(headlineContent = { Text(stringResource(R.string.sheet_download_song)) }, leadingContent = { Icon(Icons.Rounded.FileDownload, null) }, modifier = Modifier.clickable(onClick = onDownload)) }
                    if (context.isOwnPlaylist) item { ListItem(headlineContent = { Text(stringResource(R.string.sheet_delete), color = MaterialTheme.colorScheme.error) }, leadingContent = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) }, modifier = Modifier.clickable(onClick = onRemoveFromPlaylist)) }
                }
                SheetPage.Add -> {
                    item { SecondarySheetHeader(R.string.sheet_add_to_playlist) { step = SheetPage.Actions } }
                    if (myPlaylists.isEmpty()) item { Text(stringResource(R.string.sheet_no_created_playlists), style = MaterialTheme.typography.bodyMedium) }
                    items(myPlaylists) { pl -> ListItem(headlineContent = { Text(pl.name) }, supportingContent = { Text(stringResource(R.string.common_song_count, pl.trackCount)) }, leadingContent = { Artwork(pl.coverUrl, Modifier.size(48.dp)) }, modifier = Modifier.clickable { onAddToPlaylist(pl) }) }
                }
                SheetPage.About -> {
                    item { SecondarySheetHeader(R.string.sheet_about) { step = SheetPage.Actions } }
                    item { ListItem(headlineContent = { Text(song.name) }, overlineContent = { Text(stringResource(R.string.sheet_field_title)) }) }
                    item { ListItem(headlineContent = { Text(song.artistText.ifBlank { "—" }) }, overlineContent = { Text(stringResource(R.string.sheet_field_artist)) }) }
                    item { ListItem(headlineContent = { Text(song.albumName.ifBlank { "—" }) }, overlineContent = { Text(stringResource(R.string.sheet_field_album)) }, modifier = if (onOpenAlbum != null) Modifier.clickable(onClick = onOpenAlbum) else Modifier) }
                    item { ListItem(headlineContent = { Text(if (song.durationMs > 0) formatDuration(song.durationMs) else "—") }, overlineContent = { Text(stringResource(R.string.sheet_field_duration)) }) }
                }
            }
        }
    }
}

@Composable
private fun SecondarySheetHeader(title: Int, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back)) }
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
    }
}
