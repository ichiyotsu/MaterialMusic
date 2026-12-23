package com.tokimusic.app.ui.explore

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.GridCellBounds
import com.tokimusic.app.ui.components.PlaylistCard
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.gridCellWidthDp
import com.tokimusic.app.ui.home.NewSongsGrid
import com.tokimusic.app.ui.home.NewSongsSourceLabel
import com.tokimusic.app.ui.home.interleavePlaylists
import com.tokimusic.app.ui.homeRecommendGridHeightDp
import com.tokimusic.app.ui.homeRecommendPlaylistVisibleCount
import com.tokimusic.app.ui.theme.tokiPageColor

/**
 * 探索页（2026-12-11 大改版 Phase A 新增一级区）：承接原主页的
 * 推荐歌单 / 推荐新歌与原媒体库的最近添加，三区块自上而下。
 * 排版借 PixelMusic 内容页（横向封面卡片带、大圆角、标题
 * SemiBold 单行、间距 6/10/14/18/22 的「+2」节奏），玻璃与
 * 字体维持 Toki 现状；三源行为与迁移前一致（不新增 QQ/YT 块，
 * 推荐歌单两源交错、新歌分源、最近添加为网易云我的歌单）。
 * 数据与主页共用 loadHome，下拉刷新同路。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun ExploreScreen(
    vm: AppViewModel,
    topPadding: Dp,
    bottomPadding: Dp,
    onOpenPlaylist: (Long) -> Unit,
    // 最近添加走 LibraryRecent 来源（Pad 1:4:5 封面栏数据即此列表）。
    onOpenRecentPlaylist: (Long) -> Unit,
    heroSharedScope: SharedTransitionScope? = null,
    heroVisibilityScope: AnimatedVisibilityScope? = null,
    onOpenArtist: (Long) -> Unit = {},
    onOpenQqArtist: (String) -> Unit = {},
    pad: Boolean = false,
) {
    val home by vm.home.collectAsState()
    val profile by vm.profile.collectAsState()
    val myPlaylists by vm.myPlaylists.collectAsState()
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    val bothEnabled = listOf(neteaseEnabled, qqEnabled).count { it } >= 2
    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = home.isPullRefreshing,
        onRefresh = { vm.refreshHome() },
        state = pullState,
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = topPadding + 8.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                // 推荐歌单：两源交错 2 行横向网格（原主页同款逻辑，
                // Pad 按宽度取数、手机横滑卡宽 140）。
                val allPlaylists = interleavePlaylists(home.playlists, home.qqPlaylists)
                if (allPlaylists.isNotEmpty()) {
                    item {
                        TokiText(
                            stringResource(R.string.home_recommend_playlists),
                            Modifier.padding(horizontal = 24.dp),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(Modifier.height(14.dp))
                        val recommendContentWidthDp = LocalConfiguration.current.screenWidthDp - 48
                        val padCellWidthDp = if (pad) {
                            gridCellWidthDp(recommendContentWidthDp.toFloat(), GridCellBounds.COVER_MIN_DP, GridCellBounds.COVER_MAX_DP)
                        } else {
                            GridCellBounds.PLAYLIST_CARD_DP
                        }
                        val visiblePlaylists = if (pad) {
                            interleavePlaylists(
                                home.playlistsFull.ifEmpty { home.playlists },
                                home.qqPlaylists,
                            ).take(homeRecommendPlaylistVisibleCount(recommendContentWidthDp.toFloat()))
                        } else {
                            allPlaylists
                        }
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxWidth().height(homeRecommendGridHeightDp(padCellWidthDp).dp),
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(visiblePlaylists, key = { it.id }) { playlist ->
                                val totalDurationMs by produceState<Long?>(null, playlist.id, playlist.trackCount, playlist.source) {
                                    value = null
                                    // A quick swipe past a card shouldn't fetch its whole playlist.
                                    kotlinx.coroutines.delay(350)
                                    value = vm.recommendedPlaylistDurationMs(playlist)
                                }
                                PlaylistCard(
                                    playlist, showSourceBadge = bothEnabled, cardWidth = padCellWidthDp.dp,
                                    heroSharedScope = heroSharedScope, heroVisibilityScope = heroVisibilityScope,
                                    totalDurationMs = totalDurationMs,
                                ) { onOpenPlaylist(playlist.id) }
                            }
                        }
                    }
                }
                // 推荐新歌：分源两块（原主页同款）。
                if (home.newSongs.isNotEmpty() || home.qqNewSongs.isNotEmpty()) {
                    item {
                        TokiText(
                            stringResource(R.string.home_recommend_songs),
                            Modifier.padding(horizontal = 24.dp),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (home.newSongs.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            NewSongsSourceLabel("NeteaseMusic")
                            Spacer(Modifier.height(10.dp))
                            NewSongsGrid(home.newSongs, vm, onOpenArtist, onOpenQqArtist)
                        }
                        if (home.qqNewSongs.isNotEmpty()) {
                            Spacer(Modifier.height(if (home.newSongs.isNotEmpty()) 18.dp else 10.dp))
                            NewSongsSourceLabel("QQMusic")
                            Spacer(Modifier.height(10.dp))
                            NewSongsGrid(home.qqNewSongs, vm, onOpenArtist, onOpenQqArtist)
                        }
                    }
                }
                // 最近添加：原媒体库封面格迁来，改横向卡片带；未登录
                // / 无歌单时诚实空态（原媒体库是整区隐藏）。
                item {
                    TokiText(
                        stringResource(R.string.library_recently_added),
                        Modifier.padding(horizontal = 24.dp),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(14.dp))
                    if (myPlaylists.isEmpty()) {
                        TokiText(
                            stringResource(
                                if (profile == null) R.string.common_login_to_view else R.string.explore_no_recent,
                            ),
                            Modifier.padding(horizontal = 24.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val cardWidthDp = if (pad) {
                            gridCellWidthDp(
                                (LocalConfiguration.current.screenWidthDp - 48).toFloat(),
                                GridCellBounds.COVER_MIN_DP, GridCellBounds.COVER_MAX_DP,
                            )
                        } else {
                            GridCellBounds.PLAYLIST_CARD_DP
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(myPlaylists, key = { it.id }) { playlist ->
                                PlaylistCard(
                                    playlist, showSourceBadge = bothEnabled, cardWidth = cardWidthDp.dp,
                                ) { onOpenRecentPlaylist(playlist.id) }
                            }
                        }
                    }
                }
            }
            Box(
                Modifier.fillMaxWidth().height(32.dp).background(
                    Brush.verticalGradient(listOf(tokiPageColor(), Color.Transparent)),
                ),
            )
        }
    }
}
