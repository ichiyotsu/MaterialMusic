@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.tokimusic.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.tokimusic.app.ui.pressDim
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.material.icons.rounded.MoreVert
import com.tokimusic.app.ui.expressive.Artwork
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.resolveArtistTapAt
import com.tokimusic.app.ui.components.Avatar
import com.tokimusic.app.ui.components.PlaylistCard
import com.tokimusic.app.ui.components.SongRow
import com.tokimusic.app.ui.components.isCurrentOf
import com.tokimusic.app.ui.components.SourceBadge
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.ui.components.sourceBadgeBackground
import com.tokimusic.app.ui.components.sourceBadgeIconColor
import com.tokimusic.app.ui.components.TokiText

/** 搜索结果类型筛选（0.1.20 第 11 项）：单曲 / 歌单 / 歌手 / 歌词。 */
enum class SearchFilter(@androidx.annotation.StringRes val labelRes: Int) {
    Songs(R.string.search_tab_songs),
    Playlists(R.string.search_tab_playlists),
    Artists(R.string.search_tab_artists),
    Lyrics(R.string.search_tab_lyrics),
}

internal fun SearchFilter.icon(): ImageVector = when (this) {
    SearchFilter.Songs -> Icons.Rounded.MusicNote
    SearchFilter.Playlists -> Icons.Rounded.QueueMusic
    SearchFilter.Artists -> Icons.Rounded.Person
    SearchFilter.Lyrics -> Icons.Rounded.Lyrics
}

/**
 * Only submitted queries enter this second-level page. The editing surface and
 * its keyboard remain in a separate window over the existing destination.
 */
@Composable
fun SearchResultsPage(
    vm: AppViewModel,
    query: String,
    filter: SearchFilter,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onEdit: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenArtist: (Long) -> Unit,
    onOpenQqArtist: (String) -> Unit,
    showQueryHeader: Boolean = true,
) {
    val home by vm.home.collectAsState()
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    val source by vm.searchSource.collectAsState()
    val playback by vm.player.state.collectAsState()
    val both = neteaseEnabled && qqEnabled
    val songContext = stringResource(R.string.search_results)
    val lyricContext = stringResource(R.string.search_lyric_search)
    val unsupportedArtist = stringResource(R.string.search_qq_artist_unsupported)
    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topPadding + 8.dp, bottom = bottomPadding + 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showQueryHeader) item {
            ListItem(headlineContent = { Text(query) }, supportingContent = { Text(stringResource(filter.labelRes)) }, leadingContent = { Icon(Icons.Rounded.Search, null) }, modifier = Modifier.clickable(onClick = onEdit))
        }
        if (both) item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 12.dp)) {
                FilterChip(source == MusicSource.NETEASE, { vm.setSearchSource(MusicSource.NETEASE) }, { Text("NeteaseMusic") })
                FilterChip(source == MusicSource.QQ, { vm.setSearchSource(MusicSource.QQ) }, { Text("QQMusic") })
            }
        }
        when {
            home.localMode -> item { Text(stringResource(R.string.search_local_mode_note), Modifier.padding(16.dp)) }
            home.searching -> item { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(24.dp)); Spacer(Modifier.width(12.dp)); Text(stringResource(R.string.search_searching))
            } }
            filter == SearchFilter.Songs || (filter == SearchFilter.Lyrics && source != MusicSource.QQ) -> {
                val songs = if (filter == SearchFilter.Lyrics) home.searchLyricResults else home.searchResults
                if (songs.isEmpty()) item { Text(stringResource(R.string.search_no_results), Modifier.padding(16.dp)) }
                items(songs) { song ->
                    val localKeys by vm.localKeys.collectAsState()
                    val blocked = remember(song, neteaseEnabled, qqEnabled, localKeys) { vm.songBlockedLabel(song) }
                    val play: () -> Unit = {
                        val queue = songs.filter { vm.songBlockedLabel(it) == null }
                        val index = queue.indexOf(song)
                        if (index >= 0) vm.play(queue, index, if (filter == SearchFilter.Lyrics) lyricContext else songContext)
                    }
                    val current = song.isCurrentOf(playback.current)
                    Surface(onClick = play, enabled = blocked == null, color = if (current) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text(song.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = {
                                Column {
                                    Text(blocked ?: song.artistText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (both) Text(if(song.source == MusicSource.QQ) "QQMusic" else "NeteaseMusic", style = MaterialTheme.typography.labelSmall)
                                }
                            },
                            leadingContent = { Artwork(song.picUrl, Modifier.size(52.dp)) },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (current && playback.isPlaying) Icon(Icons.Rounded.PlayArrow, null)
                                    if (song.artists.isNotEmpty()) {
                                        var artistsOpen by remember { mutableStateOf(false) }
                                        Box {
                                            IconButton(onClick = { artistsOpen = true }) { Icon(Icons.Rounded.Person, stringResource(R.string.app_artist)) }
                                            DropdownMenu(artistsOpen, { artistsOpen = false }) {
                                                song.artists.forEachIndexed { i, artist ->
                                                    DropdownMenuItem(text = { Text(artist.name) }, onClick = { artistsOpen = false; resolveArtistTapAt(song, i, onOpenArtist, onOpenQqArtist) })
                                                }
                                            }
                                        }
                                    }
                                    IconButton(onClick = { vm.openSongActions(song) }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.player_more)) }
                                }
                            },
                        )
                    }
                }
            }
            filter == SearchFilter.Playlists -> {
                if (home.searchPlaylists.isEmpty()) item { Text(stringResource(R.string.search_no_results), Modifier.padding(16.dp)) }
                items(home.searchPlaylists) { playlist ->
                    Surface(onClick = { onOpenPlaylist(playlist.id) }, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        ListItem(colors = ListItemDefaults.colors(containerColor = Color.Transparent), headlineContent = { Text(playlist.name) },
                            supportingContent = { Text(if (both) (if(playlist.source == MusicSource.QQ) "QQMusic" else "NeteaseMusic") else playlist.creatorName) },
                            leadingContent = { Artwork(playlist.coverUrl, Modifier.size(64.dp)) })
                    }
                }
            }
            filter == SearchFilter.Artists -> {
                if (home.searchArtists.isEmpty() && home.searchQqArtists.isEmpty()) item { Text(stringResource(R.string.search_no_results), Modifier.padding(16.dp)) }
                items(home.searchArtists) { artist ->
                    Surface(onClick = { onOpenArtist(artist.id) }, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        ListItem(colors = ListItemDefaults.colors(containerColor = Color.Transparent), headlineContent = { Text(artist.name) },
                            supportingContent = if(both) ({ Text("NeteaseMusic") }) else null,
                            leadingContent = { Artwork(artist.picUrl, Modifier.size(52.dp)) })
                    }
                }
                items(home.searchQqArtists) { artist ->
                    Surface(onClick = { if (artist.mid.isNotBlank()) onOpenQqArtist(artist.mid) else vm.showMessage(unsupportedArtist) }, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        ListItem(colors = ListItemDefaults.colors(containerColor = Color.Transparent), headlineContent = { Text(artist.name) },
                            supportingContent = if(both) ({ Text("QQMusic") }) else null,
                            leadingContent = { Artwork(artist.picUrl, Modifier.size(52.dp)) })
                    }
                }
            }
            else -> item {
                Text(stringResource(R.string.search_qq_lyrics_unsupported), Modifier.padding(16.dp))
                if (neteaseEnabled) TextButton(onClick = { vm.setSearchSource(MusicSource.NETEASE) }) { Text(stringResource(R.string.search_with_source, "NeteaseMusic")) }
            }
        }
    }
}

@Composable
private fun SearchHint(text: String) {
    TokiText(
        text,
        Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** 图二卡片区：圆角大卡（宽封顶居中、veil 底），内部分组行 + 分隔线。 */
@Composable
private fun SearchCard(color: Color, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(color)
                .padding(vertical = 8.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun EmptyResultHint() {
    TokiText(
        stringResource(R.string.search_no_results),
        Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * 40dp 圆形源图标（搜索源切换）：选中 = 源品牌色实底 + 白色源标，
 * 未选 = 容器色 + 半透明源标。0.1.20 第 11 项起放在搜索页顶栏右侧
 * （TokiMusicApp trailing 槽），双源都开时才出现。
 */
@Composable
fun SearchSourceButton(source: MusicSource, selected: Boolean, onClick: () -> Unit) {
    val tint = sourceBadgeBackground(source)
    val iconRes = when (source) {
        MusicSource.NETEASE -> R.drawable.ic_source_netease
        MusicSource.QQ -> R.drawable.ic_source_qq
        MusicSource.YOUTUBEMUSIC -> R.drawable.ic_local_music
        MusicSource.LOCAL -> R.drawable.ic_local_music
    }
    val label = when (source) {
        MusicSource.NETEASE -> "NeteaseMusic"
        MusicSource.QQ -> "QQMusic"
        MusicSource.YOUTUBEMUSIC -> "YouTubeMusic"
        MusicSource.LOCAL -> "Device"
    }
    Box(
        Modifier.size(40.dp).clip(CircleShape)
            .background(if (selected) tint else MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = stringResource(R.string.search_with_source, label),
            tint = if (selected) sourceBadgeIconColor(source) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}
