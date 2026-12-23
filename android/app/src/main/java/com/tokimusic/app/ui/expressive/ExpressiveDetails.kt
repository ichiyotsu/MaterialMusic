@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.tokimusic.app.ui.expressive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.model.*
import com.tokimusic.app.data.playlistFavoriteKey
import com.tokimusic.app.data.local.PlaylistDownloadState
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.home.FavoriteMixBasis
import com.tokimusic.app.player.PlayMode
import com.tokimusic.app.player.nextModeAfterSingleButtonTap
import com.tokimusic.app.ui.components.formatTotalDurationMs
import com.tokimusic.app.ui.components.resolveArtistTapAt
import com.tokimusic.app.ui.components.formatDuration
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.rememberCoverColors
import com.tokimusic.app.ui.theme.withSeedAccent
import kotlinx.coroutines.CancellationException

@Composable
internal fun ExpressivePlaylist(vm: AppViewModel, id: Long, onTitle: (String) -> Unit, onStatus: (Playlist, Int) -> Unit) {
    val home by vm.home.collectAsState()
    val version by vm.playlistVersion.collectAsState()
    val favorites by vm.favoritePlaylistIds.collectAsState()
    val subscribed by vm.subscribedPlaylistIds.collectAsState()
    val profile by vm.profile.collectAsState()
    val downloads by vm.downloadProgress.collectAsState()
    val entries by vm.downloadedPlaylists.collectAsState()
    var result by remember(id) { mutableStateOf<Pair<Playlist,List<Song>>?>(null) }
    var failure by remember(id) { mutableStateOf(false) }
    var reload by remember(id) { mutableIntStateOf(0) }
    val daily = stringResource(R.string.home_daily)
    val radar = stringResource(R.string.home_radar)
    val virtual = when (id) {
        -1L -> home.daily
        -2L -> home.radar
        -3L -> home.qqDaily
        -4L -> home.qqRadar
        else -> null
    }
    LaunchedEffect(id, version, reload, virtual) {
        failure = false
        try {
            result = if (virtual != null) Playlist(
                id, if (id == -1L || id == -3L) daily else radar, virtual.firstOrNull()?.picUrl.orEmpty(),
                trackCount = virtual.size, source = if (id == -3L || id == -4L) MusicSource.QQ else MusicSource.NETEASE,
            ) to virtual else vm.playlistDetail(id)
        } catch (cancel: CancellationException) { throw cancel } catch (_: Exception) { failure = true }
    }
    val detail = result
    LaunchedEffect(detail?.first?.name) { detail?.first?.name?.let(onTitle) }
    if (detail == null) {
        DetailLoading(failure, R.string.playlist_load_failed) { reload++ }; return
    }
    val (pl, songs) = detail
    val isOwn = pl.creatorId != 0L && pl.creatorId == profile?.uid && !pl.name.contains("喜欢的音乐")
    val key = playlistFavoriteKey(pl.source, pl.id)
    val isFav = key in favorites || key in subscribed
    val blocked = rememberPlayable(songs, vm)
    val status = vm.playlistDownloadState(pl)
    val downloadKey = vm.downloadProgressKey(pl)
    LaunchedEffect(pl.source) { if (pl.source == MusicSource.QQ) vm.loadQqLibrary() }
    ExpressiveArtworkTheme(pl.id, pl.coverUrl) {
        DetailList {
            item {
                DetailHeader(pl.coverUrl, pl.name, pl.creatorName, songs.size)
                if (pl.description.isNotBlank()) Text(pl.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 5, overflow = TextOverflow.Ellipsis)
            }
            item {
                DetailActions(blocked.playable.isNotEmpty(),
                    play = { vm.playPlaylist(blocked.playable, pl) },
                    shuffle = { vm.playPlaylist(blocked.playable, pl, shuffle = true) },
                ) {
                    FilledTonalIconToggleButton(checked = isFav, onCheckedChange = { vm.toggleFavoritePlaylist(pl) }) { Icon(if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, stringResource(R.string.player_favorite)) }
                    if (pl.source == MusicSource.NETEASE || pl.source == MusicSource.QQ) {
                        val progress = downloads[downloadKey]
                        val known = entries.any { it.playlistId == pl.id && it.source == pl.source.name }
                        FilledTonalIconButton(onClick = {
                            if (progress != null || status == PlaylistDownloadState.DOWNLOADED || known) onStatus(pl, songs.size)
                            else { vm.downloadPlaylist(pl, songs); onStatus(pl, songs.size) }
                        }, enabled = songs.isNotEmpty()) { Icon(if (status == PlaylistDownloadState.DOWNLOADED) Icons.Rounded.CheckCircle else Icons.Rounded.Download, stringResource(R.string.detail_download_status)) }
                    }
                }
            }
            detailSongRows(vm, songs, blocked, pl.name, "playlist:${pl.id}", pl.id, isOwn)
        }
    }
}

@Composable
internal fun ExpressiveAlbum(vm: AppViewModel, id: Long, mid: String?, onTitle: (String) -> Unit, onArtist: (Long) -> Unit, onQqArtist: (String) -> Unit) {
    var result by remember(id, mid) { mutableStateOf<Pair<Album,List<Song>>?>(null) }
    var qqSinger by remember(id, mid) { mutableStateOf("") }
    var reload by remember(id, mid) { mutableIntStateOf(0) }
    var failure by remember(id, mid) { mutableStateOf(false) }
    val enabledNetease by vm.neteaseEnabled.collectAsState()
    val enabledQq by vm.qqEnabled.collectAsState()
    LaunchedEffect(id, mid, reload, enabledNetease, enabledQq) {
        failure = false
        if (vm.isSourceDisabled(if (mid != null) MusicSource.QQ else MusicSource.NETEASE)) { failure = true; return@LaunchedEffect }
        try {
            result = if (mid != null) requireNotNull(vm.qqClient.qqAlbumDetail(mid)).let { d -> qqSinger = d.singerMid; d.album to d.songs }
            else vm.api.albumDetail(id)
        } catch (cancel: CancellationException) { throw cancel } catch (_: Exception) { failure = true }
    }
    val (album, songs) = result ?: run { DetailLoading(failure, R.string.album_load_failed) { reload++ }; return }
    LaunchedEffect(album.name) { onTitle(album.name); if (album.artistText.isNotBlank()) vm.recordAlbumView(album.artistText.substringBefore(" / ")) }
    val blocked = rememberPlayable(songs, vm)
    val sourceKey = if (mid == null) "album:$id" else "qqalbum:$mid"
    ExpressiveArtworkTheme(if (mid == null) id else qqAlbumId(mid), album.coverUrl) {
        DetailList {
            item {
                DetailHeader(album.coverUrl, album.name, album.artistText, songs.size)
                TextButton(onClick = {
                    val first = songs.firstOrNull()?.artists?.firstOrNull()
                    if (mid != null) (qqSinger.takeIf { it.isNotBlank() } ?: first?.mid)?.takeIf { it.isNotBlank() }?.let(onQqArtist)
                    else first?.id?.takeIf { it > 0L }?.let(onArtist)
                }, enabled = songs.isNotEmpty() || qqSinger.isNotBlank()) { Text(album.artistText) }
            }
            item { DetailActions(blocked.playable.isNotEmpty(), play = { vm.play(blocked.playable, 0, album.name, sourceKey) }, shuffle = { vm.play(blocked.playable.shuffled(), 0, album.name, sourceKey) }) {} }
            detailSongRows(vm, songs, blocked, album.name, sourceKey)
        }
    }
}

@Composable
internal fun ExpressiveArtist(vm: AppViewModel, id: Long, mid: String?, onTitle: (String) -> Unit, onAlbum: (Long) -> Unit, onQqAlbum: (String) -> Unit) {
    var artist by remember(id, mid) { mutableStateOf<Artist?>(null) }
    var tracks by remember(id, mid) { mutableStateOf<List<Song>>(emptyList()) }
    var albums by remember(id, mid) { mutableStateOf<List<Album>>(emptyList()) }
    var reload by remember(id, mid) { mutableIntStateOf(0) }
    var failure by remember(id, mid) { mutableStateOf(false) }
    var loading by remember(id, mid) { mutableStateOf(true) }
    val n by vm.neteaseEnabled.collectAsState()
    val q by vm.qqEnabled.collectAsState()
    val followed by vm.followedArtistIds.collectAsState()
    var albumsSelected by rememberSaveable(id, mid) { mutableStateOf(false) }
    var confirmUnfollow by remember { mutableStateOf(false) }
    LaunchedEffect(id, mid, reload, n, q) {
        failure = false; loading = true
        if (vm.isSourceDisabled(if (mid != null) MusicSource.QQ else MusicSource.NETEASE)) { failure = true; loading = false; return@LaunchedEffect }
        try {
            if (mid != null) {
                val d = requireNotNull(vm.qqClient.qqSingerDetail(mid) { name, image, _ -> artist = Artist(qqArtistId(mid), name, image, mid = mid) })
                artist = Artist(qqArtistId(mid), d.name, d.picUrl, musicSize = d.totalSongs, albumSize = d.albums.size, mid = mid)
                tracks = d.songs; albums = d.albums
            } else {
                val a = vm.api.artistDetail(id)
                artist = a
                tracks = try { vm.api.artistSongs(id) } catch (cancel: CancellationException) { throw cancel } catch (_: Exception) { vm.api.artistTopSongs(id) }
                albums = try { vm.api.artistAlbums(id) } catch (cancel: CancellationException) { throw cancel } catch (_: Exception) { emptyList() }
                vm.ensureFollowedArtistsLoaded()
            }
        } catch (cancel: CancellationException) { throw cancel } catch (_: Exception) { failure = true }
        finally { loading = false }
    }
    val a = artist ?: run { DetailLoading(failure, R.string.artist_load_failed) { reload++ }; return }
    LaunchedEffect(a.name) { onTitle(a.name); vm.recordArtistView(a.name) }
    val blocked = rememberPlayable(tracks, vm)
    val sourceKey = if (mid == null) "artist:$id" else "qqartist:$mid"
    ExpressiveArtworkTheme(a.id, a.picUrl) {
        DetailList {
            item {
                DetailHeader(a.picUrl, a.name, "", a.musicSize.takeIf { it > 0 } ?: tracks.size)
                if (a.briefDesc.isNotBlank()) {
                    var open by rememberSaveable { mutableStateOf(false) }
                    Text(a.briefDesc, Modifier.clickable { open = !open }, style = MaterialTheme.typography.bodyMedium, maxLines = if (open) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis)
                }
                if (loading) LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            item {
                DetailActions(blocked.playable.isNotEmpty(), play = { vm.play(blocked.playable, 0, a.name, sourceKey) }, shuffle = { vm.play(blocked.playable.shuffled(), 0, a.name, sourceKey) }) {
                    if (mid == null) FilledTonalIconToggleButton(checked = a.id in followed, onCheckedChange = { if (a.id in followed) confirmUnfollow = true else vm.toggleFollowArtist(a.id) }) {
                        Icon(if (a.id in followed) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd, stringResource(if (a.id in followed) R.string.artist_unfollow else R.string.artist_follow))
                    }
                }
            }
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(selected = !albumsSelected, onClick = { albumsSelected = false }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text(stringResource(R.string.library_songs)) }
                    SegmentedButton(selected = albumsSelected, onClick = { albumsSelected = true }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text(stringResource(R.string.library_albums)) }
                }
            }
            if (albumsSelected) items(albums.chunked(3)) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { album ->
                        ElevatedCard(onClick = { if (album.mid.isNotBlank()) onQqAlbum(album.mid) else onAlbum(album.id) }, modifier = Modifier.weight(1f)) {
                            Artwork(album.coverUrl, Modifier.fillMaxWidth().aspectRatio(1f))
                            Text(album.name, Modifier.padding(8.dp), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            } else detailSongRows(vm, tracks, blocked, a.name, sourceKey)
            if (failure) item { OutlinedButton(onClick = { reload++ }) { Text(stringResource(R.string.common_retry)) } }
        }
        if (confirmUnfollow) AlertDialog(
            onDismissRequest = { confirmUnfollow = false },
            title = { Text(stringResource(R.string.artist_unfollow_confirm, a.name)) },
            confirmButton = { TextButton(onClick = { vm.toggleFollowArtist(a.id); confirmUnfollow = false }) { Text(stringResource(R.string.common_confirm)) } },
            dismissButton = { TextButton(onClick = { confirmUnfollow = false }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
}

internal data class PlayableTracks(val playable: List<Song>, val blocked: Map<Pair<MusicSource,Long>,String?>)
@Composable
internal fun rememberPlayable(songs: List<Song>, vm: AppViewModel): PlayableTracks {
    val n by vm.neteaseEnabled.collectAsState()
    val q by vm.qqEnabled.collectAsState()
    val keys by vm.localKeys.collectAsState()
    return remember(songs, n, q, keys) {
        val labels = songs.associate { (it.source to it.id) to vm.songBlockedLabel(it) }
        PlayableTracks(songs.filter { labels[it.source to it.id] == null }, labels)
    }
}
@Composable
internal fun ExpressiveArtworkTheme(id: Long, url: String, content: @Composable () -> Unit) {
    val palette = rememberCoverColors(id, url)
    val dark = LocalDarkTheme.current
    val base = MaterialTheme.colorScheme
    val scheme = remember(base, palette.top, dark) { base.withSeedAccent(palette.top.toArgb(), dark) }
    MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MaterialTheme.motionScheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes, content = content)
}
@Composable
private fun DetailLoading(failed: Boolean, label: Int, retry: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (failed) { Text(stringResource(label), style = MaterialTheme.typography.titleLarge); OutlinedButton(onClick = retry) { Text(stringResource(R.string.common_retry)) } }
        else { CircularWavyProgressIndicator(); Text(stringResource(R.string.common_loading)) }
    }
}
@Composable
private fun DetailList(content: LazyListScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 164.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}
@Composable
private fun DetailHeader(cover: String, title: String, subtitle: String, count: Int) {
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Artwork(cover, Modifier.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(1f).align(Alignment.CenterHorizontally))
        Text(title, style = MaterialTheme.typography.headlineLargeEmphasized, modifier = Modifier.semantics { heading() })
        if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.library_liked_count, count), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable
private fun DetailActions(enabled: Boolean, play: () -> Unit, shuffle: () -> Unit, extra: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = play, enabled = enabled, modifier = Modifier.weight(1f)) { Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.common_play_all), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        FilledTonalIconButton(onClick = shuffle, enabled = enabled) { Icon(Icons.Rounded.Shuffle, stringResource(R.string.player_mode_shuffle)) }
        extra()
    }
}
private fun LazyListScope.detailSongRows(vm: AppViewModel, songs: List<Song>, state: PlayableTracks, sourceName: String, sourceKey: String, playlist: Long? = null, own: Boolean = false) {
    items(songs) { song ->
        val blocked = state.blocked[song.source to song.id]
        Surface(onClick = {
            val index = state.playable.indexOfFirst { it.source == song.source && it.id == song.id }
            if (index >= 0) vm.play(state.playable, index, sourceName, sourceKey)
        }, enabled = blocked == null, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(song.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                supportingContent = { Text(blocked ?: song.artistText, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingContent = { Artwork(song.picUrl, Modifier.size(52.dp)) },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(formatDuration(song.durationMs), style = MaterialTheme.typography.labelSmall)
                        IconButton(onClick = { vm.openSongActions(song, playlist, own) }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.player_more)) }
                    }
                },
            )
        }
    }
}

@Composable
internal fun ExpressiveMix(vm: AppViewModel, onArtist: (Long) -> Unit, onQqArtist: (String) -> Unit) {
    val home by vm.home.collectAsState()
    val player by vm.player.state.collectAsState()
    val playMode by vm.player.playMode.collectAsState()
    val liked by vm.likedIds.collectAsState()
    val mix = home.favoriteMix
    val songs = mix.songs
    val sourceKey = "mix:liked"
    val title = stringResource(R.string.home_mix_title)
    val blocked = rememberPlayable(songs, vm)
    DetailList {
        item {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(48.dp))
                    Text(title, style = MaterialTheme.typography.displaySmallEmphasized, modifier = Modifier.semantics { heading() })
                    Text("MaterialMusic", style = MaterialTheme.typography.labelLarge)
                    Text(stringResource(R.string.playlist_count_duration, songs.size, formatTotalDurationMs(songs.sumOf { it.durationMs })))
                    if (songs.isNotEmpty()) Text(when(mix.basis) {
                        FavoriteMixBasis.Genre -> stringResource(R.string.home_mix_genre_basis, mix.genre.orEmpty())
                        FavoriteMixBasis.Artist -> stringResource(R.string.home_mix_artist_basis)
                        FavoriteMixBasis.Track -> stringResource(R.string.home_mix_track_basis)
                    })
                }
            }
        }
        item {
            val active = player.sourceKey == sourceKey && player.queue.isNotEmpty()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { if(active) vm.player.toggle() else { vm.player.setPlayMode(PlayMode.Sequential); vm.play(blocked.playable, 0, title, sourceKey) } },
                    enabled = blocked.playable.isNotEmpty(), modifier = Modifier.weight(1f)) {
                    Icon(if(active && player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                    Text(stringResource(if(active && player.isPlaying) R.string.common_pause else R.string.common_play_all))
                }
                FilledTonalIconButton(onClick = { vm.player.setPlayMode(nextModeAfterSingleButtonTap(playMode)) }, enabled = blocked.playable.isNotEmpty()) {
                    Icon(when(playMode) {
                        PlayMode.Shuffle -> Icons.Rounded.Shuffle
                        PlayMode.RepeatOne -> Icons.Rounded.RepeatOne
                        PlayMode.RepeatAll -> Icons.Rounded.Repeat
                        PlayMode.Reverse -> Icons.Rounded.SwapVert
                        else -> Icons.Rounded.QueueMusic
                    }, playMode.name)
                }
            }
        }
        if (songs.isEmpty()) item { Text(stringResource(R.string.common_no_songs)) }
        items(songs) { song ->
            val disabled = blocked.blocked[song.source to song.id]
            Surface(onClick = { val i = blocked.playable.indexOf(song); if (i >= 0) vm.play(blocked.playable, i, title, sourceKey) },
                enabled = disabled == null, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(song.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { Text(disabled ?: song.artistText, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingContent = { Artwork(song.picUrl, Modifier.size(52.dp)) },
                    trailingContent = { Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalIconToggleButton(song.id in liked, { vm.toggleLike(song.id) }) {
                            Icon(if(song.id in liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, stringResource(R.string.player_favorite))
                        }
                        var menu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.player_more)) }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.sheet_add)) }, onClick = { menu = false; vm.openAddSongToPlaylist(song) })
                                song.artists.forEachIndexed { i, artist ->
                                    DropdownMenuItem(text = { Text(artist.name) }, onClick = { menu = false; resolveArtistTapAt(song, i, onArtist, onQqArtist) })
                                }
                                DropdownMenuItem(text = { Text(stringResource(R.string.player_more)) }, onClick = { menu = false; vm.openSongActions(song) })
                            }
                        }
                    } },
                )
            }
        }
    }
}
