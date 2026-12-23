package com.tokimusic.app.ui.components
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.snap
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.pressCard
import com.tokimusic.app.ui.pressDim
import com.tokimusic.app.ui.pressGeneric
import com.tokimusic.app.ui.pressScale
import com.tokimusic.app.ui.theme.LocalTokiSheetGlass
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.tokiSheetButtonGlass
import com.tokimusic.app.ui.theme.isCurrentSongId
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.imageLoader
import com.tokimusic.app.ui.theme.hintOpenedPlaylistArtwork
import com.tokimusic.app.ui.theme.warmPlaylistArtworkColors
import com.tokimusic.app.R
import com.tokimusic.app.data.formatPlaylistCardDuration
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Playlist
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.ui.theme.CjkBoldFamily
import com.tokimusic.app.ui.theme.InterFamily
import com.tokimusic.app.ui.theme.fontFamilyForText
import com.tokimusic.app.ui.theme.withInterRuns

/**
 * 分组标题（TokiStudio 0.1.10 SectionTitle 配方）：titleLarge 粗体，上边距
 * 24dp、下边距 8dp，含 24dp 页边距，直接放在 LazyColumn 的 item 里。
 */
@Composable fun SectionTitle(title: String, note: String? = null) {
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 8.dp)) {
        TokiText(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        if (note != null) TokiText(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * 设置行：取代 M3 ListItem —— 它的内置 16dp 内边距与 24dp 页边距对不
 * 上，行会比页内其他内容偏左。64dp 高，左右 24dp，标题 titleMedium，
 * 说明 bodySmall，右侧可放操作控件。
 *
 * [horizontalPadding]：弹窗内使用时传 0dp（TokiSheetContainer 容器已有
 * 24dp 内边距，合计 24dp 与页边距一致）；设置弹窗（原生 sheet，列边距
 * 同样 24dp）内的行沿用 4dp 的既有样式（总计 28dp，第六轮第 19 项未动）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SettingsRow(
    headline: String,
    supporting: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    horizontalPadding: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    // 第三轮第 1 项：警示行用红色标题（如退出登录）。
    headlineColor: Color = Color.Unspecified,
) {
    val headlineContent: @Composable () -> Unit = {
        androidx.compose.material3.Text(headline, color = headlineColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    val supportContent: (@Composable () -> Unit)? = if (supporting == null) null else {
        { androidx.compose.material3.Text(supporting, maxLines = 2, overflow = TextOverflow.Ellipsis) }
    }
    val padding = androidx.compose.foundation.layout.PaddingValues(horizontal = horizontalPadding, vertical = 8.dp)
    if (onClick != null) androidx.compose.material3.ListItem(
        onClick = onClick, supportingContent = supportContent, trailingContent = trailing,
        contentPadding = padding, content = headlineContent,
    ) else androidx.compose.material3.ListItem(
        supportingContent = supportContent, trailingContent = trailing,
        contentPadding = padding, content = headlineContent,
    )
}
@OptIn(ExperimentalFoundationApi::class)
/**
 * 设置家族的分组卡（0.1.13 第 20 项起在设置页用；本轮 0124 第 4 项
 * 提升为共享组件，「更多」面板同款套用）：分段圆角（segmentedCorners
 * 28/4）、surfaceContainer 底、内边距横 24 / 纵 8；onClick 非空时用
 * M3 Card(onClick)，涟漪按卡形裁剪撑满栏位。containerColor /
 * horizontalMargin 可调：玻璃面板（更多）传半透明底 + 0 边距。
 */
@Composable
fun TokiSettingsCard(
    position: SegmentPosition = SegmentPosition.Single,
    onClick: (() -> Unit)? = null,
    // Unspecified = 自动：两档面板内（LocalTokiSheetGlass 非空）走
    // 封面主题色玻璃底（批次 B 第 7 项），面板外走 surfaceContainer。
    containerColor: Color = Color.Unspecified,
    horizontalMargin: Dp = 4.dp,
    // Additional shaped tint over (not instead of) the glass. Opt-in by callers.
    glassVeilStrength: Float = 0f,
    animatePressScale: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardInteraction = remember { MutableInteractionSource() }
    val sheetGlass = LocalTokiSheetGlass.current
    val cardShape = segmentedCorners(position, 28.dp)
    val cardModifier = Modifier.fillMaxWidth().padding(horizontal = horizontalMargin)
        .let { if (onClick != null && animatePressScale) it.pressCard(cardInteraction) else it }
        .then(
            if (sheetGlass != null && containerColor == Color.Unspecified) {
                Modifier.tokiSheetButtonGlass(sheetGlass.hazeState, sheetGlass.veilColor, cardShape)
                    .then(
                        if (glassVeilStrength > 0f) Modifier.background(
                            sheetGlass.veilColor.copy(alpha = glassVeilStrength.coerceIn(0f, 1f)),
                            cardShape,
                        ) else Modifier,
                    )
            } else {
                Modifier
            },
        )
    val resolvedContainer = when {
        containerColor != Color.Unspecified -> containerColor
        // 玻璃层已带主题 veil，卡面透明避免双层叠加洗掉模糊。
        sheetGlass != null -> Color.Transparent
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val cardColors = CardDefaults.cardColors(
        containerColor = resolvedContainer,
        contentColor = sheetGlass?.contentColor ?: MaterialTheme.colorScheme.onSurface,
    )
    val cardContent: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), content = content)
    }
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = cardModifier,
            interactionSource = cardInteraction,
            shape = cardShape,
            colors = cardColors,
            content = cardContent,
        )
    } else {
        Card(
            modifier = cardModifier,
            shape = cardShape,
            colors = cardColors,
            content = cardContent,
        )
    }
}

/**
 * 0.1.15 第 21 项：分段圆角——一个列表组只有首项顶部与末项底部是
 * 大圆角，中间项只有极小圆角（4dp），项与项之间留细微间距。
 * positionOf 按下标算位置（单项列表首末同体，上下都大圆角）。
 */
enum class SegmentPosition { First, Middle, Last, Single }

fun positionOf(index: Int, size: Int): SegmentPosition = when {
    size <= 1 -> SegmentPosition.Single
    index == 0 -> SegmentPosition.First
    index == size - 1 -> SegmentPosition.Last
    else -> SegmentPosition.Middle
}

fun segmentedCorners(position: SegmentPosition, large: Dp, small: Dp = 4.dp): RoundedCornerShape = when (position) {
    SegmentPosition.First -> RoundedCornerShape(topStart = large, topEnd = large, bottomStart = small, bottomEnd = small)
    SegmentPosition.Middle -> RoundedCornerShape(small)
    SegmentPosition.Last -> RoundedCornerShape(topStart = small, topEnd = small, bottomStart = large, bottomEnd = large)
    SegmentPosition.Single -> RoundedCornerShape(large)
}

/** 歌手点按的去向（本轮 0128 第 2 条，纯函数、单测覆盖）。 */
sealed interface ArtistTapTarget {
    data class Netease(val id: Long) : ArtistTapTarget
    data class Qq(val mid: String) : ArtistTapTarget
    data object Unsupported : ArtistTapTarget
}

/**
 * 本轮（0128）第 2 条：歌手点按按歌的来源分流——网易云歌只有
 * id > 0 才进网易云歌手页；QQ 歌按歌手 mid 进 QQ 歌手页（mid
 * 缺失时退到第一个有 mid 的歌手，与播放器原行为一致）；其余
 * （YouTubeMusic / 本地歌的歌手 id 恒为 0，不是网易云 id 空间；
 * 网易云 id ≤ 0；QQ 无 mid）一律 [ArtistTapTarget.Unsupported]。
 * 旧实现对非 QQ 歌无条件调 onOpenArtist(id)，YT/本地歌把 id=0
 * 送进网易云歌手页，接口必然失败、页面显示「载入失败」。
 */
fun artistTapTarget(song: Song, artistId: Long): ArtistTapTarget = when (song.source) {
    MusicSource.QQ -> {
        val mid = song.artists.firstOrNull { it.id == artistId }?.mid?.takeIf { it.isNotBlank() }
            ?: song.artists.firstOrNull()?.mid?.takeIf { it.isNotBlank() }
        if (mid != null) ArtistTapTarget.Qq(mid) else ArtistTapTarget.Unsupported
    }
    MusicSource.NETEASE -> if (artistId > 0) ArtistTapTarget.Netease(artistId) else ArtistTapTarget.Unsupported
    else -> ArtistTapTarget.Unsupported
}

/**
 * 0.1.15 第 2 项：SongRow 里的歌手名点按（副标题按 Long id 标注）
 * 分流到正确的歌手页——QQ 歌曲按歌手 mid 进 QQ 歌手页（歌手 mid
 * 存在歌曲的 Artist.mid 里，parseQqSong 填），网易云歌曲按 id 进
 * 网易云歌手页；QQ 歌曲没有 mid 时不响应（QQ 数字 id 与网易云不是
 * 同一空间，不能进网易云页）。songs 是点按行所在的歌曲列表。
 * 本轮（0128）第 2 条：分流改走 [artistTapTarget]——YT/本地歌的
 * 歌手 id=0 不再误进网易云歌手页（Unsupported 静默不响应）。
 */
fun resolveArtistTap(
    songs: List<Song>,
    id: Long,
    onOpenArtist: (Long) -> Unit,
    onOpenQqArtist: (String) -> Unit,
) {
    val song = songs.firstOrNull { s -> s.artists.any { it.id == id } } ?: return
    when (val target = artistTapTarget(song, id)) {
        is ArtistTapTarget.Netease -> onOpenArtist(target.id)
        is ArtistTapTarget.Qq -> onOpenQqArtist(target.mid)
        ArtistTapTarget.Unsupported -> Unit
    }
}

/** 当前播放判定：同源同 id（状态即形状接线共用）。 */
fun Song.isCurrentOf(current: Song?): Boolean =
    isCurrentSongId(id, source.name, current?.id, current?.source?.name)

/** Measure only when the ordinal digit count or text metrics change, not per lazy row. */
@Composable
internal fun rememberSongIndexWidth(maxOrdinal: Int): Dp {
    val digits = maxOrdinal.coerceAtLeast(1).toString().length
    val style = MaterialTheme.typography.labelLarge.copy(
        fontFamily = InterFamily, fontFeatureSettings = "tnum",
    )
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    return remember(digits, style, density, measurer) {
        val widthPx = ('0'..'9').maxOf { digit ->
            measurer.measure(digit.toString().repeat(digits), style = style, softWrap = false, maxLines = 1).size.width
        }
        with(density) { widthPx.toDp() }.coerceAtLeast(20.dp)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SongRow(song: Song, index: Int? = null, trailingText: String? = null, trailingAction: (@Composable () -> Unit)? = null, onOpenArtist: ((Long) -> Unit)? = null, onLongPress: ((Song) -> Unit)? = null, horizontalPadding: Dp = 24.dp, showSourceBadge: Boolean = false, leading: (@Composable () -> Unit)? = null, titleTrailing: (@Composable () -> Unit)? = null, dimmed: Boolean = false, dimmedLabel: String? = null, isCurrent: Boolean = false, isPlaying: Boolean = false,
    // 2026-12-13 第 4 项：详情页行内文字主题色（标题/歌手/序号/
    // 时长）；null = 原主题色口径，其余调用点不变。
    titleColor: Color? = null, subtitleColor: Color? = null,
    // 2026-12-13 批次 A 第 1 项：当前行选中底色（详情页传封面主题
    // 强档 containerStrong）；null = 全局 primaryContainer。
    // selectedContentColor 是均衡器色，与选中底成对。
    selectedColor: Color? = null, selectedContentColor: Color? = null,
    fadeLongTitle: Boolean = false,
    roundedSelectionProgress: Float? = null,
    selectedSubtitleColor: Color? = null,
    onOpenArtistAt: ((Int) -> Unit)? = null,
    indexWidth: Dp? = null,
    outerRowInteraction: MutableInteractionSource? = null,
    highlighted: Boolean = isCurrent,
    onClick: () -> Unit) {
    val openAlbum = LocalOpenSongAlbum.current?.takeIf { song.hasAlbumDestination() }
    val rowSubtitleColor = if (highlighted && !dimmed) selectedSubtitleColor ?: subtitleColor else subtitleColor
    // Shared detail lists animate a rounded current-track tile; other lists keep their existing treatment.
    val reduceSelectionMotion = roundedSelectionProgress != null && LocalReduceMotion.current
    val currentBg = if (outerRowInteraction == null) {
        animateColorAsState(
            targetValue = if (isCurrent) selectedColor ?: MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            animationSpec = if (reduceSelectionMotion) snap() else TokiMotion.colorTween(),
            label = "songRowCurrentBg",
        ).value
    } else Color.Transparent
    // 第三轮第 12 项：副标题里的歌手名带 "artist" 注解，可点进歌手页；
    // 点副标题其他部分仍走行点击（播放）。不传 onOpenArtist 时副标题
    // 是普通文本（播放队列等处）。
    val subtitle = remember(song) {
        buildAnnotatedString {
            song.artists.forEachIndexed { i, artist ->
                if (i > 0) append(" / ")
                pushStringAnnotation("artist", artist.id.toString())
                pushStringAnnotation("artistOffset", i.toString())
                append(artist.name)
                pop()
                pop()
            }
            if (song.albumName.isNotBlank()) {
                if (song.artists.isNotEmpty()) append(" · ")
                pushStringAnnotation("album", "1")
                append(song.albumName)
                pop()
            }
        }.withInterRuns()
    }
    val leadingSlot: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (index != null) androidx.compose.material3.Text(
                "${index + 1}",
                modifier = Modifier.width(indexWidth ?: 28.dp),
                style = MaterialTheme.typography.labelLarge,
                color = rowSubtitleColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Box(Modifier.size(48.dp).then(if (dimmed) Modifier.alpha(0.5f) else Modifier)) {
                AsyncImage(song.picUrl, song.name, Modifier.matchParentSize().clip(MaterialTheme.shapes.medium), contentScale = ContentScale.Crop)
                if (showSourceBadge) SourceBadge(song.source, size = 20, modifier = Modifier.align(Alignment.TopStart).padding(2.dp))
            }
            leading?.invoke()
        }
    }
    val headlineSlot: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Text(song.name, Modifier.weight(1f, fill = false),
                color = if (dimmed) MaterialTheme.colorScheme.onSurfaceVariant else titleColor ?: Color.Unspecified,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            SongTitleBadges(song, ink = if (dimmed) MaterialTheme.colorScheme.onSurfaceVariant else titleColor ?: MaterialTheme.colorScheme.onSurface)
            if (titleTrailing != null) { Spacer(Modifier.width(6.dp)); titleTrailing() }
        }
    }
    val supportingSlot: @Composable () -> Unit = {
        Column {
            if (!dimmed && (onOpenArtist != null || onOpenArtistAt != null || openAlbum != null)) {
                ClickableText(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(color = rowSubtitleColor ?: MaterialTheme.colorScheme.onSurfaceVariant),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    onClick = { offset ->
                        val ann = subtitle.getStringAnnotations("artist", offset, offset).firstOrNull()
                        val artistOffset = subtitle.getStringAnnotations("artistOffset", offset, offset).firstOrNull()?.item?.toIntOrNull()
                        when {
                            openAlbum != null && subtitle.getStringAnnotations("album", offset, offset).isNotEmpty() -> openAlbum(song)
                            artistOffset != null && onOpenArtistAt != null -> onOpenArtistAt(artistOffset)
                            ann != null && onOpenArtist != null -> ann.item.toLongOrNull()?.let(onOpenArtist)
                            else -> onClick()
                        }
                    },
                )
            } else androidx.compose.material3.Text(subtitle.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = rowSubtitleColor ?: MaterialTheme.colorScheme.onSurfaceVariant)
            if (dimmed && dimmedLabel != null) androidx.compose.material3.Text(dimmedLabel,
                style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
    val trailingSlot: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (roundedSelectionProgress == null && isCurrent && !dimmed)
                EqualizerBars(active = isPlaying, color = selectedContentColor ?: MaterialTheme.colorScheme.onPrimaryContainer)
            if (!dimmed) {
                val duration = trailingText ?: song.durationMs.takeIf { it > 0 }?.let(::formatDuration)
                if (duration != null) androidx.compose.material3.Text(duration,
                    style = MaterialTheme.typography.labelLarge, color = rowSubtitleColor ?: Color.Unspecified)
            }
            trailingAction?.invoke()
        }
    }
    val colors = androidx.compose.material3.ListItemDefaults.colors(
        containerColor = if (outerRowInteraction == null) currentBg else Color.Transparent,
    )
    androidx.compose.material3.ListItem(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { selected = isCurrent },
        enabled = !dimmed,
        leadingContent = leadingSlot,
        supportingContent = supportingSlot,
        trailingContent = trailingSlot,
        onLongClick = if (onLongPress != null) { { onLongPress(song) } } else null,
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 8.dp),
        colors = colors,
        interactionSource = outerRowInteraction,
        content = headlineSlot,
    )
}
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable fun PlaylistCard(
    playlist: Playlist,
    showSourceBadge: Boolean = false,
    cardWidth: Dp = 140.dp,
    // 本轮（0144）T3：首页主路径的共享边界来源——调用方（主页）把根层
    // SharedTransitionScope 与本页 AnimatedContentScope 传进来时，整张卡
    // 成为歌单详情页的 sharedBounds 起点（详情页从卡片边界整页扩张到
    // 全屏，见 HeroMotion）；不传（搜索页等）时行为与之前完全一致。
    heroSharedScope: SharedTransitionScope? = null,
    heroVisibilityScope: AnimatedVisibilityScope? = null,
    emptyArtwork: (@Composable () -> Unit)? = null,
    totalDurationMs: Long? = null,
    onClick: () -> Unit,
) {
    val heroModifier = if (heroSharedScope != null && heroVisibilityScope != null) {
        with(heroSharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = HeroMotion.playlistCoverKey(playlist.id)),
                animatedVisibilityScope = heroVisibilityScope,
                boundsTransform = HeroMotion.PlaylistBounds,
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
            )
        }
    } else {
        Modifier
    }
    // 本轮（0132）第 13 条：卡片总高预算 = 封面 140 + 间隔 8 + 标题
    // bodyMedium 两行 48 + 首数 bodySmall 一行 20 = 216dp。放进固定
    // 行高网格时，网格行高必须 ≥216（主页推荐歌单网格曾按 204/行
    // 给高，首数行被格子底边裁掉约半行，已改 448dp 总高）。封面宽
    // 140dp 落在第 4 条封面钳制区间（128–200dp）内，合规。
    // 本轮（0134）第 5 条：卡宽改参数 cardWidth（默认 140dp 不变）——
    // Pad 主页推荐网格按格宽（128–200 均分）传入，封面随卡宽同缩。
    // 0.1.17 第 2 项：恢复 0.1.15 之前的形态——歌单名在卡片外面：
    // 纯 Column（卡宽）→ 方形封面（20dp 圆角）→ 8dp 间隔 →
    // 标题 bodyMedium 两行 → 首数 bodySmall。0.1.15 第 11 项的 Monet
    // 16%  tint 容器与第 8 项的 Monet 删除一并去掉。
    // 0.1.17 第 2 项：标题与首数用 CJK-Bold-first 的 CjkBoldFamily——
    // InterFamily 里 Inter 条目排在 CJK 之前，Bold 请求永远解析成 Inter，
    // CJK 静态 Bold 文件从未被选中，日文假名只剩合成假粗体（见 NOTES.md）。
    val cardInteraction = remember { MutableInteractionSource() }
    val artworkLoader = LocalContext.current.imageLoader
    val artworkScope = rememberCoroutineScope()
    Column(
        Modifier.width(cardWidth).then(heroModifier)
            .clickable(interactionSource = cardInteraction, indication = null) {
                hintOpenedPlaylistArtwork(artworkLoader, playlist.id, playlist.coverUrl)
                onClick()
            }
            .pressCard(cardInteraction, dimAlpha = 0f),
    ) {
        Box(Modifier.size(cardWidth)) {
            // 0.1.14 第 4 项：封面圆角改 20dp——与 28dp 源徽标（14dp
            // 半径）+ 6dp 间距同心等圆角（14 + 6 = 20），视觉统一。
            val coverShape = RoundedCornerShape(20.dp)
            if (playlist.coverUrl.isBlank() && emptyArtwork != null) {
                Box(Modifier.matchParentSize().clip(coverShape)) { emptyArtwork() }
            } else {
                AsyncImage(
                    playlist.coverUrl,
                    playlist.name,
                    Modifier.matchParentSize().clip(coverShape),
                    contentScale = ContentScale.Crop,
                    onSuccess = { state ->
                        artworkScope.launch { warmPlaylistArtworkColors(artworkLoader, playlist.coverUrl, state.result) }
                    },
                )
            }
            // 第六轮第二批第 21 项：双源都启用时，封面左上角叠 28dp 源徽标
            // （0.1.13 第 1 / 2 / 12 项：图标换各源专属矢量，底色换莫奈色）。
            if (showSourceBadge) {
                SourceBadge(playlist.source, size = 28, modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        TokiText(playlist.name, style = MaterialTheme.typography.bodyMedium, fontFamily = fontFamilyForText(playlist.name, CjkBoldFamily), maxLines = 2, overflow = TextOverflow.Ellipsis)
        val metadata = if (totalDurationMs != null) {
            stringResource(R.string.playlist_count_duration, playlist.trackCount, formatPlaylistCardDuration(totalDurationMs))
        } else {
            stringResource(R.string.common_song_count, playlist.trackCount)
        }
        TokiText(
            metadata, style = MaterialTheme.typography.bodySmall, fontFamily = CjkBoldFamily,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 源徽标（第六轮第二批第 21 项）：只在双源都启用时显示——单源无歧义。
 * 0.1.13 第 1 / 2 项：图标换各源专属矢量（网易云 mingcute
 * netease-music-line、QQ mingcute music-3-line、本地 mdi
 * folder-music-outline）；0.1.16 第 1 项：底色改用户指定的品牌底
 * （网易云 #ff5757、QQ #879101，本地用固定色 0xFFA9A8D8——原 Monet
 * 默认色板 colors[2]，0.1.17 第 8 项 Monet 删除时固化下来），
 * 来源仍由图标形状区分。
 */
val NeteaseBadgeBackground: Color = Color(0xFFFF5757)
val QqBadgeBackground: Color = Color(0xFF879101)
/** YouTube 品牌红（本轮 0124 第 19 项，用户口径 #FF0000）。 */
val YtBadgeBackground: Color = Color(0xFFFF0000)
val LocalBadgeBackground: Color = Color(0xFFA9A8D8)

/** 来源的图标底色（纯函数，可单测）：网易云 / QQ 用上面的品牌底色，本地用固定色。 */
fun sourceBadgeBackground(source: MusicSource): Color = when (source) {
    MusicSource.NETEASE -> NeteaseBadgeBackground
    MusicSource.QQ -> QqBadgeBackground
    MusicSource.YOUTUBEMUSIC -> YtBadgeBackground
    MusicSource.LOCAL -> LocalBadgeBackground
}

/** Keep brand badges white; a dark glyph has much stronger contrast on the pale device badge. */
internal fun sourceBadgeIconColor(source: MusicSource): Color =
    if (source == MusicSource.LOCAL) Color.Black else Color.White

@Composable
fun SourceBadge(source: MusicSource, size: Int = 20, modifier: Modifier = Modifier) {
    val iconRes = when (source) {
        MusicSource.NETEASE -> R.drawable.ic_source_netease
        MusicSource.QQ -> R.drawable.ic_source_qq
        MusicSource.YOUTUBEMUSIC -> R.drawable.ic_local_music
        MusicSource.LOCAL -> R.drawable.ic_local_music
    }
    Box(
        modifier.size(size.dp).clip(CircleShape).background(sourceBadgeBackground(source)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = when (source) {
                MusicSource.NETEASE -> "NeteaseMusic"
                MusicSource.QQ -> "QQMusic"
                MusicSource.YOUTUBEMUSIC -> "YouTubeMusic"
                MusicSource.LOCAL -> "Device"
            },
            tint = sourceBadgeIconColor(source),
            modifier = Modifier.size((size * 0.6).dp),
        )
    }
}

/**
 * 裸来源 icon（0.1.17 第 9 项）：只有图标本身、无背景圆。0.1.19 第 1 项起
 * 推荐新歌行里放在歌名文字之后（SongRow titleTrailing 槽），边长与歌名
 * 行高相等；来源用品牌色 tint 区分（与徽标底色同色）。
 */
@Composable
fun SourceIcon(source: MusicSource, size: Int = 20, modifier: Modifier = Modifier, tint: Color? = null) {
    val iconRes = when (source) {
        MusicSource.NETEASE -> R.drawable.ic_source_netease
        MusicSource.QQ -> R.drawable.ic_source_qq
        MusicSource.YOUTUBEMUSIC -> R.drawable.ic_local_music
        MusicSource.LOCAL -> R.drawable.ic_local_music
    }
    Icon(
        painterResource(iconRes),
        contentDescription = when (source) {
            MusicSource.NETEASE -> "NeteaseMusic"
            MusicSource.QQ -> "QQMusic"
            MusicSource.YOUTUBEMUSIC -> "YouTubeMusic"
            MusicSource.LOCAL -> "Device"
        },
        // 默认品牌色（与徽标底色同色）；调用方可传 tint 覆盖——播放页
        // 更多面板头部按用户要求与相邻文字同色（本轮第 8 条）。
        tint = tint ?: sourceBadgeBackground(source),
        modifier = modifier.size(size.dp),
    )
}

/** 40dp 圆形小播放钮（搜索行与推荐新歌行共用：时长保留，钮另加在最右）。 */
@Composable
fun SmallRoundPlayButton(onClick: () -> Unit) {
    androidx.compose.material3.FilledTonalIconButton(onClick = onClick) {
        androidx.compose.material3.Icon(Icons.Rounded.PlayArrow, contentDescription = null)
    }
}

/**
 * 胶囊 pill 组（第六轮第二批第 11 项，TokiUI 语义 token 搭法，不用 M3
 * 原生分段按钮）：外层 28dp 圆角容器（surfaceContainer 底），内放等宽
 * pill；选中 pill 为 primaryContainer 底 + onPrimaryContainer 色字
 * （titleMedium Bold），未选中 onSurfaceVariant 色字；选中底块随选择
 * 滑动。
 * 0.1.17 第 10 项（切换动画优化）：指示器只动画 x 偏移一个值（px），
 * 用 TokiMotion.segmented()（250/0.1 小控件档；之前是手写 spring +
 * offset/width 两个 animateDpAsState，会漂移，
 * 旋转时 width 也被弹簧带一下）；宽度直接由实测容器宽得出，不动画。
 * 标签颜色用 animateColorAsState + colorTween() 过渡（之前瞬间
 * 切换）；选项加 pressScale（与底栏/返回 chip 同款按压反馈）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TokiPillGroup(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    androidx.compose.material3.SingleChoiceSegmentedButtonRow(modifier = modifier) {
        options.forEachIndexed { index, label ->
            androidx.compose.material3.SegmentedButton(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(index, options.size),
            ) { androidx.compose.material3.Text(label) }
        }
    }
}
@Composable
fun Avatar(url: String, size: Int = 40, defaultImage: Painter? = null) {
    // Local custom images use a File; an empty URL explicitly selects the default.
    val model: Any? = when {
        url.isBlank() -> null
        url.startsWith("/") -> java.io.File(url)
        else -> url
    }
    AsyncImage(
        model = model,
        contentDescription = stringResource(R.string.common_avatar),
        modifier = Modifier.size(size.dp).clip(CircleShape),
        placeholder = defaultImage,
        error = defaultImage,
        fallback = defaultImage,
        contentScale = ContentScale.Crop,
    )
}
fun formatDuration(ms: Long): String { val s = ms / 1000; return "%d:%02d".format(java.util.Locale.US, s / 60, s % 60) }
/** 歌单总时长：满 1 小时仍写“x 分 y 秒”（第二轮第 8 项，如 72分20秒），不用“x 小时 y 分”。 */
fun formatTotalDurationMs(ms: Long): String { val s = ms / 1000; return com.tokimusic.app.data.AppStrings.getOrFallback(com.tokimusic.app.R.string.common_duration_min_sec, "%1\$d分%2\$02d秒", s / 60, s % 60) }

/**
 * 第五轮第 23 项：时长紧凑显示——整小时只显示 "1537h"，有零头时带一位小数
 * （如 "1537.5h"）。纯整数运算（零头四舍五入到 0.1h，59 分钟 → "1h"），
 * 不用 String.format，免 locale 的小数点问题。
 */
fun formatHours(totalMinutes: Long): String {
    val hours = totalMinutes / 60
    val tenths = ((totalMinutes % 60) * 10 + 30) / 60
    val (h, t) = if (tenths == 10L) Pair(hours + 1, 0L) else Pair(hours, tenths)
    return if (t == 0L) "${h}h" else "$h.${t}h"
}

/** 两个毫秒时间戳之间隔了多少个整天（向下取整；当天为 0 天；时钟回拨时不为负）。第五轮第 24 项。 */
fun daysSince(firstMs: Long, nowMs: Long): Long = ((nowMs - firstMs) / 86_400_000L).coerceAtLeast(0L)

/**
 * 自定义 ID 的默认值（0.1.17 第 15 项，纯函数，可单测）：不改就是注册的
 * 年月日时，格式 YYMMDDHH（如 26112511 = 2026 年 11 月 25 日 11 时注册），
 * 设备本地时区、精确到小时。注册时间取首次登录时间戳 firstLoginMs
 * （服务端 createTime 恒 -1 不能用，见 NeteaseClient；首次登录只记一次，
 * 退出不清除）；未记录（0，如 QQ 单登录）时回落到 uid（旧行为）。
 */
fun defaultCustomId(firstLoginMs: Long, uid: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String =
    if (firstLoginMs > 0L) {
        java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(firstLoginMs), zone)
            .format(java.time.format.DateTimeFormatter.ofPattern("yyMMddHH", java.util.Locale.US))
    } else uid.toString()

/**
 * 边缘淡入淡出（0.1.13 第 16 / 17 项）：内容在上下或左右边缘做 alpha
 * 渐隐，滚动到边缘时不生硬截断。DstIn 把渐变当 alpha 蒙版乘在已画
 * 内容上；边缘带宽 [edge]，内容比两倍带宽还短时不画（免得整块变淡）。
 * 0.1.14 第 11 条：DstIn 必须画在 saveLayer 里——之前没有 saveLayer，
 * 渐变的透明区会把父级背景也擦掉，上下两端露出一整条黑带（歌词页 /
 * 队列首行被盖、当前行深色带）。纯 Modifier，可单测的只有调用方逻辑，
 * 本身真机验。
 * 0.1.18 第 11 项：[top] / [bottom] 可单独开关上下淡出（默认全开，
 * 与之前一致）——队列页停在顶部时关掉顶部淡出，第一行不无故变淡。
 * 本轮（0127）第 14 条：水平方向补 [left] / [right] 同款开关（默认
 * 全开）——关键前提是本修饰符必须挂在「显示区域」容器上：渐变按
 * draw 作用域的 size（容器宽）锚定，才是区域遮罩；挂在被跑马灯按
 * 全文宽测量的文本上，size 是全文宽，淡边会锚在字形两端（旧歌名
 * 实现的 bug）。
 */
fun Modifier.fadingEdges(
    horizontal: Boolean = false,
    vertical: Boolean = false,
    edge: Dp = 32.dp,
    top: Boolean = true,
    bottom: Boolean = true,
    // 本轮（0127）第 14 条：水平方向同样可单独开关左右（默认全开，与
    // 之前一致）——歌名跑马灯的区域遮罩按滚动位置决定：未滚时只淡
    // 右缘、滚过后左缘也淡、滚到尾右缘不再淡。
    left: Boolean = true,
    right: Boolean = true,
): Modifier = this.drawWithContent {
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(Offset.Zero, size), Paint())
        drawContent()
        val e = edge.toPx()
        if (vertical && e > 0f && (top || bottom) && size.height > (if (top) e else 0f) + (if (bottom) e else 0f)) {
            val stops = ArrayList<Pair<Float, Color>>(4)
            if (top) {
                stops.add(0f to Color.Transparent)
                stops.add(e / size.height to Color.Black)
            } else {
                stops.add(0f to Color.Black)
            }
            if (bottom) {
                stops.add((size.height - e) / size.height to Color.Black)
                stops.add(1f to Color.Transparent)
            } else {
                stops.add(1f to Color.Black)
            }
            drawRect(
                brush = Brush.verticalGradient(*stops.toTypedArray()),
                blendMode = BlendMode.DstIn,
            )
        }
        if (horizontal && e > 0f && (left || right) && size.width > (if (left) e else 0f) + (if (right) e else 0f)) {
            val stops = ArrayList<Pair<Float, Color>>(4)
            if (left) {
                stops.add(0f to Color.Transparent)
                stops.add(e / size.width to Color.Black)
            } else {
                stops.add(0f to Color.Black)
            }
            if (right) {
                stops.add((size.width - e) / size.width to Color.Black)
                stops.add(1f to Color.Transparent)
            } else {
                stops.add(1f to Color.Black)
            }
            drawRect(
                brush = Brush.horizontalGradient(*stops.toTypedArray()),
                blendMode = BlendMode.DstIn,
            )
        }
        canvas.restore()
    }
}
/**
 * TokiMusic 深灰卡片行（资料库 5 行、设置 4 行共用）：左侧线条图标 + 白字标题 +
 * 可选说明 + 右侧 chevron，整行可点。圆角 20dp，卡片色 surfaceContainer
 *（为 #1C1C1E）。
 *
 * [horizontalPadding]：弹窗内使用时传 0dp（TokiSheetContainer 容器已有
 * 24dp 内边距）；设置弹窗内的行沿用 4dp 的既有样式。
 */
@Composable
fun TokiCardRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    horizontalPadding: Dp = 24.dp,
    // 0.1.15 第 11 项：卡片底色可传——资料库五个分区卡按色板取色；
    // 不传时保持原来的 surfaceContainer。
    backgroundColor: androidx.compose.ui.graphics.Color? = null,
    listPosition: SegmentPosition? = null,
    onClick: (() -> Unit)? = null,
) {
    val cardInteraction = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .clip(listPosition?.let(::detailListRowShape) ?: RoundedCornerShape(20.dp))
            .background(backgroundColor ?: MaterialTheme.colorScheme.surfaceContainer)
            .let {
                if (onClick != null) it.clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = onClick,
                ).pressCard(cardInteraction) else it
            }
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            TokiText(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) TokiText(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Secondary action sheets share the same measured floating glass surface as Mine and More. */
@Composable
fun TokiSheetContainer(
    onDismiss: () -> Unit,
    hazeState: dev.chrisbanes.haze.HazeState? = null,
    onBackToParent: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    TokiFloatingGlassSheet(
        onDismiss = onDismiss,
        hazeState = hazeState,
        onBackToParent = onBackToParent,
        initiallyExpanded = true,
    ) {
        Column(
            Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .reportFloatingSheetContentHeight()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content,
        )
    }
}

/**
 * 均衡器动画（原 PlayerScreen 队列行私有，第 3 步抽取共用）：4 根条
 * 错峰跳动，暂停时静止低位。当前播放行尾部与队列封面共用。
 * 条高 tween 是无限循环的节拍动画、非转场规格，不进令牌表。
 */
@Composable
fun EqualizerBars(active: Boolean, color: Color = Color.White) {
    val reduceMotion = LocalReduceMotion.current
    val heights = when {
        !active -> listOf(4f, 4f, 4f, 4f)
        reduceMotion -> listOf(9f, 14f, 11f, 7f)
        else -> {
            val transition = rememberInfiniteTransition(label = "equalizer")
            val bar0 by transition.animateFloat(4f, 16f, infiniteRepeatable(androidx.compose.animation.core.tween(520), RepeatMode.Reverse), label = "eq0")
            val bar1 by transition.animateFloat(4f, 14f, infiniteRepeatable(androidx.compose.animation.core.tween(640, delayMillis = 130), RepeatMode.Reverse), label = "eq1")
            val bar2 by transition.animateFloat(4f, 17f, infiniteRepeatable(androidx.compose.animation.core.tween(470, delayMillis = 260), RepeatMode.Reverse), label = "eq2")
            val bar3 by transition.animateFloat(4f, 13f, infiniteRepeatable(androidx.compose.animation.core.tween(580, delayMillis = 90), RepeatMode.Reverse), label = "eq3")
            listOf(bar0, bar1, bar2, bar3)
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(18.dp),
    ) {
        heights.forEach { h ->
            Box(
                Modifier.width(3.dp).height(h.dp)
                    .background(color, RoundedCornerShape(1.5.dp)),
            )
        }
    }
}
