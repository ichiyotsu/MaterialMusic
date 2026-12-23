package com.tokimusic.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.tokimusic.app.ui.pressDim
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
    val bothEnabled = neteaseEnabled && qqEnabled
    val searchSource by vm.searchSource.collectAsState()
    val playerState by vm.player.state.collectAsState()
    val searchResultsContext = stringResource(R.string.search_results)
    val lyricSearchContext = stringResource(R.string.search_lyric_search)
    val qqArtistUnsupportedText = stringResource(R.string.search_qq_artist_unsupported)
    val cardColor = MaterialTheme.colorScheme.surfaceContainer
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topPadding + 12.dp, bottom = bottomPadding + 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showQueryHeader || bothEnabled) item {
            SearchCard(cardColor) {
                if (showQueryHeader) Row(
                    Modifier.fillMaxWidth().clickable(onClick = onEdit).padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                    TokiText(query, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TokiText(
                        stringResource(filter.labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (bothEnabled) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        SearchSourceButton(MusicSource.NETEASE, searchSource == MusicSource.NETEASE) {
                            vm.setSearchSource(MusicSource.NETEASE)
                        }
                        SearchSourceButton(MusicSource.QQ, searchSource == MusicSource.QQ) {
                            vm.setSearchSource(MusicSource.QQ)
                        }
                    }
                }
            }
        }
        when {
            home.localMode -> item {
                SearchCard(cardColor) {
                    SearchHint(stringResource(R.string.search_local_mode_note))
                }
            }
            home.searching -> item {
                SearchCard(cardColor) {
                    TokiText(
                        stringResource(R.string.search_searching),
                        Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            filter == SearchFilter.Songs -> {
                if (home.searchResults.isEmpty()) {
                    item { SearchCard(cardColor) { EmptyResultHint() } }
                } else {
                    item {
                        SearchCard(cardColor) {
                            home.searchResults.forEachIndexed { i, song ->
                                if (i > 0) {
                                    HorizontalDivider(
                                        Modifier.padding(start = 84.dp, end = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    )
                                }
                                SongRow(
                                    song,
                                    horizontalPadding = 16.dp,
                                    onOpenArtistAt = { resolveArtistTapAt(song, it, onOpenArtist, onOpenQqArtist) },
                                    onLongPress = { vm.openSongActions(it) },
                                    showSourceBadge = bothEnabled,
                                    isCurrent = song.isCurrentOf(playerState.current),
                                    isPlaying = playerState.isPlaying,
                                    trailingAction = {
                                        Box(
                                            Modifier.size(40.dp).clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                                .clickable { vm.play(home.searchResults, i, searchResultsContext) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.common_play), modifier = Modifier.size(24.dp))
                                        }
                                    },
                                ) { vm.play(home.searchResults, i, searchResultsContext) }
                            }
                        }
                    }
                }
            }
            filter == SearchFilter.Playlists -> {
                if (home.searchPlaylists.isEmpty()) {
                    item { SearchCard(cardColor) { EmptyResultHint() } }
                } else {
                    item {
                        LazyRow(
                            Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(home.searchPlaylists) { playlist ->
                                PlaylistCard(playlist, showSourceBadge = bothEnabled) { onOpenPlaylist(playlist.id) }
                            }
                        }
                    }
                }
            }
            filter == SearchFilter.Artists -> {
                if (home.searchArtists.isEmpty() && home.searchQqArtists.isEmpty()) {
                    item { SearchCard(cardColor) { EmptyResultHint() } }
                } else {
                    item {
                        SearchCard(cardColor) {
                            var rowIndex = 0
                            home.searchArtists.forEach { artist ->
                                if (rowIndex > 0) {
                                    HorizontalDivider(
                                        Modifier.padding(start = 84.dp, end = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    )
                                }
                                rowIndex++
                                val rowInteraction = remember { MutableInteractionSource() }
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clickable(interactionSource = rowInteraction, indication = null) { onOpenArtist(artist.id) }
                                        .pressDim(rowInteraction)
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Avatar(artist.picUrl, size = 48)
                                    TokiText(artist.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(artist.name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (bothEnabled) SourceBadge(MusicSource.NETEASE, size = 20)
                                }
                            }
                            home.searchQqArtists.forEach { artist ->
                                if (rowIndex > 0) {
                                    HorizontalDivider(
                                        Modifier.padding(start = 84.dp, end = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    )
                                }
                                rowIndex++
                                val rowInteraction = remember { MutableInteractionSource() }
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clickable(interactionSource = rowInteraction, indication = null) {
                                            if (artist.mid.isNotBlank()) onOpenQqArtist(artist.mid)
                                            else vm.showMessage(qqArtistUnsupportedText)
                                        }
                                        .pressDim(rowInteraction)
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Avatar(artist.picUrl, size = 48)
                                    TokiText(artist.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(artist.name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (bothEnabled) SourceBadge(MusicSource.QQ, size = 20)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                if (searchSource == MusicSource.QQ) {
                    item {
                        SearchCard(cardColor) {
                            SearchHint(stringResource(R.string.search_qq_lyrics_unsupported))
                            if (neteaseEnabled) {
                                TextButton(
                                    onClick = { vm.setSearchSource(MusicSource.NETEASE) },
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    TokiText(stringResource(R.string.search_with_source, "NeteaseMusic"))
                                }
                            }
                        }
                    }
                } else if (home.searchLyricResults.isEmpty()) {
                    item { SearchCard(cardColor) { EmptyResultHint() } }
                } else {
                    item {
                        SearchCard(cardColor) {
                            home.searchLyricResults.forEachIndexed { i, song ->
                                if (i > 0) {
                                    HorizontalDivider(
                                        Modifier.padding(start = 84.dp, end = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    )
                                }
                                SongRow(
                                    song,
                                    horizontalPadding = 16.dp,
                                    onOpenArtistAt = { resolveArtistTapAt(song, it, onOpenArtist, onOpenQqArtist) },
                                    onLongPress = { vm.openSongActions(it) },
                                    showSourceBadge = bothEnabled,
                                    isCurrent = song.isCurrentOf(playerState.current),
                                    isPlaying = playerState.isPlaying,
                                ) { vm.play(home.searchLyricResults, i, lyricSearchContext) }
                            }
                        }
                    }
                }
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
