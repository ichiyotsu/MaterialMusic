package com.tokimusic.app.ui.albums

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tokimusic.app.data.model.Album
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.R
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.data.model.qqAlbumId
import com.tokimusic.app.ui.AppViewModel
import androidx.compose.runtime.collectAsState
import com.tokimusic.app.ui.components.SongRow
import com.tokimusic.app.ui.components.isCurrentOf
import com.tokimusic.app.ui.components.formatTotalDurationMs
import com.tokimusic.app.ui.components.resolveArtistTapAt
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.detailPagePalette
import com.tokimusic.app.ui.theme.TokiPlayKey
import com.tokimusic.app.ui.theme.TokiPlayKeyIcon
import com.tokimusic.app.ui.theme.rememberCoverColors
import com.tokimusic.app.ui.components.TokiText

/**
 * 专辑详情页（第三轮第 12 项，用户定：歌手页专辑行点进专辑详情页）：
 * 与歌单详情同款视觉语言——封面占视口 1/4（固定，不折叠）、标题区三行
 * （歌手小标题 → 专辑大标题 → 纯图标胶囊播放键 + 曲目统计）、歌曲列表
 * （SongRow，点按播放，歌手名点进歌手页）。标题行滑出后悬浮标题出现；
 * 加载失败有空态与重试（与歌单详情一致）。
 */
@Composable
fun AlbumDetailScreen(
    vm: AppViewModel,
    albumId: Long,
    bottomPadding: Dp,
    onTitle: (String) -> Unit,
    onHeaderVisible: (Boolean) -> Unit = {},
    onOpenArtist: (Long) -> Unit,
    // 0.1.15 第 2 项：QQ 专辑页（qqMid 非空时走 QQ 分支：详情与
    // 歌曲都从 QqClient 取；QQ 模式下 albumId 传 0L 占位）。
    qqMid: String? = null,
    onOpenQqArtist: (String) -> Unit = {},
    // 2026-12-11 第 1 项：上报封面取色给根层（顶栏/MiniPlayer 主题色）；
    // 批次 A 第 3 项起恒上报。
    onCoverColors: (com.tokimusic.app.ui.theme.CoverColors?) -> Unit = {},
    // 批次 A 第 4 项：列表离顶状态上报（顶栏悬浮件淡阴影）。
    onScrolledChange: (Boolean) -> Unit = {},
    // 批次 D Pad 4：专辑页此前无 Pad 分栏（恒手机单列），现同
    // 统一 4:6 模板；topPadding = 板块停靠顶（顶栏高）。
    pad: Boolean = false,
    topPadding: Dp = 0.dp,
) {
    var detail by remember { mutableStateOf<Pair<Album, List<Song>>?>(null) }
    var loadError by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }
    // QQ 专辑的歌手 mid（专辑头返回，供歌手名点进 QQ 歌手页）。
    var qqSingerMid by remember { mutableStateOf("") }
    val isQq = qqMid != null
    LaunchedEffect(albumId, qqMid, reloadKey) {
        loadError = false
        // 0.1.21：本页源已关闭（含本地模式）时不加载——零联网，停在错误页（可返回）。
        if (vm.isSourceDisabled(if (isQq) MusicSource.QQ else MusicSource.NETEASE)) {
            loadError = true
            return@LaunchedEffect
        }
        if (isQq) {
            val qqDetail = runCatching { vm.qqClient.qqAlbumDetail(qqMid!!) }
                .onFailure { loadError = true }.getOrNull()
            if (qqDetail != null) {
                detail = qqDetail.album to qqDetail.songs
                qqSingerMid = qqDetail.singerMid
            } else {
                loadError = true
            }
        } else {
            // A failed load is an error page with a retry, never Demo data.
            detail = runCatching { vm.api.albumDetail(albumId) }.onFailure { loadError = true }.getOrNull()
        }
    }
    val loadingLabel = stringResource(R.string.common_loading)
    val (album, tracks) = detail ?: (Album(albumId, loadingLabel) to emptyList())
    LaunchedEffect(album.name) {
        onTitle(album.name)
        // 本轮（0124）第 13 项：专辑页浏览记入口味训练信号（折算到专辑歌手）。
        if (album.name != loadingLabel && album.artistText.isNotBlank()) {
            vm.recordAlbumView(album.artistText.substringBefore(" / ").substringBefore(","))
        }
    }
    val coverColors = rememberCoverColors(if (isQq) qqAlbumId(qqMid!!) else albumId, album.coverUrl)
    val lightMode = !LocalDarkTheme.current
    val pagePalette = detailPagePalette(coverColors, lightMode)
    val detailTheme = pagePalette.controls
    LaunchedEffect(coverColors) {
        onCoverColors(coverColors)
    }
    val playerState by vm.player.state.collectAsState()
    val likedIds by vm.likedIds.collectAsState()
    val playMode by vm.player.playMode.collectAsState()
    var expandedIndex by remember(tracks) { mutableStateOf<Int?>(null) }
    val totalMs = tracks.sumOf { it.durationMs }
    val count = if (tracks.isNotEmpty()) tracks.size else album.trackCount
    // 2026-12-11 第 11 项：专辑页迁入统一「详情页」模板
    // （DetailScaffold，与歌单/歌手同一骨架）：折叠封面、标题块、
    // 播放行（播放/顺序模式，玻璃+莫奈主题色）、行内展开歌曲行。
    com.tokimusic.app.ui.components.DetailScaffold(
        coverUrl = album.coverUrl,
        coverName = album.name,
        palette = pagePalette,
        pad = pad,
        padListTopPadding = topPadding,
        bottomFadeHeight = 32.dp,
        bottomPadding = bottomPadding,
        onHeaderVisible = onHeaderVisible,
        onScrolledChange = onScrolledChange,
        loadError = loadError && detail == null,
        errorContent = {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TokiText(stringResource(R.string.album_load_failed), style = MaterialTheme.typography.titleMedium, color = detailTheme.title)
                TokiText(stringResource(R.string.common_check_network_retry), style = MaterialTheme.typography.bodyMedium, color = detailTheme.titleDim)
                FilledTonalButton(onClick = { reloadKey++ }, Modifier.height(56.dp)) { TokiText(stringResource(R.string.common_retry)) }
            }
        },
        onListScrolling = { expandedIndex = null },
        titleBlock = {
            val albumArtistId = tracks.firstOrNull()?.artists?.firstOrNull()?.id
            val qqArtistMidForTap = if (isQq) {
                qqSingerMid.takeIf { it.isNotBlank() }
                    ?: tracks.firstOrNull()?.artists?.firstOrNull()?.mid?.takeIf { it.isNotBlank() }
            } else null
            val artistClickable = if (isQq) qqArtistMidForTap != null else albumArtistId != null
            if (album.artistText.isNotBlank()) {
                TokiText(
                    album.artistText,
                    style = MaterialTheme.typography.titleSmall,
                    color = detailTheme.titleDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (artistClickable) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (isQq) onOpenQqArtist(qqArtistMidForTap!!)
                            else onOpenArtist(albumArtistId!!)
                        }
                    } else Modifier,
                )
                Spacer(Modifier.height(4.dp))
            }
            com.tokimusic.app.ui.components.DetailTitle(
                album.name,
                detailTheme.title,
            )
            Spacer(Modifier.height(16.dp))
            if (tracks.isNotEmpty()) {
                com.tokimusic.app.ui.components.DetailPlayControls(
                    playMode = playMode,
                    // 批次 A 第 2 项：顺序钮走主题强档（专辑页无下载钮）。
                    modeButtonBg = detailTheme.containerStrong,
                    modeIconTint = detailTheme.onContainer,
                    playButtonBg = detailTheme.accent,
                    playIconTint = detailTheme.accentOn,
                    onPlayAll = { vm.play(tracks, 0, album.name) },
                    onToggleMode = {
                        vm.player.setPlayMode(
                            com.tokimusic.app.player.nextModeAfterSingleButtonTap(playMode),
                        )
                    },
                )
                Spacer(Modifier.height(12.dp))
            }
            TokiText(
                stringResource(R.string.playlist_count_duration, count, formatTotalDurationMs(totalMs)),
                style = MaterialTheme.typography.bodyMedium,
                color = detailTheme.titleDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        listContent = {
            if (detail != null && tracks.isEmpty()) {
                item {
                    TokiText(
                        stringResource(R.string.common_no_songs),
                        Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = detailTheme.titleDim,
                    )
                }
            }
            itemsIndexed(tracks) { i, song ->
                com.tokimusic.app.ui.components.DetailSongRow(
                    song, i, tracks.size,
                    rowBackground = coverColors.onCoverButtonBg(),
                    onOpenArtist = {},
                    onOpenArtistAt = { index -> resolveArtistTapAt(song, index, onOpenArtist, onOpenQqArtist) },
                    onLongPress = { expandedIndex = if (expandedIndex == i) null else i },
                    expanded = expandedIndex == i,
                    liked = song.id in likedIds,
                    isCurrent = song.isCurrentOf(playerState.current),
                    isPlaying = playerState.isPlaying,
                    theme = detailTheme,
                    onAddToPlaylist = { expandedIndex = null; vm.openAddSongToPlaylist(song) },
                    onToggleLike = { vm.toggleLike(song.id) },
                    onPlayAction = {
                        expandedIndex = null
                        vm.play(tracks, i, album.name)
                    },
                    onClick = {
                        expandedIndex = null
                        vm.play(tracks, i, album.name)
                    },
                )
            }
        },
    )
}
