package com.tokimusic.app.ui.playlists
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material3.*
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.tokimusic.app.data.model.*
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.R
import com.tokimusic.app.data.playlistFavoriteKey
import com.tokimusic.app.player.DetailPlayButtonState
import com.tokimusic.app.player.detailPlayButtonState
import com.tokimusic.app.player.nextModeAfterSingleButtonTap
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.LOCAL_DOWNLOAD_PLAYLIST_ID
import com.tokimusic.app.ui.LOCAL_NETEASE_PLAYLIST_ID
import com.tokimusic.app.ui.LOCAL_QQ_PLAYLIST_ID
import com.tokimusic.app.ui.components.DetailPlayControls
import com.tokimusic.app.ui.components.DetailInfoHeader
import com.tokimusic.app.ui.components.detailTrackItems
import com.tokimusic.app.ui.components.rememberSongIndexWidth
import com.tokimusic.app.ui.components.ArtistTapTarget
import com.tokimusic.app.ui.components.DetailScaffold
import com.tokimusic.app.ui.components.DetailSongRow
import com.tokimusic.app.ui.components.isCurrentOf
import com.tokimusic.app.ui.components.DetailTitle
import com.tokimusic.app.ui.components.formatTotalDurationMs
import com.tokimusic.app.ui.components.resolveArtistTapAt
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.detailPagePalette
import com.tokimusic.app.ui.theme.rememberCoverColors
import com.tokimusic.app.ui.theme.rememberOpenedPlaylistArtwork
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.home.MemoryDetailCover

/**
 * 歌单详情（第二轮第 8/9/10 项；第三轮第 4/5/6/7 项重排）：
 * - 标题区三行：小标题（作者）→ 大标题（headlineMedium 28sp Bold）→
 *   纯图标胶囊播放键（左）+ “<x 首 · x 分 y 秒>”（右）；颜色按封面亮度
 *   自适应（亮封面深字 / 暗封面白字）。总时长 = 全部曲目时长求和。
 * - 进页时封面占视口 1/4、完整显示；向上滑时封面按滚动距离等量收起，
 *   标题行滑出后封面高度为 0，歌单接管全页。标题行滑出可视区后，悬浮
 *   标题以淡入 + 上移动画出现（见 TokiMusicApp 的 detailHeaderVisible），
 *   返回 chip 一直显示（第 5 项）。
 * - 每日推荐 / 私人雷达是虚拟歌单（id -1/-2）：不调用歌单详情接口，
 *   直接用主页已加载的歌曲拼出（第 4 项）。
 * - 全页颜色封面自适应：页面背景是封面渐变（上端→下端→深色主题色，
 *   0.1.12 起底部不再是纯黑，而是封面下端色的加深——与播放器同源），
 *   上下淡出色跟随渐变。
 * - 0.1.12：播放控制行 = 随机播放 squircle + 大号白色播放 pill +
 *   收藏星星；曲目统计移到控制行下方做描述行；歌曲行包进半透明圆角卡片。
 * - 0.1.13 第 25 项：播放控制行 = 白色大播放 pill（左）+ 顺序播放 /
 *   随机播放（右）；收藏星星移到顶栏右侧（onFavoriteAction 上报）。
 * - 0.1.13 第 12 项：歌曲行底色改莫奈色系（按歌单 id 稳定取色）。
 */
@Composable fun PlaylistDetailScreen(
    vm: AppViewModel,
    playlistId: Long,
    bottomPadding: Dp,
    onTitle: (String) -> Unit,
    onHeaderVisible: (Boolean) -> Unit = {},
    // Round 3 item 12: song-row artist names open the artist page.
    onOpenArtist: (Long) -> Unit = {},
    // 0.1.15 第 2 项：QQ 歌单里歌曲的歌手按 mid 进 QQ 歌手页。
    onOpenQqArtist: (String) -> Unit = {},
    // 0.1.13 第 25 项：向外层报告收藏态（顶栏右侧显示星星图标按钮）——
    // (是否已收藏, 切换)；无详情时报告 null。
    onFavoriteAction: (Pair<Boolean, () -> Unit>?) -> Unit = {},
    // Root only enables tablet layout on landscape tablets.
    pad: Boolean = false,
    // 2026-12-11 第 1 项：向根层上报本页封面取色（顶栏返回/收藏钮与
    // MiniPlayer 的主题色）；批次 A 第 3 项起恒上报（无封面/回退
    // 暖棕也按页面渐变同源色上报，不再有无主题色页）。
    onCoverColors: (com.tokimusic.app.ui.theme.CoverColors?) -> Unit = {},
    // 批次 A 第 4 项：列表离顶状态上报（顶栏悬浮件淡阴影）。
    onScrolledChange: (Boolean) -> Unit = {},
    onShowDownloadStatus: (Playlist, Int) -> Unit,
) {
    var detail by remember { mutableStateOf<Pair<Playlist, List<Song>>?>(null) }
    var loadError by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }
    // 第 6 项：加歌 / 删歌成功后 AppViewModel  bump playlistVersion，这里重新拉取。
    val playlistVersion by vm.playlistVersion.collectAsState()
    val home by vm.home.collectAsState()
    val memoryMonth = com.tokimusic.app.player.Retrospective.monthKeyOfPlaylist(playlistId)
    val memoryCounts = memoryMonth?.let { home.retrospectiveCounts[it] }.orEmpty()
    val artistScope = rememberCoroutineScope()
    val missingArtist = stringResource(R.string.memory_artist_unavailable)
    val memoryTracks = memoryMonth?.let { month -> home.retrospectives.firstOrNull { it.first == month }?.second }
    val profile by vm.profile.collectAsState()
    // 0127 第 9 条：虚拟歌单名在组合作用域先解析（LaunchedEffect 里不能调 stringResource）。
    val dailyLabel = stringResource(R.string.playlist_daily)
    val radarLabel = stringResource(R.string.playlist_radar)
    LaunchedEffect(playlistId, reloadKey, playlistVersion, memoryTracks) {
        loadError = false
        // 第三轮第 4 项：虚拟歌单（每日推荐 -1 / 私人雷达 -2）不调用任何
        // 歌单详情接口，直接用主页已加载的歌曲拼出歌单。
        // 0.1.15 第 15 项：QQ 每日推荐 -3 / QQ 私人雷达 -4 同款
        // （主页已加载的 QQ 列表；creatorName 标 QQ 音乐，source 标 QQ）。
        if (playlistId == -1L || playlistId == -2L || playlistId == -3L || playlistId == -4L) {
            val songs = when (playlistId) {
                -1L -> vm.home.value.daily
                -2L -> vm.home.value.radar
                -3L -> vm.home.value.qqDaily
                else -> vm.home.value.qqRadar
            }
            val name = when (playlistId) {
                // 0.1.18 第 8 项：QQ 两张卡改名 Daily 30 / For You；
                // 网易云 -1/-2 仍叫每日推荐 / 私人雷达。
                -3L -> "Daily 30"
                -4L -> "For You"
                -1L -> dailyLabel
                else -> radarLabel
            }
            val isQq = playlistId == -3L || playlistId == -4L
            detail = Playlist(
                id = playlistId,
                name = name,
                coverUrl = songs.firstOrNull()?.picUrl ?: "",
                trackCount = songs.size,
                creatorName = if (isQq) "QQMusic" else "NeteaseMusic",
                source = if (isQq) MusicSource.QQ else MusicSource.NETEASE,
            ) to songs
        } else {
            detail = runCatching { vm.playlistDetail(playlistId) }.onFailure { loadError = true }.getOrNull()
        }
    }
    val (pl, tracks) = detail ?: (Playlist(playlistId, stringResource(R.string.common_loading)) to emptyList())
    // 0.1.21 播放门控的展示侧：源开关 / 本地登记变化时重算每首的
    // 不可播标注；可播子集保持原序（播放全部 / 点播都只走子集，
    // 被挡的歌不进队列，也不会在队列里触发联网取址）。
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    val localKeys by vm.localKeys.collectAsState()
    val blockedLabels = remember(tracks, neteaseEnabled, qqEnabled, localKeys) {
        tracks.map { vm.songBlockedLabel(it) }
    }
    val playableTracks = remember(tracks, blockedLabels) {
        tracks.filterIndexed { i, _ -> blockedLabels[i] == null }
    }
    // 0.1.21：大播放钮跟随播放状态——队列来源键与本页歌单 id 对上
    // 才跟随（判定纯函数 detailPlayButtonState，PlayerController）。
    val playerState by vm.player.state.collectAsState()
    val detailButtonState = detailPlayButtonState(
        playerState.sourceKey, "playlist:$playlistId", playerState.isPlaying, playerState.queue.isEmpty(),
    )
    // 第 6 项：自己的歌单 = creator 是当前登录用户；虚拟歌单（creatorId 0）
    // 和“我喜欢的音乐”（取消喜欢走 /like，不走删歌接口）不算。
    val isOwnPlaylist = pl.creatorId != 0L && pl.creatorId == profile?.uid && !pl.name.contains("喜欢的音乐")
    LaunchedEffect(pl.name) { onTitle(pl.name) }
    val artworkHint = rememberOpenedPlaylistArtwork(playlistId)
    val paletteUrl = detail?.first?.coverUrl?.takeIf(String::isNotBlank) ?: artworkHint
    val imageCoverColors = rememberCoverColors(playlistId, paletteUrl, placeholderUrl = artworkHint)
    // 2026-12-11 第 1 项：封面主题色板；批次 A 第 3 项起恒有
    // （detailPagePalette），同时上报根层供顶栏与 MiniPlayer 使用。
    val lightMode = !LocalDarkTheme.current
    val coverColors = memoryMonth?.let { month ->
        val artwork = com.tokimusic.app.player.Retrospective.coverColors(month, darkTheme = !lightMode)
        com.tokimusic.app.ui.theme.CoverColors(artwork.first(), artwork.last())
    } ?: imageCoverColors
    val pagePalette = detailPagePalette(coverColors, lightMode)
    val detailTheme = pagePalette.controls
    LaunchedEffect(coverColors) {
        onCoverColors(coverColors)
    }
    // 2026-12-11 第 2 项：长按行内展开（单开一首；滚动/点行收起）。
    var expandedIndex by remember(tracks) { mutableStateOf<Int?>(null) }
    val downloadProgressMap by vm.downloadProgress.collectAsState()
    val downloadedEntries by vm.downloadedPlaylists.collectAsState()
    val likedIds by vm.likedIds.collectAsState()
    val indexWidth = rememberSongIndexWidth(tracks.size)
    val totalMs = tracks.sumOf { it.durationMs }
    val count = if (tracks.isNotEmpty()) tracks.size else pl.trackCount
    // 0.1.12：收藏态与播放模式（控制行用）。
    val favoriteIds by vm.favoritePlaylistIds.collectAsState()
    val subscribedIds by vm.subscribedPlaylistIds.collectAsState()
    val playMode by vm.player.playMode.collectAsState()
    // 0.1.13 第 25 项：收藏移到顶栏——详情 / 收藏态变化时向外层报告
    // (是否已收藏, 切换)，顶栏右侧显示星星图标按钮（见 TokiMusicApp）。
    // 0.1.17 第 3 项：收藏态 = 本地收藏 || 服务端已订阅——资料库“我收藏
    // 的歌单”里的歌单进详情页不再显示未收藏。QQ 的订阅态只在 QQ 资料库
    // 里才知道，进 QQ 详情时若还没拉过就拉一次（loadQqLibrary 未加载时
    // 才请求，已加载/未登录时是空操作）。
    val isFavDetail = detail?.let { playlistFavoriteKey(it.first.source, it.first.id) in favoriteIds || playlistFavoriteKey(it.first.source, it.first.id) in subscribedIds } ?: false
    LaunchedEffect(detail?.first?.source) {
        if (detail?.first?.source == MusicSource.QQ) vm.loadQqLibrary()
    }
    LaunchedEffect(detail, isFavDetail) {
        onFavoriteAction(if (detail == null) null else isFavDetail to { vm.toggleFavoritePlaylist(pl) })
    }
    // 0.1.12：页面背景渐变底部改封面下端色（深色主题色，不再是纯黑，
    // 与参考图的“渐变到底部变暗”同款；封面缺失时 rememberCoverColors
    // 已回退默认底色）。
    // 0.1.12：页面背景渐变底部改封面下端色（深色主题色，不再是纯黑；
    // 封面缺失时 rememberCoverColors 已回退默认底色）——渐变在脚手架里。
    // 0.1.18 第 18 项：外壳改用与歌手页共用的 DetailScaffold（渐变 + 折叠
    // 封面 + 标题块 + 底部淡出 + 悬浮标题联动）；歌曲行改 DetailSongRow——
    // 行底色从 surfaceContainer 统一成 coverColors.onCoverButtonBg()，
    // 小圆角 4dp → 8dp；行间 4dp / 页边 16dp / 大圆角 20dp 不变。
    val memoryArtwork: (@Composable BoxScope.() -> Unit)? =
        if (memoryMonth != null) {
            { MemoryDetailCover(coverColors.top, Modifier.matchParentSize()) }
        } else null
    DetailScaffold(
        coverUrl = pl.coverUrl,
        coverArtwork = memoryArtwork,
        coverName = pl.name,
        palette = pagePalette,
        bottomFadeHeight = 32.dp,
        compactTitleInset = if (pad) 24.dp else 16.dp,
        bottomPadding = bottomPadding,
        onHeaderVisible = onHeaderVisible,
        onScrolledChange = onScrolledChange,
        onListScrolling = { expandedIndex = null },
        loadError = loadError && detail == null,
        errorContent = {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TokiText(stringResource(R.string.playlist_load_failed), style = MaterialTheme.typography.titleMedium, color = detailTheme.title)
                TokiText(stringResource(R.string.common_check_network_retry), style = MaterialTheme.typography.bodyMedium, color = detailTheme.titleDim)
                FilledTonalButton(onClick = { reloadKey++ }, Modifier.height(56.dp)) { TokiText(stringResource(R.string.common_retry)) }
            }
        },
        titleBlock = {
            val dlProgress = downloadProgressMap[vm.downloadProgressKey(pl)]
            val dlState = remember(pl, downloadedEntries, localKeys, dlProgress) { vm.playlistDownloadState(pl) }
            val canDownloadPlaylist = (pl.source == MusicSource.NETEASE || pl.source == MusicSource.QQ) &&
                tracks.isNotEmpty()
            DetailInfoHeader(
                wide = pad,
                codesignPlaylist = true,
                info = {
                    DetailTitle(pl.name, detailTheme.title)
                    if (pl.creatorName.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        TokiText(
                            pl.creatorName,
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(pl.creatorName),
                            color = detailTheme.titleDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                controls = if (tracks.isNotEmpty()) {
                    {
                        DetailPlayControls(
                            playMode = playMode,
                            // 批次 A 第 2 项：顺序/下载钮走主题强档。
                            modeButtonBg = detailTheme.containerStrong,
                            modeIconTint = detailTheme.onContainer,
                            playButtonBg = detailTheme.accent,
                            playIconTint = detailTheme.accentOn,
                            buttonState = detailButtonState,
                            onPlayAll = {
                                if (detailButtonState == DetailPlayButtonState.Play) {
                                    vm.playPlaylist(playableTracks, pl, shuffle = false)
                                } else {
                                    vm.player.toggle()
                                }
                            },
                            onToggleMode = { vm.player.setPlayMode(nextModeAfterSingleButtonTap(playMode)) },
                            onDownload = if (canDownloadPlaylist) {
                                {
                                    // 第 6 项：未在下载且未下完才启动下载；
                                    // 无论哪种状态都打开状态查看。
                                    if (dlProgress == null &&
                                        dlState != com.tokimusic.app.data.local.PlaylistDownloadState.DOWNLOADED
                                    ) {
                                        vm.downloadPlaylist(pl, tracks)
                                    }
                                    onShowDownloadStatus(pl, tracks.size)
                                }
                            } else {
                                null
                            },
                            downloadIcon = when {
                                dlProgress != null -> Icons.Rounded.Downloading
                                dlState == com.tokimusic.app.data.local.PlaylistDownloadState.DOWNLOADED -> Icons.Rounded.Check
                                else -> Icons.Rounded.Download
                            },
                            downloadInProgress = dlProgress != null,
                        )
                    }
                } else null,
                metadata = {
                    TokiText(
                        stringResource(R.string.playlist_count_duration, count, formatTotalDurationMs(totalMs)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = detailTheme.titleDim,
                    )
                    if (pl.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        TokiText(
                            pl.description,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(pl.description),
                            color = detailTheme.titleDim,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
            )
        },
        listContent = {
            if (detail != null && tracks.isEmpty()) {
                item {
                    TokiText(
                        when {
                            memoryMonth != null -> stringResource(R.string.home_music_memory_no_details)
                            playlistId == LOCAL_NETEASE_PLAYLIST_ID || playlistId == LOCAL_QQ_PLAYLIST_ID || playlistId == LOCAL_DOWNLOAD_PLAYLIST_ID -> stringResource(R.string.playlist_no_imported)
                            vm.isSourceDisabled(pl.source) -> stringResource(R.string.playlist_no_cached)
                            else -> stringResource(R.string.common_no_songs)
                        },
                        Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = detailTheme.titleDim,
                    )
                }
            }
            detailTrackItems(tracks, wide = pad) { song, i, segmentIndex, segmentSize ->
                DetailSongRow(
                    song, i, tracks.size,
                    indexWidth = indexWidth,
                    segmentIndex = segmentIndex,
                    segmentSize = segmentSize,
                    rowBackground = coverColors.onCoverButtonBg(),
                    onOpenArtist = {},
                    onOpenArtistAt = if (memoryMonth != null) { index ->
                        artistScope.launch {
                            when (val target = vm.retrospectiveArtistTarget(song, index)) {
                                is ArtistTapTarget.Netease -> onOpenArtist(target.id)
                                is ArtistTapTarget.Qq -> onOpenQqArtist(target.mid)
                                ArtistTapTarget.Unsupported -> vm.showMessage(missingArtist)
                            }
                        }
                    } else { index -> resolveArtistTapAt(song, index, onOpenArtist, onOpenQqArtist) },
                    // 2026-12-11 第 2 项：长按行内展开三按钮，不再直弹面板。
                    onLongPress = { expandedIndex = if (expandedIndex == i) null else i },
                    dimmed = blockedLabels[i] != null,
                    dimmedLabel = blockedLabels[i],
                    expanded = expandedIndex == i,
                    liked = song.id in likedIds,
                    isCurrent = song.isCurrentOf(playerState.current),
                    isPlaying = playerState.isPlaying,
                    theme = detailTheme,
                    trailingText = memoryCounts[song.source to song.id]?.let { stringResource(R.string.library_play_count, it) },
                    onAddToPlaylist = { expandedIndex = null; vm.openAddSongToPlaylist(song) },
                    onToggleLike = { vm.toggleLike(song.id) },
                    onPlayAction = {
                        expandedIndex = null
                        val at = playableTracks.indexOf(song)
                        if (at >= 0) vm.play(playableTracks, at, pl.name, sourceKey = "playlist:$playlistId")
                    },
                    onClick = {
                        if (expandedIndex == i) {
                            expandedIndex = null
                        } else {
                            expandedIndex = null
                            val playableIndex = playableTracks.indexOf(song)
                            if (playableIndex >= 0) vm.play(playableTracks, playableIndex, pl.name, sourceKey = "playlist:$playlistId")
                        }
                    },
                )
            }
        },
    )
}
