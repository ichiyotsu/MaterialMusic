package com.tokimusic.app.ui.player

import com.tokimusic.shared.player.PadPlayerLayout
import com.tokimusic.shared.player.PadPlayerMainLayout
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tokimusic.app.data.lyric.LyricLine
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.R
import com.tokimusic.app.ui.components.PadPopupWidthFraction
import com.tokimusic.app.ui.components.PopupCornerRadius
import com.tokimusic.app.ui.components.PopupEdgeInset
import com.tokimusic.app.ui.components.TokiFloatingGlassSheet
import com.tokimusic.app.ui.components.reportFloatingSheetContentHeight
import com.tokimusic.app.data.lyric.YrcParser
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.player.LiveLyricLine
import com.tokimusic.app.player.PlayMode
import com.tokimusic.app.player.PlayerState
import com.tokimusic.app.player.lyricDocumentKey
import com.tokimusic.app.player.queueRowState
import com.tokimusic.app.player.QueueRowState
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.SegmentPosition
import com.tokimusic.app.ui.components.predictiveBackTransform
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.components.EqualizerBars
import com.tokimusic.app.ui.components.TokiSlider
import com.tokimusic.app.ui.components.TokiSwitch
import com.tokimusic.app.ui.components.SongRow
import com.tokimusic.app.ui.components.ArtistTapTarget
import com.tokimusic.app.ui.components.artistTapTarget
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.moreSheetGlassVeil
import com.tokimusic.app.ui.theme.detailCoverThemeFor
import com.tokimusic.app.ui.theme.tokiContentGlassMiniPlayer
import com.tokimusic.app.ui.components.fadingEdges
import dev.chrisbanes.haze.HazeState
import com.tokimusic.app.ui.components.TokiLongPressLabel
import com.tokimusic.app.ui.pressRebound
import com.tokimusic.app.ui.pressScale
import com.tokimusic.app.ui.theme.TokiPlayKey
import com.tokimusic.app.ui.components.TokiGlassIconButton
import com.tokimusic.app.ui.theme.TokiPlayKeyIcon
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.TokiScrollChipBackdrop
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import com.tokimusic.app.ui.components.TokiText

/**
 * TokiMusic 迷你播放器：深灰胶囊（#2C2C2E），16dp 边距，小封面 + 歌名/歌手 +
 * 播放/下一曲两钮，底部 2dp 细进度线。悬浮在导航胶囊上方。
 *
 * 第二轮第 1 项：迷你播放器之前是纯色卡片、完全没有模糊，亮背景下显透。
 * 曾与导航胶囊同配方（加强档磨砂 32dp + 45% veil）。
 * 0.1.18 第 25 项：拆出自己的玻璃（调用方传 tokiContentGlassMiniPlayer）——
 * 85dp 强模糊、不上色（无 tint、无 veil），纯模糊背后内容；玻璃关闭时
 * 回退纯色 #2C2C2E（[glass] 只在 glassOn 时才被套用）。
 * 0.1.19 第 5 项：纯模糊在纯黑背景上看不见——调用方在模糊之上叠一层
 * 动态底（25% 深灰基准、按封面亮度提亮/加深，见 miniPlayerGlassVeil），
 * 本组件的形状/布局不变。
 * 0.1.21 第 4 项：玻璃关的实色回退已删，glass 恒套用，glassOn 参数删除。
 */
/**
 * 本轮（0127）第 11 条：MiniPlayer 第一行的实时歌词文本（纯函数）。
 * 当前行按 [YrcParser.activeLineIndex] 判定（与实时歌词通知 / 悬浮
 * 歌词同一口径）；无歌词、位置在首行之前、当前行文本为空（间奏
 * 空行）时回退歌名——第一行永不留空。
 */
fun miniPlayerLyricText(lines: List<LyricLine>, positionMs: Long, fallbackTitle: String): String {
    val idx = YrcParser.activeLineIndex(lines, positionMs)
    if (idx < 0) return fallbackTitle
    return lines[idx].text.trim().ifEmpty { fallbackTitle }
}

/**
 * A position clock is observed by the seek bar or draw layer, not the whole
 * player. Its identity follows the song, including queue replacements at the same index.
 */
@Composable
private fun rememberPlaybackPosition(
    vm: AppViewModel,
    songKey: String,
    isPlaying: Boolean,
    playingIntervalMs: Long,
    pausedIntervalMs: Long,
): MutableLongState {
    val position = remember(vm, songKey) { mutableLongStateOf(vm.player.currentPosition()) }
    LaunchedEffect(position, isPlaying, playingIntervalMs, pausedIntervalMs) {
        while (true) {
            position.longValue = vm.player.currentPosition()
            delay(if (isPlaying) playingIntervalMs else pausedIntervalMs)
        }
    }
    return position
}

/**
 * 本轮（0127）第 12 条：MiniPlayer Pro 的长按触发时长（毫秒）。
 * 初版 3 秒，0.1.25 真机反馈后改 1.5 秒（用户 2026-11-28 定）。
 * 纯值，单测锁定。
 */
internal const val MINI_PRO_LONG_PRESS_MS = 1_500L

@Composable
fun MiniPlayer(
    state: PlayerState,
    vm: AppViewModel,
    onOpen: () -> Unit,
    glass: Modifier = Modifier,
    coverColors: CoverColors? = null,
    onProTrigger: () -> Unit = {},
    // Phase C 第 2 步：sheet 的 collapsed 内容层形态——几何/玻璃/圆角
    // 归 PlayerSheet 容器，本组件只画内容（去自带横边距与玻璃）；
    // 封面由 sheet 的单封面 overlay 绘制（coverHidden 时本处隐形、
    // 占位保留）；pressInteraction 供 sheet 做按压膨胀+高光连续性。
    sheetContent: Boolean = false,
    coverHidden: Boolean = false,
    // 2026-12-12 第 2a 项：自绘封面透明度（绘制期读，sheet 转场
    // 初段与 overlay 交叉淡入用）；默认恒 1。
    coverAlpha: () -> Float = { 1f },
    pressInteraction: MutableInteractionSource? = null,
    // 2026-12-11 第 1 项：详情页封面主题色——非空时内容色（歌词行/
    // 歌名行/播放图标/进度条）走主题 on 色，与根层换好的主题底配对；
    // 空 = 当前应用主题文字色 + 歌曲封面进度色。
    theme: com.tokimusic.app.ui.theme.DetailCoverTheme? = null,
    // 2026-12-13 批次 A 第 4 项：详情页内极淡阴影边缘（Pad 本体
    // 形态用；手机 sheetContent 形态阴影在 PlayerSheet 容器上）。
    faintShadow: Boolean = false,
    onSurfaceBounds: ((Rect) -> Unit)? = null,
    onArtworkBounds: ((Rect) -> Unit)? = null,
) {
    val song = state.current ?: return
    val playbackPosition = rememberPlaybackPosition(
        vm, lyricDocumentKey(song), state.isPlaying, playingIntervalMs = 500L, pausedIntervalMs = 2_000L,
    )
    val lyrics by vm.lyrics.collectAsState()
    // Most polls stay on the same lyric. Only its visible text invalidates the
    // title's composition; the thin progress indicator reads the clock while drawing.
    val lyricLine by remember(lyrics, playbackPosition, song.name) {
        derivedStateOf(structuralEqualityPolicy()) {
            miniPlayerLyricText(lyrics, playbackPosition.longValue, song.name)
        }
    }
    // 本轮（0127）第 12 条：长按满 1.5 秒触发 MiniPlayer Pro 的时间戳
    // （墙钟），onOpen 据此吞掉触发后紧跟的那次点按。
    var proFiredWallMs by remember { mutableLongStateOf(0L) }
    val playLabel = if (state.isPlaying) stringResource(R.string.common_pause) else stringResource(R.string.common_play)
    // 0.1.21：左右划切歌的累计位移（pointerInput 里累加，松手按
    // 72dp 阈值判定；点按打开播放页不受影响——拖动成立后 click
    // 会被手势消费取消）。
    var swipeTotalPx by remember { mutableFloatStateOf(0f) }
    val scheme = MaterialTheme.colorScheme
    val dark = LocalDarkTheme.current
    val titleColor = theme?.onContainer ?: scheme.onSurface
    val subtitleColor = when {
        theme != null -> theme.onContainer.copy(alpha = if (dark) 0.72f else 0.88f)
        dark -> Color(0xFFD9D9D9)
        else -> scheme.onSurfaceVariant
    }
    // 0.1.18 第 6 项：播放/暂停 icon 切换补淡入淡出 + 缩放（之前瞬切）。
    val shape = RoundedCornerShape(percent = 50)
    val edgeColor = titleColor.copy(alpha = 0.16f)
    val artworkShape = RoundedCornerShape(14.dp)
    Box(
        (if (sheetContent) {
            Modifier.fillMaxSize()
        } else {
            Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                .then(
                    when {
                        faintShadow -> com.tokimusic.app.ui.theme.tokiFaintShadowModifier(1f, shape, detailChrome = true)
                        !dark -> Modifier.shadow(2.dp, shape, clip = false)
                        else -> Modifier
                    },
                )
                .then(if (onSurfaceBounds == null) Modifier else Modifier.onGloballyPositioned { onSurfaceBounds(it.boundsInRoot()) })
                .clip(shape).then(glass)
        })
            // A hairline keeps the collapsed glass legible over white artwork
            // without replacing the glass on either phone or tablet.
            .then(if (!dark) Modifier.border(0.75.dp, edgeColor, shape) else Modifier)
            // 本轮（0127）第 12 条：长按触发 Pro 后 600ms 内的点按吞掉
            // （松手时观察者已 consume 抬手事件，这里是双保险）。
            .clickable(
                interactionSource = pressInteraction,
                indication = if (pressInteraction != null) null else ripple(),
            ) {
                if (System.currentTimeMillis() - proFiredWallMs > 600) onOpen()
            }
            // 本轮（0127）第 12 条：长按满 1.5 秒触发 MiniPlayer Pro——
            // Initial 阶段被动观察（不打扰点按/横滑/钮的既有手势）：
            // 按住不放、位移不超 touchSlop 满 1.5 秒即触发；触发后
            // consume 该指针的后续事件（抬手不再算点按、拖动不再切歌）。
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val first = awaitPointerEvent(PointerEventPass.Initial)
                        val down = first.changes.firstOrNull { it.changedToDown() } ?: continue
                        val downId = down.id
                        val downPos = down.position
                        val deadline = down.uptimeMillis + MINI_PRO_LONG_PRESS_MS
                        var lastUptime = down.uptimeMillis
                        var fired = false
                        var done = false
                        while (!done && !fired) {
                            val remaining = deadline - lastUptime
                            if (remaining <= 0) {
                                fired = true
                                proFiredWallMs = System.currentTimeMillis()
                                onProTrigger()
                                break
                            }
                            val ev = withTimeoutOrNull(remaining) {
                                awaitPointerEvent(PointerEventPass.Initial)
                            }
                            if (ev == null) {
                                fired = true
                                proFiredWallMs = System.currentTimeMillis()
                                onProTrigger()
                            } else {
                                val ch = ev.changes.firstOrNull { it.id == downId } ?: continue
                                lastUptime = ch.uptimeMillis
                                if ((ch.previousPressed && !ch.pressed)) {
                                    done = true
                                } else if ((ch.position - downPos).getDistance() > viewConfiguration.touchSlop) {
                                    done = true
                                }
                            }
                        }
                        while (fired && !done) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == downId } ?: continue
                            ch.consume()
                            if ((ch.previousPressed && !ch.pressed)) done = true
                        }
                    }
                }
            }
            // 0.1.21：左右划切歌——左划下一首、右划上一首（72dp
            // 阈值触发）；进度条是纯展示（不可交互），不与手势冲突。
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { swipeTotalPx = 0f },
                    onHorizontalDrag = { _, dragAmount -> swipeTotalPx += dragAmount },
                    onDragEnd = {
                        val thresholdPx = 72.dp.toPx()
                        when {
                            swipeTotalPx <= -thresholdPx -> vm.player.next()
                            swipeTotalPx >= thresholdPx -> vm.player.previous()
                        }
                        swipeTotalPx = 0f
                    },
                    onDragCancel = { swipeTotalPx = 0f },
                )
            },
    ) {
        Column {
            // 本轮（0132）第 6 条：播放钮距右与距底等距——钮右缘到胶囊
            // 右缘 = Row 右 padding；钮下缘到胶囊下缘 = Row 下 padding
            // 6dp + 进度条 2dp = 8dp。旧值右 padding 9dp（差 1dp 且是
            // 唯一不对称处，手机/Pad 共用本组件、一处修两端）。改右
            // padding 为 8dp，两距同为 8dp；左侧 9dp 不动（封面中线
            // 与进度条 38dp 锚点按左侧几何算，不受影响），总高不变。
            Row(Modifier.padding(start = 9.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // 0.1.13 第 9 项：迷你封面 48dp → 56dp。
                // 0.1.18 第 7 项：封面圆角改回 0.1.16 的 14dp（0.1.17 第 5 项
                // 改成的 percent 50 近圆形撤回；外层 shape 本就是 0.1.16 的
                // percent 50，未动）；高度降 10%：封面 56dp → 50dp、Row
                // padding 10dp → 9dp，总高 78dp → 70dp（-10.3%）。
                // 0.1.18 第 19 项：播放钮 48dp → 56dp、图标 28dp → 32dp；
                // Row 纵向 padding 9dp → 6dp（横向仍 9dp），总高仍 70dp
                //（6+56+6+2）；下一首钮 offset x -6dp 左移（与播放钮间距
                // 10dp → 4dp 视觉），封面/歌名区不动。
                // 0.1.21 第 3 项：封面再往右挪一点——offset x +4dp（仅
                // 视觉位移，不动 Row 布局与歌名/按钮位置）；封面竖直中
                // 线随之从 34dp 移到 38dp，进度条两端跟着改（见下）。
                // Phase C 第 2 步：0144 T1 共享元素退役——sheet 形态下
                // 封面所有权归单封面 overlay，本处只留 50dp 占位
                // （coverHidden 时隐形）；Pad 形态照常自绘。
                Box(
                    Modifier.offset(x = 4.dp).size(50.dp)
                        .then(if (onArtworkBounds == null) Modifier else Modifier.onGloballyPositioned {
                            onArtworkBounds(it.boundsInRoot())
                        })
                        .graphicsLayer { alpha = if (coverHidden) 0f else coverAlpha() }
                        .clip(artworkShape)
                        .background(if (dark) Color.Black.copy(alpha = 0.3f) else scheme.surfaceContainerHighest)
                        .then(if (!dark) Modifier.border(0.5.dp, edgeColor, artworkShape) else Modifier),
                ) {
                    AsyncImage(song.picUrl, song.name, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                }
                Column(Modifier.weight(1f)) {
                    // 本轮（0127）第 11 条：第一行 = 实时歌词行（无歌词
                    // 回退歌名，见 miniPlayerLyricText），长行走跑马灯；
                    // 第二行 =「歌名 · 歌手」。
                    ConditionalFadeMarqueeText(
                        lyricLine,
                        fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(lyricLine),
                        style = MaterialTheme.typography.titleMedium,
                        color = titleColor,
                    )
                    TokiText("${song.name} · ${song.artistText}", fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.artistText), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = subtitleColor)
                }
                // 第六轮第 32 项：迷你播放器的播放 / 下一曲钮也按压回弹（计划里
                // 写的“星标/更多”在 MiniPlayer 里不存在——这里只有播放与下一曲
                // 两个圆钮；星标/更多在播放器标题行，走 CircleArtButton）。
                TokiLongPressLabel(playLabel) {
                    val playInteraction = remember { MutableInteractionSource() }
                    // 2026-12-13 第 1 项：播放钮不要底色——去掉白色
                    // 圆底与描边，只留图标（主题色/主题 on 色），
                    // 按压回弹保留。
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(percent = 50))
                            .clickable(interactionSource = playInteraction, indication = null) { vm.player.toggle() }
                            .pressRebound(playInteraction),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedPlayPauseGlyph(
                            playing = state.isPlaying,
                            actionLabel = playLabel,
                            tint = theme?.onContainer ?: scheme.onSurface,
                            size = 32.dp,
                        )
                    }
                }
                // 0.1.21：下一首按钮移除（左右划切歌替代）；播放 /
                // 暂停钮成为控制区最右端的唯一按钮。
            }
            // 第五轮第 9 项：细进度线用当前播放歌曲的封面取色（与播放器页
            // 滑杆同款逻辑）；没传取色时走默认主题色。
            // 0.1.19 第 2 项：改前进度条 fillMaxWidth 通栏——胶囊两端是
            // 半圆弧，条的两端伸进弧区、视觉上漏出胶囊轮廓（玻璃开时
            // 85dp 无色模糊下更明显）。改成横向内收：start 34dp = Row
            // 横向 padding 9dp + 封面 50dp 的一半，即 0% 正对封面竖直
            // 中线（也正好是胶囊左半圆的弧心 x≈35dp 处，条从胶囊全高
            // 位置起步）；end 9dp 与 Row 右侧 padding 一致，100% 停在
            // 内容内侧右缘。条高 2dp 与颜色不动，外层 Box 的 clip 兜底。
            // 0.1.21 第 2+3 项：封面 offset +4dp 后中线移到 38dp，start
            // 跟到 38dp；end 按用户要求与 0% 等距缩进，同为 38dp（不再
            // 用 Row 右侧 padding 的 9dp）。
            LinearProgressIndicator(
                progress = { if (song.durationMs > 0) (playbackPosition.longValue.toFloat() / song.durationMs).coerceIn(0f, 1f) else 0f },
                Modifier.fillMaxWidth().padding(start = 38.dp, end = 38.dp).height(2.dp),
                color = theme?.accent ?: coverColors?.onCoverText() ?: ProgressIndicatorDefaults.linearColor,
                trackColor = theme?.onContainer?.copy(alpha = 0.3f) ?: coverColors?.onCoverText()?.copy(alpha = 0.3f) ?: ProgressIndicatorDefaults.linearTrackColor,
            )
        }
    }
}

/**
 * 歌词区底边在面板渐变中的高度比例（纯函数，单测覆盖）：面板渐变
 * 画满整个面板高，歌词区底边在面板底边上方 [bottomInsetPx] 处，
 * 底部淡出端色应取该位置的真实渐变色（与播放器页 0.1.7 的量法
 * 同理）；面板高未知（首帧未量到）时回退 1f。
 */
internal fun miniProBottomFadeFraction(panelHeightPx: Int, bottomInsetPx: Float): Float =
    if (panelHeightPx <= 0) 1f else (1f - bottomInsetPx / panelHeightPx).coerceIn(0f, 1f)

/**
 * 本轮（0127）第 12 条：MiniPlayer Pro——长按 MiniPlayer 满 1.5 秒
 * 触发，在当前页面顶部半屏展开的播放器面板（由 TokiMusicApp 画在
 * 根层）。面板全幅只有歌词：24dp 边距内 LyricsView 复用播放页实现
 * （居左、距离/边缘淡入淡出、字号与逐字/翻译/时序偏移等设置全同
 * 播放页），可滚动、点行跳播；本轮（0132）第 9 条起面板内无任何
 * 控件（原右下播放/暂停键已删）。背景 = 当前歌曲封面取色渐变
 * （coverColors.toBrush()，与播放页同源）；Pad 形态另在右半幅
 * 叠模糊封面背景层（见函数内注释）。
 * 关闭：面板外（下半屏）点按、系统返回键；无当前歌曲时自关。
 *
 * 初版（0.1.25）是横向 1:2 分布：左列封面/歌名/歌手/收藏钮 + 整列
 * 横滑切歌，歌词在右 2/3。0.1.25 真机反馈修复 + 改版（2026-11-28，
 * 用户定）：左列整体删除、歌词全幅；同时修三处缺陷——
 * - 播放键位置：初版把 align(BottomEnd) 放在 TokiLongPressLabel
 *   （TooltipBox）内部的 Box 上——TooltipBox 自身是外层 Box 的子
 *   元素、无 align 时按默认 TopStart 落位，内部 align 是给
 *   TooltipBox 内部布局的 parent data、被吞，键实际落在右列左上
 *   角（截图实证）。0.1.15 第 9 项在歌词区「回到当前行」钮上修过
 *   同款问题：align 必须落在作为目标 Box 直接子元素的普通 Box
 *   上，TooltipBox 只包键本身。本函数按此先例改。
 * - 歌词上下磨砂带伪影（截图顶部黑带 + 底部白色模糊块）：LyricsView
 *   的 tokiGlassFade 用 HazeInput.Backdrop 采样 hazeSource 记录的
 *   窗口内容；本面板画在根层、面板渐变不在 hazeSource 内容树
 *   （TokiMusicApp Scaffold 内容）内，磨砂带采样到的是面板背后的
 *   页面——顶部是页面黑底（黑带）、底部是亮色歌单卡（白块，内含
 *   被糊的封面形状）。播放页同款带正常，是因为播放页在 hazeSource
 *   树内、采样到的正是自己的渐变。本面板传 hazeState = null 关掉
 *   磨砂带，只保留与面板渐变同源的颜色渐变淡出（恒正确）。
 * - 底部淡出端色：初版 colorAt(1f) 取面板最底边色，但歌词区底边
 *   在面板底边上方 24dp 处，端色偏深一截（同播放器页 0.1.7 修过
 *   的错位）；改按量到的面板高取真实位置色
 *   （miniProBottomFadeFraction）。
 * 本轮（0132）第 9 条：① 播放/暂停键整体删除（所有形态）——0128
 * 记录的「回到当前行钮与播放键右下重叠」随之消失，面板内不再有
 * 任何控件，点歌词行跳播保留；② Pad 形态：面板右半幅（50%）铺
 * 当前歌曲封面的模糊化背景层（大半径模糊 + 轻微放大藏边，左缘
 * 以面板渐变底色渐隐衔接），歌词只占左半幅；手机保持整幅歌词。
 * 本轮（0132）第 12 条：① 面板改「更多」页同款设计——玻璃底
 * （tokiContentGlassMiniPlayer + moreSheetGlassVeil，与 MoreSheet
 * 同配方）+ 同款 0.32 黑遮罩 + 同款自绘拖柄（32×4dp），不再是
 * 独立的实色渐变弹窗；LyricsView 内部仍传 hazeState = null
 * （根层采样问题与底材无关，见上）。② Pad 形态改右下停靠面板
 * （0130 第 6 条的停靠形态推广）：宽 560dp（歌词比「更多」页的
 * 操作列表需要更宽，形态同、宽度自定）、高 72%，第 9 条的模糊
 * 封面右半幅层保留在面板内。
 */
@Composable
fun MiniPlayerPro(vm: AppViewModel, coverColors: CoverColors, onClose: () -> Unit, pad: Boolean = false, hazeState: HazeState, miniBounds: Rect? = null) {
    val state by vm.player.state.collectAsState()
    val song = state.current
    if (song == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val lyrics by vm.lyrics.collectAsState()
    val lightMode = !LocalDarkTheme.current
    val lightPalette = if (lightMode) detailCoverThemeFor(coverColors, lightMode = true) else null
    // A second pale veil keeps dark text readable over changing artwork while leaving blur visible.
    val proSurface = lightPalette?.container?.copy(alpha = 0.48f) ?: Color.Transparent
    // 2026-12-13 第 13 项预测性返回：面板缩放/位移/圆角预览，
    // 确认关闭、取消回弹（transform 挂根 Box）。
    val predictiveState = com.tokimusic.app.ui.components.rememberPredictiveBackState()
    com.tokimusic.app.ui.components.PredictiveBackPreview(state = predictiveState) { onClose() }
    // 底部淡出端色按歌词区底边的真实渐变位置取（见类注释）；布局
    // 量到之前 fraction 回退 1f，首帧即接近正确值（同播放器页口径）。
    val density = LocalDensity.current
    var panelHeightPx by remember { mutableIntStateOf(0) }
    val bottomFadeColor = coverColors.colorAt(
        miniProBottomFadeFraction(panelHeightPx, with(density) { 24.dp.toPx() }),
    )
    Box(Modifier.fillMaxSize().then(if (pad) Modifier else Modifier.predictiveBackTransform(predictiveState))) {
        // A clear tap-away layer, as in Mine and More.
        Box(
            Modifier.fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() },
        )
        // 歌词内容抽成 lambda：手机整幅、Pad 左半幅共用一份参数。
        val proLyrics: @Composable () -> Unit = {
            LyricsView(
                lines = lyrics,
                positionProvider = { vm.player.currentPosition() },
                modifier = Modifier.fillMaxSize(),
                showTranslation = vm.store.showTranslation,
                showRomaji = vm.store.showRomaji,
                karaokeHighlight = vm.store.karaokeHighlight,
                distanceBlurEnabled = vm.store.lyricDistanceBlur,
                timingOffsetMs = vm.store.lyricTimingOffsetMs,
                isPlaying = state.isPlaying,
                songKey = state.current?.let { Triple(it.source, it.sourceId, it.id) },
                coverColors = coverColors,
                textColorOverride = lightPalette?.onContainer,
                dimColorOverride = lightPalette?.onContainer?.copy(alpha = 0.88f),
                // 根层覆盖层不传 hazeState：面板渐变不在 haze 采样
                // 源内，磨砂淡出带会采样到面板背后的页面（见类注释）。
                hazeState = null,
                bottomFadeColor = bottomFadeColor,
                onSeek = { vm.player.seekTo(it) },
            )
        }
        // 本轮（0132）第 12 条：面板底改「更多」页同款玻璃（配方同
        // MoreSheet：moreSheetGlassVeil 按封面取色 + 深浅模式）。
        val proVeil = moreSheetGlassVeil(coverColors.top, coverColors.bottom, lightMode = lightMode)
        // 拖柄 + 歌词的组合（两种形态共用）：拖柄规格与
        // MoreSheetPanelContent 的自绘柄一致（32×4dp、
        // onSurfaceVariant 40%、柄区上 16 下 4）。
        val proContent: @Composable () -> Unit = {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(32.dp, 4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(2.dp)))
                }
                Box(Modifier.fillMaxSize().padding(24.dp)) {
                    if (pad) {
                        Row(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f).fillMaxHeight()) { proLyrics() }
                            Spacer(Modifier.weight(1f))
                        }
                    } else {
                        proLyrics()
                    }
                }
            }
        }
        if (pad) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
              val measured = miniBounds?.takeIf { it.width > 0f && it.right > 0f }
              val width = measured?.let { with(density) { it.width.toDp() } } ?: maxWidth * PadPopupWidthFraction
              val right = measured?.let { (maxWidth - with(density) { it.right.toDp() }).coerceAtLeast(0.dp) }
                  ?: PopupEdgeInset
              Box(
                Modifier.align(AbsoluteAlignment.TopRight)
                    .absolutePadding(right = right)
                    .width(width.coerceAtMost((maxWidth - right).coerceAtLeast(0.dp)))
                    .statusBarsPadding().padding(top = PopupEdgeInset)
                    .fillMaxHeight(0.72f)
                    .predictiveBackTransform(predictiveState)
                    .clip(RoundedCornerShape(PopupCornerRadius))
                    .tokiContentGlassMiniPlayer(hazeState, proVeil)
                    .background(proSurface)
                    .onSizeChanged { panelHeightPx = it.height },
            ) {
                // 本轮（0132）第 9 条 (2)：右半幅模糊封面背景层——封面
                // 大半径模糊、放大 1.25 藏模糊边缘；左缘叠一层从面板
                // 底色到透明的横向渐隐，与左半幅衔接，不留硬边。歌词
                // 只占左半幅、不压图，可读性不受影响。
                Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.5f).fillMaxHeight()) {
                    AsyncImage(
                        song.picUrl, song.name,
                        Modifier.fillMaxSize().scale(1.25f).blur(48.dp),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(
                                listOf(coverColors.bottom, coverColors.bottom.copy(alpha = 0.45f), Color.Transparent),
                            ),
                        ),
                    )
                }
                proContent()
              }
            }
        } else {
            // 手机：顶部半屏面板形态不变（0128），仅换同款玻璃底 + 拖柄。
            Box(
                Modifier.fillMaxWidth().fillMaxHeight(0.5f).align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .tokiContentGlassMiniPlayer(hazeState, proVeil)
                    .background(proSurface)
                    .onSizeChanged { panelHeightPx = it.height },
            ) {
                proContent()
            }
        }
    }
}

/**
 * Immersive full-screen player (a second-level page: no top bar, no bottom bar —
 * the app chrome hides while it is open). The top area flips between the large
 * cover and the full-screen lyrics; the control cluster below is shared.
 * Background is the cover-color warm gradient, not blurred artwork.
 *
 * 第二轮：圆角面板形态（面板在 TokiMusicApp 里包，顶部圆角 32dp、高度略低
 * 于全屏）；左上返回按钮已删，点空白区域返回（封面/歌词区与控制区有
 * 无操作点击屏蔽，不会误触）；逐字高亮固定开启，麦克风按钮已删；
 * 文字与按钮底色全部跟随封面取色。
 * 第三轮第 8 项：封面↔歌词切换按方向区分（进歌词：封面缩小淡出、歌词
 * 淡入上移；回封面反向），歌词行切页时 stagger 入场（只触发一次）。
 */
/**
 * 播放器上半区三视图（0.1.12 播放器升级）：封面 / 歌词 / 队列。
 * 第六轮第 29 项的歌词视图 / 队列可保存要求由它继承（rememberSaveable，
 * 枚举可直接保存）；队列以前是底部弹窗，现在是与封面、歌词平级的全屏视图。
 */
private enum class PlayerView { Cover, Lyrics, Queue } // Queue retained to restore older saved player state.

internal val playerPanelGap = 12.dp

internal fun isPlayerPaneBackSwipe(horizontalDeltaPx: Float, thresholdPx: Float): Boolean =
    horizontalDeltaPx >= thresholdPx && thresholdPx > 0f


/**
 * Phase C 第 2 步：展开态封面锚点（PlayerScreen 回报给 PlayerSheet，
 * 决定单封面 overlay 的轨迹终点）——封面视图 = 大封面、歌词/队列
 * 视图 = 控制簇标题行 48dp 迷你封面、沉浸歌词 = 无封面（overlay
 * 末段淡出）。
 */
// 2026-12-13 第 14 项：LyricsTop = 歌词页顶部行 56dp 小封面
// （图一形态），sheet overlay 展开终点随之改到顶部行。
enum class PlayerCoverAnchor { Big, Mini, LyricsTop, Hidden }

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalAnimationApi::class)
@Composable
fun PlayerScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    hazeState: HazeState,
    coverColors: CoverColors,
    onOpenArtist: (Long) -> Unit = {},
    onOpenQqArtist: (String) -> Unit = {},
    pad: Boolean = false,
    padArtworkOrigin: Rect? = null,
    onShowMore: () -> Unit = {},
    queueStage: PlayerQueueStage = PlayerQueueStage.Closed,
    onQueueStageChange: (PlayerQueueStage) -> Unit = {},
    // Phase C 第 2 步 sheet 接线（仅手机 PlayerSheet 传，Pad 全默认）：
    // coverOverlayActive = 单封面 overlay 正在绘制封面，本页真封面
    // （大封面 + 标题行迷你封面）隐形让位；onCoverAnchor 回报展开态
    // 封面锚点、onControlClusterHeightPx 回报控制簇（含上下 8dp
    // padding）布局高、onBigCoverSizePx 回报大封面布局边长——三者
    // 供 sheet 解析计算 overlay 轨迹终点（量测缓存，见 PlayerSheet）。
    coverOverlayActive: Boolean = false,
    // sheet 形态在 hazeSource 子树外：歌词磨砂带采样到的会是底层
    // 页而非本页渐变（MiniPlayerPro 同款伪影，见其注释），故 sheet
    // 形态关磨砂带、只留颜色渐变淡出；Pad 页面形态照常。
    sheetMode: Boolean = false,
    // Artwork can draw into this inset; interactive player content stays below it.
    statusBarTopInset: Dp = 0.dp,
    onCoverAnchor: ((PlayerCoverAnchor) -> Unit)? = null,
    onControlClusterHeightPx: ((Int) -> Unit)? = null,
    onBigCoverSizePx: ((Int) -> Unit)? = null,
    openLyricsFromMore: Boolean = false,
    onLyricsFromMoreHandled: () -> Unit = {},
) {
    val queueOpen = queueStage.isOpen
    val fullScreenLyrics = !pad && vm.store.playerLyricsLayout == 1
    val fullBleedCover = !pad && vm.store.playerCoverLayout == 1
    val insTransport = vm.store.playerControlsLayout == 1
    val state by vm.player.state.collectAsState()
    val lyrics by vm.lyrics.collectAsState()
    val likedIds by vm.likedIds.collectAsState()
    val song = state.current
    val songKey = song?.let(::lyricDocumentKey)
    // 0.1.12：上半区三视图（封面 / 歌词 / 队列），底部三钮切换；
    // 歌词视图 / 队列 / 更多 / 沉浸态可保存——从通知栏媒体卡片点进或
    // 进程重建后，回到播放器页时视图状态保留（第六轮第 29 项）。
    var playerView by rememberSaveable { mutableStateOf(PlayerView.Cover) }
    val reduceMotion = LocalReduceMotion.current
    // 本轮（0132）第 12 条：「更多」页状态提升到 TokiMusicApp 根层
    // （遮罩要盖满状态栏），本页只经 onShowMore 发请求，不再自持
    // showMore / castActive。
    val context = LocalContext.current
    LaunchedEffect(songKey) {
        song?.let { vm.loadLyrics(it) }
    }
    LaunchedEffect(playerView) {
        if (playerView == PlayerView.Queue) playerView = PlayerView.Cover
    }
    LaunchedEffect(openLyricsFromMore, song != null) {
        if (openLyricsFromMore && song != null) {
            onQueueStageChange(PlayerQueueStage.Closed)
            playerView = PlayerView.Lyrics
            onLyricsFromMoreHandled()
        }
    }
    if (song == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
            TokiText(stringResource(R.string.player_no_current_song), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        }
        return
    }
    val playbackPosition = rememberPlaybackPosition(
        vm, lyricDocumentKey(song), state.isPlaying, playingIntervalMs = 200L, pausedIntervalMs = 1_000L,
    )
    val playLabel = if (state.isPlaying) stringResource(R.string.common_pause) else stringResource(R.string.common_play)
    val liked = song.id in likedIds
    // Phase C 第 2 步：0144 T1 共享元素退役，大封面所有权在转场期间
    // 归 PlayerSheet 的单封面 overlay（coverOverlayActive 时隐形）。
    val coverAnchor = when {
        playerView == PlayerView.Cover -> PlayerCoverAnchor.Big
        fullScreenLyrics -> PlayerCoverAnchor.Hidden
        else -> PlayerCoverAnchor.LyricsTop
    }
    LaunchedEffect(coverAnchor) { onCoverAnchor?.invoke(coverAnchor) }
    // 背景是封面取色的暖渐变（不是模糊封面 + 黑罩）。取色由
    // TokiMusicApp 传入（第三轮第 21 项：外层满屏 Box 共用同一份取色）。
    // 第 12 项：播放器页文字与按钮底色全部跟随封面取色。
    // 批次 B 第 5 项：播放页主题色恒取当前歌曲封面（队列源自歌单
    // 时也不切歌单封面——队列状态只带来源名/键、无歌单封面，且
    // 切歌单色会在进出详情页时跳变；当前封面与背景渐变同源）。
    // 明度档严格按应用模式分系（深色深色系/浅色浅色系，与批次 A
    // 详情页同口径）：标题/副行走色板 title，操作钮底走容器强档，
    // 不再按封面亮度二值黑/白。背景渐变仍是封面取色渐变本身。
    val playerTheme = detailCoverThemeFor(coverColors, lightMode = !LocalDarkTheme.current)
    val onCover = playerTheme.title
    val onCoverDim = playerTheme.titleDim
    val buttonBg = playerTheme.containerStrong.copy(alpha = 0.55f)
    // 第 13 项的播放键圆角动画已随控制簇搬进 PlayerControlCluster。
    // 第五轮第 20(a) 项：封面圆角随视图切换插值（大封面 20dp ↔ 迷你 12dp，
    // 与视图切换同 spec；0.1.18 第 6 项：之前手写 tween(300)，改 spatial spec）。
    val coverCorner by animateDpAsState(
        targetValue = if (!pad && playerView != PlayerView.Cover) 12.dp else 20.dp,
        // Phase C 第 2 步：歌词态封面变形时钟统一走 TokiMotion.standard。
        animationSpec = TokiMotion.standard(),
        label = "coverCorner",
    )
    // 第五轮第 21 项的封面点按按压源已随封面搬进 PlayerCoverArt。
    // 歌词区底部淡出端色（0.1.7 真机反馈的黑条）：面板渐变从面板顶画到底，
    // 淡出层却只到歌词区底部（约 60% 高），直接用 coverColors.bottom 会比
    // 身后背景深一截。量出面板高与歌词区高，取该位置的真实渐变色。
    // 布局量到之前先按 0.6 估算，首帧就接近正确值。
    val density = LocalDensity.current
    var panelHeightPx by remember { mutableIntStateOf(0) }
    var lyricsBottomFraction by remember { mutableFloatStateOf(0.6f) }
    val bottomFadeColor = coverColors.colorAt(lyricsBottomFraction)
    // 第 11 项：点空白区域返回。根布局接点击；封面/歌词区与控制区各放
    // 一个无操作点击屏蔽，点它们不返回（按钮/滑块/歌词滚动照常）。
    val blankBack = remember { MutableInteractionSource() }
    // 控制区的点击屏蔽（shield）已随控制簇搬进 PlayerControlCluster。
    // 第六轮第 36 项：播放器页歌手名可点进歌手页；QQ 歌的歌手按 mid
    // 进 QQ 歌手页（0.1.15 第 2 项，之前是“暂不支持”提示）；QQ 歌
    // 没有歌手 mid 时仍提示（不进网易云页，id 不是同一空间）。
    // 本轮（0128）第 2 条：分流改走 artistTapTarget——YT/本地歌的
    // 歌手 id=0 旧实现也送进网易云歌手页、必然「载入失败」；现在
    // Unsupported 弹提示（QQ 无 mid 沿用 QQ 专用文案）。
    val openPlayerArtist: (Long) -> Unit = { artistId ->
        when (val target = artistTapTarget(song, artistId)) {
            is ArtistTapTarget.Netease -> onOpenArtist(target.id)
            is ArtistTapTarget.Qq -> onOpenQqArtist(target.mid)
            ArtistTapTarget.Unsupported -> Toast.makeText(
                context,
                context.getString(
                    if (song.source == MusicSource.QQ) R.string.player_qq_artist_unsupported
                    else R.string.player_artist_unsupported,
                ),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    // Phone and tablet share the lyrics content; only the phone uses a blank tap to
    // return to the cover. Keep these gestures off the independent seek control.
    val lyricsPane: @Composable (
        onTapAction: () -> Unit,
        textOverride: Color?,
        dimOverride: Color?,
        panelBg: Color?,
        footer: (@Composable (resumeFollow: (() -> Unit)?) -> Unit)?,
        sideActions: (@Composable (resumeFollow: (() -> Unit)?) -> Unit)?,
    ) -> Unit = { onTapAction, textOverride, dimOverride, panelBg, footer, sideActions ->
        val currentTapAction by rememberUpdatedState(onTapAction)
        // Keep the back swipe on the lyric list, not on the independently scrolling footer.
        val swipeBack = Modifier.pointerInput(Unit) {
            var horizontalDrag = 0f
            detectHorizontalDragGestures(
                onDragStart = { horizontalDrag = 0f },
                onHorizontalDrag = { _, amount -> horizontalDrag += amount },
                onDragEnd = {
                    if (isPlayerPaneBackSwipe(horizontalDrag, 60.dp.toPx())) {
                        playerView = PlayerView.Cover
                    }
                },
            )
        }
        Box(
            Modifier.fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { currentTapAction() })
                },
        ) {
            LyricsView(
                lyrics,
                positionProvider = { vm.player.currentPosition() },
                Modifier.fillMaxSize().padding(start = 24.dp, end = if (sideActions == null) 24.dp else 8.dp),
                showTranslation = vm.store.showTranslation,
                // 第五轮第 26 项：罗马音显示（设置 → 歌词，默认关）。
                showRomaji = vm.store.showRomaji,
                karaokeHighlight = vm.store.karaokeHighlight,
                // 本轮（0124）第 17 项：歌词距离模糊开关。
                distanceBlurEnabled = vm.store.lyricDistanceBlur,
                // 0.1.15 第 6 项：逐字时序偏移（更多页可调，
                // -500..+500ms，0 = 跟随原时间轴）。
                timingOffsetMs = vm.store.lyricTimingOffsetMs,
                // 0.1.13 第 3 项：暂停时逐字轮询降频。
                isPlaying = state.isPlaying,
                songKey = state.current?.let { Triple(it.source, it.sourceId, it.id) },
                coverColors = coverColors,
                textColorOverride = textOverride,
                dimColorOverride = dimOverride,
                // The lyrics panel already supplies its own backdrop.
                hazeState = if (sheetMode || panelBg != null) null else hazeState,
                // 第三轮第 8 项：切页时行 stagger 入场。
                animateEntrance = true,
                // 0.1.17 第 8 项：歌词字体功能删除——歌词默认
                // Inter（LyricsView 的 fontFamily 默认值）。
                // 底部淡出端色取歌词区底部位置的真实背景色（黑条修复）；
                // 面板形态取面板底色。
                bottomFadeColor = panelBg ?: bottomFadeColor,
                // 第五轮第 6 项：点歌词行跳到该行开头；暂停时只
                // 跳转、不自动播放（seekTo 在暂停态同样有效）。
                onSeek = { vm.player.seekTo(it) },
                footer = footer,
                sideActions = sideActions,
                contentGestureModifier = swipeBack,
            )
        }
    }
    // The cover and lyrics pages share one artwork/title transition.
    var playerRootTopLeft by remember { mutableStateOf(Offset.Zero) }
    // Landscape Pad keeps its split layout; only the incoming artwork travels into that layout.
    var padArtworkTarget by remember { mutableStateOf<Rect?>(null) }
    val padArtworkProgress = remember(padArtworkOrigin) { Animatable(if (padArtworkOrigin == null) 1f else 0f) }
    val padArtworkMoving = pad && !reduceMotion && padArtworkOrigin != null &&
        padArtworkTarget != null && padArtworkProgress.value < 0.999f && !queueOpen && playerView != PlayerView.Lyrics
    LaunchedEffect(padArtworkOrigin, padArtworkTarget != null, reduceMotion) {
        if (pad && padArtworkOrigin != null && padArtworkTarget != null && !reduceMotion) {
            padArtworkProgress.animateTo(1f, TokiMotion.playerOpen())
        } else if (reduceMotion) {
            padArtworkProgress.snapTo(1f)
        }
    }
    var bigCoverRect by remember { mutableStateOf<Rect?>(null) }
    // 2026-12-13 第 14 项：歌词页顶部行小封面/标题与控制簇标题
    // 的边界（歌名同步上移飞行用），口径同上（根 Box 原点）。
    var lyricsTopCoverRect by remember { mutableStateOf<Rect?>(null) }
    var lyricsTitleRect by remember { mutableStateOf<Rect?>(null) }
    var controlTitleRect by remember { mutableStateOf<Rect?>(null) }
    val coverFlight = remember { Animatable(1f) }
    var flightFromRect by remember { mutableStateOf<Rect?>(null) }
    var flightToRect by remember { mutableStateOf<Rect?>(null) }
    var titleFromRect by remember { mutableStateOf<Rect?>(null) }
    var titleToRect by remember { mutableStateOf<Rect?>(null) }
    var coverFlightActive by remember { mutableStateOf(false) }
    var flightToLyrics by remember { mutableStateOf(false) }
    var prevPlayerView by remember { mutableStateOf(playerView) }
    LaunchedEffect(playerView, reduceMotion, fullBleedCover, fullScreenLyrics) {
        val prev = prevPlayerView
        prevPlayerView = playerView
        if (pad || fullBleedCover || fullScreenLyrics || reduceMotion || prev == playerView) return@LaunchedEffect
        // 只处理 Cover ↔ 非 Cover；歌词 ↔ 队列之间不飞（仍走原淡入淡出）。
        if (prev != PlayerView.Cover && playerView != PlayerView.Cover) return@LaunchedEffect
        val toLyrics = playerView != PlayerView.Cover
        val fromRect = if (toLyrics) bigCoverRect else lyricsTopCoverRect
        val toRect = if (toLyrics) {
            withTimeoutOrNull(150) { snapshotFlow { lyricsTopCoverRect }.first { it != null } }
        } else {
            bigCoverRect
        }
        if (fromRect == null || toRect == null) return@LaunchedEffect
        flightFromRect = fromRect
        flightToRect = toRect
        flightToLyrics = toLyrics
        titleFromRect = if (toLyrics) controlTitleRect else lyricsTitleRect
        titleToRect = if (toLyrics) {
            withTimeoutOrNull(150) { snapshotFlow { lyricsTitleRect }.first { it != null } }
        } else {
            controlTitleRect
        }
        coverFlight.snapTo(0f)
        coverFlightActive = true
        try {
            coverFlight.animateTo(1f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
        } finally {
            coverFlightActive = false
        }
    }
    // 2026-12-13 第 14 项歌词页重设（参考图一）：顶部行（小封面
    // + 歌名/歌手 + 收藏/更多/播放暂停）+ 下方歌词面板（拖柄、
    // 「歌词」标题左、关闭钮右、三行式歌词、底部悬浮胶囊：分享/
    // 翻译开关/罗马音开关，无数据不显示对应钮）。面板底色走封面
    // 主题色深浅色系（container 混渐变底色），面板文字深色系浅
    // 字、浅色系深字。沉浸（双击）时顶部行与面板框收起、歌词
    // 撑满。Pad 右列复用面板部分（无顶部行/关闭钮，左列已有
    // 封面歌名、队列切换走底部三格）。
    val panelLightMode = !LocalDarkTheme.current
    val panelBg = androidx.compose.ui.graphics.lerp(playerTheme.container, coverColors.bottom, 0.35f)
    val panelText = if (panelLightMode) playerTheme.onContainer else playerTheme.title
    // Neutral lyrics controls share a pale cover-tinted surface and a softer edge.
    val lightLyricButtonBg = lerp(playerTheme.container, Color.White, 0.30f)
    val lightLyricButtonInk = playerColorWithContrast(playerTheme.onContainer, lightLyricButtonBg, 4.5f)
    val lightLyricButtonEdge = lightLyricButtonInk.copy(alpha = 0.13f)
    val panelTextDim = if (panelLightMode) {
        playerTheme.onContainer.copy(alpha = 0.7f)
    } else {
        playerTheme.titleDim
    }
    val hasTranslation = lyrics.any { !it.translation.isNullOrBlank() }
    val hasRomaji = lyrics.any { !it.romaji.isNullOrBlank() }
    val shareLyrics: () -> Unit = {
        val idx = YrcParser.activeLineIndex(lyrics, vm.player.currentPosition())
        val line = lyrics.getOrNull(idx)
        val text = buildString {
            append(song.name)
            if (song.artistText.isNotBlank()) append(" - ").append(song.artistText)
            if (line != null) {
                append("\n").append(line.text)
                if (!line.translation.isNullOrBlank()) append("\n").append(line.translation)
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, null)) }
    }
    val padLyricsFull = pad && playerView == PlayerView.Lyrics && !queueOpen
    BackHandler(enabled = padLyricsFull) { playerView = PlayerView.Cover }
    val padLyricsPane: @Composable (Boolean) -> Unit = { full ->
        lyricsPane({ playerView = if (full) PlayerView.Cover else PlayerView.Lyrics }, onCover, onCoverDim, null, null) { resumeFollow ->
            PadLyricsActions(
                hasTranslation = hasTranslation,
                hasRomaji = hasRomaji,
                showTranslation = vm.store.showTranslation,
                showRomaji = vm.store.showRomaji,
                foreground = onCover,
                accent = playerTheme.accent,
                onShare = shareLyrics,
                onTranslationChange = { vm.store.showTranslation = it },
                onRomajiChange = { vm.store.showRomaji = it },
                onResumeFollow = resumeFollow,
            )
        }
    }
    val lyricsPanel: @Composable (showClose: Boolean, modifier: Modifier) -> Unit =
        { showClose, panelModifier ->
            val panelCorner = 28.dp
            Box(
                panelModifier
                    .graphicsLayer {
                        // 面板随封面线性飞行同步淡入上移（进）/淡出
                        // 下移（出）；非飞行期恒定。绘制期读进度。
                        if (coverFlightActive) {
                            val p = coverFlight.value
                            val enterP = if (flightToLyrics) p else 1f - p
                            alpha = enterP.coerceIn(0f, 1f)
                            translationY = (1f - enterP) * 32.dp.toPx()
                        }
                    }
                    .clip(
                        if (showClose) {
                            RoundedCornerShape(topStart = panelCorner, topEnd = panelCorner)
                        } else {
                            RoundedCornerShape(panelCorner)
                        },
                    )
                    .background(panelBg),
            ) {
                Column(Modifier.fillMaxSize()) {
                    // 拖柄 + 标题行：整行竖拖下滑关闭（手机）；
                    // Pad 无关闭语义不挂手势。
                    Column(
                        Modifier.fillMaxWidth()
                            .then(
                                if (showClose) {
                                    Modifier.pointerInput(Unit) {
                                        var totalY = 0f
                                        detectVerticalDragGestures(
                                            onDragStart = { totalY = 0f },
                                            onVerticalDrag = { _, dragAmount -> totalY += dragAmount },
                                            onDragEnd = {
                                                if (totalY > 80.dp.toPx()) {
                                                    playerView = PlayerView.Cover
                                                }
                                            },
                                        )
                                    }
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        Box(
                            Modifier.fillMaxWidth().padding(top = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(32.dp, 4.dp).background(
                                    panelText.copy(alpha = 0.4f),
                                    RoundedCornerShape(2.dp),
                                ),
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TokiText(
                                stringResource(R.string.player_lyrics_label),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = panelText,
                                modifier = Modifier.weight(1f),
                            )
                            if (showClose) {
                                val closeLabel = stringResource(R.string.player_back_to_cover)
                                TokiLongPressLabel(closeLabel) {
                                    CircleArtButton(
                                        icon = Icons.Rounded.Close,
                                        tint = if (panelLightMode) lightLyricButtonInk else playerTheme.onContainer,
                                        bgColor = if (panelLightMode) lightLyricButtonBg else buttonBg,
                                        edge = if (panelLightMode) lightLyricButtonEdge else Color.Transparent,
                                        label = closeLabel,
                                    ) { playerView = PlayerView.Cover }
                                }
                            }
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        val footer: @Composable ((() -> Unit)?) -> Unit = { resumeFollow ->
                            val actionScroll = rememberScrollState()
                            val actionEdges by remember(actionScroll) {
                                derivedStateOf {
                                    val measured = actionScroll.maxValue in 1 until Int.MAX_VALUE
                                    (measured && actionScroll.canScrollBackward) to
                                        (measured && actionScroll.canScrollForward)
                                }
                            }
                            val (hasBefore, hasAfter) = actionEdges
                            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                            // The mask is on the viewport, not on the long row that moves underneath it.
                            val actionFade = if (hasBefore || hasAfter) {
                                Modifier.fadingEdges(
                                    horizontal = true,
                                    edge = 16.dp,
                                    left = if (rtl) hasAfter else hasBefore,
                                    right = if (rtl) hasBefore else hasAfter,
                                )
                            } else Modifier
                            Row(
                                Modifier.fillMaxWidth().padding(bottom = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    Modifier.weight(1f)
                                        .clipToBounds()
                                        .then(actionFade)
                                        .horizontalScroll(actionScroll),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    LyricsPill(
                                        icon = Icons.Rounded.Share,
                                        label = stringResource(R.string.lyrics_share),
                                        active = false,
                                        container = playerTheme.containerStrong,
                                        content = playerTheme.onContainer,
                                        activeContainer = playerTheme.accent,
                                        activeContent = playerTheme.accentOn,
                                        iconOnly = resumeFollow != null,
                                    ) { shareLyrics() }
                                    if (hasTranslation) {
                                        LyricsPill(
                                            icon = Icons.Rounded.Translate,
                                            label = stringResource(
                                                if (vm.store.showTranslation) R.string.lyrics_translated
                                                else R.string.player_lyric_translation,
                                            ),
                                            active = vm.store.showTranslation,
                                            container = playerTheme.containerStrong,
                                            content = playerTheme.onContainer,
                                            activeContainer = playerTheme.accent,
                                            activeContent = playerTheme.accentOn,
                                        ) { vm.store.showTranslation = !vm.store.showTranslation }
                                    }
                                    if (hasRomaji) {
                                        LyricsPill(
                                            icon = Icons.Rounded.TextFields,
                                            label = stringResource(R.string.player_lyric_romaji),
                                            active = vm.store.showRomaji,
                                            container = playerTheme.containerStrong,
                                            content = playerTheme.onContainer,
                                            activeContainer = playerTheme.accent,
                                            activeContent = playerTheme.accentOn,
                                        ) { vm.store.showRomaji = !vm.store.showRomaji }
                                    }
                                }
                                AnimatedVisibility(
                                    visible = resumeFollow != null,
                                    enter = fadeIn(TokiMotion.fade()) +
                                        expandHorizontally(TokiMotion.standard(), expandFrom = Alignment.End),
                                    exit = fadeOut(TokiMotion.fade()) +
                                        shrinkHorizontally(TokiMotion.standard(), shrinkTowards = Alignment.End),
                                ) {
                                    val label = stringResource(R.string.lyrics_back_to_current)
                                    TokiLongPressLabel(label) {
                                        CircleArtButton(
                                            Icons.Rounded.MyLocation,
                                            tint = playerTheme.onContainer,
                                            bgColor = playerTheme.containerStrong,
                                            label = label,
                                            onClick = { resumeFollow?.invoke() },
                                        )
                                    }
                                }
                            }
                        }
                        lyricsPane(
                            { if (!pad) playerView = PlayerView.Cover },
                            panelText, panelTextDim, panelBg, footer, null,
                        )
                    }
                }
            }
        }
    val compactPlaybackHeader: @Composable (Boolean) -> Unit = { forQueue ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 顶部小封面：飞行落点（居左，左缘与大封面对齐，
                // 线性向上缩小至此）；飞行/overlay 期间隐形。
                AsyncImage(
                    song.picUrl,
                    song.name,
                    Modifier.size(56.dp)
                        .then(
                            if (!forQueue && (coverFlightActive || coverOverlayActive)) {
                                Modifier.alpha(0f)
                            } else {
                                Modifier
                            },
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { if (forQueue) onQueueStageChange(queueStage.collapse()) else playerView = PlayerView.Cover }
                        .onGloballyPositioned {
                            if (forQueue) return@onGloballyPositioned
                            val raw = it.boundsInRoot()
                            lyricsTopCoverRect = Rect(
                                raw.left - playerRootTopLeft.x, raw.top - playerRootTopLeft.y,
                                raw.right - playerRootTopLeft.x, raw.bottom - playerRootTopLeft.y,
                            )
                        },
                    contentScale = ContentScale.Crop,
                )
                Spacer(Modifier.width(14.dp))
                CompactPlaybackTrackText(
                    song = song,
                    titleColor = onCover,
                    artistColor = onCoverDim,
                    modifier = Modifier.weight(1f)
                        .then(
                            if (!forQueue && coverFlightActive) {
                                Modifier.alpha(0f)
                            } else {
                                Modifier
                            },
                        )
                        .onGloballyPositioned {
                            if (forQueue) return@onGloballyPositioned
                            val raw = it.boundsInRoot()
                            lyricsTitleRect = Rect(
                                raw.left - playerRootTopLeft.x, raw.top - playerRootTopLeft.y,
                                raw.right - playerRootTopLeft.x, raw.bottom - playerRootTopLeft.y,
                            )
                        },
                )
                // 右侧操作钮（图一取舍）：收藏星（图一星形）、
                // 更多、播放/暂停（图一最右）。
                TitleActions(
                    liked, { vm.toggleLike(song.id) },
                    buttonTint = if (!forQueue && panelLightMode) lightLyricButtonInk else playerTheme.onContainer,
                    buttonBg = if (!forQueue && panelLightMode) lightLyricButtonBg else buttonBg,
                    keepButtonBackground = !forQueue && panelLightMode,
                    showFavoriteAction = !insTransport,
                ) { onShowMore() }
                Spacer(Modifier.width(12.dp))
                TokiLongPressLabel(playLabel) {
                    CircleArtButton(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        tint = playerTheme.accentOn,
                        bgColor = playerTheme.accent,
                    ) { vm.player.toggle() }
                }
            }
    }
    val lyricsPageLayout: @Composable () -> Unit = {
        if (fullScreenLyrics) {
            Box(Modifier.fillMaxSize().padding(top = playerPanelGap).navigationBarsPadding()) {
                Box(Modifier.fillMaxSize().padding(top = 48.dp)) {
                    lyricsPane({ playerView = PlayerView.Cover }, null, null, null, null, null)
                }
                val closeLabel = stringResource(R.string.player_back_to_cover)
                Box(Modifier.align(Alignment.TopEnd).padding(end = 24.dp)) {
                    TokiLongPressLabel(closeLabel) {
                        CircleArtButton(Icons.Rounded.Close, tint = onCover, bgColor = buttonBg, label = closeLabel) {
                            playerView = PlayerView.Cover
                        }
                    }
                }
            }
        } else Column(
            Modifier.fillMaxSize().padding(top = playerPanelGap).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(playerPanelGap),
        ) {
            compactPlaybackHeader(false)
            lyricsPanel(true, Modifier.weight(1f).fillMaxWidth())
        }
    }
    // 0.1.13 第 13 项：共享元素过渡已删——封面↔歌词切换时封面
    // 飞向左下迷你封面的共享元素飞行是闪烁的来源；改走显式淡入
    // 淡出 + 缩放（大封面退出淡出 + 缩到 0.94，迷你条淡入 + 从
    // 0.94 放大，见标题行的 AnimatedContent）。本轮（0144）T2 的
    // 自研飞行叠加在这套过渡之上：真封面隐形期间由覆盖层封面接管
    // 视觉（见根 Box 末尾的飞行覆盖层），其余元素仍走原过渡。
    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { playerRootTopLeft = it.positionInRoot() }
            .clickable(interactionSource = blankBack, indication = null) {
                when {
                    queueOpen -> onQueueStageChange(queueStage.collapse())
                    padLyricsFull -> playerView = PlayerView.Cover
                    else -> onBack()
                }
            },
    ) {
        Box(
            Modifier.fillMaxSize().background(coverColors.toBrush())
                .onSizeChanged { panelHeightPx = it.height },
        )
        // The Ins full-bleed artwork keeps its single background layer as the queue moves independently.
        val keepInsCover = fullBleedCover && playerView == PlayerView.Cover
        if (keepInsCover) {
            AsyncImage(
                model = song.picUrl, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().fillMaxHeight(0.5f)
                    .insCoverArtworkFade(),
            )
        }
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding()) {
            val availableWidth = maxWidth
            val playerSafeTop = statusBarTopInset.coerceIn(0.dp, maxHeight)
            val availableHeight = maxHeight - playerSafeTop
            val queueFractionAnimated by animateFloatAsState(
                targetValue = if (queueOpen) 1f else 0f,
                animationSpec = TokiMotion.standard(),
                label = "inlineQueueReveal",
            )
            val fullFractionAnimated by animateFloatAsState(
                targetValue = if (queueStage == PlayerQueueStage.Full) 1f else 0f,
                animationSpec = TokiMotion.standard(),
                label = "inlineQueueFullscreen",
            )
            val queueFraction = if (reduceMotion) (if (queueOpen) 1f else 0f)
                else queueFractionAnimated.coerceIn(0f, 1f)
            val fullFraction = if (reduceMotion) (if (queueStage == PlayerQueueStage.Full) 1f else 0f)
                else fullFractionAnimated.coerceIn(0f, 1f)
            val compactQueue = queueStage == PlayerQueueStage.Full || fullFraction > 0.52f
            val splitArtwork = (pad || useInlineQueueSideBySide(maxWidth.value, availableHeight.value)) && queueFraction > 0f
            val shortArea = availableHeight.value < PadPlayerLayout.COMPACT_HEIGHT_DP && queueFraction > 0f
            if (pad) {
                val padFullQueue = queueStage == PlayerQueueStage.Full
                val fullPage = when {
                    padFullQueue -> PlayerView.Queue
                    padLyricsFull -> PlayerView.Lyrics
                    else -> PlayerView.Cover
                }
                Crossfade(
                    targetState = fullPage,
                    modifier = Modifier.fillMaxSize().padding(top = playerSafeTop),
                    animationSpec = TokiMotion.fade(),
                    label = "padPlayerPage",
                ) { page ->
                    if (page == PlayerView.Cover) {
                        PadPlayerMainLayout(
                            width = availableWidth,
                            height = availableHeight,
                            artwork = { artModifier ->
                                PlayerCoverArt(
                                    song, coverCorner,
                                    onClick = {
                                        onQueueStageChange(PlayerQueueStage.Closed)
                                        playerView = PlayerView.Lyrics
                                    },
                                    modifier = artModifier.graphicsLayer {
                                        val coverScale = 1f - 0.26f * queueFraction
                                        scaleX = coverScale
                                        scaleY = coverScale
                                    },
                                    isPlaying = state.isPlaying,
                                    coverHidden = padArtworkMoving,
                                    onCoverBounds = if (padArtworkOrigin == null || reduceMotion) null else ({ rect: Rect -> padArtworkTarget = rect }),
                                    actionLabel = stringResource(R.string.player_lyrics_label),
                                )
                            },
                            controls = { compactPadControls ->
                                PlayerControlCluster(
                                    vm = vm, state = state, song = song, liked = liked,
                                    playLabel = playLabel, onCover = onCover, onCoverDim = onCoverDim,
                                    buttonBg = buttonBg, playerView = PlayerView.Cover,
                                    onPlayerViewChange = {},
                                    openPlayerArtist = openPlayerArtist, onShowMore = onShowMore,
                                    onShowQueue = {
                                        onQueueStageChange(if (queueOpen) PlayerQueueStage.Closed else PlayerQueueStage.Reveal)
                                    },
                                    queueOpen = queueOpen, showLyricsAction = false,
                                    compactControls = compactPadControls,
                                    insTransport = insTransport,
                                    insTightHeight = availableHeight < 570.dp,
                                    coverColors = coverColors, playbackPosition = playbackPosition,
                                )
                            },
                            lyrics = {
                                Crossfade(
                                    targetState = queueOpen,
                                    animationSpec = TokiMotion.fade(),
                                    label = "padQueueReveal",
                                ) { revealed ->
                                    if (revealed) {
                                        InlinePlayerQueue(
                                            vm = vm, state = state, modifier = Modifier.fillMaxSize(),
                                            stage = PlayerQueueStage.Reveal, onStageChange = onQueueStageChange,
                                            allowPointer = queueStage == PlayerQueueStage.Reveal,
                                            textColor = onCover, dimColor = onCoverDim,
                                        )
                                    } else {
                                        padLyricsPane(false)
                                    }
                                }
                            },
                        )
                    } else {
                        Column(
                            Modifier.fillMaxSize().padding(top = playerPanelGap),
                            verticalArrangement = Arrangement.spacedBy(playerPanelGap),
                        ) {
                            compactPlaybackHeader(page == PlayerView.Queue)
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                if (page == PlayerView.Queue) {
                                    InlinePlayerQueue(
                                        vm = vm, state = state, modifier = Modifier.fillMaxSize(),
                                        stage = PlayerQueueStage.Full, onStageChange = onQueueStageChange,
                                        allowPointer = queueStage == PlayerQueueStage.Full,
                                        textColor = onCover, dimColor = onCoverDim, columns = 2,
                                        horizontalInset = PadPlayerLayout.QUEUE_INSET_DP.dp,
                                        columnGap = PadPlayerLayout.QUEUE_GUTTER_DP.dp,
                                    )
                                } else {
                                    padLyricsPane(true)
                                }
                            }
                        }
                    }
                }
            } else {
            val queueHeight = playerQueueViewportDp(
                availableHeightDp = availableHeight.value,
                shortControls = shortArea,
                revealFraction = queueFraction,
                fullscreenFraction = fullFraction,
                compactHeaderDp = maxOf(56f, 42f * density.fontScale) + playerPanelGap.value * 2,
            ).dp
            // Cover imagery only occupies the player region; the transparent list is its sibling.
            val backdropStrength = queueFraction * (1f - fullFraction)
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                    if (backdropStrength > 0f && !keepInsCover) {
                        QueueCoverBackground(song, backdropStrength, coverColors.bottom, shadeControlColumn = splitArtwork)
                    }
                    // The controls stay inset; only the artwork behind them is edge to edge.
                    Crossfade(
                        targetState = compactQueue,
                        modifier = Modifier.fillMaxSize().padding(top = playerSafeTop),
                        animationSpec = TokiMotion.fade(),
                        label = "queueCompactControls",
                    ) { compact ->
                    if (compact) {
                        Box(Modifier.fillMaxWidth().padding(top = playerPanelGap)) {
                            compactPlaybackHeader(true)
                        }
                    } else {
                        AnimatedContent(
                            targetState = playerView,
                            transitionSpec = {
                                fadeIn(TokiMotion.fade()) togetherWith fadeOut(TokiMotion.fade())
                            },
                            label = "playbackPaneLayout",
                            modifier = Modifier.fillMaxSize(),
                        ) { view ->
                            if (view == PlayerView.Lyrics) {
                                lyricsPageLayout()
                            } else {
                                val artwork: @Composable (Modifier) -> Unit = { modifier ->
                                    Box(
                                        modifier.pointerInput(queueOpen) {
                                            var horizontalDrag = 0f
                                            detectHorizontalDragGestures(
                                                onDragStart = { horizontalDrag = 0f },
                                                onHorizontalDrag = { _, amount -> horizontalDrag += amount },
                                                onDragEnd = {
                                                    if (horizontalDrag < -60.dp.toPx()) {
                                                        onQueueStageChange(PlayerQueueStage.Closed)
                                                        playerView = PlayerView.Lyrics
                                                    }
                                                },
                                            )
                                        },
                                    ) {
                                        // 第五轮第 21 项：点封面进歌词视图（轻微缩放反馈、无水波纹）。
                                        // T2 飞行接线（边界回报 / 飞行期间隐形）；Phase C
                                        // 第 2 步 sheet overlay 接管期间同样隐形，边长回报
                                        // 给 sheet 做轨迹终点量测缓存。
                                        if (fullBleedCover) {
                                            if (!queueOpen) {
                                            Box(Modifier.matchParentSize().clickable(
                                                role = Role.Button, onClickLabel = stringResource(R.string.player_lyrics_label),
                                            ) {
                                                onQueueStageChange(PlayerQueueStage.Closed)
                                                playerView = PlayerView.Lyrics
                                            })
                                            }
                                        } else PlayerCoverArt(
                                            song, coverCorner,
                                            onClick = { onQueueStageChange(PlayerQueueStage.Closed); playerView = PlayerView.Lyrics },
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).alpha(1f - backdropStrength),
                                            coverHidden = coverFlightActive || coverOverlayActive,
                                            isPlaying = state.isPlaying,
                                            onCoverBounds = { raw ->
                                                bigCoverRect = Rect(
                                                    raw.left - playerRootTopLeft.x, raw.top - playerRootTopLeft.y,
                                                    raw.right - playerRootTopLeft.x, raw.bottom - playerRootTopLeft.y,
                                                )
                                            },
                                            onCoverSizePx = onBigCoverSizePx,
                                        )
                                    }
                                }
                                val controls: @Composable (Modifier) -> Unit = { modifier ->
                                    Box(
                                        modifier.padding(horizontal = if (shortArea) 12.dp else 24.dp, vertical = if (shortArea) 4.dp else 8.dp)
                                            .onSizeChanged { onControlClusterHeightPx?.invoke(it.height) },
                                    ) {
                                        PlayerControlCluster(
                                            vm = vm,
                                            state = state,
                                            song = song,
                                            liked = liked,
                                            playLabel = playLabel,
                                            onCover = onCover,
                                            onCoverDim = onCoverDim,
                                            buttonBg = buttonBg,
                                            playerView = view,
                                            onPlayerViewChange = { if (it == PlayerView.Lyrics) onQueueStageChange(PlayerQueueStage.Closed); playerView = it },
                                            openPlayerArtist = openPlayerArtist,
                                            onShowMore = onShowMore,
                                            onShowQueue = { onQueueStageChange(if (queueOpen) queueStage.collapse() else PlayerQueueStage.Reveal) },
                                            queueFraction = queueFraction,
                                            queueOpen = queueOpen,
                                            compactControls = shortArea,
                                            insTransport = insTransport,
                                            insTightHeight = availableHeight < 570.dp,
                                            coverColors = coverColors,
                                            playbackPosition = playbackPosition,
                                            titleHidden = coverFlightActive,
                                            onTitleBounds = { raw ->
                                                controlTitleRect = Rect(
                                                    raw.left - playerRootTopLeft.x, raw.top - playerRootTopLeft.y,
                                                    raw.right - playerRootTopLeft.x, raw.bottom - playerRootTopLeft.y,
                                                )
                                            },
                                        )
                                    }
                                }
                                if (splitArtwork) {
                                    Row(
                                        Modifier.fillMaxSize().padding(top = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        artwork(Modifier.weight(0.38f).fillMaxHeight())
                                        controls(Modifier.weight(0.62f))
                                    }
                                } else {
                                    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
                                        artwork(Modifier.weight(1f).fillMaxWidth())
                                        controls(Modifier.fillMaxWidth())
                                    }
                                }
                            }
                        }
                    }
                    }
                }
                if (queueHeight > 0.dp) {
                    InlinePlayerQueue(
                        vm = vm,
                        state = state,
                        modifier = Modifier.fillMaxWidth().height(queueHeight),
                        stage = queueStage,
                        onStageChange = onQueueStageChange,
                        allowPointer = queueOpen,
                        textColor = onCover,
                        dimColor = onCoverDim,
                    )
                }
            }
        }
        }
        // 2026-12-13 第 7 项：播放页返回按钮删除（收起走空白
        // 点按/系统返回/下拉 sheet）。
        // 本轮（0144）T2 飞行覆盖层：根 Box 末尾（控制区之上）。飞行
        // 进行时才存在；位置/尺寸 = 大封面与迷你封面边界的插值
        // （px 按本机密度换 dp），圆角跟 coverCorner（20↔12dp 与
        // 视图切换同步插值），深色垫底与 PlayerCoverArt 同款（白边
        // 修复）。不接手势（无 pointerInput），点按穿透到下层。
        if (padArtworkMoving) {
            val from = padArtworkOrigin
            val to = padArtworkTarget
            if (from != null && to != null) {
                val progress = padArtworkProgress.value.coerceIn(0f, 1f)
                val rect = com.tokimusic.app.ui.theme.coverTrajectoryRect(from, to, progress)
                Box(
                    Modifier.offset { IntOffset(
                        (rect.left - playerRootTopLeft.x).roundToInt(),
                        (rect.top - playerRootTopLeft.y).roundToInt(),
                    ) }
                        .size(with(density) { rect.width.coerceAtLeast(0f).toDp() },
                            with(density) { rect.height.coerceAtLeast(0f).toDp() })
                        .clip(RoundedCornerShape(14.dp + 6.dp * progress))
                        .background(Color.Black.copy(alpha = 0.3f)),
                ) {
                    AsyncImage(song.picUrl, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                }
            }
        }
        if (!pad && coverFlightActive) {
            val flightFrom = flightFromRect
            val flightTo = flightToRect
            if (flightFrom != null && flightTo != null) {
                LyricCoverFlightArtwork(
                    song = song,
                    from = flightFrom,
                    to = flightTo,
                    coverCorner = coverCorner,
                    progress = { coverFlight.value },
                    modifier = Modifier.align(AbsoluteAlignment.TopLeft),
                )
            }
            val titleFrom = titleFromRect
            val titleTo = titleToRect
            if (titleFrom != null && titleTo != null) {
                LyricCoverFlightTitle(
                    song, titleFrom, titleTo, flightToLyrics, onCover, onCoverDim,
                    progress = { coverFlight.value },
                )
            }
        }

    }
}

/**
 * Keep Coil's constraints fixed for the whole lyrics transition; only its layer moves.
 * The layer scales about the center so substituting the animated rect is pixel-equivalent.
 */
@Composable
private fun LyricCoverFlightArtwork(
    song: Song,
    from: Rect,
    to: Rect,
    coverCorner: Dp,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val width = maxOf(from.width, to.width).coerceAtLeast(1f)
    val height = maxOf(from.height, to.height).coerceAtLeast(1f)
    Box(
        modifier
            .size(with(density) { width.toDp() }, with(density) { height.toDp() })
            .graphicsLayer {
                val p = progress()
                val targetWidth = from.width + (to.width - from.width) * p
                val targetHeight = from.height + (to.height - from.height) * p
                val xScale = targetWidth / size.width.coerceAtLeast(1f)
                val yScale = targetHeight / size.height.coerceAtLeast(1f)
                scaleX = xScale
                scaleY = yScale
                translationX = from.center.x + (to.center.x - from.center.x) * p - size.width / 2f
                translationY = from.center.y + (to.center.y - from.center.y) * p - size.height / 2f
                // Match the old physical corner instead of shrinking it with the rendered bitmap.
                shape = RoundedCornerShape(coverCorner / minOf(xScale, yScale).coerceAtLeast(0.01f))
                clip = true
            }
            .background(Color.Black.copy(alpha = 0.3f)),
    ) {
        AsyncImage(song.picUrl, song.name, Modifier.matchParentSize(), contentScale = ContentScale.Fit)
    }
}

/** Preserve the type scale animation without recomposing the containing player each frame. */
@Composable
private fun LyricCoverFlightTitle(
    song: Song,
    from: Rect,
    to: Rect,
    toLyrics: Boolean,
    titleColor: Color,
    artistColor: Color,
    progress: () -> Float,
) {
    val density = LocalDensity.current
    val p = progress()
    val tx = from.left + (to.left - from.left) * p
    val ty = from.top + (to.top - from.top) * p
    val titleSp = if (toLyrics) 24f + (20f - 24f) * p else 20f + (24f - 20f) * p
    val artistSp = if (toLyrics) 16f + (14f - 16f) * p else 14f + (16f - 14f) * p
    Column(
        Modifier.offset { IntOffset(tx.roundToInt(), ty.roundToInt()) }
            .width(with(density) { (from.width + (to.width - from.width) * p).toDp() }),
    ) {
        TokiText(
            song.name,
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = titleSp.sp),
            fontWeight = FontWeight.Bold,
            fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.name),
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        TokiText(
            song.artistText,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = artistSp.sp),
            fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.artistText),
            color = artistColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// Preserve local callers and JVM tests while sourcing the actual geometry once.
internal fun padPlayerLeftWidthDp(windowWidthDp: Float): Float = PadPlayerLayout.leftWidthDp(windowWidthDp)

internal fun padPlayerCoverWidthDp(leftColumnInnerWidthDp: Float): Float =
    PadPlayerLayout.coverWidthDp(leftColumnInnerWidthDp)

/**
 * 播放器大封面（本轮 0130 第 4 条从 PlayerScreen 抽出共用）：手机版在
 * 上半区居中显示、点按进歌词视图；Pad 版常驻左列顶部。视觉与抽出前
 * 一致——同尺寸（fillMaxWidth 正方形）、同深色垫底（第 9 项白边修复）、
 * 同 pressScale 按压反馈；点按动作由调用方传入。
 */
@Composable
private fun PlayerCoverArt(
    song: Song,
    coverCorner: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    // T2 飞行 / sheet overlay 接线——接管期间隐形（coverHidden）与
    // 边界回报（onCoverBounds，窗口坐标 px）；onCoverSizePx 回报布局
    // 边长（不受祖先 graphicsLayer 缩放影响，sheet 轨迹终点量测用）。
    coverHidden: Boolean = false,
    isPlaying: Boolean = true,
    onCoverBounds: ((Rect) -> Unit)? = null,
    onCoverSizePx: ((Int) -> Unit)? = null,
    actionLabel: String? = null,
) {
    // 第五轮第 21 项：封面点按的独立按压源（与控制区 shield 分开，避免
    // 按播放键时封面也跟着缩放）。
    val coverPress = remember { MutableInteractionSource() }
    Box(
        modifier.clickable(interactionSource = coverPress, indication = null, role = Role.Button, onClickLabel = actionLabel, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // 0.1.13 第 9 项：封面背后垫一块同尺寸深色底——
        // 封面圆角抗锯齿边缘在浅色渐变上会透出一条白边，
        // 深色底让边缘像素向深色过渡，白边消失（待真机验）。
        // Phase C 第 2 步：暂停封面缩 0.95（状态即形状，260ms 量级
        // spring）；播放恢复 1。sheet overlay 同步同因子（见 PlayerSheet）。
        val pauseScale by animateFloatAsState(
            targetValue = if (isPlaying) 1f else 0.95f,
            animationSpec = TokiMotion.coverPause(),
            label = "coverPauseScale",
        )
        Box(
            Modifier.aspectRatio(1f)
                .then(if (coverHidden) Modifier.alpha(0f) else Modifier)
                .graphicsLayer { scaleX = pauseScale; scaleY = pauseScale }
                .shadow(24.dp, RoundedCornerShape(coverCorner), clip = false)
                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(coverCorner))
                .clip(RoundedCornerShape(coverCorner))
                .pressScale(coverPress)
                .then(
                    if (onCoverBounds != null || onCoverSizePx != null) {
                        Modifier.onGloballyPositioned {
                            onCoverBounds?.invoke(it.boundsInRoot())
                            onCoverSizePx?.invoke(it.size.width)
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            // Phase C 第 2 步：切歌封面 fade + scale 0.92→1、tween 400ms
            // （按 picUrl 换图；同图切歌不重播）。
            AnimatedContent(
                targetState = song.picUrl,
                transitionSpec = {
                    (fadeIn(TokiMotion.colorTween()) + scaleIn(TokiMotion.cirroSpring(400, 0.1f), initialScale = 0.92f)) togetherWith
                        fadeOut(TokiMotion.exitTween())
                },
                modifier = Modifier.fillMaxSize(),
                label = "coverCut",
            ) { picUrl ->
                AsyncImage(
                    picUrl,
                    song.name,
                    Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}

/** Persistent icon positions on the landscape lyrics pane, with native toggle semantics. */
@Composable
private fun PadLyricsActions(
    hasTranslation: Boolean,
    hasRomaji: Boolean,
    showTranslation: Boolean,
    showRomaji: Boolean,
    foreground: Color,
    accent: Color,
    onShare: () -> Unit,
    onTranslationChange: (Boolean) -> Unit,
    onRomajiChange: (Boolean) -> Unit,
    onResumeFollow: (() -> Unit)?,
) {
    val actions = IconButtonDefaults.iconButtonColors(
        contentColor = foreground,
        disabledContentColor = foreground.copy(alpha = 0.38f),
    )
    val toggles = IconButtonDefaults.iconToggleButtonColors(
        contentColor = foreground,
        checkedContentColor = accent,
        disabledContentColor = foreground.copy(alpha = 0.38f),
    )
    Column(
        Modifier.width(PadPlayerLayout.LYRICS_ACTIONS_WIDTH_DP.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val shareLabel = stringResource(R.string.lyrics_share)
        TokiLongPressLabel(shareLabel) {
            IconButton(onClick = onShare, colors = actions) {
                Icon(Icons.Rounded.Share, contentDescription = shareLabel)
            }
        }
        val translationLabel = stringResource(R.string.player_lyric_translation)
        TokiLongPressLabel(translationLabel) {
            IconToggleButton(
                checked = hasTranslation && showTranslation,
                enabled = hasTranslation,
                onCheckedChange = onTranslationChange,
                colors = toggles,
            ) {
                Icon(Icons.Rounded.Translate, contentDescription = translationLabel)
            }
        }
        val romajiLabel = stringResource(R.string.player_lyric_romaji)
        TokiLongPressLabel(romajiLabel) {
            IconToggleButton(
                checked = hasRomaji && showRomaji,
                enabled = hasRomaji,
                onCheckedChange = onRomajiChange,
                colors = toggles,
            ) {
                Icon(Icons.Rounded.TextFields, contentDescription = romajiLabel)
            }
        }
        val followLabel = stringResource(R.string.lyrics_back_to_current)
        TokiLongPressLabel(followLabel) {
            IconButton(
                enabled = onResumeFollow != null,
                onClick = { onResumeFollow?.invoke() },
                colors = actions,
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = followLabel)
            }
        }
    }
}

/**
 * 歌词面板底部悬浮胶囊钮（2026-12-13 第 14 项，参考图一）：
 * 图标 + 文字胶囊；开态 accent 填充（图一「已翻译」白底高亮
 * 语义），关态主题色容器底。
 */
@Composable
private fun LyricsPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    container: Color,
    content: Color,
    activeContainer: Color,
    activeContent: Color,
    iconOnly: Boolean = false,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val foreground = if (active) activeContent else content
    val horizontalPadding by animateDpAsState(
        targetValue = if (iconOnly) 14.dp else 18.dp,
        animationSpec = TokiMotion.standard(),
        label = "lyricsPillPadding",
    )
    Row(
        Modifier.clip(RoundedCornerShape(percent = 50))
            .background(if (active) activeContainer else container)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = horizontalPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = foreground, modifier = Modifier.size(20.dp))
        AnimatedVisibility(
            visible = !iconOnly,
            enter = fadeIn(TokiMotion.fade()) + expandHorizontally(TokiMotion.standard(), expandFrom = Alignment.Start),
            exit = fadeOut(TokiMotion.fade()) + shrinkHorizontally(TokiMotion.standard(), shrinkTowards = Alignment.Start),
        ) {
            TokiText(
                label,
                modifier = Modifier.padding(start = 8.dp).clearAndSetSemantics { },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = foreground,
            )
        }
    }
}

/**
 * 播放器控制簇（本轮 0130 第 4 条从 PlayerScreen 抽出共用）：标题行
 * （大标题 / 迷你条）+ 进度条 + 播放控制行。手机版在
 * 控制区 AnimatedVisibility 里用它（沉浸歌词时整簇收起）；Pad 版放
 * 左列封面下方，标题行仍按 playerView 走同一套大/迷你切换。状态
 * 回写（视图切换 / seek 提交 / 打开更多）走回调，行为与抽出前一致。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerControlCluster(
    vm: AppViewModel,
    state: PlayerState,
    song: Song,
    liked: Boolean,
    playLabel: String,
    onCover: Color,
    onCoverDim: Color,
    buttonBg: Color,
    playerView: PlayerView,
    onPlayerViewChange: (PlayerView) -> Unit,
    openPlayerArtist: (Long) -> Unit,
    onShowMore: () -> Unit,
    onShowQueue: () -> Unit,
    queueFraction: Float = 0f,
    queueOpen: Boolean = false,
    compactControls: Boolean = false,
    insTransport: Boolean = false,
    insTightHeight: Boolean = false,
    // 大改版 Phase B：三键悬浮色块的封面主题色来源。
    coverColors: CoverColors? = null,
    playbackPosition: MutableLongState,
    // 本轮（0144）T2：标题行迷你封面的飞行接线（手机版由 PlayerScreen
    // 传入）——飞行期间隐形 + 边界回报（窗口坐标 px）；默认关（Pad）。
    miniCoverHidden: Boolean = false,
    onMiniCoverBounds: ((Rect) -> Unit)? = null,
    // 2026-12-13 第 14 项：歌名飞行接线（手机版）——飞行期间
    // 标题隐形 + 标题块边界回报（窗口坐标 px）；Pad 不传。
    titleHidden: Boolean = false,
    showLyricsAction: Boolean = true,
    onTitleBounds: ((Rect) -> Unit)? = null,
) {
    val shield = remember { MutableInteractionSource() }
    // 三键配色：封面主题色（详情页同款莫奈色板）+ 半透明 veil
    // 玻璃感；无取色时回退原 buttonBg/TokiPlayKey。
    // 批次 A 第 3 项：明度档严格按应用模式（深色深色系/浅色浅色
    // 系）——旧口径把封面亮度 isLight() 当 lightMode 传，亮封面在
    // 深色模式下三键串成浅色系、暗封面在浅色模式下串成深色系。
    // 键底/图标成对取色，两模式下压在封面渐变上都可读。
    val keyTheme = coverColors?.let {
        detailCoverThemeFor(it, lightMode = !LocalDarkTheme.current)
    }
    // 2026-12-12 第 7 项：主题色加强——三键底色 alpha 从 veil
    // 口径 0.45 提到跳过键 0.78 / 播放键 0.92（仍透一点渐变、
    // 不糊成实色块），配合色板色度上调，封面色相明显。
    val skipBg = keyTheme?.containerStrong?.copy(alpha = 0.78f) ?: buttonBg
    val skipTint = keyTheme?.onContainer ?: onCover
    val playBg = keyTheme?.accent?.copy(alpha = 0.92f) ?: TokiPlayKey
    val playTint = keyTheme?.accentOn ?: TokiPlayKeyIcon
    // 标题/进度条走主题色（第 7 项）：标题用色板 title（带色相
    // 浅字）、进度条 thumb/已播段用 accent，未播段 accent 淡版。
    val titleColor = keyTheme?.title ?: onCover
    val titleDimColor = keyTheme?.titleDim ?: onCoverDim
    val sliderAccent = keyTheme?.accent ?: onCover
    // The controls sit in the lower part of the rendered cover gradient.
    // A light app theme can still have dark artwork behind the seek bar.
    val sliderBackdrop = coverColors?.colorAt(0.72f) ?: MaterialTheme.colorScheme.surface
    val sliderColors = remember(sliderAccent, sliderBackdrop) {
        val thumb = playerColorWithContrast(sliderAccent, sliderBackdrop, 7f)
        val active = playerColorWithContrast(lerp(sliderAccent, sliderBackdrop, 0.18f), sliderBackdrop, 4.5f)
        val inactive = playerColorWithContrast(lerp(sliderBackdrop, active, 0.48f), sliderBackdrop, 2.25f)
        PlayerSeekColors(active, inactive, thumb)
    }
    Column(
        Modifier.clickable(interactionSource = shield, indication = null) {},
        verticalArrangement = Arrangement.spacedBy(if (compactControls) 4.dp else 10.dp),
    ) {
    // 0.1.13 第 13 项：标题行（迷你条 / 大标题）用 AnimatedContent
    // 切换——迷你条淡入 + 从 0.94 放大（封面“缩到左下”的落点），
    // 大标题反向淡出 + 缩小；共享元素已删。
    AnimatedContent(
        targetState = playerView != PlayerView.Cover,
        transitionSpec = {
            // 0.1.18 第 6 项：缩放走 spatial spec（之前手写 tween(300)）。
            (fadeIn(TokiMotion.fade()) + scaleIn(TokiMotion.standard(), initialScale = 0.94f)) togetherWith
                (fadeOut(TokiMotion.fade()) + scaleOut(TokiMotion.standard(), targetScale = 0.94f))
        },
        label = "titleRow",
    ) { mini ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Both layouts use the same title and actions. Only the compact
            // lyric/queue header inserts artwork ahead of that shared block.
            if (mini) {
                AsyncImage(
                    song.picUrl,
                    song.name,
                    Modifier.size(48.dp)
                        .then(if (miniCoverHidden) Modifier.alpha(0f) else Modifier)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onPlayerViewChange(PlayerView.Cover) }
                        .then(
                            if (onMiniCoverBounds != null) {
                                Modifier.onGloballyPositioned { onMiniCoverBounds(it.boundsInRoot()) }
                            } else {
                                Modifier
                            },
                        ),
                    contentScale = ContentScale.Crop,
                )
                Spacer(Modifier.width(12.dp))
            }
            val titleModifier = Modifier.weight(1f)
                    .then(if (titleHidden) Modifier.alpha(0f) else Modifier)
                    .then(
                        if (onTitleBounds != null) {
                            Modifier.onGloballyPositioned { onTitleBounds(it.boundsInRoot()) }
                        } else {
                            Modifier
                        },
                    )
            if (insTransport) {
                InsSongTitleBlock(
                    vm, song, playbackPosition, titleModifier, titleColor, titleDimColor,
                    onShowQueue, queueOpen,
                )
            } else {
                SongTitleBlock(
                    song, titleModifier, textColor = titleColor, dimColor = titleDimColor,
                    onOpenArtist = openPlayerArtist, onOpenQueue = onShowQueue, queueOpen = queueOpen,
                )
            }
            TitleActions(
                liked, { vm.toggleLike(song.id) },
                buttonTint = keyTheme?.onContainer ?: onCover,
                buttonBg = buttonBg,
                showFavoriteAction = !insTransport,
                onLyrics = if (showLyricsAction && !insTransport) {
                    { onPlayerViewChange(if (playerView == PlayerView.Lyrics) PlayerView.Cover else PlayerView.Lyrics) }
                } else null,
                lyricsSelected = playerView == PlayerView.Lyrics,
                lyricsTint = keyTheme?.accentOn ?: playTint,
                lyricsBg = keyTheme?.accent ?: playBg,
                onMore = onShowMore,
            )
        }
    }
        PlayerClusterProgress(
            song = song,
            durationMs = song.durationMs.takeIf { it > 0L } ?: state.durationMs,
            playbackPosition = playbackPosition,
            seekColors = sliderColors,
            primaryText = titleColor,
            secondaryText = titleDimColor,
            onSeek = { target ->
                vm.player.seekTo(target)
                playbackPosition.longValue = target
            },
        )
        // 大改版 Phase B：主控制三键改 PixelMusic 式悬浮色块——
        // 三枚等权、间距 6dp、行高 80dp 悬浮于封面渐变之上；
        // 按下时被按块权重 1→1.1、其余压到 0.65，松手 spring
        // 回弹（PixelMusic 控制块权重挤压）。跳过键圆角随块宽呈
        // 胶囊（percent 50），播放键圆角随播放态变形（见 playCorner）。
        PlayerTransportKeys(
            state.isPlaying, playLabel, compactControls, insTransport, insTightHeight,
            titleColor, skipBg, skipTint, playBg, playTint,
            onPrevious = { vm.player.previous() }, onPlay = { vm.player.toggle() },
            onNext = { vm.player.next() },
        )
        Spacer(Modifier.height(56.dp * (1f - queueFraction)))
    }
}

@Composable
internal fun PlayerTransportKeys(
    playing: Boolean, playLabel: String, compactControls: Boolean, insTransport: Boolean,
    insTightHeight: Boolean, titleColor: Color, skipBg: Color, skipTint: Color,
    playBg: Color, playTint: Color, onPrevious: (() -> Unit)? = null,
    onPlay: (() -> Unit)? = null, onNext: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().height(if (compactControls || insTightHeight) 56.dp else 80.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.FilledTonalButton(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            onClick = { onPrevious?.invoke() }, enabled = onPrevious != null,
        ) { Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.player_prev), modifier = Modifier.size(32.dp)) }
        androidx.compose.material3.Button(
            modifier = Modifier.weight(1.4f).fillMaxHeight(),
            onClick = { onPlay?.invoke() }, enabled = onPlay != null,
        ) {
            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = playLabel, modifier = Modifier.size(36.dp))
        }
        androidx.compose.material3.FilledTonalButton(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            onClick = { onNext?.invoke() }, enabled = onNext != null,
        ) { Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.player_next), modifier = Modifier.size(32.dp)) }
    }
}

internal data class InsTransportDimensions(val height: Float, val skipIcon: Float, val playIcon: Float)

internal fun insTransportDimensions(width: Float, compact: Boolean): InsTransportDimensions {
    val usableWidth = (width.coerceIn(0f, 340f) - 12f).coerceAtLeast(0f)
    val height = if (compact) 64f else 100f
    return InsTransportDimensions(
        height = height,
        skipIcon = minOf(64f, usableWidth * .25f, height - 8f),
        playIcon = minOf(84f, usableWidth * .32f, height - 8f),
    )
}

@Composable
private fun AnimatedPlayPauseGlyph(playing: Boolean, actionLabel: String, tint: Color, size: Dp) {
    val icon: @Composable (Boolean) -> Unit = { isPlaying ->
        Icon(
            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = actionLabel,
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
    if (LocalReduceMotion.current) {
        icon(playing)
    } else {
        AnimatedContent(
            targetState = playing,
            transitionSpec = {
                (fadeIn(TokiMotion.fade()) + scaleIn(TokiMotion.standard(), initialScale = 0.8f)) togetherWith
                    (fadeOut(TokiMotion.fade()) + scaleOut(TokiMotion.standard(), targetScale = 0.8f))
            },
            label = "playPauseIcon",
        ) { icon(it) }
    }
}

private fun playerColorWithContrast(seed: Color, backdrop: Color, minimum: Float): Color {
    val base = backdrop.luminance()
    fun contrast(color: Color): Float {
        val foreground = color.luminance()
        return (maxOf(foreground, base) + 0.05f) / (minOf(foreground, base) + 0.05f)
    }
    val ink = seed.copy(alpha = 1f)
    if (contrast(ink) >= minimum) return ink
    val anchor = if (contrast(Color.White) >= contrast(Color.Black)) Color.White else Color.Black
    if (contrast(anchor) <= minimum) return anchor
    var low = 0f
    var high = 1f
    repeat(10) {
        val amount = (low + high) / 2f
        if (contrast(lerp(ink, anchor, amount)) >= minimum) high = amount else low = amount
    }
    return lerp(ink, anchor, high)
}

/**
 * Keep the fast-changing clock read inside this scope so it does not invalidate
 * the cover, title transitions, queue or transport controls above it.
 */
@Composable
private fun PlayerClusterProgress(
    song: Song,
    durationMs: Long,
    playbackPosition: MutableLongState,
    seekColors: PlayerSeekColors,
    primaryText: Color,
    secondaryText: Color,
    onSeek: (Long) -> Unit,
) {
    PlayerPlaybackProgress(
        song = song,
        durationMs = durationMs,
        positionMs = playbackPosition.longValue,
        seekColors = seekColors,
        primaryText = primaryText,
        secondaryText = secondaryText,
        onSeek = onSeek,
    )
}

/**
 * Shared compact lyrics/queue metadata. Native marquee keeps the loop in the drawing
 * phase, only moves overflowing strings, and preserves their full accessibility text.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CompactPlaybackTrackText(
    song: Song,
    titleColor: Color,
    artistColor: Color,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    Column(modifier) {
        CompactPlaybackMarquee(
            text = song.name,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
            color = titleColor,
            velocity = 60.dp,
            reduceMotion = reduceMotion,
        )
        CompactPlaybackMarquee(
            text = song.artistText,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
            color = artistColor,
            velocity = 30.dp,
            reduceMotion = reduceMotion,
        )
    }
}

@Composable
private fun CompactPlaybackMarquee(
    text: String,
    style: TextStyle,
    color: Color,
    velocity: Dp,
    reduceMotion: Boolean,
) {
    ConditionalFadeMarqueeText(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = style,
        color = color,
        fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(text),
        repeatDelayMillis = 2000,
        velocity = velocity,
        reduceMotion = reduceMotion,
    )
}

/**
 * 2026-12-12 第 2c 项：条件边缘淡出的跑马灯文本——文本不溢出
 * （不需要滚动）时不挂 fadingEdges，首尾字完整；只有实测文本宽
 * 超过容器宽、marquee 真正滚动时才加左右边缘淡出。播放页标题
 * 已有同口径区域遮罩（marqueeEdgeFades），MiniPlayer 歌词行与
 * 歌手行改走本组件，全局口径一致。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConditionalFadeMarqueeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle,
    color: Color = Color.Unspecified,
    fontFamily: FontFamily? = null,
    iterations: Int = Int.MAX_VALUE,
    repeatDelayMillis: Int = 3000,
    initialDelayMillis: Int = 1000,
    velocity: androidx.compose.ui.unit.Dp = 30.dp,
    reduceMotion: Boolean = LocalReduceMotion.current,
) {
    var containerWidthPx by remember { mutableIntStateOf(0) }
    val measurer = rememberTextMeasurer()
    val textWidthPx = remember(text, style, fontFamily) {
        measurer.measure(
            AnnotatedString(text),
            style = if (fontFamily != null) style.merge(fontFamily = fontFamily) else style,
            maxLines = 1,
            softWrap = false,
        ).size.width
    }
    val overflow = containerWidthPx > 0 && textWidthPx > containerWidthPx
    Box(
        modifier
            .onSizeChanged { containerWidthPx = it.width }
            .then(
                if (overflow && !reduceMotion) {
                    Modifier.fadingEdges(horizontal = true, edge = 16.dp)
                } else {
                    Modifier
                },
            ),
    ) {
        TokiText(
            text,
            modifier = Modifier.fillMaxWidth().then(
                if (overflow && !reduceMotion) Modifier.basicMarquee(
                    iterations = iterations,
                    repeatDelayMillis = repeatDelayMillis,
                    initialDelayMillis = initialDelayMillis,
                    velocity = velocity,
                ) else Modifier,
            ),
            fontFamily = fontFamily,
            maxLines = 1,
            softWrap = false,
            overflow = if (reduceMotion) TextOverflow.Ellipsis else TextOverflow.Clip,
            style = style,
            color = color,
        )
    }
}

/**
 * 本轮（0127）第 14 条：歌名跑马灯的左右淡边决策（纯函数，JVM 单测
 * 覆盖）——淡出是「显示区域」的遮罩，按滚动偏移决定：
 * - 不溢出（或无可滚距离）：左右都不淡，纯文本；
 * - 溢出且未滚动（offset = 0）：只淡右缘（内容还在右方）；
 * - 滚过一段（0 < offset < max）：左右都淡；
 * - 滚到尾（offset = max，尾字贴齐右缘）：只淡左缘。
 * 返回 (left, right)。
 */
internal fun marqueeEdgeFades(overflow: Boolean, offsetPx: Float, maxOffsetPx: Float): Pair<Boolean, Boolean> {
    if (!overflow || maxOffsetPx <= 0f) return false to false
    return (offsetPx > 0f) to (offsetPx < maxOffsetPx)
}

/**
 * 本轮（0128）第 6 条：无缝循环跑马灯的等效偏移——标题渲染两份
 * （间隔固定），偏移在一个 cycle（字宽 + 间隔）内线性增长；到
 * cycle 时第二份恰好落在第一份的原位，偏移取模回 0 视觉无跳变。
 * 淡边判定喂取模后的等效偏移（起点 = 0：左淡关、右淡开）。
 */
internal fun marqueeWrappedOffset(offsetPx: Float, cyclePx: Float): Float {
    if (cyclePx <= 0f || offsetPx <= 0f) return 0f
    return offsetPx % cyclePx
}

// 第五轮第 20(b) 项：歌名 / 歌手过长自动轮播——歌名快（60.dp/s）、
// 歌手慢（30.dp/s，用户确认），初次延迟 1s、每轮间隔 3s；短文本不溢出
// 时自动静止；只改 SongTitleBlock（封面视图与歌词迷你条同时生效；
// MoreSheet 的标题行不动）。
// 本轮（0127）第 14 条：歌名的淡入淡出改「区域遮罩」——旧实现把
// fadingEdges 挂在 basicMarquee 之后的文本上，渐变按全文宽锚定，
// 首/尾字本身被淡掉（用户报的 bug）。basicMarquee 不暴露滚动偏移，
// 遮罩的左右开关无从决定，故歌名改自维护 Animatable 偏移，
// fadingEdges 挂在容器 Box 上（size = 区域宽），偏移经
// marqueeEdgeFades 决定左右淡边；不溢出时不挂遮罩、纯文本。
// 本轮（0128）第 6 条：时序改无缝循环——双份标题 + 偏移绕回，
// 回到首字处停 1s 再滚，不再有旧时序的「停 3s 后硬跳回」。
// 歌手行不带淡边，保持 basicMarquee 原样。
@OptIn(ExperimentalFoundationApi::class)
internal fun insPlayerQueueTitle(songTitle: String, artistText: String): String =
    artistText.trim().takeIf(String::isNotEmpty)?.let { "$songTitle · $it" } ?: songTitle

@Composable
private fun InsSongTitleBlock(
    vm: AppViewModel,
    song: Song,
    playbackPosition: MutableLongState,
    modifier: Modifier,
    textColor: Color,
    dimColor: Color,
    onOpenQueue: () -> Unit,
    queueOpen: Boolean,
) {
    val lyricDocument by vm.playerTitleLyricDocument.collectAsState()
    val lyrics = lyricDocument.takeIf { it?.first == lyricDocumentKey(song) }?.second.orEmpty()
    val offsetMs = vm.store.lyricTimingOffsetMs
    val currentLine by remember(lyrics, song.name, playbackPosition, offsetMs) {
        derivedStateOf { miniPlayerLyricText(lyrics, playbackPosition.longValue + offsetMs, song.name) }
    }
    SongTitleBlock(
        song, modifier, textColor, dimColor,
        onOpenQueue = onOpenQueue, queueOpen = queueOpen,
        titleText = currentLine, secondaryText = insPlayerQueueTitle(song.name, song.artistText),
    )
}

@Composable
private fun SongTitleBlock(song: Song, modifier: Modifier = Modifier, textColor: Color = Color.White, dimColor: Color = Color.White.copy(alpha = 0.7f), onOpenArtist: ((Long) -> Unit)? = null, onOpenQueue: (() -> Unit)? = null, queueOpen: Boolean = false, titleText: String = song.name, secondaryText: String = song.artistText) {
    var titleTextWidthPx by remember { mutableIntStateOf(0) }
    var titleBoxWidthPx by remember { mutableIntStateOf(0) }
    val titleOverflow = titleTextWidthPx > 0 && titleBoxWidthPx > 0 && titleTextWidthPx > titleBoxWidthPx
    // 0.1.20 第 1 项：标题恒显示歌名——0.1.18 第 16 项的「实时歌词替换
    // 歌名」已按用户要求撤掉（歌词进系统通知是另一个已搁置的想法，
    // 本轮不做；通知侧的实时歌词开关 0.1.17 第 12 项保持原样）。
    val titleScroll = remember { Animatable(0f) }
    val density = LocalDensity.current
    // 本轮（0128）第 6 条：无缝循环——标题渲染两份（间隔 48dp），
    // 偏移 0 → cycle（字宽 + 间隔）匀速滚动；到 cycle 时第二份与
    // 第一份原位重合，snapTo(0) 不可见。每轮回到首字处停 1s 再滚
    // （0127 第 14 条的旧时序是滚到尾停 3s 再硬跳回，跳回即突兀点，
    // 本轮按新口径改成起点停顿 + 无缝绕回）。不溢出时仍静态。
    val marqueeGapPx = with(density) { 48.dp.toPx() }
    val marqueeCyclePx = if (titleTextWidthPx > 0) titleTextWidthPx + marqueeGapPx else 0f
    LaunchedEffect(titleText, titleOverflow, marqueeCyclePx) {
        titleScroll.snapTo(0f)
        if (!titleOverflow || marqueeCyclePx <= 0f) return@LaunchedEffect
        val velocityPxPerSec = with(density) { 60.dp.toPx() }
        while (true) {
            delay(1000)
            val durationMs = (marqueeCyclePx / velocityPxPerSec * 1000).toInt().coerceAtLeast(1)
            titleScroll.animateTo(marqueeCyclePx, tween(durationMillis = durationMs, easing = LinearEasing))
            titleScroll.snapTo(0f)
        }
    }
    // 淡边开关只在跨越 0 / cycle 边界时变化——derivedStateOf 保证
    // 滚动动画期间不逐帧重组（偏移本身经 offset lambda 在布局期
    // 读取）。喂 marqueeEdgeFades 的是取模后的等效偏移 + cycle 作
    // maxOffset：起点（0）左淡关/右淡开、滚动中双开、绕回瞬间回到
    // 起点态，与 0127 第 14 条的区域遮罩语义一致。
    // 注意 lambda 内必须直接读原始状态（titleTextWidthPx 等），捕获
    // 组合期算出的 titleOverflow val 会冻在首次值上。
    val titleFades by remember {
        derivedStateOf {
            val overflowNow = titleTextWidthPx > 0 && titleBoxWidthPx > 0 && titleTextWidthPx > titleBoxWidthPx
            val cycleNow = if (titleTextWidthPx > 0) titleTextWidthPx + marqueeGapPx else 0f
            marqueeEdgeFades(overflowNow, marqueeWrappedOffset(titleScroll.value, cycleNow), cycleNow)
        }
    }
    val queueLabel = stringResource(if (queueOpen) R.string.settings_collapse else R.string.player_queue_label)
    val queueArrow by animateFloatAsState(
        targetValue = if (queueOpen) 90f else 0f,
        animationSpec = TokiMotion.standard(),
        label = "inlineQueueArrow",
    )
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().then(
                if (onOpenQueue != null) Modifier.clickable(
                    role = Role.Button,
                    onClickLabel = queueLabel,
                    onClick = onOpenQueue,
                ) else Modifier,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.weight(1f, fill = onOpenQueue == null)
                    .onSizeChanged { titleBoxWidthPx = it.width }
                    .then(
                        if (titleOverflow) {
                            Modifier.fadingEdges(horizontal = true, edge = 24.dp, left = titleFades.first, right = titleFades.second)
                        } else {
                            Modifier
                        },
                    )
                    .clipToBounds(),
            ) {
                Row(
                    Modifier
                        .wrapContentWidth(align = Alignment.Start, unbounded = true)
                        .offset { IntOffset(-titleScroll.value.roundToInt(), 0) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 本轮（0128）第 20 条：这两处 Text 之前漏传
                    // fontFamilyForText——播放器其它表面（迷你条/队列行/
                    // 大标题）都传了，唯独 SongTitleBlock 没传，含假名的
                    // 日文标题落主题链的苹方假名字形（不是 Noto JP）。
                    // 补齐后韩语同经 fontFamilyForText 的 KrBoldFamily。
                    TokiText(
                        titleText,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(titleText),
                        color = textColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        onTextLayout = { titleTextWidthPx = it.size.width },
                    )
                    if (titleOverflow) {
                        Spacer(Modifier.width(48.dp))
                        TokiText(
                            titleText,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(titleText),
                            color = textColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                        )
                    }
                }
            }
            if (onOpenQueue != null) {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(22.dp).rotate(queueArrow),
                )
            }
        }
        // 第六轮第 36 项：歌手行可点进歌手页（多歌手时进第一个；点按进页、
        // 轮播滚动不触发——basicMarquee 只是视觉滚动，不接手势）。不传
        // onOpenArtist 时是普通文本。
        val artistModifier = if (onOpenArtist != null && song.artists.isNotEmpty()) {
            Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                song.artists.firstOrNull()?.let { onOpenArtist(it.id) }
            }
        } else {
            Modifier
        }
        ConditionalFadeMarqueeText(
            secondaryText,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(secondaryText),
            color = dimColor,
            modifier = artistModifier,
        )
    }
}

@Composable
private fun RowScope.TitleActions(
    liked: Boolean,
    onToggleLike: () -> Unit,
    buttonTint: Color = Color.White,
    buttonBg: Color = Color.White.copy(alpha = 0.14f),
    onLyrics: (() -> Unit)? = null,
    lyricsSelected: Boolean = false,
    lyricsTint: Color = buttonTint,
    lyricsBg: Color = buttonBg,
    keepButtonBackground: Boolean = false,
    showFavoriteAction: Boolean = true,
    onMore: () -> Unit,
) {
    // Keep the hue, but separate the button surfaces from low-chroma covers.
    // Mixing towards the paired ink naturally lightens dark palettes and
    // deepens light ones, without dimming the symbols or the selected state.
    val visibleButtonBg = if (keepButtonBackground) buttonBg else if (buttonBg.alpha > 0.30f) {
        lerp(buttonBg.copy(alpha = 0.96f), buttonTint.copy(alpha = 0.96f), 0.18f)
    } else buttonBg
    if (showFavoriteAction) {
        TokiLongPressLabel(if (liked) stringResource(R.string.player_unlike) else stringResource(R.string.player_like)) {
            CircleArtButton(if (liked) Icons.Rounded.Star else Icons.Rounded.StarBorder, buttonTint, bgColor = visibleButtonBg, onClick = onToggleLike)
        }
    }
    if (onLyrics != null) {
        val label = stringResource(if (lyricsSelected) R.string.player_back_to_cover else R.string.player_lyrics_label)
        Spacer(Modifier.width(8.dp))
        TokiLongPressLabel(label) {
            CircleArtButton(
                Icons.Rounded.FormatQuote,
                tint = if (lyricsSelected) lyricsTint else buttonTint,
                bgColor = if (lyricsSelected) lyricsBg else visibleButtonBg,
                label = label,
                selection = lyricsSelected,
                onClick = onLyrics,
            )
        }
    }
    Spacer(Modifier.width(if (onLyrics == null) 12.dp else 8.dp))
    TokiLongPressLabel(stringResource(R.string.player_more)) {
        CircleArtButton(Icons.Rounded.MoreHoriz, buttonTint, bgColor = visibleButtonBg, onClick = onMore)
    }
}

/** Round translucent button used over the artwork background. */
@Composable
private fun CircleArtButton(
    icon: ImageVector,
    tint: Color,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    bgColor: Color = Color.White.copy(alpha = 0.14f),
    label: String? = null,
    selection: Boolean? = null,
    edge: Color = Color.Transparent,
    onClick: () -> Unit,
) {
    if (selection != null) {
        androidx.compose.material3.FilledTonalIconToggleButton(
            checked = selection, onCheckedChange = { onClick() }, modifier = Modifier.size(size),
        ) { Icon(icon, contentDescription = label, modifier = Modifier.size(iconSize)) }
    } else {
        androidx.compose.material3.FilledTonalIconButton(
            onClick = onClick, modifier = Modifier.size(size),
        ) { Icon(icon, contentDescription = label, modifier = Modifier.size(iconSize)) }
    }
}

typealias PlayerQueueStage = com.tokimusic.shared.player.PlayerQueueStage

internal fun inlinePlayerQueueHeightDp(availableHeightDp: Float, shortControls: Boolean): Float =
    PadPlayerLayout.queueHeightDp(availableHeightDp, shortControls)

internal fun padQueuePlaybackReserveDp(availableHeightDp: Float, fontScale: Float): Float =
    PadPlayerLayout.queuePlaybackReserveDp(availableHeightDp, fontScale)

internal fun queueRowCount(songCount: Int, columns: Int): Int =
    songCount / columns + if (songCount % columns == 0) 0 else 1

internal fun useInlineQueueSideBySide(widthDp: Float, heightDp: Float): Boolean =
    widthDp >= 540f && heightDp < 540f

internal fun playerQueueViewportDp(
    availableHeightDp: Float,
    shortControls: Boolean,
    revealFraction: Float,
    fullscreenFraction: Float,
    compactHeaderDp: Float,
): Float = PadPlayerLayout.queueViewportDp(
    availableHeightDp, shortControls, revealFraction, fullscreenFraction, compactHeaderDp,
)

internal fun playerQueueStageAfterHandleTap(stage: PlayerQueueStage): PlayerQueueStage =
    when (stage) {
        PlayerQueueStage.Reveal -> PlayerQueueStage.Full
        PlayerQueueStage.Full -> PlayerQueueStage.Reveal
        PlayerQueueStage.Closed -> PlayerQueueStage.Closed
    }

@Composable
private fun QueueCoverBackground(song: Song, strength: Float, coverTint: Color, shadeControlColumn: Boolean) {
    // Player titles are light in both app modes. Shade the artwork, not the queue:
    // retain clear art up top and give the controls a readable, cover-tinted fade.
    val veil = lerp(coverTint, Color.Black, 0.54f)
    AsyncImage(
        model = song.picUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
            .graphicsLayer {
                alpha = strength * 0.92f
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithCache {
                val scrim = Brush.verticalGradient(
                    0f to veil.copy(alpha = 0.08f),
                    0.40f to veil.copy(alpha = 0.43f),
                    0.72f to veil.copy(alpha = 0.78f),
                    1f to veil,
                )
                val edgeFade = Brush.verticalGradient(
                    0f to Color.White,
                    0.38f to Color.White.copy(alpha = 0.92f),
                    0.78f to Color.White.copy(alpha = 0.32f),
                    1f to Color.Transparent,
                )
                val sideScrim = if (shadeControlColumn) Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.30f to Color.Transparent,
                    0.72f to veil.copy(alpha = 0.58f),
                    1f to veil.copy(alpha = 0.62f),
                ) else null
                onDrawWithContent {
                    drawContent()
                    drawRect(scrim)
                    sideScrim?.let { drawRect(it) }
                    drawRect(edgeFade, blendMode = BlendMode.DstIn)
                }
            },
    )
}

/** The same LazyColumn instance stays below the changing playback area. */
@Composable
private fun InlinePlayerQueue(
    vm: AppViewModel,
    state: PlayerState,
    stage: PlayerQueueStage,
    onStageChange: (PlayerQueueStage) -> Unit,
    allowPointer: Boolean,
    textColor: Color,
    dimColor: Color,
    modifier: Modifier = Modifier,
    columns: Int = 1,
    horizontalInset: Dp = 20.dp,
    columnGap: Dp = 16.dp,
) {
    val playMode by vm.player.playMode.collectAsState()
    val actionLabel = stringResource(
        if (stage == PlayerQueueStage.Full) R.string.settings_collapse else R.string.artist_expand,
    )
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = state.index.coerceIn(0, state.queue.lastIndex.coerceAtLeast(0)) / columns,
    )
    val scrolled = listState.firstVisibleItemScrollOffset > 0
    Column(
        modifier.padding(horizontal = horizontalInset).clipToBounds(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.fillMaxWidth().height(24.dp)
                .then(if (allowPointer) Modifier.clickable(
                    role = Role.Button,
                    onClickLabel = actionLabel,
                    onClick = { onStageChange(playerQueueStageAfterHandleTap(stage)) },
                ).semantics { contentDescription = actionLabel } else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(30.dp, 4.dp).background(dimColor.copy(alpha = 0.55f), RoundedCornerShape(50)))
        }
        if (columns > 1) {
            TokiText(
                stringResource(R.string.player_queue_title),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = textColor,
            )
        }
        state.sourceName?.takeIf { it.isNotBlank() }?.let { source ->
            TokiText(
                stringResource(R.string.player_from_source, source),
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, bottom = 3.dp),
                style = MaterialTheme.typography.bodySmall,
                color = dimColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth()
                .fadingEdges(vertical = true, edge = 16.dp, top = scrolled),
            state = listState,
            userScrollEnabled = allowPointer,
        ) {
            val queueRow: @Composable (Int, Song) -> Unit = { i, song ->
                QueueListRow(
                    song = song,
                    rowState = queueRowState(state.index, i, reverse = playMode == PlayMode.Reverse),
                    isPlaying = state.isPlaying,
                    onCover = textColor,
                    onCoverDim = dimColor,
                    highlightBg = textColor.copy(alpha = 0.1f),
                    onClick = { if (allowPointer) vm.player.jumpTo(i) },
                    onMore = { if (allowPointer) vm.openSongActions(song) },
                )
            }
            if (columns == 1) {
                itemsIndexed(state.queue) { i, song -> queueRow(i, song) }
            } else {
                items(queueRowCount(state.queue.size, columns)) { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(columnGap),
                    ) {
                        for (column in 0 until columns) {
                            val index = row * columns + column
                            Box(Modifier.weight(1f)) {
                                state.queue.getOrNull(index)?.let { queueRow(index, it) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 队列列表行（0.1.12）：56dp 封面 + 歌名粗体 + 歌手名（参考图同款，
 * 不显示序号与时长）；正在播的行封面上有均衡器动画，整行直接上
 * 选中色（批次 A 第 1 项，与 SongRow 同口径，不再套圆角高亮框）；
 * 已播放的行变暗（沿用旧弹窗的 queueRowState 语义）。
 */
@Composable
private fun QueueListRow(
    song: Song,
    rowState: QueueRowState,
    isPlaying: Boolean,
    onCover: Color,
    onCoverDim: Color,
    highlightBg: Color,
    onClick: () -> Unit,
    onMore: () -> Unit,
) {
    val isCurrent = rowState == QueueRowState.Current
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isCurrent) highlightBg else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onMore)
            .alpha(if (rowState == QueueRowState.Played) 0.45f else 1f)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp))) {
            AsyncImage(song.picUrl, song.name, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            if (isCurrent) {
                Box(
                    Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center,
                ) { EqualizerBars(active = isPlaying) }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TokiText(song.name, Modifier.weight(1f, fill = false), fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = onCover, maxLines = 1, overflow = TextOverflow.Ellipsis)
                com.tokimusic.app.ui.components.SongTitleBadges(song, ink = onCover)
            }
            TokiText(song.artistText, fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.artistText), style = MaterialTheme.typography.bodySmall, color = onCoverDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onMore) {
            Icon(Icons.Rounded.MoreHoriz, contentDescription = stringResource(R.string.player_more), tint = onCoverDim)
        }
    }
}

internal enum class MoreSheetPage {
    Menu, Player, Lyrics;

    fun parent(editor: PlayerLayoutEditorPage): MoreSheetPage? = when (this) {
        Menu -> null
        Lyrics -> Menu
        Player -> if (editor == PlayerLayoutEditorPage.Overview) Menu else Player
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MoreSheet(
    vm: AppViewModel,
    hazeState: HazeState,
    coverColors: CoverColors,
    onPlayNext: () -> Unit,
    onListenTogether: () -> Unit,
    onDismiss: () -> Unit,
    // Tablets use the same floating shell with a bounded reading column.
    pad: Boolean = false,
    onOpenLyrics: (() -> Unit)? = null,
) {
    val palette = detailCoverThemeFor(coverColors, lightMode = !LocalDarkTheme.current)
    val scheme = MaterialTheme.colorScheme.copy(
        primary = palette.accent,
        onPrimary = palette.accentOn,
        primaryContainer = palette.container,
        onPrimaryContainer = palette.onContainer,
        surface = palette.container,
        onSurface = palette.onContainer,
        onSurfaceVariant = palette.onContainer.copy(alpha = 0.80f),
        surfaceContainerHighest = palette.containerStrong,
        outline = palette.onContainer.copy(alpha = 0.55f),
    )
    var page by rememberSaveable { mutableStateOf(MoreSheetPage.Menu) }
    var editorPage by rememberSaveable { mutableStateOf(PlayerLayoutEditorPage.Overview) }
    fun showMenu() {
        page = MoreSheetPage.Menu
        editorPage = PlayerLayoutEditorPage.Overview
    }
    val backToParent = page.parent(editorPage)?.let { parent ->
        { if (parent == MoreSheetPage.Menu) showMenu() else editorPage = PlayerLayoutEditorPage.Overview }
    }
    MaterialTheme(colorScheme = scheme) {
        // Each route measures its own sheet height; a short menu must not
        // cap the preview pager or cut off the lyrics controls.
        key(page) {
            TokiFloatingGlassSheet(
                onDismiss = onDismiss,
                onBackToParent = backToParent,
                hazeState = hazeState,
                pageTint = palette.container,
                initiallyExpanded = true,
                quickEntrance = true,
            ) {
                Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val column = Modifier.then(if (pad) Modifier.widthIn(max = 640.dp) else Modifier)
                        .fillMaxWidth()
                    when (page) {
                        MoreSheetPage.Menu -> Column(
                            column.verticalScroll(rememberScrollState()).reportFloatingSheetContentHeight(),
                        ) {
                            MoreSheetPanelContent(
                                vm, onPlayNext, onListenTogether, onOpenLyrics,
                                onOpenPlayerSettings = { page = MoreSheetPage.Player },
                                onOpenLyricsSettings = { page = MoreSheetPage.Lyrics },
                            )
                        }
                        MoreSheetPage.Player -> Box(column.fillMaxHeight()) {
                            PlayerLayoutEditorPanel(vm, editorPage, { editorPage = it }, { showMenu() }, popup = true)
                        }
                        MoreSheetPage.Lyrics -> Column(
                            column.verticalScroll(rememberScrollState()).reportFloatingSheetContentHeight(),
                        ) {
                            MoreSheetLyricsContent(vm, onBack = { showMenu() })
                        }
                    }
                }
            }
        }
    }
}

/** MiniPlayer Pro 停靠宽（本轮 0132 第 12 条）：形态同「更多」页停靠面板，歌词需要更宽，自定 560dp。 */

/** Main actions and settings entries under the floating sheet's shared grip. */
@Composable
private fun MoreSheetPanelContent(
    vm: AppViewModel,
    onPlayNext: () -> Unit,
    onListenTogether: () -> Unit,
    onOpenLyrics: (() -> Unit)?,
    onOpenPlayerSettings: () -> Unit,
    onOpenLyricsSettings: () -> Unit,
) {
    // One rhythm for the space after the grip, between sections, and below the last card.
    val panelInset = 24.dp
    Column(Modifier.padding(panelInset)) {
        MoreSheetCard(SegmentPosition.Single) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MoreSheetActionCell(
                    Icons.Rounded.Groups, stringResource(R.string.player_listen_together), onListenTogether,
                    Modifier.weight(1f),
                )
                MoreSheetActionDivider()
                MoreSheetActionCell(
                    Icons.Rounded.PlaylistAdd, stringResource(R.string.player_play_next), onPlayNext,
                    Modifier.weight(1f).padding(start = 16.dp),
                )
            }
            if (vm.store.playerControlsLayout == 1) {
                val player by vm.player.state.collectAsState()
                val likedIds by vm.likedIds.collectAsState()
                val song = player.current
                if (song != null && onOpenLyrics != null) {
                    val liked = song.id in likedIds
                    Box(Modifier.fillMaxWidth().height(12.dp), contentAlignment = Alignment.Center) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .2f))
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        MoreSheetActionCell(
                            if (liked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            stringResource(if (liked) R.string.player_unlike else R.string.player_like),
                            { vm.toggleLike(song.id) },
                            Modifier.weight(1f),
                        )
                        MoreSheetActionDivider()
                        MoreSheetActionCell(
                            Icons.Rounded.FormatQuote, stringResource(R.string.player_lyrics_label),
                            onOpenLyrics, Modifier.weight(1f).padding(start = 16.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .2f))
            MoreSheetSubpageRow(Icons.Rounded.DashboardCustomize,
                R.string.player_layout_page_title, onOpenPlayerSettings)
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .2f))
            MoreSheetSubpageRow(Icons.Rounded.FormatQuote,
                R.string.player_lyrics_label, onOpenLyricsSettings)
        }
    }
}

@Composable
private fun MoreSheetSubpageRow(icon: ImageVector, @StringRes label: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        TokiText(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun MoreSheetLyricsContent(vm: AppViewModel, onBack: () -> Unit) {
    Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
            }
            TokiText(stringResource(R.string.player_lyrics_label), style = MaterialTheme.typography.titleLarge)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MoreSheetCard(SegmentPosition.First, onClick = { vm.store.showTranslation = !vm.store.showTranslation }) {
                MoreSheetSwitchRow(Icons.Rounded.Translate, stringResource(R.string.player_lyric_translation), vm.store.showTranslation) { vm.store.showTranslation = it }
            }
            MoreSheetCard(SegmentPosition.Middle, onClick = { vm.store.showRomaji = !vm.store.showRomaji }) {
                MoreSheetSwitchRow(Icons.Rounded.TextFields, stringResource(R.string.player_lyric_romaji), vm.store.showRomaji) { vm.store.showRomaji = it }
            }
            MoreSheetCard(SegmentPosition.Middle, onClick = { vm.store.karaokeHighlight = !vm.store.karaokeHighlight }) {
                MoreSheetSwitchRow(
                    Icons.Rounded.MusicNote, stringResource(R.string.player_lyric_word_highlight), vm.store.karaokeHighlight,
                ) { vm.store.karaokeHighlight = it }
            }
            MoreSheetCard(SegmentPosition.Middle, onClick = { vm.store.lyricDistanceBlur = !vm.store.lyricDistanceBlur }) {
                // 本轮（0124）第 17 项：歌词模糊开关——关时只关距离
                // 模糊，淡化与动画不受影响（接线在 LyricsView）。
                MoreSheetSwitchRow(Icons.Rounded.BlurOn, stringResource(R.string.player_lyric_blur), vm.store.lyricDistanceBlur) { vm.store.lyricDistanceBlur = it }
            }
            MoreSheetCard(SegmentPosition.Last) {
                // 本轮（0126）第 5 项：调时差（逐字时序）保持独立
                // 整行，不进两列网格；第 7 项：行高由 56dp 统一
                // 到面板/「我的」页的行高标准 64dp。
                Row(
                    Modifier.fillMaxWidth().height(64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(24.dp))
                    TokiText(stringResource(R.string.player_lyric_timing), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TokiText(
                        formatTimingOffset(vm.store.lyricTimingOffsetMs),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TokiSlider(
                    value = vm.store.lyricTimingOffsetMs.toFloat(),
                    onValueChange = { vm.store.lyricTimingOffsetMs = ((it / 50f).roundToInt() * 50).coerceIn(-500, 500) },
                    valueRange = -500f..500f,
                    steps = 19,
                    modifier = Modifier.fillMaxWidth(),
                )
                TokiText(
                    stringResource(R.string.player_lyric_timing_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                )
            }
        }
    }
}

/** 歌词时序偏移的显示值（纯函数，JVM 单测覆盖）：0 显示“0ms”，其余带正负号。 */
fun formatTimingOffset(offsetMs: Int): String =
    if (offsetMs == 0) "0ms" else "${if (offsetMs > 0) "+" else ""}$offsetMs" + "ms"

/**
 * 发行时间的显示值（0.1.21 第 8 项，纯函数，JVM 单测覆盖）：
 * "yyyy年M月d日"。按 Asia/Shanghai 格式化——网易云 publishTime 是
 * 北京时间零点的 epoch、QQ time_public 按 UTC 零点解析（见
 * qqTimePublicToMs），两种来源在本时区下都落回源端写的那一天；
 * ≤0（源端没给）返回空串，UI 不显示日期。
 */
fun formatPublishDate(epochMs: Long): String {
    if (epochMs <= 0) return ""
    val fmt = java.text.SimpleDateFormat(com.tokimusic.app.data.AppStrings.getOrFallback(com.tokimusic.app.R.string.player_date_pattern, "yyyy年M月d日"), java.util.Locale.getDefault())
    fmt.timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
    return fmt.format(java.util.Date(epochMs))
}

/**
 * 「更多」面板的分组卡（本轮 0124 第 4 项）：与「我的」页同组件
 * TokiSettingsCard，只是底色用半透明 surfaceContainer 压在主题色
 * 玻璃上、横向边距 0（面板列已留 24dp，与标题行同口径——第 8 项）。
 */
@Composable
private fun MoreSheetCard(
    position: SegmentPosition,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Keep the cover haze on the sheet and its cards. Add a second, shaped
    // cover-color veil only here so changing artwork doesn't wash out actions.
    com.tokimusic.app.ui.components.TokiSettingsCard(
        position = position,
        onClick = onClick,
        horizontalMargin = 0.dp,
        glassVeilStrength = if (LocalDarkTheme.current) 0.21f else 0.29f,
        // Keep the glass outline fixed: Card already clips its own ripple to cardShape.
        animatePressScale = false,
        content = content,
    )
}

@Composable
private fun MoreSheetActionDivider() {
    Box(Modifier.width(1.dp).height(32.dp)
        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .2f)))
}

/**
 * 「更多」面板两列动作格（本轮 0126 第 4 项）：与单列行同规格——
 * 64dp 高（第 7 项行高标准，与「我的」页设置行一致）、24dp 图标、
 * titleMedium；整格可点，宽度由调用方 weight 分配。
 */
@Composable
private fun MoreSheetActionCell(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.height(64.dp)
            // Child clicks need their own clip; the parent clips only the shared capsule.
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        TokiText(label, style = MaterialTheme.typography.titleMedium)
    }
}

/**
 * 「更多」面板开关行：同上规格 + 行尾 Switch。
 * 本轮（0128）第 17 条：整行点按改由卡片层（MoreSheetCard 的
 * onClick）承担——旧实现把 clickable 挂在卡内 Row 上，按压水波
 * 只覆盖卡内边距（左右 24dp / 上下 8dp）以内的矩形、圆角对不上
 * 卡形，长按时就是截图里那块「小补丁」。行本身不再挂 clickable；
 * 点 Switch 走 Switch 自己的 onCheckedChange（子控件消费事件，
 * 不会与卡片点按双重触发）。
 */
@Composable
private fun MoreSheetSwitchRow(icon: ImageVector, label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        TokiText(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        TokiSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

internal fun formatClock(ms: Long): String {
    val s = ms / 1000
    // 大排查 B7：显式 Locale.US——与 formatDuration / formatBytes
    // 同款（S11 同类），免得数字按系统语言变形成本地数字。
    return "%02d:%02d".format(java.util.Locale.US, s / 60, s % 60)
}
