package com.tokimusic.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.data.model.Song
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.R
import com.tokimusic.app.player.PlayMode
import com.tokimusic.app.ui.pressBigButton
import com.tokimusic.app.ui.pressDim
import com.tokimusic.app.ui.pressRebound
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.DetailCoverTheme
import com.tokimusic.app.ui.theme.DetailPagePalette
import dev.chrisbanes.haze.hazeSource

/** Shared phone/tablet detail layout: a flat themed canvas, artwork header and scrolling list. */
@Composable
fun DetailScaffold(
    coverUrl: String,
    coverName: String,
    palette: DetailPagePalette,
    bottomFadeHeight: Dp,
    bottomPadding: Dp,
    onHeaderVisible: (Boolean) -> Unit,
    loadError: Boolean,
    errorContent: @Composable () -> Unit,
    titleBlock: @Composable ColumnScope.() -> Unit,
    listContent: LazyListScope.() -> Unit,
    // 批次 D Pad 4：Pad 详情统一 4:6 一套（废除 1:4:5 / 2:3:5 /
    // 歌手 5:5）——顶部全宽封面区固定，封面下左 4 标题按钮区
    // 固定、右 6 歌曲列表独立滚动并可上滑穿越封面（见下方 Pad
    // 分支几何注释）；手机（false）走原单列折叠封面。
    pad: Boolean = false,
    // 批次 D Pad 4：列表板块上滑的停靠顶 = 悬浮顶栏高（调用方
    // 传 topPadding）——板块穿越封面后停在顶栏（返回/收藏钮）
    // 下方，不与悬浮件重叠。
    padListTopPadding: Dp = 0.dp,
    // 本轮（0136）第 7 条：列表首项的悬浮替身——列表滚过首项后，
    // 同一内容以悬浮层形式钉在列表区顶部（Pad 在右列内、手机在
    // 整页顶部），位置由 floatingHeaderTopPadding 给（= 它在流内
    // 时的停靠位置，滚动只是把它「停住」不位移）。调用方把列表
    // 第一项的内容同时传这里一份（歌手页的歌曲/专辑 pill 行）；
    // 流内项滚出后 LazyColumn 不再组合它，不会双份同屏。null 时
    // 整个机制不启用（歌单页不传、行为不变）。
    floatingHeader: (@Composable () -> Unit)? = null,
    floatingHeaderTopPadding: Dp = 0.dp,
    // 2026-12-11 第 2 项：列表开始滚动时回调（行内展开的长按操作区
    // 随滚动收起）；调用方传收起动作，空实现 = 不收。
    onListScrolling: () -> Unit = {},
    // 2026-12-13 批次 A 第 4 项：列表是否已离开顶部（首项滚出或
    // 偏移 > 24dp）——根层据此给顶栏悬浮件淡入淡阴影边缘；回到
    // 顶部即报 false，阴影平滑收掉。Pad 右列列表同口径。
    onScrolledChange: (Boolean) -> Unit = {},
    // Mix exchanges its top selector for the floating title on both form factors.
    showFloatingTitleOnPad: Boolean = false,
    coverArtwork: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
    compactTitleInset: Dp = 24.dp,
) {
    val listState = rememberLazyListState()
    val titleScrollThresholdPx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val showFloatingTitle by remember(listState, pad, showFloatingTitleOnPad, titleScrollThresholdPx) {
        derivedStateOf {
            if (pad) {
                showFloatingTitleOnPad &&
                    (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > titleScrollThresholdPx)
            } else {
                listState.isTitleScrolledOut()
            }
        }
    }
    // 本轮（0136）第 7 条：悬浮替身的出没判据（纯函数 floatingHeader
    // Visible）——首个可见项下标越过首项下标（Pad 列表首项 = 0；
    // 手机列表首项在共用封面/标题块之后 = 1）才显示，流内项还在时不
    // 显示、避免同内容两份叠影。
    val showFloatingHeader by remember {
        derivedStateOf {
            floatingHeader != null && floatingHeaderVisible(listState.firstVisibleItemIndex, detailFloatingHeaderIndex(pad))
        }
    }
    LaunchedEffect(showFloatingTitle) { onHeaderVisible(showFloatingTitle) }
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
            if (scrolling) onListScrolling()
        }
    }
    // 批次 A 第 4 项：离顶状态上报（阈值 24dp 防轻触抖动）。
    val scrolledFromTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 72
        }
    }
    LaunchedEffect(scrolledFromTop) { onScrolledChange(scrolledFromTop) }
    // Register the flat canvas as a haze source; tablet controls can also sample the artwork.
    val pageBackground = palette.background
    val detailHaze = remember { dev.chrisbanes.haze.HazeState() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Use the measured viewport, not a LazyColumn item's unbounded height.
        // Fallback keeps preview/embedded use finite too.
        val viewportHeight = if (constraints.hasBoundedHeight) maxHeight else LocalConfiguration.current.screenHeightDp.dp
        val landscapeArtwork = maxWidth > viewportHeight
        val coverHeight = viewportHeight * COLLAPSING_COVER_FRACTION
        val contentStart = viewportHeight * DETAIL_CONTENT_START_FRACTION
        Box(
            Modifier.matchParentSize()
                .background(pageBackground)
                .hazeSource(detailHaze),
        )
        androidx.compose.runtime.CompositionLocalProvider(
            com.tokimusic.app.ui.theme.LocalDetailHazeState provides detailHaze,
        ) {
        // Artwork and scrolling-edge fades resolve to the same flat canvas.
        if (loadError) {
            // 错误态版式两页本来就不一样（歌单页 titleMedium + spacedBy、
            // 歌手页 titleLarge 加粗 + 居中 + 全宽按钮）——不在本轮统一
            // 范围内，各页原样传入。
            errorContent()
        } else if (pad) {
            // 批次 D Pad 4 几何（歌单/歌手/专辑统一）：
            // - 封面区全宽、高 = 可用页面高度的一半，固定不动，
            //   下缘淡入纯色页面底色；封面同时注册为
            //   detailHaze 源，列表板块穿越它时采样真模糊。
            // - 封面下 Row：左 4 标题/按钮区（固定、内部可滚防长
            //   介绍溢出），右 6 为列表占位；列表本体是右对齐的
            //   60% 宽全高浮层，contentPadding 顶 = 封面高 + 16，
            //   首行与标题顶水平对齐（标题区上 padding 同为 16）。
            // - 列表板块：左右各 8dp 边距、底 16dp、圆角 28dp 的
            //   主题色玻璃（detailCoverTheme container veil 0.50 +
            //   32dp 真模糊 + 淡描边/淡阴影）。静止时透明（列表直
            //   接压页面底色）；开始上滑后淡入，板块顶随滚动量从封面
            //   下缘上移到顶栏下方（padListTopPadding），盖过封面
            //   右部；LazyColumn 本体以同形 Shape 裁剪，行不溢出
            //   板块。滚动量由 layoutInfo 首项 offset 反推（连续，
            //   无下标跳变），板块位移/透明度全走 graphicsLayer
            //   绘制期读，不逐帧重组列表。
            val density = LocalDensity.current
            val padTheme = palette.controls
            val coverHeightPx = with(density) { contentStart.toPx() }.coerceAtLeast(1f)
            val listTopPx = coverHeightPx + with(density) { 16.dp.toPx() }
            val panelMinTopPx = maxOf(
                with(density) { padListTopPadding.toPx() },
                with(density) { 16.dp.toPx() },
            ).coerceAtMost(coverHeightPx)
            val panelInsetPx = with(density) { 8.dp.toPx() }
            val panelBottomPx = with(density) { 16.dp.toPx() }
            val panelRadiusPx = with(density) { 28.dp.toPx() }
            // 已滚动距离（px）：首项还在时 = 列表顶 padding − 首项
            // offset；首项滚出后必已超过封面高，钳到封面高即可。
            val listScrollPx = remember(listState, listTopPx, coverHeightPx) {
                derivedStateOf {
                    val first = listState.layoutInfo.visibleItemsInfo.firstOrNull()
                    when {
                        first == null -> 0f
                        first.index == 0 -> (listTopPx - first.offset).coerceAtLeast(0f)
                        else -> coverHeightPx
                    }
                }
            }
            Box(Modifier.fillMaxSize()) {
                // 全宽封面（固定层，列表板块从其上穿越）。
                Box(
                    Modifier.fillMaxWidth().height(coverHeight)
                        .hazeSource(detailHaze),
                ) {
                    CollapsingCover(
                        coverUrl, coverName, coverHeight, pageBackground, coverArtwork,
                        imageAlignment = if (landscapeArtwork) Alignment.TopCenter else Alignment.Center,
                    )
                }
                // 封面下 4:6：左标题按钮区固定，右 6 仅占位
                // （列表浮层在上方同宽对齐）。
                Row(Modifier.fillMaxSize().padding(top = contentStart)) {
                    Column(
                        Modifier.weight(4f).fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                    ) {
                        titleBlock()
                    }
                    Spacer(Modifier.weight(6f))
                }
                // 右 6 列表浮层（全高，板块可穿越封面）。
                Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.6f).fillMaxHeight()) {
                    // 板块底（主题色玻璃）：静止透明，上滑淡入；
                    // 顶随滚动上移、底边距恒 16dp（位移走
                    // graphicsLayer，布局盒顶固定在停靠顶）。
                    Box(
                        Modifier.fillMaxSize()
                            .padding(
                                start = 8.dp, end = 8.dp,
                                top = with(density) { panelMinTopPx.toDp() },
                                bottom = 16.dp,
                            )
                            .graphicsLayer {
                                val progress = (listScrollPx.value / coverHeightPx).coerceIn(0f, 1f)
                                translationY = (1f - progress) * (coverHeightPx - panelMinTopPx)
                                alpha = ((progress - 0.02f) / 0.16f).coerceIn(0f, 1f)
                            }
                            .then(
                                com.tokimusic.app.ui.theme.tokiFaintShadowModifier(
                                    1f, RoundedCornerShape(28.dp),
                                ),
                            )
                            .clip(RoundedCornerShape(28.dp))
                            .then(
                                com.tokimusic.app.ui.theme.tokiChromeGlassModifier(
                                    detailHaze, padTheme.container, veilAlpha = 0.50f,
                                ),
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                RoundedCornerShape(28.dp),
                            ),
                    )
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            val progress = (listScrollPx.value / coverHeightPx).coerceIn(0f, 1f)
                            val panelTop = coverHeightPx -
                                progress * (coverHeightPx - panelMinTopPx)
                            clip = true
                            shape = PadDetailPanelClipShape(
                                topPx = panelTop,
                                insetPx = panelInsetPx,
                                bottomInsetPx = panelBottomPx,
                                radiusPx = panelRadiusPx,
                            )
                        },
                        contentPadding = PaddingValues(
                            top = contentStart + 16.dp,
                            bottom = bottomPadding,
                        ),
                        content = listContent,
                    )
                    // 板块顶内淡出：行滑入板块顶边时渐隐，不硬切。
                    Box(
                        Modifier.fillMaxWidth().height(28.dp)
                            .padding(horizontal = 8.dp)
                            .graphicsLayer {
                                val progress = (listScrollPx.value / coverHeightPx).coerceIn(0f, 1f)
                                translationY = coverHeightPx -
                                    progress * (coverHeightPx - panelMinTopPx)
                                alpha = ((progress - 0.02f) / 0.16f).coerceIn(0f, 1f)
                            }
                            .background(
                                Brush.verticalGradient(
                                    listOf(padTheme.container.copy(alpha = 0.55f), Color.Transparent),
                                ),
                            ),
                    )
                    // 静止态底部淡出（板块淡入后由板块边界接管，
                    // 随板块 alpha 反向淡出，不在板块上压色带）。
                    Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .height(bottomFadeHeight)
                            .graphicsLayer {
                                val progress = (listScrollPx.value / coverHeightPx).coerceIn(0f, 1f)
                                alpha = 1f - ((progress - 0.02f) / 0.16f).coerceIn(0f, 1f)
                            }
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, pageBackground)),
                            ),
                    )
                    // 悬浮替身（歌手 pill 行）：停靠在板块顶内侧，
                    // 随板块一起上移穿越封面。
                    if (showFloatingHeader && floatingHeader != null) {
                        Box(
                            Modifier.align(Alignment.TopStart).fillMaxWidth()
                                .graphicsLayer {
                                    val progress = (listScrollPx.value / coverHeightPx).coerceIn(0f, 1f)
                                    translationY = coverHeightPx -
                                        progress * (coverHeightPx - panelMinTopPx) +
                                        with(density) { 4.dp.toPx() }
                                },
                        ) {
                            floatingHeader()
                        }
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                // 本轮（0124）第 1 项：自研回弹已移除，列表回到平台默认 overscroll。
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                ) {
                    item {
                        // Layer cover and title in the same scrolling item so the artwork
                        // can extend past the title’s start without a separate scroll offset.
                        Box(Modifier.fillMaxWidth()) {
                            CollapsingCover(coverUrl, coverName, coverHeight, pageBackground, coverArtwork)
                            Column(
                                Modifier.fillMaxWidth()
                                    .padding(start = compactTitleInset, end = compactTitleInset, top = contentStart, bottom = 16.dp),
                            ) {
                                titleBlock()
                            }
                        }
                    }
                    listContent()
                }
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottomFadeHeight)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, pageBackground))),
                )
                // 本轮（0136）第 7 条：手机悬浮替身钉在整页顶部、
                // 悬浮标题栏下方（top 由调用方按顶栏高传），与 Pad
                // 同机制；流内首项滚出后才出现。
                if (showFloatingHeader && floatingHeader != null) {
                    Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = floatingHeaderTopPadding)) {
                        floatingHeader()
                    }
                }
            }
        }
        }
    }
}

/** Both playlist and artist use one scrolling surface; only the header arrangement changes. */
@Composable
internal fun DetailInfoHeader(
    wide: Boolean,
    info: @Composable ColumnScope.() -> Unit,
    controls: (@Composable () -> Unit)?,
    metadata: (@Composable ColumnScope.() -> Unit)? = null,
    codesignPlaylist: Boolean = false,
) {
    if (codesignPlaylist) {
        // Keep the same reading order in both layouts. Stack actions when the
        // measured pane can't fit a readable title next to the full control row.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val useAside = controls != null && codesignPlaylistHeaderAside(wide, maxWidth.value, LocalDensity.current.fontScale)
            val identity: @Composable ColumnScope.() -> Unit = {
                info()
                if (metadata != null) {
                    Spacer(Modifier.height(8.dp))
                    metadata()
                }
            }
            if (useAside) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Column(Modifier.weight(1f), content = identity)
                    controls?.invoke()
                }
            } else {
                Column(Modifier.fillMaxWidth()) {
                    identity()
                    if (controls != null) {
                        Spacer(Modifier.height(16.dp))
                        controls()
                    }
                }
            }
        }
        return
    }
    if (wide) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(Modifier.weight(1f)) {
                info()
                if (metadata != null) {
                    Spacer(Modifier.height(8.dp))
                    metadata()
                }
            }
            controls?.invoke()
        }
    } else {
        Column(Modifier.fillMaxWidth()) {
            info()
            if (controls != null || metadata != null) Spacer(Modifier.height(16.dp))
            controls?.invoke()
            if (controls != null && metadata != null) Spacer(Modifier.height(12.dp))
            metadata?.invoke(this)
        }
    }
}

// Title column ≥ 320dp, actions up to 188dp, plus the 24dp gap.
internal fun codesignPlaylistHeaderAside(wide: Boolean, paneWidthDp: Float, fontScale: Float): Boolean =
    wide && paneWidthDp >= 532f && fontScale <= 1.35f

internal fun detailTrackRowCount(songCount: Int): Int = songCount / 2 + songCount % 2

/** Keep playback/display indices global, but round the ends of each visual column separately. */
internal fun detailTrackColumnCount(songCount: Int, column: Int): Int =
    if (column == 0) detailTrackRowCount(songCount) else songCount / 2

internal fun detailTrackIndexAt(row: Int, column: Int): Int = row * 2 + column

internal fun <T> LazyListScope.detailTrackItems(
    tracks: List<T>,
    wide: Boolean,
    content: @Composable (item: T, index: Int, segmentIndex: Int, segmentSize: Int) -> Unit,
) {
    if (!wide) {
        itemsIndexed(tracks) { index, song -> content(song, index, index, tracks.size) }
    } else {
        items(detailTrackRowCount(tracks.size)) { row ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                for (column in 0..1) {
                    val index = detailTrackIndexAt(row, column)
                    Box(Modifier.weight(1f)) {
                        val song = tracks.getOrNull(index)
                        if (song != null) content(song, index, row, detailTrackColumnCount(tracks.size, column))
                    }
                }
            }
        }
    }
}

/** 详情页标题（两页共用）：headlineMedium 加粗、完整显示。
 * 2026-12-11 第 3 项：不再单行省略、不需要二次点击展开——长名字
 * 直接换行完整呈现（歌单名/歌手名同口径）。 */
@Composable
fun DetailTitle(text: String, color: Color) {
    TokiText(
        text, fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(text),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = Int.MAX_VALUE,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Grouped list silhouette shared by details, Mine and the Media Library. */
internal fun detailListRowShape(position: SegmentPosition) = segmentedCorners(position, 20.dp, small = 8.dp)

internal fun songRowSelectionLargeCorner(progress: Float): Dp =
    (20f - 3f * progress.coerceIn(0f, 1f)).dp

/** Detail and recommendation rows follow the same selection motion. */
@Composable
internal fun animateSongRowSelection(isCurrent: Boolean): Float {
    val progress by animateFloatAsState(
        targetValue = if (isCurrent) 1f else 0f,
        animationSpec = if (LocalReduceMotion.current) snap() else TokiMotion.colorTween(),
        label = "songRowSelection",
    )
    return progress
}

/** Match the playlist detail row's outer margin, segment gap and corners. */
internal fun Modifier.detailListRowFrame(position: SegmentPosition, selectedProgress: Float = 0f): Modifier {
    val progress = selectedProgress.coerceIn(0f, 1f)
    val corners = if (progress == 0f) detailListRowShape(position) else segmentedCorners(
        position, large = songRowSelectionLargeCorner(progress), small = (8f + 9f * progress).dp,
    )
    return fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clip(corners)
}

/**
 * 详情页歌曲行（两页共用）：分段圆角（大 20dp / 小 8dp）+ 统一行底色 +
 * 行上下 4dp、页边 16dp；内部是共用的 [SongRow]。
 *
 * 2026-12-11 第 2 项：长按不再弹 More 面板，改为行内展开——该行
 * 拉长（高度 + 透明度动画），行内出现三个色块按钮（下一首播放 /
 * 喜欢 / 更多，icon + 文本，圆角 16dp 与列表行 20dp 大圆角同族对齐）；
 * 「更多」仍打开原 More 面板，全部功能可达。展开/收起状态由调用方
 * 持有（单开一首；再长按本行、点本行、点其他行、滚动时收起）。
 * [theme] 非空时色块走封面主题色，空时走中性容器色；已喜欢时
 * 喜欢块走强档底 + 实心心。
 */
@Composable
fun DetailSongRow(
    song: Song,
    index: Int,
    size: Int,
    rowBackground: Color,
    onOpenArtist: (Long) -> Unit,
    onOpenArtistAt: ((Int) -> Unit)? = null,
    onLongPress: (Song) -> Unit,
    dimmed: Boolean = false,
    dimmedLabel: String? = null,
    expanded: Boolean = false,
    liked: Boolean = false,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    theme: DetailCoverTheme? = null,
    trailingText: String? = null,
    onAddToPlaylist: () -> Unit = {},
    onToggleLike: () -> Unit = {},
    onPlayAction: () -> Unit = {},
    segmentIndex: Int = index,
    segmentSize: Int = size,
    showSourceBadge: Boolean = false,
    indexWidth: Dp? = null,
    onClick: () -> Unit,
) {
    // 2026-12-13 第 2 项：列表底改磨砂玻璃——主题色 veil 更透
    // （α0.26，低于全局 chrome 的 0.45），采样详情渐变真模糊；
    // 无主题/不在模板内时回退调用方实色。
    val detailHaze = com.tokimusic.app.ui.theme.LocalDetailHazeState.current
    val actionsVisible = expanded && !dimmed
    val highlighted = isCurrent || actionsVisible
    val rowInteraction = remember { MutableInteractionSource() }
    val selectionProgress = animateSongRowSelection(isCurrent)
    val cardProgress = maxOf(selectionProgress, animateSongRowSelection(actionsVisible))
    val cardTint = animateColorAsState(
        targetValue = if (highlighted) theme?.selectedRowContainer ?: MaterialTheme.colorScheme.primaryContainer
            else Color.Transparent,
        animationSpec = if (LocalReduceMotion.current) snap() else TokiMotion.colorTween(),
        label = "detailSongCardTint",
    )
    Box(
        Modifier.detailListRowFrame(positionOf(segmentIndex, segmentSize), cardProgress)
            .then(
                when {
                    theme != null && detailHaze != null ->
                        com.tokimusic.app.ui.theme.tokiChromeGlassModifier(detailHaze, theme.container, veilAlpha = 0.26f)
                    theme != null -> Modifier.background(theme.container.copy(alpha = 0.26f))
                    else -> Modifier.background(rowBackground)
                },
            ),
    ) {
        // Paint and press-dim one clipped surface, including the animated action area.
        Column(Modifier.fillMaxWidth().drawBehind { drawRect(cardTint.value) }.pressDim(rowInteraction)) {
            SongRow(
                song, index, trailingText = trailingText,
                onOpenArtist = onOpenArtist,
                onOpenArtistAt = onOpenArtistAt,
                horizontalPadding = 16.dp,
                showSourceBadge = showSourceBadge,
                onLongPress = onLongPress,
                dimmed = dimmed,
                dimmedLabel = dimmedLabel,
                isCurrent = isCurrent,
                isPlaying = isPlaying,
                // 第 4 项：标题/歌手/序号/时长全走封面主题色
                // （onContainer 带色相，副文降一档透明度）。
                titleColor = theme?.onContainer,
                subtitleColor = theme?.onContainer?.copy(alpha = 0.66f),
                selectedSubtitleColor = theme?.selectedRowSubtitle,
                fadeLongTitle = true,
                roundedSelectionProgress = selectionProgress,
                indexWidth = indexWidth,
                outerRowInteraction = rowInteraction,
                highlighted = highlighted,
            ) { onClick() }
            // 长按行内展开（Cirro animateBounds 配方）：bounds
            // spring 300/0.1 进、内容 fade200；收起 exitTween150。
            AnimatedVisibility(
                visible = actionsVisible,
                enter = expandVertically(TokiMotion.standard()) + fadeIn(TokiMotion.fade()),
                exit = shrinkVertically(TokiMotion.exitTween()) + fadeOut(TokiMotion.exitTween()),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    InlineSongAction(
                        label = stringResource(R.string.detail_inline_add_playlist),
                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        container = theme?.containerStrong ?: MaterialTheme.colorScheme.surfaceContainerHigh,
                        content = theme?.onContainer ?: MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        onClick = onAddToPlaylist,
                    )
                    InlineSongAction(
                        label = if (liked) stringResource(R.string.sheet_favorited) else stringResource(R.string.sheet_favorite),
                        icon = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        container = if (liked) {
                            theme?.accent ?: MaterialTheme.colorScheme.primaryContainer
                        } else {
                            theme?.containerStrong ?: MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        content = if (liked) {
                            theme?.accentOn ?: MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            theme?.onContainer ?: MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f),
                        onClick = onToggleLike,
                    )
                    InlineSongAction(
                        label = stringResource(R.string.common_play),
                        icon = Icons.Rounded.PlayArrow,
                        container = theme?.containerStrong ?: MaterialTheme.colorScheme.surfaceContainerHigh,
                        content = theme?.onContainer ?: MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        onClick = onPlayAction,
                    )
                }
            }
        }
    }
}

/** 行内展开的单个色块按钮：icon + 文本横排居中，52dp 高。 */
@Composable
private fun InlineSongAction(
    label: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val detailHaze = com.tokimusic.app.ui.theme.LocalDetailHazeState.current
    Row(
        modifier.height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (detailHaze != null) {
                    Modifier.then(com.tokimusic.app.ui.theme.tokiChromeGlassModifier(detailHaze, container))
                } else {
                    Modifier.background(container.copy(alpha = com.tokimusic.app.ui.theme.TokiGlassParams.veilAlpha))
                },
            )
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .pressBigButton(interaction)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = label, tint = content, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(6.dp))
        TokiText(
            label,
            style = MaterialTheme.typography.titleSmall,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 详情页播放控制组（两页共用，0.1.18 第 21 项 b）：白色大播放 pill（左）
 * + 顺序/随机单按钮（右，0.1.14 第 7 项——点按在顺序/随机间切换，
 * nextModeAfterSingleButtonTap）。点播放 pill 按当前模式播全部歌曲
 * （调用方决定起始下标），单按钮只切换模式。
 */
@Composable
fun DetailPlayControls(
    playMode: PlayMode,
    modeButtonBg: Color,
    modeIconTint: Color,
    onPlayAll: () -> Unit,
    onToggleMode: () -> Unit,
    // 0.1.21：大播放钮跟随播放状态（队列正是本页时显示暂停/继续，
    // 图标由调用方按 detailPlayButtonState 判定后传入；点击行为也
    // 由调用方决定——Play 时起播本页，Pause/Resume 时切换播放态）。
    buttonState: com.tokimusic.app.player.DetailPlayButtonState = com.tokimusic.app.player.DetailPlayButtonState.Play,
    // 本轮（0128）第 14 条：模式钮正后方的下载钮——与模式钮同格式
    // （48dp、16dp 圆角、同底色/同 tint、纯图标无文字）。非空才
    // 渲染；图标由调用方按下载状态给（未下载 Download / 下载中
    // Downloading / 已下载 Check，与旧下载 pill 行同款视觉语言）。
    // 下载中禁用点按（与旧 pill 行的 enabled 口径一致）。
    onDownload: (() -> Unit)? = null,
    downloadIcon: ImageVector = Icons.Rounded.Download,
    downloadInProgress: Boolean = false,
    // 2026-12-11 第 1 项：大播放 pill 的封面主题色（accent/accentOn）；
    // 空 = 原 inverseSurface 对。
    playButtonBg: Color? = null,
    playIconTint: Color? = null,
) {
    val modeInteraction = remember { MutableInteractionSource() }
    val downloadInteraction = remember { MutableInteractionSource() }
    // 第 11 项：播放行整排玻璃——模板内采样详情背景真模糊 +
    // 莫奈主题 veil；模板外回退同色 α0.45 veil。
    val detailHaze = com.tokimusic.app.ui.theme.LocalDetailHazeState.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 2026-12-13 第 5 项：播放/顺序/下载三键长按指示文本
        // （按钮下方，与顶部按钮同口径）。
        TokiLongPressLabel(
            when (buttonState) {
                com.tokimusic.app.player.DetailPlayButtonState.Pause -> stringResource(R.string.common_pause)
                com.tokimusic.app.player.DetailPlayButtonState.Resume -> stringResource(R.string.detail_resume)
                com.tokimusic.app.player.DetailPlayButtonState.Play -> stringResource(R.string.common_play_all)
            },
            below = true,
        ) {
        Box(
            // 0.1.21 第 7 项：播放钮走 inverseSurface 对（深色 = 白底黑标，
            // 与原写死值一字不变；浅色 = 墨底白标，白页上不再白钮消失）。
            // 批次 A 第 2 项：播放钮是页面主题 accent 设计——veil
            // 浓度提到 0.72（仍透一点渐变保玻璃感），主题色相立得住，
            // 不再被 45% 全局 veil 洗淡；无主题回退 inverseSurface 同浓度。
            Modifier.height(56.dp).clip(RoundedCornerShape(percent = 50)).then(
                if (detailHaze != null) {
                    com.tokimusic.app.ui.theme.tokiChromeGlassModifier(detailHaze, playButtonBg ?: MaterialTheme.colorScheme.inverseSurface, veilAlpha = 0.72f)
                } else {
                    Modifier.background((playButtonBg ?: MaterialTheme.colorScheme.inverseSurface).copy(alpha = 0.72f))
                },
            )
                .clickable { onPlayAll() }
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (buttonState == com.tokimusic.app.player.DetailPlayButtonState.Pause) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                when (buttonState) {
                    com.tokimusic.app.player.DetailPlayButtonState.Pause -> stringResource(R.string.common_pause)
                    com.tokimusic.app.player.DetailPlayButtonState.Resume -> stringResource(R.string.detail_resume)
                    com.tokimusic.app.player.DetailPlayButtonState.Play -> stringResource(R.string.common_play_all)
                },
                tint = playIconTint ?: MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.size(28.dp),
            )
        }
        }
        TokiLongPressLabel(stringResource(R.string.detail_toggle_play_mode), below = true) {
        Box(
            // 批次 A 第 2 项：顺序钮与播放钮同属页面主题色设计
            // （调用方传 containerStrong 强档），veil 0.58 略高于
            // 全局 45%——三键成组、层级播放 > 顺序/下载。
            Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).then(
                    if (detailHaze != null) {
                        com.tokimusic.app.ui.theme.tokiChromeGlassModifier(detailHaze, modeButtonBg, veilAlpha = 0.58f)
                    } else {
                        Modifier.background(modeButtonBg.copy(alpha = 0.58f))
                    },
                )
                .clickable(interactionSource = modeInteraction, indication = ripple()) { onToggleMode() }
                .pressRebound(modeInteraction),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                when (playMode) {
                    PlayMode.Sequential -> Icons.Rounded.FormatListNumbered
                    PlayMode.Shuffle -> Icons.Rounded.Shuffle
                    PlayMode.RepeatAll -> Icons.Rounded.Repeat
                    PlayMode.RepeatOne -> Icons.Rounded.RepeatOne
                    PlayMode.Reverse -> Icons.Rounded.SwapVert
                },
                stringResource(R.string.detail_toggle_play_mode),
                tint = modeIconTint,
                modifier = Modifier.size(24.dp),
            )
        }
        }
        if (onDownload != null) {
            TokiLongPressLabel(
                if (downloadInProgress) stringResource(R.string.detail_download_status) else stringResource(R.string.playlist_download),
                below = true,
            ) {
            Box(
                // 批次 A 第 2 项：下载钮同顺序钮（主题强档 + veil 0.58）。
                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).then(
                    if (detailHaze != null) {
                        com.tokimusic.app.ui.theme.tokiChromeGlassModifier(detailHaze, modeButtonBg, veilAlpha = 0.58f)
                    } else {
                        Modifier.background(modeButtonBg.copy(alpha = 0.58f))
                    },
                )
                    // 第 6 项：下载中/已下载点按打开状态查看，不再禁用。
                    .clickable(interactionSource = downloadInteraction, indication = ripple()) { onDownload() }
                    .pressRebound(downloadInteraction),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    downloadIcon,
                    stringResource(R.string.playlist_download),
                    tint = modeIconTint,
                    modifier = Modifier.size(24.dp),
                )
            }
            }
        }
    }
}

/**
 * 歌手页 Pad 列表顶部内边距（本轮 0132 第 14 条 (1)(2)，纯函数，
 * JVM 单测覆盖）：列表第一项是「歌曲 x/x · 专辑」pill 行——它要与
 * 悬浮顶栏右端的关注钮同一行垂直居中，而歌曲行从关注钮以下开始。
 * 几何：顶栏内容行高 64dp、56dp 玻璃钮居中（钮心 = 状态栏高 + 32，
 * 钮底 = 状态栏高 + 60）；pill 高 40dp、项上下 padding 各 8dp
 * （pill 心 = 列表顶 + 28，pill 项底 = 列表顶 + 56）。传入的
 * topPadding = 状态栏高 + 64，故列表顶取 topPadding − 60 时 pill
 * 心与钮心同高，且第一行歌曲正好起于 topPadding − 4 = 钮底边。
 * 歌单页无 pill 行，列表顶直接取 topPadding（首行在钮下方 4dp）。
 */
internal fun artistPillListTopPaddingDp(topPaddingDp: Float): Float =
    maxOf(0f, topPaddingDp - 60f)

/**
 * 悬浮替身对应的列表首项下标（本轮 0136 第 7 条，纯函数口径）：
 * Pad 列表只有 listContent，首项 = 0；手机列表在 listContent 前
 * 还有共用封面/标题项（0），首项 = 1。脚手架自有其项布局，
 * 下标在此定死、调用方不感知。
 */
internal fun detailFloatingHeaderIndex(pad: Boolean): Int = if (pad) 0 else 1

/** 悬浮替身出没判据（本轮 0136 第 7 条，纯函数，JVM 单测覆盖）：
 * 首个可见项越过首项（流内项已滚出组合范围）才显示悬浮替身。 */
internal fun floatingHeaderVisible(firstVisibleItemIndex: Int, headerItemIndex: Int): Boolean =
    firstVisibleItemIndex > headerItemIndex

/**
 * Pad 详情列表板块裁剪形（批次 D Pad 4）：圆角矩形，顶边随滚动
 * 上移（[topPx]，绘制期由 graphicsLayer 逐帧给），左右/底边距
 * 固定。只裁绘制不改 LazyColumn 视口，滚动位置不跳。
 */
private class PadDetailPanelClipShape(
    private val topPx: Float,
    private val insetPx: Float,
    private val bottomInsetPx: Float,
    private val radiusPx: Float,
) : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Rounded(
        RoundRect(
            left = insetPx,
            top = topPx,
            right = size.width - insetPx,
            bottom = size.height - bottomInsetPx,
            cornerRadius = CornerRadius(radiusPx, radiusPx),
        ),
    )
}
