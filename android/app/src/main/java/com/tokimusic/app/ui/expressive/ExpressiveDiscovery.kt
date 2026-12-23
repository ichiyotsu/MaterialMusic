@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.tokimusic.app.ui.expressive

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.QueueHistoryEntry
import com.tokimusic.app.data.model.*
import com.tokimusic.app.player.Retrospective
import com.tokimusic.app.ui.AppViewModel
import java.time.LocalTime
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun DiscoveryHome(vm: AppViewModel, openPlaylist: (Long) -> Unit, openMix: () -> Unit, openLocal: () -> Unit) {
    val home by vm.home.collectAsState()
    val mine by vm.mine.collectAsState()
    val name by vm.customDisplayName.collectAsState()
    val profile by vm.profile.collectAsState()
    val queueHistory by vm.queueHistory.collectAsState()
    val displayName = name.ifBlank { profile?.nickname.orEmpty() }
    val hour = LocalTime.now().hour
    val greeting = when(hour) { in 5..11 -> R.string.material_good_morning; in 12..17 -> R.string.material_good_afternoon; else -> R.string.material_good_evening }
    val quick = (home.favoriteMix.songs + home.daily + home.qqDaily + mine.recent + home.localSongs).distinctBy { it.source to it.id }
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 168.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item {
            Text(stringResource(greeting) + if(displayName.isNotBlank()) ", $displayName!" else "!", style = MaterialTheme.typography.headlineLargeEmphasized, modifier = Modifier.semantics { heading() })
        }
        if (quick.isNotEmpty()) {
            item {
                DiscoveryHeading(stringResource(R.string.material_quick_picks))
                SongCards(quick, vm)
            }
        }
        if (home.favoriteMix.songs.isNotEmpty()) item {
            val mix = home.favoriteMix.songs
            val playable = rememberPlayable(mix, vm).playable
            ExpressiveArtworkTheme(mix.first().id, mix.first().picUrl) {
                Card(onClick = openMix, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), shape = MaterialTheme.shapes.extraLarge) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.home_mix_title), style = MaterialTheme.typography.displayMediumEmphasized)
                                Text(stringResource(R.string.common_song_count, mix.size), style = MaterialTheme.typography.titleMedium)
                            }
                            if (playable.isNotEmpty()) LargeFloatingActionButton(onClick = { if(playable.isNotEmpty()) vm.play(playable.shuffled(), 0) }, containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                                Icon(Icons.Rounded.Shuffle, stringResource(R.string.player_mode_shuffle), Modifier.size(36.dp))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            mix.take(3).forEach { Artwork(it.picUrl, Modifier.weight(1f).aspectRatio(1f)) }
                        }
                        TextButton(onClick = openMix) { Text(stringResource(R.string.home_mix_title)); Icon(Icons.AutoMirrored.Rounded.ArrowForward, null) }
                    }
                }
            }
        }
        if (!home.localMode) {
            listOf(-1L to home.daily, -3L to home.qqDaily).filter { it.second.isNotEmpty() }.forEach { (id, tracks) ->
                item { DailyCard(tracks, vm, id, openPlaylist) }
            }
        } else item {
            FilledTonalButton(onClick = openLocal) { Icon(Icons.Rounded.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.library_local)) }
        }
        if (queueHistory.isNotEmpty()) item {
            DiscoveryHeading(stringResource(R.string.material_queue_history))
            Text(stringResource(R.string.material_saved_queues, queueHistory.size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 12.dp)) {
                items(queueHistory, key = { it.recordedAt }) { entry -> QueueHistoryCard(entry, vm) }
            }
        }
        if (home.retrospectives.isNotEmpty()) item {
            DiscoveryHeading(stringResource(R.string.home_music_memory))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(home.retrospectives) { (month, tracks) ->
                    val label = stringResource(R.string.msg_retrospective_name, Retrospective.monthOf(month))
                    PlaylistVisualCard(Playlist(Retrospective.playlistId(month), label, tracks.firstOrNull()?.picUrl.orEmpty(), tracks.size, "MaterialMusic"), openPlaylist)
                }
            }
        }
        if (mine.recent.isNotEmpty()) item {
            DiscoveryHeading(stringResource(R.string.material_recent_playback))
            SpeedDialCards(mine.recent, vm)
        }
        if (home.loading) item { LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        if (home.error) item { OutlinedButton(onClick = { vm.refreshHome() }) { Text(stringResource(R.string.common_retry)) } }
    }
}

@Composable
internal fun DiscoveryExplore(vm: AppViewModel, openPlaylist: (Long) -> Unit, onMix: () -> Unit) {
    val home by vm.home.collectAsState()
    val allSongs = (home.newSongs + home.qqNewSongs + home.daily + home.qqDaily + home.radar + home.qqRadar + home.localSongs).distinctBy { it.source to it.id }
    val genres = allSongs.map { it.genre.trim() }.filter { it.isNotBlank() }.distinct().take(8)
    // Category names come only from actual source genres; no fabricated mood tags.
    var category by rememberSaveable { mutableStateOf("") }
    val picks = allSongs.filter { category.isBlank() || it.genre.equals(category, true) }
    val playlists = (home.playlists + home.qqPlaylists).distinctBy { it.source to it.id }
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 168.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(category.isBlank(), { category = "" }, { Text(stringResource(R.string.material_all)) }) }
                items(genres) { genre -> FilterChip(category == genre, { category = genre }, { Text(genre) }) }
            }
        }
        if (picks.isNotEmpty()) {
            item { DiscoveryHeading(stringResource(R.string.material_quick_picks)); SongCards(picks, vm) }
            item { DiscoveryHeading(stringResource(R.string.material_speed_dial)); SpeedDialCards(picks, vm) }
        }
        if (category.isBlank()) {
            if (home.favoriteMix.songs.isNotEmpty()) item {
                DiscoveryHeading(stringResource(R.string.home_mix_title), onMix)
                RecordMixCard(home.favoriteMix.songs, onMix)
            }
            if (playlists.isNotEmpty()) item {
                DiscoveryHeading(stringResource(R.string.home_recommend_playlists))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(playlists) { PlaylistVisualCard(it, openPlaylist) } }
            }
            if (home.qqToplist.isNotEmpty()) item {
                DiscoveryHeading(stringResource(R.string.material_charts))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(home.qqToplist) { PlaylistVisualCard(it, openPlaylist) } }
            }
            if (home.retrospectives.isNotEmpty()) item {
                DiscoveryHeading(stringResource(R.string.home_music_memory))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(home.retrospectives) { (month, tracks) ->
                        PlaylistVisualCard(Playlist(Retrospective.playlistId(month), stringResource(R.string.msg_retrospective_name, Retrospective.monthOf(month)), tracks.firstOrNull()?.picUrl.orEmpty(), tracks.size, "MaterialMusic"), openPlaylist)
                    }
                }
            }
        }
        if (picks.isEmpty() && !home.loading && playlists.isEmpty()) item { Text(stringResource(R.string.common_no_songs)) }
        if (home.loading) item { LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        if (home.error) item { OutlinedButton(onClick = { vm.refreshHome() }) { Text(stringResource(R.string.common_retry)) } }
    }
}

@Composable
private fun DiscoveryHeading(label: String, open: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineMediumEmphasized)
        if(open != null) FilledTonalIconButton(onClick = open) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, label) }
    }
}

@Composable
private fun SongCards(songs: List<Song>, vm: AppViewModel) {
    val playable = rememberPlayable(songs, vm)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = (maxWidth * 0.47f).coerceIn(152.dp, 228.dp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(songs.take(12)) { song ->
                ExpressiveArtworkTheme(song.id, song.picUrl) {
                    val index = playable.playable.indexOf(song)
                    val play: () -> Unit = { if(index >= 0) vm.play(playable.playable, index) }
                    Card(onClick = play, enabled = index >= 0, modifier = Modifier.width(width), shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Artwork(song.picUrl, Modifier.fillMaxWidth().aspectRatio(1f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                                    Text(song.name, style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(song.artistText, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                FilledIconButton(onClick = play, enabled = index >= 0) { Icon(Icons.Rounded.PlayArrow, stringResource(R.string.common_play)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedDialCards(songs: List<Song>, vm: AppViewModel) {
    val playable = rememberPlayable(songs, vm)
    BoxWithConstraints {
        val panelWidth = (maxWidth * .90f).coerceIn(260.dp, 620.dp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(songs.take(12).chunked(3)) { group ->
                Row(Modifier.width(panelWidth).height(168.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    group.firstOrNull()?.let { song ->
                        ExpressiveArtworkTheme(song.id, song.picUrl) {
                            val index = playable.playable.indexOf(song)
                            Card(onClick = { if(index >= 0) vm.play(playable.playable, index) }, enabled = index >= 0, modifier = Modifier.weight(1f).fillMaxHeight(), shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                                Artwork(song.picUrl, Modifier.fillMaxWidth().weight(1f))
                                Text(song.name, Modifier.padding(8.dp), style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (group.size > 1) Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        group.drop(1).forEach { song ->
                            ExpressiveArtworkTheme(song.id, song.picUrl) {
                                val index = playable.playable.indexOf(song)
                                Card(onClick = { if(index >= 0) vm.play(playable.playable, index) }, enabled = index >= 0, modifier = Modifier.weight(1f).fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                                    Row(Modifier.padding(6.dp).fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                        Artwork(song.picUrl, Modifier.size(54.dp))
                                        Column(Modifier.padding(start = 8.dp)) {
                                            Text(song.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmallEmphasized)
                                            Text(song.artistText, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistVisualCard(pl: Playlist, open: (Long) -> Unit) {
    ExpressiveArtworkTheme(pl.id, pl.coverUrl) {
        Card(onClick = { open(pl.id) }, modifier = Modifier.width(164.dp), shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Artwork(pl.coverUrl, Modifier.fillMaxWidth().aspectRatio(1f))
            Text(pl.name, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(pl.creatorName.ifBlank { stringResource(R.string.common_song_count, pl.trackCount) }, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun RecordMixCard(songs: List<Song>, open: () -> Unit) {
    val song = songs.firstOrNull() ?: return
    ExpressiveArtworkTheme(song.id, song.picUrl) {
        Card(onClick = open, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(song.picUrl, Modifier.size(104.dp))
                Surface(Modifier.size(94.dp), shape = CircleShape, color = MaterialTheme.colorScheme.onSurface) {
                    Box(contentAlignment = Alignment.Center) { Surface(Modifier.size(32.dp), shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {} }
                }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.home_mix_title), style = MaterialTheme.typography.headlineSmallEmphasized)
            }
        }
    }
}

@Composable
private fun DailyCard(tracks: List<Song>, vm: AppViewModel, id: Long, open: (Long) -> Unit) {
    val playable = rememberPlayable(tracks, vm)
    Card(shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_daily), style = MaterialTheme.typography.headlineMediumEmphasized)
                    Text(if(id == -1L) "NeteaseMusic" else "QQMusic")
                }
                Artwork(tracks.first().picUrl, Modifier.size(64.dp))
            }
        }
        tracks.take(3).forEach { song ->
            val index = playable.playable.indexOf(song)
            ListItem(
                headlineContent = { Text(song.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                supportingContent = { Text(song.artistText, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingContent = { Artwork(song.picUrl, Modifier.size(48.dp)) },
                trailingContent = { Row { IconButton(onClick = { if(index >= 0) vm.play(playable.playable, index) }, enabled = index >= 0) { Icon(Icons.Rounded.PlayArrow, stringResource(R.string.common_play)) }; IconButton(onClick = { vm.openSongActions(song) }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.player_more)) } } },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
        }
        TextButton(onClick = { open(id) }, modifier = Modifier.padding(10.dp)) { Text(stringResource(R.string.material_full_daily)); Icon(Icons.AutoMirrored.Rounded.ArrowForward, null) }
    }
}

@Composable
private fun QueueHistoryCard(entry: QueueHistoryEntry, vm: AppViewModel) {
    val first = entry.songs.firstOrNull() ?: return
    val canReplay = rememberPlayable(entry.songs, vm).playable.isNotEmpty()
    Card(modifier = Modifier.width(278.dp), shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(Modifier.weight(1f).aspectRatio(1f), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.Bottom) {
                        Text(entry.songs.size.toString(), style = MaterialTheme.typography.displaySmallEmphasized)
                        Text(stringResource(R.string.common_song_count, entry.songs.size), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Artwork(first.picUrl, Modifier.weight(1f).aspectRatio(1f))
            }
            Text(first.name, style = MaterialTheme.typography.headlineSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(first.artistText, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(Instant.ofEpochMilli(entry.recordedAt).atZone(ZoneId.systemDefault())), style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.replayQueueHistory(entry) }, enabled = canReplay, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PlayArrow, null); Text(stringResource(R.string.material_replay_queue))
                }
                FilledTonalIconButton(onClick = { vm.removeQueueHistory(entry) }) { Icon(Icons.Rounded.Delete, stringResource(R.string.sheet_delete)) }
            }
        }
    }
}
